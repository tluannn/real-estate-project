package com.devcamp.realestate.repository;

import com.devcamp.realestate.entity.Employee;
import java.util.Optional;

public interface EmployeeRepository extends BaseRepository<Employee> {

    Optional<Employee> findFirstByUsername(String username);
}
