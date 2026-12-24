package com.devcamp.realestate.repository;

import com.devcamp.realestate.entity.Customer;
import java.util.Optional;

public interface CustomerRepository extends BaseRepository<Customer> {

    Optional<Customer> findByMobile(String mobile);

    Optional<Customer> findByEmail(String email);
}
