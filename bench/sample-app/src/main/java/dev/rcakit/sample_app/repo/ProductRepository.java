package dev.rcakit.sample_app.repo;

import dev.rcakit.sample_app.domain.Product;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductRepository extends JpaRepository<Product, Long> {}