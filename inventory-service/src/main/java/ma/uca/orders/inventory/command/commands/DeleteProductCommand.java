package ma.uca.orders.inventory.command.commands;

import org.axonframework.modelling.command.TargetAggregateIdentifier;

public record DeleteProductCommand(@TargetAggregateIdentifier String id) {
}
