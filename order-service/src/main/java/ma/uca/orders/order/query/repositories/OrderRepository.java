package ma.uca.orders.order.query.repositories;

import java.util.List;
import ma.uca.orders.order.query.entities.OrderEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderRepository extends JpaRepository<OrderEntity, String> {

    List<OrderEntity> findByCustomerIdOrderByDateCommandeDesc(String customerId);

    List<OrderEntity> findAllByOrderByDateCommandeDesc();
}
