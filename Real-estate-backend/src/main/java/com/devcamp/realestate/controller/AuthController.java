package com.devcamp.realestate.controller;

import com.devcamp.realestate.dto.*;
import com.devcamp.realestate.security.CurrentUser;
import com.devcamp.realestate.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Đăng nhập")
public class AuthController {

    private final AuthService auth;

    public AuthController(AuthService auth) {
        this.auth = auth;
    }

    @PostMapping("/login")
    @Operation(summary = "Nhân viên đăng nhập trang quản trị")
    public LoginResponse login(@Valid @RequestBody LoginRequest req) {
        return auth.loginEmployee(req);
    }

    @PostMapping("/customer/login")
    @Operation(summary = "Khách hàng đăng nhập bằng số điện thoại hoặc email")
    public LoginResponse customerLogin(@Valid @RequestBody LoginRequest req) {
        return auth.loginCustomer(req);
    }

    @PostMapping("/customer/register")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Khách hàng đăng ký")
    public LoginResponse register(@Valid @RequestBody RegisterRequest req) {
        return auth.register(req);
    }

    @GetMapping("/me")
    @Operation(summary = "Thông tin người đang đăng nhập")
    public UserInfo me(@AuthenticationPrincipal CurrentUser user) {
        return auth.me(user);
    }
}
