package ma.uca.orders.api.order;

/** Ligne d'une commande, telle qu'elle est publiee sur le topic Kafka "orders". */
public record OrderLineMessage(
        String productId,
        String productNom,
        int quantite,
        double prixUnitaire,
        double remise) {
}
