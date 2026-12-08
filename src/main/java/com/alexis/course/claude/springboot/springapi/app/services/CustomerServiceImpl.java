package com.alexis.course.claude.springboot.springapi.app.services;

import com.alexis.course.claude.springboot.springapi.app.dto.CustomerDto;
import com.alexis.course.claude.springboot.springapi.app.exceptions.DuplicateResourceException;
import com.alexis.course.claude.springboot.springapi.app.exceptions.ResourceNotFoundException;
import com.alexis.course.claude.springboot.springapi.app.mappers.CustomerMapper;
import com.alexis.course.claude.springboot.springapi.app.models.Customer;
import com.alexis.course.claude.springboot.springapi.app.repositories.CustomerRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class CustomerServiceImpl implements CustomerService {

    private final CustomerRepository repository;
    private final CustomerMapper mapper;

    public CustomerServiceImpl(CustomerRepository repository, CustomerMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    public List<CustomerDto> findAll() {
        return repository.findAll().stream().map(mapper::toDto).toList();
    }

    @Override
    public CustomerDto findById(Long id) {
        return mapper.toDto(getOrThrow(id));
    }

    @Override
    public CustomerDto findByEmail(String email) {
        return repository.findByEmail(email)
                .map(mapper::toDto)
                .orElseThrow(() -> new ResourceNotFoundException("No existe un cliente con el email " + email));
    }

    @Override
    @Transactional
    public CustomerDto create(CustomerDto dto) {
        if (repository.existsByEmail(dto.email())) {
            throw new DuplicateResourceException("El email " + dto.email() + " ya está en uso");
        }
        Customer entity = mapper.toEntity(dto);
        return mapper.toDto(repository.save(entity));
    }

    @Override
    @Transactional
    public CustomerDto update(Long id, CustomerDto dto) {
        Customer entity = getOrThrow(id);
        if (!entity.getEmail().equals(dto.email()) && repository.existsByEmail(dto.email())) {
            throw new DuplicateResourceException("El email " + dto.email() + " ya está en uso");
        }
        mapper.updateEntity(dto, entity);
        return mapper.toDto(repository.saveAndFlush(entity));
    }

    @Override
    @Transactional
    public void delete(Long id) {
        repository.delete(getOrThrow(id));
    }

    private Customer getOrThrow(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("No existe un cliente con id " + id));
    }
}
