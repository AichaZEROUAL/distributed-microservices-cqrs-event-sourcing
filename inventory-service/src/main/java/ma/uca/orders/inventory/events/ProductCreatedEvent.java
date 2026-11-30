package ma.uca.orders.inventory.events;

import ma.uca.orders.inventory.enums.ProductStatus;

public record ProductCreatedEvent(
        String id,
        String nom,
        double prix,
        int quantiteStock,
        ProductStatus etat,
        String categoryId) {
}
