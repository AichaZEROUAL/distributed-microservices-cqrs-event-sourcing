package ma.uca.orders.inventory.query.handlers;

import ma.uca.orders.api.inventory.GetProductByIdQuery;
import ma.uca.orders.api.inventory.ProductView;
import ma.uca.orders.inventory.query.repositories.ProductRepository;
import org.axonframework.queryhandling.QueryHandler;
import org.springframework.stereotype.Component;

/**
 * Repond aux requetes des AUTRES services (contrat partage common-api) : Order-Service lit ici le prix,
 * le stock et l'etat d'un produit avant d'accepter une commande.
 */
@Component
public class ProductContractQueryHandler {

    private final ProductRepository repository;

    public ProductContractQueryHandler(ProductRepository repository) {
        this.repository = repository;
    }

    @QueryHandler
    public ProductView handle(GetProductByIdQuery query) {
        return repository.findById(query.id())
                .map(p -> new ProductView(p.getId(), p.getNom(), p.getPrix(), p.getQuantiteStock(),
                        p.getEtat().name(), p.getCategoryId()))
                .orElseThrow(() -> new IllegalArgumentException("Produit introuvable : " + query.id()));
    }
}
