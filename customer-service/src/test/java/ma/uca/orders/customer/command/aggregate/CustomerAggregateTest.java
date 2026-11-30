package ma.uca.orders.customer.command.aggregate;

import ma.uca.orders.customer.command.commands.CreateCustomerCommand;
import ma.uca.orders.customer.command.commands.DeleteCustomerCommand;
import ma.uca.orders.customer.command.commands.UpdateCustomerCommand;
import ma.uca.orders.customer.events.CustomerCreatedEvent;
import ma.uca.orders.customer.events.CustomerDeletedEvent;
import ma.uca.orders.customer.events.CustomerUpdatedEvent;
import org.axonframework.test.aggregate.AggregateTestFixture;
import org.axonframework.test.aggregate.FixtureConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Tests de l'agregat : given (evenements passes) / when (commande) / then (evenements attendus). */
class CustomerAggregateTest {

    private FixtureConfiguration<CustomerAggregate> fixture;

    @BeforeEach
    void setUp() {
        fixture = new AggregateTestFixture<>(CustomerAggregate.class);
    }

    @Test
    void creerUnClientEmetUnEvenementCustomerCreated() {
        fixture.givenNoPriorActivity()
                .when(new CreateCustomerCommand("c1", "Layla", "Casablanca", "layla@mail.com", "0600000000"))
                .expectSuccessfulHandlerExecution()
                .expectEvents(new CustomerCreatedEvent("c1", "Layla", "Casablanca", "layla@mail.com", "0600000000"));
    }

    @Test
    void modifierUnClientEmetUnEvenementCustomerUpdated() {
        fixture.given(new CustomerCreatedEvent("c1", "Layla", "Casablanca", "layla@mail.com", "0600000000"))
                .when(new UpdateCustomerCommand("c1", "Layla B.", "Rabat", "layla@mail.com", "0611111111"))
                .expectEvents(new CustomerUpdatedEvent("c1", "Layla B.", "Rabat", "layla@mail.com", "0611111111"));
    }

    @Test
    void supprimerUnClientEmetUnEvenementCustomerDeleted() {
        fixture.given(new CustomerCreatedEvent("c1", "Layla", "Casablanca", "layla@mail.com", "0600000000"))
                .when(new DeleteCustomerCommand("c1"))
                .expectEvents(new CustomerDeletedEvent("c1"))
                .expectMarkedDeleted();
    }
}
