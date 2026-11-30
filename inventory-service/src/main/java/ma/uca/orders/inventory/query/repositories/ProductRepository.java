package ma.uca.orders.inventory.query.repositories;

import java.util.List;
import ma.uca.orders.inventory.query.entities.ProductEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductRepository extends JpaRepository<ProductEntity, String> {

    List<ProductEntity> findByCategoryId(String categoryId);
}
