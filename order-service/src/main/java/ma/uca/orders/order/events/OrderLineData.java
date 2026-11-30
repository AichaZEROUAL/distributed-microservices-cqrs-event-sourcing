package ma.uca.orders.order.events;

/**
 * Ligne de commande. Le prix unitaire est celui du produit au moment de la commande (copie figee) :
 * un changement de prix ulterieur ne modifie pas les commandes deja passees.
 * {@code remise} est un pourcentage (0 a 100).
 */
public record OrderLineData(
        String id,
        String productId,
        String productNom,
        int quantite,
        double prixUnitaire,
        double remise) {

    /** Montant de la ligne apres remise, arrondi au centime. */
    public double montant() {
        return Math.round(quantite * prixUnitaire * (1 - remise / 100) * 100) / 100.0;
    }
}
