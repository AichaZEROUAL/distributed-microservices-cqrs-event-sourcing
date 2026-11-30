package ma.uca.orders.inventory.command.aggregate;

import ma.uca.orders.inventory.command.commands.CreateProductCommand;
import ma.uca.orders.inventory.command.commands.DecreaseStockCommand;
import ma.uca.orders.inventory.command.commands.UpdateProductCommand;
import ma.uca.orders.inventory.enums.ProductStatus;
import ma.uca.orders.inventory.events.ProductCreatedEvent;
import ma.uca.orders.inventory.events.ProductUpdatedEvent;
import ma.uca.orders.inventory.events.StockDecreasedEvent;
import org.axonframework.test.aggregate.AggregateTestFixture;
import org.axonframework.test.aggregate.FixtureConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Tests des regles metier du produit : given (evenements passes) / when (commande) / then (resultat). */
class ProductAggregateTest {

    private FixtureConfiguration<ProductAggregate> fixture;

    @BeforeEach
    void setUp() {
        fixture = new AggregateTestFixture<>(ProductAggregate.class);
    }

    @Test
    void produitAvecStockEstDisponible() {
        fixture.givenNoPriorActivity()
                .when(new CreateProductCommand("p1", "Clavier", 250, 10, null, "c1"))
                .expectEvents(new ProductCreatedEvent("p1", "Clavier", 250, 10, ProductStatus.DISPONIBLE, "c1"));
    }

    @Test
    void produitSansStockEstEnRupture() {
        fixture.givenNoPriorActivity()
                .when(new CreateProductCommand("p1", "Clavier", 250, 0, null, "c1"))
                .expectEvents(new ProductCreatedEvent("p1", "Clavier", 250, 0, ProductStatus.RUPTURE, "c1"));
    }

    @Test
    void diminuerLeStockMetAJourLaQuantite() {
        fixture.given(new ProductCreatedEvent("p1", "Clavier", 250, 10, ProductStatus.DISPONIBLE, "c1"))
                .when(new DecreaseStockCommand("p1", 3))
                .expectEvents(new StockDecreasedEvent("p1", 3, 7, ProductStatus.DISPONIBLE));
    }

    @Test
    void stockEpuiseFaitPasserLeProduitEnRupture() {
        fixture.given(new ProductCreatedEvent("p1", "Clavier", 250, 2, ProductStatus.DISPONIBLE, "c1"))
                .when(new DecreaseStockCommand("p1", 2))
                .expectEvents(new StockDecreasedEvent("p1", 2, 0, ProductStatus.RUPTURE));
    }

    @Test
    void stockInsuffisantEstRefuse() {
        fixture.given(new ProductCreatedEvent("p1", "Clavier", 250, 2, ProductStatus.DISPONIBLE, "c1"))
                .when(new DecreaseStockCommand("p1", 5))
                .expectNoEvents()
                .expectException(IllegalStateException.class);
    }

    @Test
    void produitEnRuptureNePeutPasEtreDiminue() {
        fixture.given(new ProductCreatedEvent("p1", "Clavier", 250, 0, ProductStatus.RUPTURE, "c1"))
                .when(new DecreaseStockCommand("p1", 1))
                .expectNoEvents()
                .expectException(IllegalStateException.class);
    }

    @Test
    void reapprovisionnerUnProduitEnRuptureLeRendDisponible() {
        fixture.given(new ProductCreatedEvent("p1", "Clavier", 250, 0, ProductStatus.RUPTURE, "c1"))
                .when(new UpdateProductCommand("p1", "Clavier", 250, 20, "c1"))
                .expectEvents(new ProductUpdatedEvent("p1", "Clavier", 250, 20, ProductStatus.DISPONIBLE, "c1"));
    }

    @Test
    void produitAbandonneGardeSonEtatApresModification() {
        fixture.given(new ProductCreatedEvent("p1", "Clavier", 250, 5, ProductStatus.ABANDON, "c1"))
                .when(new UpdateProductCommand("p1", "Clavier", 260, 5, "c1"))
                .expectEvents(new ProductUpdatedEvent("p1", "Clavier", 260, 5, ProductStatus.ABANDON, "c1"));
    }
}
