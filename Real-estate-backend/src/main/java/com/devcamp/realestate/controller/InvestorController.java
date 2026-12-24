package com.devcamp.realestate.controller;

import com.devcamp.realestate.entity.Investor;
import com.devcamp.realestate.repository.InvestorRepository;
import com.devcamp.realestate.service.CrudService;
import com.devcamp.realestate.service.CrudSupport;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/investors")
@Tag(name = "Chủ đầu tư")
public class InvestorController extends CrudController<Investor> {

    public InvestorController(InvestorRepository repository, CrudSupport support) {
        super(new CrudService<>(Investor.class, repository, support));
    }
}
