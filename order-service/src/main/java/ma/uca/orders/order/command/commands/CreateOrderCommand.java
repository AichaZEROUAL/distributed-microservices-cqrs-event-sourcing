package ma.uca.orders.order.command.commands;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import ma.uca.orders.order.events.OrderLineData;
import org.axonframework.modelling.command.TargetAggregateIdentifier;

/** Ordre : creer une commande. Les lignes sont deja validees et chiffrees (prix lu chez Inventory-Service). */
public record CreateOrderCommand(
        @TargetAggregateIdentifier String id,
        LocalDateTime dateCommande,
        LocalDate dateLivraison,
        String adresseLivraison,
        String customerId,
        String customerNom,
        List<OrderLineData> lines) {
}
