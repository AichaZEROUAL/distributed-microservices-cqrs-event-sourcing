package ma.uca.orders.inventory.command.controllers;

import jakarta.validation.Valid;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import ma.uca.orders.inventory.command.commands.CreateCategoryCommand;
import ma.uca.orders.inventory.command.commands.DeleteCategoryCommand;
import ma.uca.orders.inventory.command.commands.UpdateCategoryCommand;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Partie COMMANDE des categories. */
@RestController
@RequestMapping("/api/categories/commands")
public class CategoryCommandController {

    private final CommandGateway commandGateway;

    public CategoryCommandController(CommandGateway commandGateway) {
        this.commandGateway = commandGateway;
    }

    @PostMapping("/create")
    public CompletableFuture<Map<String, String>> create(@Valid @RequestBody CategoryRequest request) {
        String id = UUID.randomUUID().toString();
        return commandGateway
                .send(new CreateCategoryCommand(id, request.nom(), request.description()))
                .thenApply(result -> Map.of("id", id));
    }

    @PutMapping("/update/{id}")
    public CompletableFuture<ResponseEntity<Void>> update(@PathVariable String id,
                                                         @Valid @RequestBody CategoryRequest request) {
        return commandGateway
                .send(new UpdateCategoryCommand(id, request.nom(), request.description()))
                .thenApply(result -> ResponseEntity.noContent().build());
    }

    @DeleteMapping("/delete/{id}")
    public CompletableFuture<ResponseEntity<Void>> delete(@PathVariable String id) {
        return commandGateway
                .send(new DeleteCategoryCommand(id))
                .thenApply(result -> ResponseEntity.noContent().build());
    }
}
