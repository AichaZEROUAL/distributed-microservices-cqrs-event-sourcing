package ma.uca.orders.order.query.entities;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import ma.uca.orders.order.enums.OrderStatus;

/** Vue de lecture d'une commande (table MySQL `orders`). Le client est reference par {@code customerId}. */
@Entity
@Table(name = "orders")
public class OrderEntity {

    @Id
    private String id;
    private LocalDateTime dateCommande;
    private LocalDate dateLivraison;
    private String adresseLivraison;
    @Enumerated(EnumType.STRING)
    private OrderStatus statut;
    private String customerId;
    private String customerNom;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<OrderLineEntity> lines = new ArrayList<>();

    protected OrderEntity() {
    }

    public OrderEntity(String id, LocalDateTime dateCommande, LocalDate dateLivraison, String adresseLivraison,
                       OrderStatus statut, String customerId, String customerNom) {
        this.id = id;
        this.dateCommande = dateCommande;
        this.dateLivraison = dateLivraison;
        this.adresseLivraison = adresseLivraison;
        this.statut = statut;
        this.customerId = customerId;
        this.customerNom = customerNom;
    }

    public void addLine(OrderLineEntity line) {
        line.setOrder(this);
        lines.add(line);
    }

    public String getId() { return id; }
    public LocalDateTime getDateCommande() { return dateCommande; }
    public LocalDate getDateLivraison() { return dateLivraison; }
    public String getAdresseLivraison() { return adresseLivraison; }
    public OrderStatus getStatut() { return statut; }
    public String getCustomerId() { return customerId; }
    public String getCustomerNom() { return customerNom; }
    public List<OrderLineEntity> getLines() { return lines; }

    public void setStatut(OrderStatus statut) {
        this.statut = statut;
    }
}
