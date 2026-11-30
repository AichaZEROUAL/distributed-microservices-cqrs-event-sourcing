package ma.uca.orders.api.inventory;

/** Reponse d'Inventory-Service. {@code etat} vaut DISPONIBLE, RUPTURE, PRODUCTION ou ABANDON. */
public record ProductView(String id, String nom, double prix, int quantiteStock, String etat, String categoryId) {
}
