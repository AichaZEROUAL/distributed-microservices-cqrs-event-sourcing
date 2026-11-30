package ma.uca.orders.inventory.kafka;

import com.fasterxml.jackson.databind.ObjectMapper;
import ma.uca.orders.api.order.OrderLineMessage;
import ma.uca.orders.api.order.OrderPlacedMessage;
import ma.uca.orders.inventory.command.commands.DecreaseStockCommand;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Ecoute le topic Kafka "orders" : pour chaque commande passee, diminue le stock de chaque produit commande
 * (commande Axon DecreaseStockCommand, regles metier dans ProductAggregate).
 */
@Component
public class OrderEventsConsumer {

    private static final Logger log = LoggerFactory.getLogger(OrderEventsConsumer.class);

    private final CommandGateway commandGateway;
    private final ObjectMapper mapper;

    public OrderEventsConsumer(CommandGateway commandGateway, ObjectMapper mapper) {
        this.commandGateway = commandGateway;
        this.mapper = mapper;
    }

    @KafkaListener(topics = "orders", groupId = "inventory-service")
    public void onOrderPlaced(String json) throws Exception {
        OrderPlacedMessage order = mapper.readValue(json, OrderPlacedMessage.class);
        log.info("Commande {} recue de Kafka : {} ligne(s)", order.id(), order.lines().size());
        for (OrderLineMessage line : order.lines()) {
            try {
                // sendAndWait : les lignes sont traitees l'une apres l'autre, dans l'ordre
                commandGateway.sendAndWait(new DecreaseStockCommand(line.productId(), line.quantite()));
                log.info("  stock diminue : {} x {}", line.quantite(), line.productNom());
            } catch (Exception e) {
                // ex : stock devenu insuffisant entre la validation de la commande et ce message
                log.error("  stock NON diminue pour {} (commande {}) : {}", line.productNom(), order.id(), e.getMessage());
            }
        }
    }
}
