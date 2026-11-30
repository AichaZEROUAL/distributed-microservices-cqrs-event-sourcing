package ma.uca.orders.order.command.aggregate;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import ma.uca.orders.order.command.commands.ChangeOrderStatusCommand;
import ma.uca.orders.order.command.commands.CreateOrderCommand;
import ma.uca.orders.order.enums.OrderStatus;
import ma.uca.orders.order.events.OrderCreatedEvent;
import ma.uca.orders.order.events.OrderLineData;
import ma.uca.orders.order.events.OrderStatusChangedEvent;
import org.axonframework.test.aggregate.AggregateTestFixture;
import org.axonframework.test.aggregate.FixtureConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

/** Tests de l'agregat Order : creation, validation des lignes et cycle de vie des statuts. */
class OrderAggregateTest {

    private static final LocalDateTime DATE = LocalDateTime.of(2026, 12, 7, 10, 0);
    private static final LocalDate LIVRAISON = LocalDate.of(2026, 12, 10);
    private static final List<OrderLineData> LINES =
            List.of(new OrderLineData("l1", "p1", "Clavier", 2, 450, 10));

    private FixtureConfiguration<OrderAggregate> fixture;

    @BeforeEach
    void setUp() {
        fixture = new AggregateTestFixture<>(OrderAggregate.class);
    }

    private OrderCreatedEvent created() {
        return new OrderCreatedEvent("o1", DATE, LIVRAISON, "Casablanca", OrderStatus.CREE, "c1", "Layla", LINES);
    }

    @Test
    void creerUneCommandeLaMetAuStatutCree() {
        fixture.givenNoPriorActivity()
                .when(new CreateOrderCommand("o1", DATE, LIVRAISON, "Casablanca", "c1", "Layla", LINES))
                .expectEvents(created());
    }

    @Test
    void uneCommandeSansLigneEstRefusee() {
        fixture.givenNoPriorActivity()
                .when(new CreateOrderCommand("o1", DATE, LIVRAISON, "Casablanca", "c1", "Layla", List.of()))
                .expectNoEvents()
                .expectException(IllegalArgumentException.class);
    }

    @Test
    void uneRemiseSuperieureA100EstRefusee() {
        fixture.givenNoPriorActivity()
                .when(new CreateOrderCommand("o1", DATE, LIVRAISON, "Casablanca", "c1", "Layla",
                        List.of(new OrderLineData("l1", "p1", "Clavier", 1, 450, 150))))
                .expectNoEvents()
                .expectException(IllegalArgumentException.class);
    }

    @Test
    void activerUneCommandeCree() {
        fixture.given(created())
                .when(new ChangeOrderStatusCommand("o1", OrderStatus.ACTIVEE))
                .expectEvents(new OrderStatusChangedEvent("o1", OrderStatus.CREE, OrderStatus.ACTIVEE));
    }

    @Test
    void onNePeutPasExpedierUneCommandeNonPreparee() {
        fixture.given(created())
                .when(new ChangeOrderStatusCommand("o1", OrderStatus.EXPEDIEE))
                .expectNoEvents()
                .expectException(IllegalStateException.class);
    }

    @Test
    void cycleDeVieComplet() {
        fixture.given(created(),
                        new OrderStatusChangedEvent("o1", OrderStatus.CREE, OrderStatus.ACTIVEE),
                        new OrderStatusChangedEvent("o1", OrderStatus.ACTIVEE, OrderStatus.EN_PREPARATION),
                        new OrderStatusChangedEvent("o1", OrderStatus.EN_PREPARATION, OrderStatus.EXPEDIEE))
                .when(new ChangeOrderStatusCommand("o1", OrderStatus.LIVREE))
                .expectEvents(new OrderStatusChangedEvent("o1", OrderStatus.EXPEDIEE, OrderStatus.LIVREE));
    }

    @Test
    void uneCommandeAbandonneeEstDefinitive() {
        fixture.given(created(), new OrderStatusChangedEvent("o1", OrderStatus.CREE, OrderStatus.ABANDONNEE))
                .when(new ChangeOrderStatusCommand("o1", OrderStatus.ACTIVEE))
                .expectNoEvents()
                .expectException(IllegalStateException.class);
    }

    @Test
    void uneCommandeLivreeNePeutPlusChanger() {
        fixture.given(created(),
                        new OrderStatusChangedEvent("o1", OrderStatus.CREE, OrderStatus.ACTIVEE),
                        new OrderStatusChangedEvent("o1", OrderStatus.ACTIVEE, OrderStatus.EN_PREPARATION),
                        new OrderStatusChangedEvent("o1", OrderStatus.EN_PREPARATION, OrderStatus.EXPEDIEE),
                        new OrderStatusChangedEvent("o1", OrderStatus.EXPEDIEE, OrderStatus.LIVREE))
                .when(new ChangeOrderStatusCommand("o1", OrderStatus.ABANDONNEE))
                .expectNoEvents()
                .expectException(IllegalStateException.class);
    }

    @Test
    void montantDeLigneApresRemise() {
        // 2 x 450 = 900, remise 10 % -> 810
        assertEquals(810.0, LINES.get(0).montant());
    }
}
