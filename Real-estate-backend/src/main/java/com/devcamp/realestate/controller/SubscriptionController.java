package com.devcamp.realestate.controller;

import com.devcamp.realestate.entity.Subscription;
import com.devcamp.realestate.repository.SubscriptionRepository;
import com.devcamp.realestate.service.CrudService;
import com.devcamp.realestate.service.CrudSupport;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/subscriptions")
@Tag(name = "Đăng ký nhận thông báo")
public class SubscriptionController extends CrudController<Subscription> {

    public SubscriptionController(SubscriptionRepository repository, CrudSupport support) {
        super(new CrudService<>(Subscription.class, repository, support));
    }
}
