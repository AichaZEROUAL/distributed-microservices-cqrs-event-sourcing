package ma.uca.orders.api.inventory;

/** Requete envoyee par Order-Service a Inventory-Service pour lire le prix, le stock et l'etat d'un produit. */
public record GetProductByIdQuery(String id) {
}
