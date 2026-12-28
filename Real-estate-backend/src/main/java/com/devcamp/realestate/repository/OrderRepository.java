package com.devcamp.realestate.repository;

import com.devcamp.realestate.entity.Order;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface OrderRepository extends BaseRepository<Order> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Order> findByIdAndCustomerId(Integer id, Integer customerId);

    @EntityGraph(attributePaths = "realEstate.project")
    List<Order> findByCustomerIdOrderByIdDesc(Integer customerId);

    boolean existsByRealestateIdAndPhoneAndOrderTypeAndStatusIn(
            Integer realestateId, String phone, Integer orderType, Collection<Integer> statuses);

    @Query("select o.status, count(o) from PropertyOrder o group by o.status")
    List<Object[]> countByStatus();
}
