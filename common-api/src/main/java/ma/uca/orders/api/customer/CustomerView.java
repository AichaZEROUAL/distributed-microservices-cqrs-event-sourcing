package ma.uca.orders.api.customer;

/** Reponse de Customer-Service : les informations d'un client utiles aux autres services. */
public record CustomerView(String id, String nom, String adresse, String email, String telephone) {
}
