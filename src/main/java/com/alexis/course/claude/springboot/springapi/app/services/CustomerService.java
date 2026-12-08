package com.alexis.course.claude.springboot.springapi.app.services;

import com.alexis.course.claude.springboot.springapi.app.dto.CustomerDto;
import java.util.List;

public interface CustomerService {

    List<CustomerDto> findAll();

    CustomerDto findById(Long id);

    CustomerDto findByEmail(String email);

    CustomerDto create(CustomerDto dto);

    CustomerDto update(Long id, CustomerDto dto);

    void delete(Long id);
}
