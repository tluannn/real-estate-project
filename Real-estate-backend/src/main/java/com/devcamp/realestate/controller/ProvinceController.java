package com.devcamp.realestate.controller;

import com.devcamp.realestate.entity.Province;
import com.devcamp.realestate.repository.ProvinceRepository;
import com.devcamp.realestate.service.CrudService;
import com.devcamp.realestate.service.CrudSupport;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/provinces")
@Tag(name = "Tỉnh/thành phố")
public class ProvinceController extends CrudController<Province> {

    public ProvinceController(ProvinceRepository repository, CrudSupport support) {
        super(new CrudService<>(Province.class, repository, support));
    }
}
