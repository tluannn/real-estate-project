package com.devcamp.realestate.controller;

import com.devcamp.realestate.entity.AddressMap;
import com.devcamp.realestate.repository.AddressMapRepository;
import com.devcamp.realestate.service.CrudService;
import com.devcamp.realestate.service.CrudSupport;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/address-maps")
@Tag(name = "Bản đồ địa chỉ")
public class AddressMapController extends CrudController<AddressMap> {

    public AddressMapController(AddressMapRepository repository, CrudSupport support) {
        super(new CrudService<>(AddressMap.class, repository, support));
    }
}
