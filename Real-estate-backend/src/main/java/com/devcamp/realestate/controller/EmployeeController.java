package com.devcamp.realestate.controller;

import com.devcamp.realestate.entity.Employee;
import com.devcamp.realestate.exception.ApiException;
import com.devcamp.realestate.repository.EmployeeRepository;
import com.devcamp.realestate.service.CrudService;
import com.devcamp.realestate.service.CrudSupport;
import com.devcamp.realestate.service.PasswordPolicy;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/employees")
@Tag(name = "Nhân viên")
public class EmployeeController extends CrudController<Employee> {

    private final EmployeeRepository employees;

    public record EmployeeOption(Integer id, String name) {}

    @GetMapping("/options")
    public List<EmployeeOption> options() {
        return employees.findAll().stream()
                .map(e -> new EmployeeOption(e.getId(), e.getFirstName() + " " + e.getLastName()))
                .toList();
    }

    public EmployeeController(EmployeeRepository employees, CrudSupport support, PasswordPolicy passwords) {
        super(new CrudService<>(Employee.class, employees, support) {
            @Override
            protected String currentPassword(Employee e) {
                return e.getPassword();
            }

            @Override
            protected void beforeSave(Employee e, String oldPassword) {
                if (e.getUsername() != null && !e.getUsername().isBlank()) {
                    String username = e.getUsername().trim();
                    e.setUsername(username);
                    employees.findFirstByUsername(username)
                            .filter(other -> !other.getId().equals(e.getId()))
                            .ifPresent(other -> {
                                throw new ApiException(HttpStatus.CONFLICT, "Tên đăng nhập đã tồn tại");
                            });
                    if (e.getId() == null) {
                        if (e.getPassword() == null || e.getPassword().isBlank()) {
                            throw ApiException.badRequest("Vui lòng nhập mật khẩu");
                        }
                        if (e.getPassword().length() < 4) {
                            throw ApiException.badRequest("Mật khẩu tối thiểu 4 ký tự");
                        }
                    } else if (e.getPassword() != null && !e.getPassword().isBlank()
                            && !e.getPassword().equals(oldPassword) && e.getPassword().length() < 4) {
                        throw ApiException.badRequest("Mật khẩu tối thiểu 4 ký tự");
                    }
                }
                e.setPassword(passwords.resolve(e.getPassword(), oldPassword));
            }
        });
        this.employees = employees;
    }
}
