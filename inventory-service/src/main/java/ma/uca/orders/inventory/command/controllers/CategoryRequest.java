package ma.uca.orders.inventory.command.controllers;

import jakarta.validation.constraints.NotBlank;

public record CategoryRequest(@NotBlank String nom, String description) {
}
