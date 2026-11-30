package ma.uca.orders.order.command;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import ma.uca.orders.api.customer.CustomerView;
import ma.uca.orders.api.customer.GetCustomerByIdQuery;
import ma.uca.orders.api.inventory.GetProductByIdQuery;
import ma.uca.orders.api.inventory.ProductView;
import ma.uca.orders.order.command.commands.CreateOrderCommand;
import ma.uca.orders.order.command.controllers.OrderLineRequest;
import ma.uca.orders.order.command.controllers.OrderRequest;
import ma.uca.orders.order.events.OrderLineData;
import org.axonframework.messaging.responsetypes.ResponseTypes;
import org.axonframework.queryhandling.QueryExecutionException;
import org.axonframework.queryhandling.QueryGateway;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

/**
 * Prepare une commande avant de l'envoyer a l'agregat. Order-Service ne possede ni les clients ni les produits :
 * il les interroge par le Query Bus d'Axon (Customer-Service et Inventory-Service) pour
 *  - verifier que le client existe,
 *  - verifier que chaque produit est DISPONIBLE et que le stock suffit,
 *  - lire le prix de chaque produit (le client n'envoie jamais de prix).
 */
@Service
public class OrderPlacementService {

    private static final int DELAI_LIVRAISON_PAR_DEFAUT_JOURS = 3;

    private final QueryGateway queryGateway;

    public OrderPlacementService(QueryGateway queryGateway) {
        this.queryGateway = queryGateway;
    }

    public CompletableFuture<CreateOrderCommand> prepare(String orderId, OrderRequest request) {
        LocalDateTime dateCommande = LocalDateTime.now();
        LocalDate dateLivraison = request.dateLivraison() != null
                ? request.dateLivraison()
                : dateCommande.toLocalDate().plusDays(DELAI_LIVRAISON_PAR_DEFAUT_JOURS);
        if (dateLivraison.isBefore(dateCommande.toLocalDate())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La date de livraison est dans le passe");
        }

        CompletableFuture<CustomerView> customer = queryGateway
                .query(new GetCustomerByIdQuery(request.customerId()), ResponseTypes.instanceOf(CustomerView.class))
                .exceptionally(e -> {
                    throw translate(e, "Client introuvable : " + request.customerId());
                });

        List<CompletableFuture<OrderLineData>> lines = request.lines().stream().map(this::prepareLine).toList();

        return customer.thenCombine(
                CompletableFuture.allOf(lines.toArray(new CompletableFuture[0]))
                        .thenApply(v -> lines.stream().map(CompletableFuture::join).toList()),
                (client, preparedLines) -> new CreateOrderCommand(orderId, dateCommande, dateLivraison,
                        request.adresseLivraison(), client.id(), client.nom(), preparedLines));
    }

    private CompletableFuture<OrderLineData> prepareLine(OrderLineRequest line) {
        return queryGateway
                .query(new GetProductByIdQuery(line.productId()), ResponseTypes.instanceOf(ProductView.class))
                .exceptionally(e -> {
                    throw translate(e, "Produit introuvable : " + line.productId());
                })
                .thenApply(product -> {
                    if (!"DISPONIBLE".equals(product.etat())) {
                        throw new ResponseStatusException(HttpStatus.CONFLICT,
                                "Produit non disponible : " + product.nom() + " (etat : " + product.etat() + ")");
                    }
                    if (line.quantite() > product.quantiteStock()) {
                        throw new ResponseStatusException(HttpStatus.CONFLICT, "Stock insuffisant pour "
                                + product.nom() + " : demande " + line.quantite()
                                + ", disponible " + product.quantiteStock());
                    }
                    return new OrderLineData(UUID.randomUUID().toString(), product.id(), product.nom(),
                            line.quantite(), product.prix(), line.remise());
                });
    }

    /** Une erreur du service interroge = ressource inconnue (400) ; si le service ne repond pas = 503. */
    private static RuntimeException translate(Throwable error, String notFoundMessage) {
        Throwable cause = error instanceof CompletionException && error.getCause() != null ? error.getCause() : error;
        if (cause instanceof ResponseStatusException e) {
            return e;
        }
        if (cause instanceof QueryExecutionException) {
            return new ResponseStatusException(HttpStatus.BAD_REQUEST, notFoundMessage);
        }
        return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                "Service indisponible : " + cause.getMessage());
    }
}
