package com.devcamp.realestate.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Quy tắc lưu mật khẩu: luôn mã hoá BCrypt, để trống nghĩa là giữ mật khẩu cũ. */
@Component
public class PasswordPolicy {

    private final PasswordEncoder encoder;

    public PasswordPolicy(PasswordEncoder encoder) {
        this.encoder = encoder;
    }

    public String resolve(String submitted, String current) {
        if (submitted == null || submitted.isBlank() || submitted.equals(current)) {
            return current;
        }
        return encoder.encode(submitted);
    }
}
