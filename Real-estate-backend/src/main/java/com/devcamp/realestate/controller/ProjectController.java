package com.devcamp.realestate.controller;

import com.devcamp.realestate.entity.Project;
import com.devcamp.realestate.repository.ProjectRepository;
import com.devcamp.realestate.service.CrudService;
import com.devcamp.realestate.service.CrudSupport;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/projects")
@Tag(name = "Dự án")
public class ProjectController extends CrudController<Project> {

    public ProjectController(ProjectRepository repository, CrudSupport support) {
        super(new CrudService<>(Project.class, repository, support));
    }
}
