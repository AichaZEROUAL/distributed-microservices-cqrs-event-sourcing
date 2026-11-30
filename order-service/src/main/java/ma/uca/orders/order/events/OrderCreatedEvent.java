package ma.uca.orders.order.events;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import ma.uca.orders.order.enums.OrderStatus;

/** Evenement : une commande a ete creee. {@code customerNom} est une copie du nom du client au moment de la commande. */
public record OrderCreatedEvent(
        String id,
        LocalDateTime dateCommande,
        LocalDate dateLivraison,
        String adresseLivraison,
        OrderStatus statut,
        String customerId,
        String customerNom,
        List<OrderLineData> lines) {
}
