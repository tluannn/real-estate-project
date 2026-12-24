package com.devcamp.realestate.entity;

/** Mọi bảng đều có khoá chính kiểu số nguyên, nhờ vậy dùng chung được một bộ CRUD. */
public interface BaseEntity {

    Integer getId();

    void setId(Integer id);
}
