package ma.uca.orders.inventory.query.queries;

import ma.uca.orders.inventory.query.entities.CategoryEntity;

public record CategoryResponse(String id, String nom, String description) {

    public static CategoryResponse from(CategoryEntity e) {
        return new CategoryResponse(e.getId(), e.getNom(), e.getDescription());
    }
}
