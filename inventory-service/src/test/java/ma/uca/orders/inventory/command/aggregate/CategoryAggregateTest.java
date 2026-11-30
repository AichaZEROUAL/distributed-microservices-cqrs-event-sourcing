package ma.uca.orders.inventory.command.aggregate;

import ma.uca.orders.inventory.command.commands.CreateCategoryCommand;
import ma.uca.orders.inventory.command.commands.DeleteCategoryCommand;
import ma.uca.orders.inventory.command.commands.UpdateCategoryCommand;
import ma.uca.orders.inventory.events.CategoryCreatedEvent;
import ma.uca.orders.inventory.events.CategoryDeletedEvent;
import ma.uca.orders.inventory.events.CategoryUpdatedEvent;
import org.axonframework.test.aggregate.AggregateTestFixture;
import org.axonframework.test.aggregate.FixtureConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CategoryAggregateTest {

    private FixtureConfiguration<CategoryAggregate> fixture;

    @BeforeEach
    void setUp() {
        fixture = new AggregateTestFixture<>(CategoryAggregate.class);
    }

    @Test
    void creerUneCategorie() {
        fixture.givenNoPriorActivity()
                .when(new CreateCategoryCommand("c1", "Informatique", "Ordinateurs et peripheriques"))
                .expectEvents(new CategoryCreatedEvent("c1", "Informatique", "Ordinateurs et peripheriques"));
    }

    @Test
    void modifierUneCategorie() {
        fixture.given(new CategoryCreatedEvent("c1", "Informatique", "Ordinateurs"))
                .when(new UpdateCategoryCommand("c1", "Informatique", "Materiel informatique"))
                .expectEvents(new CategoryUpdatedEvent("c1", "Informatique", "Materiel informatique"));
    }

    @Test
    void supprimerUneCategorie() {
        fixture.given(new CategoryCreatedEvent("c1", "Informatique", "Ordinateurs"))
                .when(new DeleteCategoryCommand("c1"))
                .expectEvents(new CategoryDeletedEvent("c1"))
                .expectMarkedDeleted();
    }
}
