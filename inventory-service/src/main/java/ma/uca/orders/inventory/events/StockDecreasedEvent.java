package ma.uca.orders.inventory.events;

import ma.uca.orders.inventory.enums.ProductStatus;

/** Le stock a baisse de {@code quantity} ; {@code quantiteStock} est le nouveau stock, {@code etat} le nouvel etat. */
public record StockDecreasedEvent(String id, int quantity, int quantiteStock, ProductStatus etat) {
}
