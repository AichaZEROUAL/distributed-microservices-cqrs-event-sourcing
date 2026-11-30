package ma.uca.orders.analytics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.TreeMap;
import ma.uca.orders.api.order.OrderLineMessage;
import ma.uca.orders.api.order.OrderPlacedMessage;
import org.apache.kafka.common.serialization.Serdes;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.apache.kafka.streams.StreamsBuilder;
import org.apache.kafka.streams.TestInputTopic;
import org.apache.kafka.streams.TestOutputTopic;
import org.apache.kafka.streams.TopologyTestDriver;
import org.junit.jupiter.api.Test;

/** Teste la topologie Kafka Streams sans broker (TopologyTestDriver) : nombre et total par fenetre de 5 secondes. */
class OrderStatsTopologyTest {

    private final ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());

    private String order(String id, double total) throws Exception {
        return mapper.writeValueAsString(new OrderPlacedMessage(id, "c1", "Layla", "2026-12-07T10:00:00", total,
                List.of(new OrderLineMessage("p1", "Clavier", 1, total, 0))));
    }

    private Properties props() {
        Properties props = new Properties();
        props.put(org.apache.kafka.streams.StreamsConfig.APPLICATION_ID_CONFIG, "test");
        props.put(org.apache.kafka.streams.StreamsConfig.BOOTSTRAP_SERVERS_CONFIG, "dummy:1234");
        props.put(org.apache.kafka.streams.StreamsConfig.STATESTORE_CACHE_MAX_BYTES_CONFIG, 0);
        props.put(org.apache.kafka.streams.StreamsConfig.DEFAULT_KEY_SERDE_CLASS_CONFIG, Serdes.StringSerde.class);
        props.put(org.apache.kafka.streams.StreamsConfig.DEFAULT_VALUE_SERDE_CLASS_CONFIG, Serdes.StringSerde.class);
        return props;
    }

    @Test
    void compteEtAdditionneLesCommandesParFenetreDe5Secondes() throws Exception {
        List<WindowResult> results = new ArrayList<>();
        StreamsBuilder builder = new StreamsBuilder();
        new OrderStatsTopology(mapper, results::add).build(builder);

        Instant t0 = Instant.parse("2026-12-07T10:00:00Z"); // debut de fenetre (multiple de 5 s)
        try (TopologyTestDriver driver = new TopologyTestDriver(builder.build(), props())) {
            TestInputTopic<String, String> input = driver.createInputTopic(OrderStatsTopology.ORDERS_TOPIC,
                    new StringSerializer(), new StringSerializer());
            TestOutputTopic<String, String> output = driver.createOutputTopic(OrderStatsTopology.ANALYTICS_TOPIC,
                    new StringDeserializer(), new StringDeserializer());

            input.pipeInput("o1", order("o1", 100), t0);                 // fenetre 10:00:00 - 10:00:05
            input.pipeInput("o2", order("o2", 250), t0.plusSeconds(2));  // meme fenetre
            input.pipeInput("o3", order("o3", 50), t0.plusSeconds(4));   // meme fenetre
            input.pipeInput("o4", order("o4", 300), t0.plusSeconds(6));  // fenetre suivante 10:00:05 - 10:00:10

            // derniere valeur connue de chaque fenetre
            Map<Instant, WindowResult> last = new TreeMap<>();
            results.forEach(r -> last.put(r.windowStart(), r));
            assertEquals(2, last.size());

            WindowResult first = last.get(t0);
            assertEquals(3, first.count());
            assertEquals(400.0, first.total());
            assertEquals(t0.plusSeconds(5), first.windowEnd());

            WindowResult second = last.get(t0.plusSeconds(5));
            assertEquals(1, second.count());
            assertEquals(300.0, second.total());

            // les resultats sont aussi ecrits sur le topic de sortie
            assertTrue(output.readKeyValuesToList().size() >= 4);
        }
    }

    @Test
    void ignoreUnMessageInvalide() throws Exception {
        List<WindowResult> results = new ArrayList<>();
        StreamsBuilder builder = new StreamsBuilder();
        new OrderStatsTopology(mapper, results::add).build(builder);

        try (TopologyTestDriver driver = new TopologyTestDriver(builder.build(), props())) {
            TestInputTopic<String, String> input = driver.createInputTopic(OrderStatsTopology.ORDERS_TOPIC,
                    new StringSerializer(), new StringSerializer());
            Instant t0 = Instant.parse("2026-12-07T10:00:00Z");
            input.pipeInput("x", "pas du json", t0);
            input.pipeInput("o1", order("o1", 80), t0.plusSeconds(1));

            assertEquals(1, results.size());
            assertEquals(1, results.get(0).count());
            assertEquals(80.0, results.get(0).total());
        }
    }
}
