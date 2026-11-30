package ma.uca.orders.order.command.controllers;

import jakarta.validation.Valid;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import ma.uca.orders.order.command.OrderPlacementService;
import ma.uca.orders.order.command.commands.ChangeOrderStatusCommand;
import ma.uca.orders.order.events.OrderLineData;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Partie COMMANDE : creation d'une commande et changement de statut. */
@RestController
@RequestMapping("/api/orders/commands")
public class OrderCommandController {

    private final CommandGateway commandGateway;
    private final OrderPlacementService placement;

    public OrderCommandController(CommandGateway commandGateway, OrderPlacementService placement) {
        this.commandGateway = commandGateway;
        this.placement = placement;
    }

    @PostMapping("/create")
    public CompletableFuture<Map<String, Object>> create(@Valid @RequestBody OrderRequest request) {
        String id = UUID.randomUUID().toString();
        return placement.prepare(id, request)
                .thenCompose(command -> commandGateway.send(command).thenApply(result -> {
                    double total = command.lines().stream().mapToDouble(OrderLineData::montant).sum();
                    return Map.<String, Object>of("id", id, "total", Math.round(total * 100) / 100.0);
                }));
    }

    @PutMapping("/status/{id}")
    public CompletableFuture<ResponseEntity<Void>> changeStatus(@PathVariable String id,
                                                               @Valid @RequestBody OrderStatusRequest request) {
        return commandGateway
                .send(new ChangeOrderStatusCommand(id, request.statut()))
                .thenApply(result -> ResponseEntity.noContent().build());
    }
}
