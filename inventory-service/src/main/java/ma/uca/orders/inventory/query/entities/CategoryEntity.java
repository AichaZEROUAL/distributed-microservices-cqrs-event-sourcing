package ma.uca.orders.inventory.query.entities;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Vue de lecture d'une categorie (table MySQL `categories`). */
@Entity
@Table(name = "categories")
public class CategoryEntity {

    @Id
    private String id;
    private String nom;
    private String description;

    protected CategoryEntity() {
    }

    public CategoryEntity(String id, String nom, String description) {
        this.id = id;
        this.nom = nom;
        this.description = description;
    }

    public String getId() { return id; }
    public String getNom() { return nom; }
    public String getDescription() { return description; }

    public void update(String nom, String description) {
        this.nom = nom;
        this.description = description;
    }
}
