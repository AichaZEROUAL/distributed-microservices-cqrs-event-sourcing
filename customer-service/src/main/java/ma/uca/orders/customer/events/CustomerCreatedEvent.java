package ma.uca.orders.customer.events;

/** Evenement : un client a ete cree. Il est stocke dans l'Event Store (Axon Server). */
public record CustomerCreatedEvent(
        String id,
        String nom,
        String adresse,
        String email,
        String telephone) {
}
