package com.devcamp.realestate.controller;

import com.devcamp.realestate.entity.ConstructionContractor;
import com.devcamp.realestate.repository.ConstructionContractorRepository;
import com.devcamp.realestate.service.CrudService;
import com.devcamp.realestate.service.CrudSupport;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/construction-contractors")
@Tag(name = "Nhà thầu xây dựng")
public class ConstructionContractorController extends CrudController<ConstructionContractor> {

    public ConstructionContractorController(ConstructionContractorRepository repository, CrudSupport support) {
        super(new CrudService<>(ConstructionContractor.class, repository, support));
    }
}
