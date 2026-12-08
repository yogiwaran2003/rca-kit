package dev.rcakit.sample_app.repo;

import dev.rcakit.sample_app.domain.CustomerOrder;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrderRepository extends JpaRepository<CustomerOrder, Long> {

    @Query("""
            select distinct o from CustomerOrder o
            join fetch o.customer
            left join fetch o.items i
            left join fetch i.product
            where o.id = :id""")
    Optional<CustomerOrder> findWithItems(@Param("id") Long id);

    @Query("""
            select distinct o from CustomerOrder o
            join fetch o.customer
            left join fetch o.items i
            left join fetch i.product
            order by o.id""")
    List<CustomerOrder> findAllWithItems();
}