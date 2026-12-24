package com.devcamp.realestate.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import jakarta.validation.Validator;
import org.springframework.stereotype.Component;

/** Gom các công cụ mà mọi CrudService cùng cần. */
@Component
public record CrudSupport(ObjectMapper objectMapper, Validator validator, EntityManager entityManager,
                          ReferenceGuard referenceGuard) {
}
