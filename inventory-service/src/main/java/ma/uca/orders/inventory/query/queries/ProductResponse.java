package ma.uca.orders.inventory.query.queries;

import ma.uca.orders.inventory.enums.ProductStatus;

/** Produit tel qu'il est renvoye a l'API ; {@code categoryNom} est resolu a la lecture. */
public record ProductResponse(
        String id,
        String nom,
        double prix,
        int quantiteStock,
        ProductStatus etat,
        String categoryId,
        String categoryNom) {
}
