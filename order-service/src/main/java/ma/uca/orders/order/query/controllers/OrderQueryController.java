package ma.uca.orders.order.query.controllers;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import ma.uca.orders.order.query.queries.GetAllOrdersQuery;
import ma.uca.orders.order.query.queries.GetOrderByIdQuery;
import ma.uca.orders.order.query.queries.GetOrdersByCustomerQuery;
import ma.uca.orders.order.query.queries.OrderListResponse;
import ma.uca.orders.order.query.queries.OrderResponse;
import org.axonframework.messaging.responsetypes.ResponseTypes;
import org.axonframework.queryhandling.QueryGateway;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Partie QUERY : recoit les requetes de lecture et les envoie au Query Bus d'Axon. */
@RestController
@RequestMapping("/api/orders/queries")
public class OrderQueryController {

    private final QueryGateway queryGateway;

    public OrderQueryController(QueryGateway queryGateway) {
        this.queryGateway = queryGateway;
    }

    @GetMapping("/all")
    public CompletableFuture<List<OrderResponse>> all() {
        return queryGateway
                .query(new GetAllOrdersQuery(), ResponseTypes.instanceOf(OrderListResponse.class))
                .thenApply(OrderListResponse::orders);
    }

    @GetMapping("/customer/{customerId}")
    public CompletableFuture<List<OrderResponse>> byCustomer(@PathVariable String customerId) {
        return queryGateway
                .query(new GetOrdersByCustomerQuery(customerId), ResponseTypes.instanceOf(OrderListResponse.class))
                .thenApply(OrderListResponse::orders);
    }

    @GetMapping("/{id}")
    public CompletableFuture<OrderResponse> byId(@PathVariable String id) {
        return queryGateway.query(new GetOrderByIdQuery(id), ResponseTypes.instanceOf(OrderResponse.class));
    }
}
