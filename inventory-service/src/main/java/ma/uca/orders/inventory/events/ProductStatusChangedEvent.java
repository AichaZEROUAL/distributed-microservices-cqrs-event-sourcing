package ma.uca.orders.inventory.events;

import ma.uca.orders.inventory.enums.ProductStatus;

public record ProductStatusChangedEvent(String id, ProductStatus etat) {
}
