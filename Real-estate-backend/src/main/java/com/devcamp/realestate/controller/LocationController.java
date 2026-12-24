package com.devcamp.realestate.controller;

import com.devcamp.realestate.entity.Location;
import com.devcamp.realestate.repository.LocationRepository;
import com.devcamp.realestate.service.CrudService;
import com.devcamp.realestate.service.CrudSupport;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/locations")
@Tag(name = "Toạ độ")
public class LocationController extends CrudController<Location> {

    public LocationController(LocationRepository repository, CrudSupport support) {
        super(new CrudService<>(Location.class, repository, support));
    }
}
