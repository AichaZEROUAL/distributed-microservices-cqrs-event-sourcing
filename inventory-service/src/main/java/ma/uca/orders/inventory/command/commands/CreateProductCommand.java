package ma.uca.orders.inventory.command.commands;

import ma.uca.orders.inventory.enums.ProductStatus;
import org.axonframework.modelling.command.TargetAggregateIdentifier;

/** Si {@code etat} est null, il est deduit du stock (DISPONIBLE si stock > 0, sinon RUPTURE). */
public record CreateProductCommand(
        @TargetAggregateIdentifier String id,
        String nom,
        double prix,
        int quantiteStock,
        ProductStatus etat,
        String categoryId) {
}
