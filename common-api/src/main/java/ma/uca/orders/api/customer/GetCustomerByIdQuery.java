package ma.uca.orders.api.customer;

/**
 * Requete envoyee par Order-Service a Customer-Service (via le Query Bus d'Axon) pour verifier qu'un client existe.
 * Axon identifie une requete par le nom complet de sa classe : elle doit donc etre partagee entre les services.
 */
public record GetCustomerByIdQuery(String id) {
}
