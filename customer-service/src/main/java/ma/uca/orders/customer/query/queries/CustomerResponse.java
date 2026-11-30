package ma.uca.orders.customer.query.queries;

import ma.uca.orders.customer.query.entities.CustomerEntity;

/** Reponse envoyee aux clients de l'API (et aux autres services via le Query Bus). */
public record CustomerResponse(
        String id,
        String nom,
        String adresse,
        String email,
        String telephone) {

    public static CustomerResponse from(CustomerEntity e) {
        return new CustomerResponse(e.getId(), e.getNom(), e.getAdresse(), e.getEmail(), e.getTelephone());
    }
}
