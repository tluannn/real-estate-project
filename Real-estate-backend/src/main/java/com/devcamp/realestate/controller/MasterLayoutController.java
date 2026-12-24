package com.devcamp.realestate.controller;

import com.devcamp.realestate.entity.MasterLayout;
import com.devcamp.realestate.repository.MasterLayoutRepository;
import com.devcamp.realestate.service.CrudService;
import com.devcamp.realestate.service.CrudSupport;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/master-layouts")
@Tag(name = "Mặt bằng điển hình")
public class MasterLayoutController extends CrudController<MasterLayout> {

    public MasterLayoutController(MasterLayoutRepository repository, CrudSupport support) {
        super(new CrudService<>(MasterLayout.class, repository, support));
    }
}
