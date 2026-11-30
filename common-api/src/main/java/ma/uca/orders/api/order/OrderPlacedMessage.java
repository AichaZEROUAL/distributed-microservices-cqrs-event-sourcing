package ma.uca.orders.api.order;

import java.util.List;

/**
 * Message JSON publie par Order-Service sur le topic Kafka "orders" a chaque nouvelle commande.
 * Il est lu par Inventory-Service (pour diminuer le stock) et par Analytics-Service (Kafka Streams).
 * {@code dateCommande} est une date ISO-8601 (texte) pour ne pas imposer de module de dates aux lecteurs.
 */
public record OrderPlacedMessage(
        String id,
        String customerId,
        String customerNom,
        String dateCommande,
        double total,
        List<OrderLineMessage> lines) {
}
