package com.devcamp.realestate.controller;

import com.devcamp.realestate.entity.Utility;
import com.devcamp.realestate.repository.UtilityRepository;
import com.devcamp.realestate.service.CrudService;
import com.devcamp.realestate.service.CrudSupport;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/utilities")
@Tag(name = "Tiện ích")
public class UtilityController extends CrudController<Utility> {

    public UtilityController(UtilityRepository repository, CrudSupport support) {
        super(new CrudService<>(Utility.class, repository, support));
    }
}
