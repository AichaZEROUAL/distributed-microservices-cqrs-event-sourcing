package ma.uca.orders.analytics;

/** Resultat d'agregation d'une fenetre : nombre de commandes et montant total. Stocke dans le state store. */
public record WindowStats(long count, double total) {

    public WindowStats add(double orderTotal) {
        return new WindowStats(count + 1, total + orderTotal);
    }
}
