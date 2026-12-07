package fr.insa.os.customerService.repository;

import fr.insa.os.customerService.model.Customer;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CustomerRepository extends JpaRepository<Customer, Long> {}
