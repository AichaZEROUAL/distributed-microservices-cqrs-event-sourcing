package ma.uca.orders.customer.command.controllers;

import jakarta.validation.Valid;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import ma.uca.orders.customer.command.commands.CreateCustomerCommand;
import ma.uca.orders.customer.command.commands.DeleteCustomerCommand;
import ma.uca.orders.customer.command.commands.UpdateCustomerCommand;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Partie COMMANDE : recoit les requetes d'ecriture et les envoie a l'agregat via Axon. */
@RestController
@RequestMapping("/api/customers/commands")
public class CustomerCommandController {

    private final CommandGateway commandGateway;

    public CustomerCommandController(CommandGateway commandGateway) {
        this.commandGateway = commandGateway;
    }

    @PostMapping("/create")
    public CompletableFuture<Map<String, String>> create(@Valid @RequestBody CustomerRequest request) {
        String id = UUID.randomUUID().toString();
        return commandGateway
                .send(new CreateCustomerCommand(id, request.nom(), request.adresse(), request.email(), request.telephone()))
                .thenApply(result -> Map.of("id", id));
    }

    @PutMapping("/update/{id}")
    public CompletableFuture<ResponseEntity<Void>> update(@PathVariable String id,
                                                         @Valid @RequestBody CustomerRequest request) {
        return commandGateway
                .send(new UpdateCustomerCommand(id, request.nom(), request.adresse(), request.email(), request.telephone()))
                .thenApply(result -> ResponseEntity.noContent().build());
    }

    @DeleteMapping("/delete/{id}")
    public CompletableFuture<ResponseEntity<Void>> delete(@PathVariable String id) {
        return commandGateway
                .send(new DeleteCustomerCommand(id))
                .thenApply(result -> ResponseEntity.noContent().build());
    }
}
