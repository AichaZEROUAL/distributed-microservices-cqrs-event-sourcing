package ma.uca.orders.inventory.command.aggregate;

import static org.axonframework.modelling.command.AggregateLifecycle.apply;
import static org.axonframework.modelling.command.AggregateLifecycle.markDeleted;

import ma.uca.orders.inventory.command.commands.ChangeProductStatusCommand;
import ma.uca.orders.inventory.command.commands.CreateProductCommand;
import ma.uca.orders.inventory.command.commands.DecreaseStockCommand;
import ma.uca.orders.inventory.command.commands.DeleteProductCommand;
import ma.uca.orders.inventory.command.commands.UpdateProductCommand;
import ma.uca.orders.inventory.enums.ProductStatus;
import ma.uca.orders.inventory.events.ProductCreatedEvent;
import ma.uca.orders.inventory.events.ProductDeletedEvent;
import ma.uca.orders.inventory.events.ProductStatusChangedEvent;
import ma.uca.orders.inventory.events.ProductUpdatedEvent;
import ma.uca.orders.inventory.events.StockDecreasedEvent;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.spring.stereotype.Aggregate;

/**
 * Agregat Product (Event Sourcing). Regles metier :
 *  - un produit sans stock est en RUPTURE
 *  - on ne peut diminuer le stock que d'un produit DISPONIBLE, et pas au-dela du stock restant
 *  - quand le stock tombe a 0, le produit passe automatiquement en RUPTURE
 */
@Aggregate
public class ProductAggregate {

    @AggregateIdentifier
    private String id;
    private int quantiteStock;
    private ProductStatus etat;

    protected ProductAggregate() {
    }

    @CommandHandler
    public ProductAggregate(CreateProductCommand command) {
        if (command.quantiteStock() < 0) {
            throw new IllegalArgumentException("Le stock ne peut pas etre negatif");
        }
        ProductStatus etat = command.etat() != null
                ? command.etat()
                : (command.quantiteStock() > 0 ? ProductStatus.DISPONIBLE : ProductStatus.RUPTURE);
        apply(new ProductCreatedEvent(command.id(), command.nom(), command.prix(),
                command.quantiteStock(), etat, command.categoryId()));
    }

    @CommandHandler
    public void handle(UpdateProductCommand command) {
        if (command.quantiteStock() < 0) {
            throw new IllegalArgumentException("Le stock ne peut pas etre negatif");
        }
        // DISPONIBLE / RUPTURE suivent le stock ; PRODUCTION / ABANDON sont choisis a la main et conserves
        ProductStatus nouvelEtat = (etat == ProductStatus.DISPONIBLE || etat == ProductStatus.RUPTURE)
                ? (command.quantiteStock() > 0 ? ProductStatus.DISPONIBLE : ProductStatus.RUPTURE)
                : etat;
        apply(new ProductUpdatedEvent(command.id(), command.nom(), command.prix(),
                command.quantiteStock(), nouvelEtat, command.categoryId()));
    }

    @CommandHandler
    public void handle(ChangeProductStatusCommand command) {
        apply(new ProductStatusChangedEvent(command.id(), command.etat()));
    }

    @CommandHandler
    public void handle(DecreaseStockCommand command) {
        if (command.quantity() <= 0) {
            throw new IllegalArgumentException("La quantite doit etre positive");
        }
        if (etat != ProductStatus.DISPONIBLE) {
            throw new IllegalStateException("Produit non disponible (etat : " + etat + ")");
        }
        if (command.quantity() > quantiteStock) {
            throw new IllegalStateException("Stock insuffisant : demande " + command.quantity()
                    + ", disponible " + quantiteStock);
        }
        int reste = quantiteStock - command.quantity();
        apply(new StockDecreasedEvent(command.id(), command.quantity(), reste,
                reste == 0 ? ProductStatus.RUPTURE : ProductStatus.DISPONIBLE));
    }

    @CommandHandler
    public void handle(DeleteProductCommand command) {
        apply(new ProductDeletedEvent(command.id()));
    }

    @EventSourcingHandler
    public void on(ProductCreatedEvent event) {
        this.id = event.id();
        this.quantiteStock = event.quantiteStock();
        this.etat = event.etat();
    }

    @EventSourcingHandler
    public void on(ProductUpdatedEvent event) {
        this.quantiteStock = event.quantiteStock();
        this.etat = event.etat();
    }

    @EventSourcingHandler
    public void on(ProductStatusChangedEvent event) {
        this.etat = event.etat();
    }

    @EventSourcingHandler
    public void on(StockDecreasedEvent event) {
        this.quantiteStock = event.quantiteStock();
        this.etat = event.etat();
    }

    @EventSourcingHandler
    public void on(ProductDeletedEvent event) {
        markDeleted();
    }
}
