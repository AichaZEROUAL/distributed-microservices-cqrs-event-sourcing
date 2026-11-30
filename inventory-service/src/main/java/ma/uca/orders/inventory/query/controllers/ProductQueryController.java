package ma.uca.orders.inventory.query.controllers;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import ma.uca.orders.inventory.query.queries.GetAllProductsQuery;
import ma.uca.orders.inventory.query.queries.GetProductByIdQuery;
import ma.uca.orders.inventory.query.queries.GetProductsByCategoryQuery;
import ma.uca.orders.inventory.query.queries.ProductListResponse;
import ma.uca.orders.inventory.query.queries.ProductResponse;
import org.axonframework.messaging.responsetypes.ResponseTypes;
import org.axonframework.queryhandling.QueryGateway;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Partie QUERY des produits. */
@RestController
@RequestMapping("/api/products/queries")
public class ProductQueryController {

    private final QueryGateway queryGateway;

    public ProductQueryController(QueryGateway queryGateway) {
        this.queryGateway = queryGateway;
    }

    @GetMapping("/all")
    public CompletableFuture<List<ProductResponse>> all() {
        return queryGateway
                .query(new GetAllProductsQuery(), ResponseTypes.instanceOf(ProductListResponse.class))
                .thenApply(ProductListResponse::products);
    }

    @GetMapping("/category/{categoryId}")
    public CompletableFuture<List<ProductResponse>> byCategory(@PathVariable String categoryId) {
        return queryGateway
                .query(new GetProductsByCategoryQuery(categoryId), ResponseTypes.instanceOf(ProductListResponse.class))
                .thenApply(ProductListResponse::products);
    }

    @GetMapping("/{id}")
    public CompletableFuture<ProductResponse> byId(@PathVariable String id) {
        return queryGateway.query(new GetProductByIdQuery(id), ResponseTypes.instanceOf(ProductResponse.class));
    }
}
