package ma.uca.orders.inventory.query.controllers;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import ma.uca.orders.inventory.query.queries.CategoryListResponse;
import ma.uca.orders.inventory.query.queries.CategoryResponse;
import ma.uca.orders.inventory.query.queries.GetAllCategoriesQuery;
import ma.uca.orders.inventory.query.queries.GetCategoryByIdQuery;
import org.axonframework.messaging.responsetypes.ResponseTypes;
import org.axonframework.queryhandling.QueryGateway;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Partie QUERY des categories. */
@RestController
@RequestMapping("/api/categories/queries")
public class CategoryQueryController {

    private final QueryGateway queryGateway;

    public CategoryQueryController(QueryGateway queryGateway) {
        this.queryGateway = queryGateway;
    }

    @GetMapping("/all")
    public CompletableFuture<List<CategoryResponse>> all() {
        return queryGateway
                .query(new GetAllCategoriesQuery(), ResponseTypes.instanceOf(CategoryListResponse.class))
                .thenApply(CategoryListResponse::categories);
    }

    @GetMapping("/{id}")
    public CompletableFuture<CategoryResponse> byId(@PathVariable String id) {
        return queryGateway.query(new GetCategoryByIdQuery(id), ResponseTypes.instanceOf(CategoryResponse.class));
    }
}
