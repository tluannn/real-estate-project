package com.devcamp.realestate.service;

import com.devcamp.realestate.dto.*;
import com.devcamp.realestate.entity.Customer;
import com.devcamp.realestate.entity.Employee;
import com.devcamp.realestate.exception.ApiException;
import com.devcamp.realestate.repository.CustomerRepository;
import com.devcamp.realestate.repository.EmployeeRepository;
import com.devcamp.realestate.security.CurrentUser;
import com.devcamp.realestate.security.JwtService;
import com.devcamp.realestate.security.Role;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final EmployeeRepository employees;
    private final CustomerRepository customers;
    private final PasswordEncoder encoder;
    private final JwtService jwt;

    public AuthService(EmployeeRepository employees, CustomerRepository customers, PasswordEncoder encoder, JwtService jwt) {
        this.employees = employees;
        this.customers = customers;
        this.encoder = encoder;
        this.jwt = jwt;
    }

    public LoginResponse loginEmployee(LoginRequest req) {
        Employee e = employees.findFirstByUsername(req.username().trim())
                .filter(x -> matches(req.password(), x.getPassword()))
                .orElseThrow(AuthService::wrongPassword);
        if (!"Y".equals(e.getActivated())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Tài khoản chưa được kích hoạt");
        }
        UserInfo user = toInfo(e);
        return new LoginResponse(jwt.create(new CurrentUser(user.id(), Role.valueOf(user.role()))), user);
    }

    /** Khách đăng nhập bằng số điện thoại hoặc email. */
    public LoginResponse loginCustomer(LoginRequest req) {
        String login = req.username().trim();
        Customer c = (login.contains("@") ? customers.findByEmail(login) : customers.findByMobile(login))
                .filter(x -> matches(req.password(), x.getPassword()))
                .orElseThrow(AuthService::wrongPassword);
        return response(c);
    }

    public LoginResponse register(RegisterRequest req) {
        // Khách có sẵn trong dữ liệu gốc cũng bị từ chối: chưa xác minh được
        // người đăng ký có đúng là chủ số điện thoại hay không.
        if (customers.findByMobile(req.mobile()).isPresent()) {
            throw ApiException.conflict("Số điện thoại này đã có trong hệ thống. Vui lòng liên hệ nhân viên để mở tài khoản");
        }
        String email = req.email() == null || req.email().isBlank() ? null : req.email().trim();
        if (email != null && customers.findByEmail(email).isPresent()) {
            throw ApiException.conflict("Email này đã được sử dụng");
        }
        Customer c = new Customer();
        c.setContactName(req.fullName().trim());
        c.setMobile(req.mobile());
        c.setEmail(email);
        c.setPassword(encoder.encode(req.password()));
        return response(customers.save(c));
    }

    public UserInfo me(CurrentUser user) {
        return user.role() == Role.CUSTOMER
                ? toInfo(customers.findById(user.id()).orElseThrow(AuthService::wrongPassword))
                : toInfo(employees.findById(user.id()).orElseThrow(AuthService::wrongPassword));
    }

    private LoginResponse response(Customer c) {
        return new LoginResponse(jwt.create(new CurrentUser(c.getId(), Role.CUSTOMER)), toInfo(c));
    }

    private boolean matches(String raw, String hash) {
        return hash != null && encoder.matches(raw, hash);
    }

    private static UserInfo toInfo(Employee e) {
        return new UserInfo(e.getId(), e.getFirstName() + " " + e.getLastName(), e.getHomePhone(), e.getEmail(),
                Role.ofEmployee(e.getUserLevel()).name());
    }

    private static UserInfo toInfo(Customer c) {
        return new UserInfo(c.getId(), c.getContactName(), c.getMobile(), c.getEmail(), Role.CUSTOMER.name());
    }

    private static ApiException wrongPassword() {
        return new ApiException(HttpStatus.UNAUTHORIZED, "Sai tài khoản hoặc mật khẩu");
    }
}
