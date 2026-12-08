package com.alexis.course.claude.springboot.springapi.app.repositories;

import com.alexis.course.claude.springboot.springapi.app.models.Customer;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CustomerRepository extends JpaRepository<Customer, Long> {

    Optional<Customer> findByEmail(String email);

    boolean existsByEmail(String email);
}
