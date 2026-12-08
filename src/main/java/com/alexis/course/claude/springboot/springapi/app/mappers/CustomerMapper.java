package com.alexis.course.claude.springboot.springapi.app.mappers;

import com.alexis.course.claude.springboot.springapi.app.dto.CustomerDto;
import com.alexis.course.claude.springboot.springapi.app.models.Customer;
import org.springframework.stereotype.Component;

@Component
public class CustomerMapper {

    public CustomerDto toDto(Customer entity) {
        if (entity == null) {
            return null;
        }
        return new CustomerDto(
                entity.getId(),
                entity.getName(),
                entity.getLastName(),
                entity.getEmail(),
                entity.getPhone(),
                entity.getAddress());
    }

    public Customer toEntity(CustomerDto dto) {
        if (dto == null) {
            return null;
        }
        Customer entity = new Customer();
        updateEntity(dto, entity);
        return entity;
    }

    public void updateEntity(CustomerDto dto, Customer entity) {
        entity.setName(dto.name());
        entity.setLastName(dto.lastName());
        entity.setEmail(dto.email());
        entity.setPhone(dto.phone());
        entity.setAddress(dto.address());
    }
}
