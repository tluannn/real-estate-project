package com.devcamp.realestate.controller;

import com.devcamp.realestate.entity.DesignUnit;
import com.devcamp.realestate.repository.DesignUnitRepository;
import com.devcamp.realestate.service.CrudService;
import com.devcamp.realestate.service.CrudSupport;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/design-units")
@Tag(name = "Đơn vị thiết kế")
public class DesignUnitController extends CrudController<DesignUnit> {

    public DesignUnitController(DesignUnitRepository repository, CrudSupport support) {
        super(new CrudService<>(DesignUnit.class, repository, support));
    }
}
