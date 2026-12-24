package com.devcamp.realestate.controller;

import com.devcamp.realestate.entity.District;
import com.devcamp.realestate.repository.DistrictRepository;
import com.devcamp.realestate.service.CrudService;
import com.devcamp.realestate.service.CrudSupport;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/districts")
@Tag(name = "Quận/huyện")
public class DistrictController extends CrudController<District> {

    public DistrictController(DistrictRepository repository, CrudSupport support) {
        super(new CrudService<>(District.class, repository, support));
    }
}
