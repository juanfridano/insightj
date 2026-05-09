package dev.insightj.demo.repository;

import dev.insightj.demo.domain.CustomerOrder;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OrderRepository extends JpaRepository<CustomerOrder, Long> {
    List<CustomerOrder> findByOrderByCreatedAtDesc(Pageable pageable);
}
