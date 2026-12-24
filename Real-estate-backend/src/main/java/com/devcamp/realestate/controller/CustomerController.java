package com.devcamp.realestate.controller;

import com.devcamp.realestate.entity.Customer;
import com.devcamp.realestate.repository.CustomerRepository;
import com.devcamp.realestate.service.CrudService;
import com.devcamp.realestate.service.CrudSupport;
import com.devcamp.realestate.service.PasswordPolicy;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/customers")
@Tag(name = "Khách hàng")
public class CustomerController extends CrudController<Customer> {

    public CustomerController(CustomerRepository repository, CrudSupport support, PasswordPolicy passwords) {
        super(new CrudService<>(Customer.class, repository, support) {
            @Override
            protected String currentPassword(Customer c) {
                return c.getPassword();
            }

            @Override
            protected void beforeSave(Customer c, String oldPassword) {
                c.setPassword(passwords.resolve(c.getPassword(), oldPassword));
                // Hai cột này là khoá duy nhất: chuỗi rỗng phải lưu thành NULL để không bị trùng nhau
                c.setMobile(blankToNull(c.getMobile()));
                c.setEmail(blankToNull(c.getEmail()));
            }
        });
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
