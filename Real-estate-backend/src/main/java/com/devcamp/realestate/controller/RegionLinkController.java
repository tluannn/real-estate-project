package com.devcamp.realestate.controller;

import com.devcamp.realestate.entity.RegionLink;
import com.devcamp.realestate.repository.RegionLinkRepository;
import com.devcamp.realestate.service.CrudService;
import com.devcamp.realestate.service.CrudSupport;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/region-links")
@Tag(name = "Liên kết vùng")
public class RegionLinkController extends CrudController<RegionLink> {

    public RegionLinkController(RegionLinkRepository repository, CrudSupport support) {
        super(new CrudService<>(RegionLink.class, repository, support));
    }
}
