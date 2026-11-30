package ma.uca.orders.inventory.command.commands;

import org.axonframework.modelling.command.TargetAggregateIdentifier;

public record UpdateProductCommand(
        @TargetAggregateIdentifier String id,
        String nom,
        double prix,
        int quantiteStock,
        String categoryId) {
}
