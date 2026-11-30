package ma.uca.orders.analytics;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.util.function.Consumer;
import ma.uca.orders.api.order.OrderPlacedMessage;
import org.apache.kafka.common.serialization.Serde;
import org.apache.kafka.common.serialization.Serdes;
import org.apache.kafka.streams.KeyValue;
import org.apache.kafka.streams.StreamsBuilder;
import org.apache.kafka.streams.kstream.Consumed;
import org.apache.kafka.streams.kstream.Grouped;
import org.apache.kafka.streams.kstream.KStream;
import org.apache.kafka.streams.kstream.Materialized;
import org.apache.kafka.streams.kstream.Produced;
import org.apache.kafka.streams.kstream.TimeWindows;
import org.apache.kafka.streams.state.Stores;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Topologie Kafka Streams :
 * <pre>
 *   topic "orders"  ->  extraire le total  ->  regrouper  ->  fenetres de 5 s  ->  agreger (nombre, total)
 *                                                                                       |
 *                                              topic "orders-analytics"  <--  resultat de chaque fenetre
 *                                              + callback (SSE vers le tableau de bord)
 * </pre>
 * Le state store est en memoire (pas de dependance native RocksDB).
 */
public class OrderStatsTopology {

    public static final String ORDERS_TOPIC = "orders";
    public static final String ANALYTICS_TOPIC = "orders-analytics";
    public static final Duration WINDOW_SIZE = Duration.ofSeconds(5);

    private static final Logger log = LoggerFactory.getLogger(OrderStatsTopology.class);

    private final ObjectMapper mapper;
    private final Consumer<WindowResult> onResult;

    public OrderStatsTopology(ObjectMapper mapper, Consumer<WindowResult> onResult) {
        this.mapper = mapper;
        this.onResult = onResult;
    }

    public void build(StreamsBuilder builder) {
        Serde<WindowStats> statsSerde = JsonSerdes.of(mapper, WindowStats.class);

        KStream<String, String> orders = builder.stream(ORDERS_TOPIC, Consumed.with(Serdes.String(), Serdes.String()));

        KStream<String, WindowResult> results = orders
                .mapValues(this::extractTotal)
                .filter((orderId, total) -> total != null)
                // une seule cle : on compte toutes les commandes ensemble
                .groupBy((orderId, total) -> "toutes-les-commandes", Grouped.with(Serdes.String(), Serdes.Double()))
                .windowedBy(TimeWindows.ofSizeWithNoGrace(WINDOW_SIZE))
                .aggregate(
                        () -> new WindowStats(0, 0.0),
                        (key, orderTotal, stats) -> stats.add(orderTotal),
                        Materialized.<String, WindowStats>as(
                                        Stores.inMemoryWindowStore("orders-per-5s", Duration.ofHours(1), WINDOW_SIZE, false))
                                .withKeySerde(Serdes.String())
                                .withValueSerde(statsSerde))
                .toStream()
                .map((window, stats) -> KeyValue.pair(
                        window.window().startTime().toString(),
                        new WindowResult(window.window().startTime(), window.window().endTime(), stats.count(),
                                Math.round(stats.total() * 100) / 100.0)));

        results.peek((windowStart, result) -> {
            log.info("Fenetre {} : {} commande(s), total {}", windowStart, result.count(), result.total());
            onResult.accept(result);
        });
        results.mapValues(this::toJson).to(ANALYTICS_TOPIC, Produced.with(Serdes.String(), Serdes.String()));
    }

    private Double extractTotal(String json) {
        try {
            return mapper.readValue(json, OrderPlacedMessage.class).total();
        } catch (Exception e) {
            log.warn("Message ignore (JSON invalide) : {}", e.getMessage());
            return null;
        }
    }

    private String toJson(WindowResult result) {
        try {
            return mapper.writeValueAsString(result);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
