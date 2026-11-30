package ma.uca.orders.order.command.controllers;

import jakarta.validation.constraints.NotNull;
import ma.uca.orders.order.enums.OrderStatus;

public record OrderStatusRequest(@NotNull OrderStatus statut) {
}
