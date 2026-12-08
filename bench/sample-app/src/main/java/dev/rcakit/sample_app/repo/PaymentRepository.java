package dev.rcakit.sample_app.repo;

import dev.rcakit.sample_app.domain.Payment;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PaymentRepository extends JpaRepository<Payment, Long> {}