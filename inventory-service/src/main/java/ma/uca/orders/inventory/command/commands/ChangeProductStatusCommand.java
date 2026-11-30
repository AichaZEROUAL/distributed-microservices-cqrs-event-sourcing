package ma.uca.orders.inventory.command.commands;

import ma.uca.orders.inventory.enums.ProductStatus;
import org.axonframework.modelling.command.TargetAggregateIdentifier;

public record ChangeProductStatusCommand(@TargetAggregateIdentifier String id, ProductStatus etat) {
}
