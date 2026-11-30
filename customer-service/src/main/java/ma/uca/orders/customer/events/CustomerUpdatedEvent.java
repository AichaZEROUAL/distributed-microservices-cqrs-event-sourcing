package ma.uca.orders.customer.events;

/** Evenement : un client a ete modifie. */
public record CustomerUpdatedEvent(
        String id,
        String nom,
        String adresse,
        String email,
        String telephone) {
}
