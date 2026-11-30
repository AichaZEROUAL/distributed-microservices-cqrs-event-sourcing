package ma.uca.orders.order.command.commands;

import ma.uca.orders.order.enums.OrderStatus;
import org.axonframework.modelling.command.TargetAggregateIdentifier;

/** Ordre : faire passer une commande a un nouveau statut (seules certaines transitions sont autorisees). */
public record ChangeOrderStatusCommand(@TargetAggregateIdentifier String id, OrderStatus statut) {
}
