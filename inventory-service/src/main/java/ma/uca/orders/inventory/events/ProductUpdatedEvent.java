package ma.uca.orders.inventory.events;

import ma.uca.orders.inventory.enums.ProductStatus;

public record ProductUpdatedEvent(
        String id,
        String nom,
        double prix,
        int quantiteStock,
        ProductStatus etat,
        String categoryId) {
}
