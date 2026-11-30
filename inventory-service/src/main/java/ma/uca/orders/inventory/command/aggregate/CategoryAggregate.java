package ma.uca.orders.inventory.command.aggregate;

import static org.axonframework.modelling.command.AggregateLifecycle.apply;
import static org.axonframework.modelling.command.AggregateLifecycle.markDeleted;

import ma.uca.orders.inventory.command.commands.CreateCategoryCommand;
import ma.uca.orders.inventory.command.commands.DeleteCategoryCommand;
import ma.uca.orders.inventory.command.commands.UpdateCategoryCommand;
import ma.uca.orders.inventory.events.CategoryCreatedEvent;
import ma.uca.orders.inventory.events.CategoryDeletedEvent;
import ma.uca.orders.inventory.events.CategoryUpdatedEvent;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.spring.stereotype.Aggregate;

/** Agregat Category (Event Sourcing) : son etat est reconstruit a partir de ses evenements. */
@Aggregate
public class CategoryAggregate {

    @AggregateIdentifier
    private String id;
    private String nom;
    private String description;

    protected CategoryAggregate() {
    }

    @CommandHandler
    public CategoryAggregate(CreateCategoryCommand command) {
        apply(new CategoryCreatedEvent(command.id(), command.nom(), command.description()));
    }

    @CommandHandler
    public void handle(UpdateCategoryCommand command) {
        apply(new CategoryUpdatedEvent(command.id(), command.nom(), command.description()));
    }

    @CommandHandler
    public void handle(DeleteCategoryCommand command) {
        apply(new CategoryDeletedEvent(command.id()));
    }

    @EventSourcingHandler
    public void on(CategoryCreatedEvent event) {
        this.id = event.id();
        this.nom = event.nom();
        this.description = event.description();
    }

    @EventSourcingHandler
    public void on(CategoryUpdatedEvent event) {
        this.nom = event.nom();
        this.description = event.description();
    }

    @EventSourcingHandler
    public void on(CategoryDeletedEvent event) {
        markDeleted();
    }
}
