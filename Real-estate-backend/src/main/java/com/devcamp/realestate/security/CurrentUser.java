package com.devcamp.realestate.security;

/** Người đang gọi API, lấy từ token. */
public record CurrentUser(Integer id, Role role) {
}
