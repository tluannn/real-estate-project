package com.devcamp.realestate.controller;

import com.devcamp.realestate.entity.RealEstate;
import com.devcamp.realestate.repository.RealEstateRepository;
import com.devcamp.realestate.service.CrudService;
import com.devcamp.realestate.service.CrudSupport;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/realestates")
@Tag(name = "Tin bất động sản")
public class RealEstateController extends CrudController<RealEstate> {

    public RealEstateController(RealEstateRepository repository, CrudSupport support) {
        super(new CrudService<>(RealEstate.class, repository, support));
    }
}
