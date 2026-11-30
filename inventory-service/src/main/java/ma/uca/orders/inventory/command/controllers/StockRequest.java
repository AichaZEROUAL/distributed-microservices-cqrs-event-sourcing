package ma.uca.orders.inventory.command.controllers;

import jakarta.validation.constraints.Positive;

public record StockRequest(@Positive int quantity) {
}
