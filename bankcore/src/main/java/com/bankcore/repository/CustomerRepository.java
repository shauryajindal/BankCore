package com.bankcore.repository;

import com.bankcore.entity.Customer;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CustomerRepository extends JpaRepository<Customer,Long> {

    Optional<Customer> findByEmail(String email);
    Optional<Customer> findByPhoneNumber(String PhoneNumber);
    boolean existsByEmail(String email);
    boolean existsByPhoneNumber(String PhoneNumber);
}
