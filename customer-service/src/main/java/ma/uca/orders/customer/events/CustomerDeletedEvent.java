package ma.uca.orders.customer.events;

/** Evenement : un client a ete supprime. */
public record CustomerDeletedEvent(String id) {
}
