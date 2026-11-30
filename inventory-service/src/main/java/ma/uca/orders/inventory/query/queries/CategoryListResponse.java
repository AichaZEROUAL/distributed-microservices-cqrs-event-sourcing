package ma.uca.orders.inventory.query.queries;

import java.util.List;

/** Enveloppe de liste (Jackson perd le type des elements d'une List dans les reponses Axon). */
public record CategoryListResponse(List<CategoryResponse> categories) {
}
