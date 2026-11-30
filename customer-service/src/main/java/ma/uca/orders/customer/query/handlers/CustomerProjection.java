package ma.uca.orders.customer.query.handlers;

import ma.uca.orders.customer.events.CustomerCreatedEvent;
import ma.uca.orders.customer.events.CustomerDeletedEvent;
import ma.uca.orders.customer.events.CustomerUpdatedEvent;
import ma.uca.orders.customer.query.entities.CustomerEntity;
import ma.uca.orders.customer.query.queries.CustomerListResponse;
import ma.uca.orders.customer.query.queries.CustomerResponse;
import ma.uca.orders.customer.query.queries.GetAllCustomersQuery;
import ma.uca.orders.customer.query.queries.GetCustomerByIdQuery;
import ma.uca.orders.customer.query.repositories.CustomerRepository;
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
@ProcessingGroup("customer-projection")
public class CustomerProjection {

    private final CustomerRepository repository;

    public CustomerProjection(CustomerRepository repository) {
        this.repository = repository;
    }

    @EventHandler
    public void on(CustomerCreatedEvent event) {
        repository.save(new CustomerEntity(event.id(), event.nom(), event.adresse(), event.email(), event.telephone()));
    }

    @EventHandler
    public void on(CustomerUpdatedEvent event) {
        repository.findById(event.id()).ifPresent(customer -> {
            customer.update(event.nom(), event.adresse(), event.email(), event.telephone());
            repository.save(customer);
        });
    }

    @EventHandler
    public void on(CustomerDeletedEvent event) {
        repository.deleteById(event.id());
    }

    @QueryHandler
    public CustomerListResponse handle(GetAllCustomersQuery query) {
        return new CustomerListResponse(repository.findAll().stream().map(CustomerResponse::from).toList());
    }

    @QueryHandler
    public CustomerResponse handle(GetCustomerByIdQuery query) {
        return repository.findById(query.id())
                .map(CustomerResponse::from)
                .orElseThrow(() -> new IllegalArgumentException("Client introuvable : " + query.id()));
    }
}
