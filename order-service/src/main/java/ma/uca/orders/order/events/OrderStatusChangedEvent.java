package ma.uca.orders.order.events;

import ma.uca.orders.order.enums.OrderStatus;

/** Evenement : le statut d'une commande a change. */
public record OrderStatusChangedEvent(String id, OrderStatus ancienStatut, OrderStatus nouveauStatut) {
}
