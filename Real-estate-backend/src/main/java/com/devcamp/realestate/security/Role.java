package com.devcamp.realestate.security;

public enum Role {
    ADMIN, STAFF, CUSTOMER;

    /** Dữ liệu gốc quy ước UserLevel = -1 là Administrator, các mức khác là nhân viên. */
    public static Role ofEmployee(Integer userLevel) {
        return userLevel != null && userLevel == -1 ? ADMIN : STAFF;
    }
}
