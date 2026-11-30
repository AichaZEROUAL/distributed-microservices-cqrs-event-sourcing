package ma.uca.orders.order.query.handlers;

import java.util.List;
import ma.uca.orders.order.events.OrderCreatedEvent;
import ma.uca.orders.order.events.OrderStatusChangedEvent;
import ma.uca.orders.order.query.entities.OrderEntity;
import ma.uca.orders.order.query.entities.OrderLineEntity;
import ma.uca.orders.order.query.queries.GetAllOrdersQuery;
import ma.uca.orders.order.query.queries.GetOrderByIdQuery;
import ma.uca.orders.order.query.queries.GetOrdersByCustomerQuery;
import ma.uca.orders.order.query.queries.OrderListResponse;
import ma.uca.orders.order.query.queries.OrderResponse;
import ma.uca.orders.order.query.repositories.OrderRepository;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.axonframework.queryhandling.QueryHandler;
import org.springframework.stereotype.Component;

/**
 * Projection de la partie QUERY :
 *  - @EventHandler : ecoute les evenements et met a jour la base MySQL de lecture
 *  - @QueryHandler : repond aux requetes de lecture
 */
@Component
@ProcessingGroup("order-projection")
public class OrderProjection {

    private final OrderRepository repository;

    public OrderProjection(OrderRepository repository) {
        this.repository = repository;
    }

    @EventHandler
    public void on(OrderCreatedEvent event) {
        OrderEntity order = new OrderEntity(event.id(), event.dateCommande(), event.dateLivraison(),
                event.adresseLivraison(), event.statut(), event.customerId(), event.customerNom());
        event.lines().forEach(l -> order.addLine(new OrderLineEntity(l.id(), l.productId(), l.productNom(),
                l.quantite(), l.prixUnitaire(), l.remise())));
        repository.save(order);
    }

    @EventHandler
    public void on(OrderStatusChangedEvent event) {
        repository.findById(event.id()).ifPresent(order -> {
            order.setStatut(event.nouveauStatut());
            repository.save(order);
        });
    }

    @QueryHandler
    public OrderListResponse handle(GetAllOrdersQuery query) {
        return toResponse(repository.findAllByOrderByDateCommandeDesc());
    }

    @QueryHandler
    public OrderListResponse handle(GetOrdersByCustomerQuery query) {
        return toResponse(repository.findByCustomerIdOrderByDateCommandeDesc(query.customerId()));
    }

    @QueryHandler
    public OrderResponse handle(GetOrderByIdQuery query) {
        return repository.findById(query.id())
                .map(OrderResponse::from)
                .orElseThrow(() -> new IllegalArgumentException("Commande introuvable : " + query.id()));
    }

    private OrderListResponse toResponse(List<OrderEntity> orders) {
        return new OrderListResponse(orders.stream().map(OrderResponse::from).toList());
    }
}
