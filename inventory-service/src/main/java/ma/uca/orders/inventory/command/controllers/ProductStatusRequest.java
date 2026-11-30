package ma.uca.orders.inventory.command.controllers;

import jakarta.validation.constraints.NotNull;
import ma.uca.orders.inventory.enums.ProductStatus;

public record ProductStatusRequest(@NotNull ProductStatus etat) {
}
