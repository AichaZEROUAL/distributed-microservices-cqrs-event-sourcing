package ma.uca.orders.customer.query.repositories;

import ma.uca.orders.customer.query.entities.CustomerEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CustomerRepository extends JpaRepository<CustomerEntity, String> {
}
