package ma.uca.orders.order.command.aggregate;

import static org.axonframework.modelling.command.AggregateLifecycle.apply;

import java.util.Map;
import java.util.Set;
import ma.uca.orders.order.command.commands.ChangeOrderStatusCommand;
import ma.uca.orders.order.command.commands.CreateOrderCommand;
import ma.uca.orders.order.enums.OrderStatus;
import ma.uca.orders.order.events.OrderCreatedEvent;
import ma.uca.orders.order.events.OrderLineData;
import ma.uca.orders.order.events.OrderStatusChangedEvent;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.spring.stereotype.Aggregate;

/**
 * Agregat Order (Event Sourcing). Cycle de vie d'une commande :
 * <pre>
 *   CREE -> ACTIVEE -> EN_PREPARATION -> EXPEDIEE -> LIVREE
 *    |         |
 *    +---------+--> ABANDONNEE      (LIVREE et ABANDONNEE sont des etats finaux)
 * </pre>
 */
@Aggregate
public class OrderAggregate {

    private static final Map<OrderStatus, Set<OrderStatus>> TRANSITIONS = Map.of(
            OrderStatus.CREE, Set.of(OrderStatus.ACTIVEE, OrderStatus.ABANDONNEE),
            OrderStatus.ACTIVEE, Set.of(OrderStatus.EN_PREPARATION, OrderStatus.ABANDONNEE),
            OrderStatus.EN_PREPARATION, Set.of(OrderStatus.EXPEDIEE),
            OrderStatus.EXPEDIEE, Set.of(OrderStatus.LIVREE),
            OrderStatus.ABANDONNEE, Set.of(),
            OrderStatus.LIVREE, Set.of());

    @AggregateIdentifier
    private String id;
    private OrderStatus statut;

    protected OrderAggregate() {
    }

    @CommandHandler
    public OrderAggregate(CreateOrderCommand command) {
        if (command.lines() == null || command.lines().isEmpty()) {
            throw new IllegalArgumentException("Une commande doit contenir au moins une ligne");
        }
        for (OrderLineData line : command.lines()) {
            if (line.quantite() <= 0) {
                throw new IllegalArgumentException("La quantite doit etre positive (produit " + line.productNom() + ")");
            }
            if (line.remise() < 0 || line.remise() > 100) {
                throw new IllegalArgumentException("La remise doit etre comprise entre 0 et 100 %");
            }
        }
        apply(new OrderCreatedEvent(command.id(), command.dateCommande(), command.dateLivraison(),
                command.adresseLivraison(), OrderStatus.CREE, command.customerId(), command.customerNom(),
                command.lines()));
    }

    @CommandHandler
    public void handle(ChangeOrderStatusCommand command) {
        if (!TRANSITIONS.get(statut).contains(command.statut())) {
            throw new IllegalStateException("Transition interdite : " + statut + " -> " + command.statut());
        }
        apply(new OrderStatusChangedEvent(command.id(), statut, command.statut()));
    }

    @EventSourcingHandler
    public void on(OrderCreatedEvent event) {
        this.id = event.id();
        this.statut = event.statut();
    }

    @EventSourcingHandler
    public void on(OrderStatusChangedEvent event) {
        this.statut = event.nouveauStatut();
    }
}
