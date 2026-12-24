package com.devcamp.realestate.controller;

import com.devcamp.realestate.entity.Employee;
import com.devcamp.realestate.repository.EmployeeRepository;
import com.devcamp.realestate.service.CrudService;
import com.devcamp.realestate.service.CrudSupport;
import com.devcamp.realestate.service.PasswordPolicy;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/employees")
@Tag(name = "Nhân viên")
public class EmployeeController extends CrudController<Employee> {

    public EmployeeController(EmployeeRepository repository, CrudSupport support, PasswordPolicy passwords) {
        super(new CrudService<>(Employee.class, repository, support) {
            @Override
            protected String currentPassword(Employee e) {
                return e.getPassword();
            }

            @Override
            protected void beforeSave(Employee e, String oldPassword) {
                e.setPassword(passwords.resolve(e.getPassword(), oldPassword));
            }
        });
    }
}
