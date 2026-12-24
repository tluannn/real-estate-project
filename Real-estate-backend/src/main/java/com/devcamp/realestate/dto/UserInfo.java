package com.devcamp.realestate.dto;

/** Người đang đăng nhập. role: ADMIN, STAFF hoặc CUSTOMER. */
public record UserInfo(Integer id, String name, String mobile, String email, String role) {
}
