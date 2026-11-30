package ma.uca.orders.order.kafka;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.concurrent.TimeUnit;
import ma.uca.orders.api.order.OrderLineMessage;
import ma.uca.orders.api.order.OrderPlacedMessage;
import ma.uca.orders.order.events.OrderCreatedEvent;
import ma.uca.orders.order.events.OrderLineData;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

/**
 * Publie sur Kafka chaque nouvelle commande. Ce handler est dans son propre processing group : si Kafka est
 * indisponible, seul cet envoi est retente (la projection MySQL des commandes n'est pas bloquee).
 */
@Component
@ProcessingGroup(OrderKafkaPublisher.PROCESSING_GROUP)
public class OrderKafkaPublisher {

    public static final String PROCESSING_GROUP = "order-kafka-publisher";
    public static final String ORDERS_TOPIC = "orders";

    private static final Logger log = LoggerFactory.getLogger(OrderKafkaPublisher.class);

    private final KafkaTemplate<String, String> kafka;
    private final ObjectMapper mapper;

    public OrderKafkaPublisher(KafkaTemplate<String, String> kafka, ObjectMapper mapper) {
        this.kafka = kafka;
        this.mapper = mapper;
    }

    @EventHandler
    public void on(OrderCreatedEvent event) throws Exception {
        double total = Math.round(event.lines().stream().mapToDouble(OrderLineData::montant).sum() * 100) / 100.0;
        List<OrderLineMessage> lines = event.lines().stream()
                .map(l -> new OrderLineMessage(l.productId(), l.productNom(), l.quantite(), l.prixUnitaire(), l.remise()))
                .toList();
        OrderPlacedMessage message = new OrderPlacedMessage(event.id(), event.customerId(), event.customerNom(),
                event.dateCommande().toString(), total, lines);

        // get() : on attend l'accuse de Kafka ; en cas d'echec l'exception fait retenter l'envoi par Axon
        kafka.send(ORDERS_TOPIC, event.id(), toJson(message)).get(10, TimeUnit.SECONDS);
        log.info("Commande {} publiee sur le topic Kafka '{}' (total {})", event.id(), ORDERS_TOPIC, total);
    }

    private String toJson(OrderPlacedMessage message) throws JsonProcessingException {
        return mapper.writeValueAsString(message);
    }
}
