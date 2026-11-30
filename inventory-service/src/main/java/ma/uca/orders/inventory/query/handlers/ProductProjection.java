package ma.uca.orders.inventory.query.handlers;

import java.util.List;
import ma.uca.orders.inventory.events.ProductCreatedEvent;
import ma.uca.orders.inventory.events.ProductDeletedEvent;
import ma.uca.orders.inventory.events.ProductStatusChangedEvent;
import ma.uca.orders.inventory.events.ProductUpdatedEvent;
import ma.uca.orders.inventory.events.StockDecreasedEvent;
import ma.uca.orders.inventory.query.entities.ProductEntity;
import ma.uca.orders.inventory.query.queries.GetAllProductsQuery;
import ma.uca.orders.inventory.query.queries.GetProductByIdQuery;
import ma.uca.orders.inventory.query.queries.GetProductsByCategoryQuery;
import ma.uca.orders.inventory.query.queries.ProductListResponse;
import ma.uca.orders.inventory.query.queries.ProductResponse;
import ma.uca.orders.inventory.query.repositories.CategoryRepository;
import ma.uca.orders.inventory.query.repositories.ProductRepository;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.axonframework.queryhandling.QueryHandler;
import org.springframework.stereotype.Component;

/** Projection des produits (voir CategoryProjection : meme processing group). */
@Component
@ProcessingGroup("inventory-projection")
public class ProductProjection {

    private final ProductRepository products;
    private final CategoryRepository categories;

    public ProductProjection(ProductRepository products, CategoryRepository categories) {
        this.products = products;
        this.categories = categories;
    }

    @EventHandler
    public void on(ProductCreatedEvent event) {
        products.save(new ProductEntity(event.id(), event.nom(), event.prix(), event.quantiteStock(),
                event.etat(), event.categoryId()));
    }

    @EventHandler
    public void on(ProductUpdatedEvent event) {
        products.findById(event.id()).ifPresent(product -> {
            product.update(event.nom(), event.prix(), event.quantiteStock(), event.etat(), event.categoryId());
            products.save(product);
        });
    }

    @EventHandler
    public void on(ProductStatusChangedEvent event) {
        products.findById(event.id()).ifPresent(product -> {
            product.changeStatus(event.etat());
            products.save(product);
        });
    }

    @EventHandler
    public void on(StockDecreasedEvent event) {
        products.findById(event.id()).ifPresent(product -> {
            product.changeStock(event.quantiteStock(), event.etat());
            products.save(product);
        });
    }

    @EventHandler
    public void on(ProductDeletedEvent event) {
        products.deleteById(event.id());
    }

    @QueryHandler
    public ProductListResponse handle(GetAllProductsQuery query) {
        return toResponse(products.findAll());
    }

    @QueryHandler
    public ProductListResponse handle(GetProductsByCategoryQuery query) {
        return toResponse(products.findByCategoryId(query.categoryId()));
    }

    @QueryHandler
    public ProductResponse handle(GetProductByIdQuery query) {
        return products.findById(query.id())
                .map(this::toResponse)
                .orElseThrow(() -> new IllegalArgumentException("Produit introuvable : " + query.id()));
    }

    private ProductListResponse toResponse(List<ProductEntity> entities) {
        return new ProductListResponse(entities.stream().map(this::toResponse).toList());
    }

    private ProductResponse toResponse(ProductEntity p) {
        String categoryNom = categories.findById(p.getCategoryId()).map(c -> c.getNom()).orElse(null);
        return new ProductResponse(p.getId(), p.getNom(), p.getPrix(), p.getQuantiteStock(), p.getEtat(),
                p.getCategoryId(), categoryNom);
    }
}
