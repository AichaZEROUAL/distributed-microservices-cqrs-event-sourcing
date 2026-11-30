package ma.uca.orders.inventory.query.handlers;

import ma.uca.orders.inventory.events.CategoryCreatedEvent;
import ma.uca.orders.inventory.events.CategoryDeletedEvent;
import ma.uca.orders.inventory.events.CategoryUpdatedEvent;
import ma.uca.orders.inventory.query.entities.CategoryEntity;
import ma.uca.orders.inventory.query.queries.CategoryListResponse;
import ma.uca.orders.inventory.query.queries.CategoryResponse;
import ma.uca.orders.inventory.query.queries.GetAllCategoriesQuery;
import ma.uca.orders.inventory.query.queries.GetCategoryByIdQuery;
import ma.uca.orders.inventory.query.repositories.CategoryRepository;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.axonframework.queryhandling.QueryHandler;
import org.springframework.stereotype.Component;

/**
 * Projection des categories. Meme processing group que les produits : un seul processeur lit les
 * evenements dans l'ordre, donc une categorie est toujours projetee avant les produits qui la referencent.
 */
@Component
@ProcessingGroup("inventory-projection")
public class CategoryProjection {

    private final CategoryRepository repository;

    public CategoryProjection(CategoryRepository repository) {
        this.repository = repository;
    }

    @EventHandler
    public void on(CategoryCreatedEvent event) {
        repository.save(new CategoryEntity(event.id(), event.nom(), event.description()));
    }

    @EventHandler
    public void on(CategoryUpdatedEvent event) {
        repository.findById(event.id()).ifPresent(category -> {
            category.update(event.nom(), event.description());
            repository.save(category);
        });
    }

    @EventHandler
    public void on(CategoryDeletedEvent event) {
        repository.deleteById(event.id());
    }

    @QueryHandler
    public CategoryListResponse handle(GetAllCategoriesQuery query) {
        return new CategoryListResponse(repository.findAll().stream().map(CategoryResponse::from).toList());
    }

    @QueryHandler
    public CategoryResponse handle(GetCategoryByIdQuery query) {
        return repository.findById(query.id())
                .map(CategoryResponse::from)
                .orElseThrow(() -> new IllegalArgumentException("Categorie introuvable : " + query.id()));
    }
}
