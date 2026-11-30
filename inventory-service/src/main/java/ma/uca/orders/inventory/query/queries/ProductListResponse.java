package ma.uca.orders.inventory.query.queries;

import java.util.List;

public record ProductListResponse(List<ProductResponse> products) {
}
