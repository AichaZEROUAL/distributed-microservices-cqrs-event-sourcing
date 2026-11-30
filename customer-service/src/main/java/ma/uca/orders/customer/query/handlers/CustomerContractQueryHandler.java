package ma.uca.orders.customer.query.handlers;

import ma.uca.orders.api.customer.CustomerView;
import ma.uca.orders.api.customer.GetCustomerByIdQuery;
import ma.uca.orders.customer.query.repositories.CustomerRepository;
import org.axonframework.queryhandling.QueryHandler;
import org.springframework.stereotype.Component;

/**
 * Repond aux requetes des AUTRES services (contrat partage common-api), par exemple Order-Service
 * qui verifie qu'un client existe avant d'enregistrer une commande.
 */
@Component
public class CustomerContractQueryHandler {

    private final CustomerRepository repository;

    public CustomerContractQueryHandler(CustomerRepository repository) {
        this.repository = repository;
    }

    @QueryHandler
    public CustomerView handle(GetCustomerByIdQuery query) {
        return repository.findById(query.id())
                .map(c -> new CustomerView(c.getId(), c.getNom(), c.getAdresse(), c.getEmail(), c.getTelephone()))
                .orElseThrow(() -> new IllegalArgumentException("Client introuvable : " + query.id()));
    }
}
