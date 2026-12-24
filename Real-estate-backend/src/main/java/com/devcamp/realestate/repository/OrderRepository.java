package com.devcamp.realestate.repository;

import com.devcamp.realestate.entity.Order;
import java.util.List;
import org.springframework.data.jpa.repository.Query;

public interface OrderRepository extends BaseRepository<Order> {

    List<Order> findByCustomerIdOrderByIdDesc(Integer customerId);

    @Query("select o.status, count(o) from PropertyOrder o group by o.status")
    List<Object[]> countByStatus();
}
