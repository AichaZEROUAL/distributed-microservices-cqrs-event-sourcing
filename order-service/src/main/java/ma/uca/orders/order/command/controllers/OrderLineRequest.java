package ma.uca.orders.order.command.controllers;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

/** Ligne envoyee par le client : le prix n'en fait pas partie, il est lu chez Inventory-Service. */
public record OrderLineRequest(
        @NotBlank String productId,
        @Positive int quantite,
        @DecimalMin("0") @DecimalMax("100") double remise) {
}
