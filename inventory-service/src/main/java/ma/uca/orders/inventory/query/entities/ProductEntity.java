package ma.uca.orders.inventory.query.entities;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import ma.uca.orders.inventory.enums.ProductStatus;

/** Vue de lecture d'un produit (table MySQL `products`). Reference sa categorie par {@code categoryId}. */
@Entity
@Table(name = "products")
public class ProductEntity {

    @Id
    private String id;
    private String nom;
    private double prix;
    private int quantiteStock;
    @Enumerated(EnumType.STRING)
    private ProductStatus etat;
    private String categoryId;

    protected ProductEntity() {
    }

    public ProductEntity(String id, String nom, double prix, int quantiteStock, ProductStatus etat, String categoryId) {
        this.id = id;
        this.nom = nom;
        this.prix = prix;
        this.quantiteStock = quantiteStock;
        this.etat = etat;
        this.categoryId = categoryId;
    }

    public String getId() { return id; }
    public String getNom() { return nom; }
    public double getPrix() { return prix; }
    public int getQuantiteStock() { return quantiteStock; }
    public ProductStatus getEtat() { return etat; }
    public String getCategoryId() { return categoryId; }

    public void update(String nom, double prix, int quantiteStock, ProductStatus etat, String categoryId) {
        this.nom = nom;
        this.prix = prix;
        this.quantiteStock = quantiteStock;
        this.etat = etat;
        this.categoryId = categoryId;
    }

    public void changeStatus(ProductStatus etat) {
        this.etat = etat;
    }

    public void changeStock(int quantiteStock, ProductStatus etat) {
        this.quantiteStock = quantiteStock;
        this.etat = etat;
    }
}
