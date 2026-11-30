package ma.uca.orders.order.query.queries;

import ma.uca.orders.order.query.entities.OrderLineEntity;

public record OrderLineResponse(
        String id,
        String productId,
        String productNom,
        int quantite,
        double prixUnitaire,
        double remise,
        double montant) {

    public static OrderLineResponse from(OrderLineEntity l) {
        double montant = Math.round(l.getQuantite() * l.getPrixUnitaire() * (1 - l.getRemise() / 100) * 100) / 100.0;
        return new OrderLineResponse(l.getId(), l.getProductId(), l.getProductNom(), l.getQuantite(),
                l.getPrixUnitaire(), l.getRemise(), montant);
    }
}
