package ma.uca.orders.order.query.queries;

import java.util.List;

/** Enveloppe de liste (Jackson perd le type des elements d'une List dans les reponses Axon). */
public record OrderListResponse(List<OrderResponse> orders) {
}
