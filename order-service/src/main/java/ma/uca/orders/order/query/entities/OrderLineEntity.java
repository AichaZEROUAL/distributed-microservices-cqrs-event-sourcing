package ma.uca.orders.order.query.entities;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** Ligne de commande (table MySQL `order_lines`). Le produit est reference par {@code productId}. */
@Entity
@Table(name = "order_lines")
public class OrderLineEntity {

    @Id
    private String id;
    private String productId;
    private String productNom;
    private int quantite;
    private double prixUnitaire;
    private double remise;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id")
    private OrderEntity order;

    protected OrderLineEntity() {
    }

    public OrderLineEntity(String id, String productId, String productNom, int quantite, double prixUnitaire,
                           double remise) {
        this.id = id;
        this.productId = productId;
        this.productNom = productNom;
        this.quantite = quantite;
        this.prixUnitaire = prixUnitaire;
        this.remise = remise;
    }

    public String getId() { return id; }
    public String getProductId() { return productId; }
    public String getProductNom() { return productNom; }
    public int getQuantite() { return quantite; }
    public double getPrixUnitaire() { return prixUnitaire; }
    public double getRemise() { return remise; }

    void setOrder(OrderEntity order) {
        this.order = order;
    }
}
