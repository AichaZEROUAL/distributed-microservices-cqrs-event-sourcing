package ma.uca.orders.customer.command.aggregate;

import static org.axonframework.modelling.command.AggregateLifecycle.apply;
import static org.axonframework.modelling.command.AggregateLifecycle.markDeleted;

import ma.uca.orders.customer.command.commands.CreateCustomerCommand;
import ma.uca.orders.customer.command.commands.DeleteCustomerCommand;
import ma.uca.orders.customer.command.commands.UpdateCustomerCommand;
import ma.uca.orders.customer.events.CustomerCreatedEvent;
import ma.uca.orders.customer.events.CustomerDeletedEvent;
import ma.uca.orders.customer.events.CustomerUpdatedEvent;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.spring.stereotype.Aggregate;

/**
 * Agregat Customer (Event Sourcing).
 * Son etat n'est jamais stocke : il est reconstruit en rejouant les evenements de l'Event Store.
 *  - @CommandHandler       : decide (verifie les regles, puis emet un evenement)
 *  - @EventSourcingHandler : fait evoluer l'etat a partir d'un evenement
 */
@Aggregate
public class CustomerAggregate {

    @AggregateIdentifier
    private String id;
    private String nom;
    private String adresse;
    private String email;
    private String telephone;

    /** Constructeur vide requis par Axon pour reconstruire l'agregat. */
    protected CustomerAggregate() {
    }

    @CommandHandler
    public CustomerAggregate(CreateCustomerCommand command) {
        apply(new CustomerCreatedEvent(command.id(), command.nom(), command.adresse(),
                command.email(), command.telephone()));
    }

    @CommandHandler
    public void handle(UpdateCustomerCommand command) {
        apply(new CustomerUpdatedEvent(command.id(), command.nom(), command.adresse(),
                command.email(), command.telephone()));
    }

    @CommandHandler
    public void handle(DeleteCustomerCommand command) {
        apply(new CustomerDeletedEvent(command.id()));
    }

    @EventSourcingHandler
    public void on(CustomerCreatedEvent event) {
        this.id = event.id();
        this.nom = event.nom();
        this.adresse = event.adresse();
        this.email = event.email();
        this.telephone = event.telephone();
    }

    @EventSourcingHandler
    public void on(CustomerUpdatedEvent event) {
        this.nom = event.nom();
        this.adresse = event.adresse();
        this.email = event.email();
        this.telephone = event.telephone();
    }

    @EventSourcingHandler
    public void on(CustomerDeletedEvent event) {
        markDeleted();
    }
}
