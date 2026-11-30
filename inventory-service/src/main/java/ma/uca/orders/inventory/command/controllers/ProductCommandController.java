package ma.uca.orders.inventory.command.controllers;

import jakarta.validation.Valid;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import ma.uca.orders.inventory.command.commands.ChangeProductStatusCommand;
import ma.uca.orders.inventory.command.commands.CreateProductCommand;
import ma.uca.orders.inventory.command.commands.DecreaseStockCommand;
import ma.uca.orders.inventory.command.commands.DeleteProductCommand;
import ma.uca.orders.inventory.command.commands.UpdateProductCommand;
import ma.uca.orders.inventory.query.queries.CategoryResponse;
import ma.uca.orders.inventory.query.queries.GetCategoryByIdQuery;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.axonframework.messaging.responsetypes.ResponseTypes;
import org.axonframework.queryhandling.QueryGateway;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** Partie COMMANDE des produits. */
@RestController
@RequestMapping("/api/products/commands")
public class ProductCommandController {

    private final CommandGateway commandGateway;
    private final QueryGateway queryGateway;

    public ProductCommandController(CommandGateway commandGateway, QueryGateway queryGateway) {
        this.commandGateway = commandGateway;
        this.queryGateway = queryGateway;
    }

    @PostMapping("/create")
    public CompletableFuture<Map<String, String>> create(@Valid @RequestBody ProductRequest request) {
        String id = UUID.randomUUID().toString();
        return checkCategory(request.categoryId())
                .thenCompose(category -> commandGateway.send(new CreateProductCommand(id, request.nom(),
                        request.prix(), request.quantiteStock(), request.etat(), request.categoryId())))
                .thenApply(result -> Map.of("id", id));
    }

    @PutMapping("/update/{id}")
    public CompletableFuture<ResponseEntity<Void>> update(@PathVariable String id,
                                                         @Valid @RequestBody ProductRequest request) {
        return checkCategory(request.categoryId())
                .thenCompose(category -> commandGateway.send(new UpdateProductCommand(id, request.nom(),
                        request.prix(), request.quantiteStock(), request.categoryId())))
                .thenApply(result -> ResponseEntity.noContent().build());
    }

    @PutMapping("/status/{id}")
    public CompletableFuture<ResponseEntity<Void>> changeStatus(@PathVariable String id,
                                                               @Valid @RequestBody ProductStatusRequest request) {
        return commandGateway
                .send(new ChangeProductStatusCommand(id, request.etat()))
                .thenApply(result -> ResponseEntity.noContent().build());
    }

    @PutMapping("/decrease-stock/{id}")
    public CompletableFuture<ResponseEntity<Void>> decreaseStock(@PathVariable String id,
                                                                @Valid @RequestBody StockRequest request) {
        return commandGateway
                .send(new DecreaseStockCommand(id, request.quantity()))
                .thenApply(result -> ResponseEntity.noContent().build());
    }

    @DeleteMapping("/delete/{id}")
    public CompletableFuture<ResponseEntity<Void>> delete(@PathVariable String id) {
        return commandGateway
                .send(new DeleteProductCommand(id))
                .thenApply(result -> ResponseEntity.noContent().build());
    }

    /** Un produit doit appartenir a une categorie existante. */
    private CompletableFuture<CategoryResponse> checkCategory(String categoryId) {
        return queryGateway
                .query(new GetCategoryByIdQuery(categoryId), ResponseTypes.instanceOf(CategoryResponse.class))
                .handle((category, error) -> {
                    if (error != null) {
                        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Categorie introuvable : " + categoryId);
                    }
                    return category;
                });
    }
}
