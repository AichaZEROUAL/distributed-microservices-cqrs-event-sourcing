package ma.uca.orders.inventory.command.controllers;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import ma.uca.orders.inventory.enums.ProductStatus;

/** Corps JSON de creation / modification d'un produit. {@code etat} est facultatif a la creation. */
public record ProductRequest(
        @NotBlank String nom,
        @PositiveOrZero double prix,
        @PositiveOrZero int quantiteStock,
        ProductStatus etat,
        @NotBlank String categoryId) {
}
