package dev.insightj.demo.repository;

import dev.insightj.demo.domain.CustomerOrder;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface OrderRepository extends JpaRepository<CustomerOrder, Long> {
    List<CustomerOrder> findByOrderByCreatedAtDesc(Pageable pageable);

    @Query("select distinct o from CustomerOrder o left join fetch o.customer left join fetch o.items i left join fetch i.product order by o.createdAt desc")
    List<CustomerOrder> findAllForFixedOrders();
}
