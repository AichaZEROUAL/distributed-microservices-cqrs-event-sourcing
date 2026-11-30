package ma.uca.orders.order.query.queries;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import ma.uca.orders.order.enums.OrderStatus;
import ma.uca.orders.order.query.entities.OrderEntity;

/** Commande telle qu'elle est renvoyee a l'API, avec ses lignes et son total. */
public record OrderResponse(
        String id,
        LocalDateTime dateCommande,
        LocalDate dateLivraison,
        String adresseLivraison,
        OrderStatus statut,
        String customerId,
        String customerNom,
        double total,
        List<OrderLineResponse> lines) {

    public static OrderResponse from(OrderEntity o) {
        List<OrderLineResponse> lines = o.getLines().stream()
                .map(OrderLineResponse::from)
                .sorted(Comparator.comparing(OrderLineResponse::productNom))
                .toList();
        double total = Math.round(lines.stream().mapToDouble(OrderLineResponse::montant).sum() * 100) / 100.0;
        return new OrderResponse(o.getId(), o.getDateCommande(), o.getDateLivraison(), o.getAdresseLivraison(),
                o.getStatut(), o.getCustomerId(), o.getCustomerNom(), total, lines);
    }
}
