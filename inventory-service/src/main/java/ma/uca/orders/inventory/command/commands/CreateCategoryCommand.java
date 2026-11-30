package ma.uca.orders.inventory.command.commands;

import org.axonframework.modelling.command.TargetAggregateIdentifier;

public record CreateCategoryCommand(@TargetAggregateIdentifier String id, String nom, String description) {
}
