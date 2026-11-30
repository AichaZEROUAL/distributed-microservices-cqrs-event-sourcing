package ma.uca.orders.customer.query.controllers;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import ma.uca.orders.customer.query.queries.CustomerListResponse;
import ma.uca.orders.customer.query.queries.CustomerResponse;
import ma.uca.orders.customer.query.queries.GetAllCustomersQuery;
import ma.uca.orders.customer.query.queries.GetCustomerByIdQuery;
import org.axonframework.messaging.responsetypes.ResponseTypes;
import org.axonframework.queryhandling.QueryGateway;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Partie QUERY : recoit les requetes de lecture et les envoie au Query Bus d'Axon. */
@RestController
@RequestMapping("/api/customers/queries")
public class CustomerQueryController {

    private final QueryGateway queryGateway;

    public CustomerQueryController(QueryGateway queryGateway) {
        this.queryGateway = queryGateway;
    }

    @GetMapping("/all")
    public CompletableFuture<List<CustomerResponse>> all() {
        return queryGateway
                .query(new GetAllCustomersQuery(), ResponseTypes.instanceOf(CustomerListResponse.class))
                .thenApply(CustomerListResponse::customers);
    }

    @GetMapping("/{id}")
    public CompletableFuture<CustomerResponse> byId(@PathVariable String id) {
        return queryGateway.query(new GetCustomerByIdQuery(id), ResponseTypes.instanceOf(CustomerResponse.class));
    }
}
