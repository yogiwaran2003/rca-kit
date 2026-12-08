package dev.rcakit.sample_app.repo;

import dev.rcakit.sample_app.domain.Customer;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CustomerRepository extends JpaRepository<Customer, Long> {}