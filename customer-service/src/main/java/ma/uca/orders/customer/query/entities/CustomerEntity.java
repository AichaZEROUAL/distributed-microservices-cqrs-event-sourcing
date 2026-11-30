package ma.uca.orders.customer.query.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Vue de lecture d'un client, stockee dans MySQL et alimentee par les evenements. */
@Entity
@Table(name = "customers")
public class CustomerEntity {

    @Id
    private String id;
    private String nom;
    private String adresse;
    @Column(nullable = false)
    private String email;
    private String telephone;

    protected CustomerEntity() {
    }

    public CustomerEntity(String id, String nom, String adresse, String email, String telephone) {
        this.id = id;
        this.nom = nom;
        this.adresse = adresse;
        this.email = email;
        this.telephone = telephone;
    }

    public String getId() { return id; }
    public String getNom() { return nom; }
    public String getAdresse() { return adresse; }
    public String getEmail() { return email; }
    public String getTelephone() { return telephone; }

    public void update(String nom, String adresse, String email, String telephone) {
        this.nom = nom;
        this.adresse = adresse;
        this.email = email;
        this.telephone = telephone;
    }
}
