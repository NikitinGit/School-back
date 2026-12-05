package org.example.schoolback.repository;

import org.example.schoolback.entity.Order;
import org.example.schoolback.entity.OrderStatus;
import org.example.schoolback.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;

public interface OrderRepository extends JpaRepository<Order, Long> {
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            UPDATE Order o SET o.status = :newStatus
            WHERE o.id = :id AND o.status IN :previousStatuses
            """)
    int updateStatus(@Param("id") Long id,
                     @Param("newStatus") OrderStatus newStatus,
                     @Param("previousStatuses") Collection<OrderStatus> previousStatuses);

    Page<Order> findAll(Pageable pageable);

    Page<Order> findAllByCustomerId(Long customerId, Pageable pageable);

    Page<Order> findAllByCustomer(User customer, Pageable pageable);
}
