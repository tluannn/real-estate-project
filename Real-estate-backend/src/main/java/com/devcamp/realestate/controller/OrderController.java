package com.devcamp.realestate.controller;

import com.devcamp.realestate.entity.Order;
import com.devcamp.realestate.repository.OrderRepository;
import com.devcamp.realestate.service.CrudService;
import com.devcamp.realestate.service.CrudSupport;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/orders")
@Tag(name = "Đơn đặt hàng")
public class OrderController extends CrudController<Order> {

    public OrderController(OrderRepository repository, CrudSupport support) {
        super(new CrudService<>(Order.class, repository, support));
    }
}
