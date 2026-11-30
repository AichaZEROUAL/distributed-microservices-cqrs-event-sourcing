package ma.uca.orders.customer.query.queries;

import java.util.List;

/**
 * Enveloppe de la liste des clients. Avec la serialisation Jackson, Axon perd le type des elements
 * d'une List : on renvoie donc un objet qui contient la liste.
 */
public record CustomerListResponse(List<CustomerResponse> customers) {
}
