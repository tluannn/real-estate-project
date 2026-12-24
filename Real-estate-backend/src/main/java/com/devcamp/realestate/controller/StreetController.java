package com.devcamp.realestate.controller;

import com.devcamp.realestate.entity.Street;
import com.devcamp.realestate.repository.StreetRepository;
import com.devcamp.realestate.service.CrudService;
import com.devcamp.realestate.service.CrudSupport;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/streets")
@Tag(name = "Đường/phố")
public class StreetController extends CrudController<Street> {

    public StreetController(StreetRepository repository, CrudSupport support) {
        super(new CrudService<>(Street.class, repository, support));
    }
}
