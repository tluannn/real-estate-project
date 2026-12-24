package com.devcamp.realestate.config;

import com.devcamp.realestate.entity.Employee;
import com.devcamp.realestate.repository.EmployeeRepository;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Dữ liệu gốc lưu mật khẩu nhân viên dạng chữ thường. Lần chạy đầu tiên sẽ mã hoá lại bằng BCrypt. */
@Component
public class PasswordMigration implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(PasswordMigration.class);

    private final EmployeeRepository employees;
    private final PasswordEncoder encoder;

    public PasswordMigration(EmployeeRepository employees, PasswordEncoder encoder) {
        this.employees = employees;
        this.encoder = encoder;
    }

    @Override
    public void run(ApplicationArguments args) {
        List<Employee> plain = employees.findAll().stream()
                .filter(e -> e.getPassword() != null && !e.getPassword().isBlank() && !e.getPassword().startsWith("$2"))
                .toList();
        plain.forEach(e -> e.setPassword(encoder.encode(e.getPassword())));
        employees.saveAll(plain);
        if (!plain.isEmpty()) {
            log.info("Đã mã hoá mật khẩu cho {} nhân viên", plain.size());
        }
    }
}
