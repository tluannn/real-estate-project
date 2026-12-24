package com.devcamp.realestate.controller;

import com.devcamp.realestate.entity.Ward;
import com.devcamp.realestate.repository.WardRepository;
import com.devcamp.realestate.service.CrudService;
import com.devcamp.realestate.service.CrudSupport;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/wards")
@Tag(name = "Phường/xã")
public class WardController extends CrudController<Ward> {

    public WardController(WardRepository repository, CrudSupport support) {
        super(new CrudService<>(Ward.class, repository, support));
    }
}
