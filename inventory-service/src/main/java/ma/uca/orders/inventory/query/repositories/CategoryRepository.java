package ma.uca.orders.inventory.query.repositories;

import ma.uca.orders.inventory.query.entities.CategoryEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CategoryRepository extends JpaRepository<CategoryEntity, String> {
}
