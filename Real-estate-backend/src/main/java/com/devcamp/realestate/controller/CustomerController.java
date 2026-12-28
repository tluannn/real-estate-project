package com.devcamp.realestate.controller;

import com.devcamp.realestate.entity.Customer;
import com.devcamp.realestate.repository.CustomerRepository;
import com.devcamp.realestate.repository.RealEstateRepository;
import java.util.Map;
import java.util.HashMap;
import org.springframework.data.domain.Page;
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

    public CustomerController(CustomerRepository repository, CrudSupport support, PasswordPolicy passwords,
                              RealEstateRepository listings) {
        super(new CrudService<>(Customer.class, repository, support) {
            @Override
            public Page<Customer> search(String q, int page, int size, String sort, Map<String, String> filters) {
                Page<Customer> result = super.search(q, page, size, sort, filters);
                if (!result.isEmpty()) {
                    Map<Integer, Long> counts = new HashMap<>();
                    for (Object[] row : listings.countByCustomers(result.map(Customer::getId).getContent())) {
                        counts.put((Integer) row[0], (Long) row[1]);
                    }
                    result.forEach(c -> c.setRealEstateCount(counts.getOrDefault(c.getId(), 0L)));
                }
                return result;
            }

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
