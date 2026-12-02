package io.jayendra.platform.customer.repository;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import io.jayendra.platform.customer.domain.Customer;

public interface CustomerRepository extends JpaRepository<Customer, UUID> {
}
