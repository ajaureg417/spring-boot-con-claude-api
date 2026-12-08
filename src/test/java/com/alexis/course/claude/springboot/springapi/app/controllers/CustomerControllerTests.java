package com.alexis.course.claude.springboot.springapi.app.controllers;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.alexis.course.claude.springboot.springapi.app.dto.CustomerDto;
import com.alexis.course.claude.springboot.springapi.app.exceptions.DuplicateResourceException;
import com.alexis.course.claude.springboot.springapi.app.exceptions.GlobalExceptionHandler;
import com.alexis.course.claude.springboot.springapi.app.exceptions.ResourceNotFoundException;
import com.alexis.course.claude.springboot.springapi.app.services.CustomerService;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

/**
 * Prueba los endpoints de /api/customers con el servicio simulado (sin base de datos).
 */
class CustomerControllerTests {

    private static final String VALID_BODY = """
            {"name": "Ana", "lastName": "Pérez", "email": "ana@mail.com", "phone": "+56 9 1234 5678", "address": "Calle 1"}
            """;

    private final CustomerDto ana =
            new CustomerDto(1L, "Ana", "Pérez", "ana@mail.com", "+56 9 1234 5678", "Calle 1");

    private CustomerService service;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        service = mock(CustomerService.class);
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();
        mvc = MockMvcBuilders.standaloneSetup(new CustomerController(service))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setValidator(validator)
                .build();
    }

    @Test
    void findAllReturnsList() throws Exception {
        when(service.findAll()).thenReturn(List.of(ana));

        mvc.perform(get("/api/customers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].lastName").value("Pérez"))
                .andExpect(jsonPath("$[0].createdAt").doesNotExist());
    }

    @Test
    void findByIdReturnsCustomer() throws Exception {
        when(service.findById(1L)).thenReturn(ana);

        mvc.perform(get("/api/customers/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("ana@mail.com"));
    }

    @Test
    void findByIdNotFoundReturns404() throws Exception {
        when(service.findById(99L)).thenThrow(new ResourceNotFoundException("No existe un cliente con id 99"));

        mvc.perform(get("/api/customers/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("No existe un cliente con id 99"));
    }

    @Test
    void findByEmailKeepsTheFullEmail() throws Exception {
        when(service.findByEmail("ana@mail.com")).thenReturn(ana);

        mvc.perform(get("/api/customers/email/ana@mail.com"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void createReturns201WithLocation() throws Exception {
        when(service.create(any(CustomerDto.class))).thenReturn(ana);

        mvc.perform(post("/api/customers").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/customers/1"))
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void createWithDuplicateEmailReturns409() throws Exception {
        when(service.create(any(CustomerDto.class)))
                .thenThrow(new DuplicateResourceException("El email ana@mail.com ya está en uso"));

        mvc.perform(post("/api/customers").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("El email ana@mail.com ya está en uso"));
    }

    @Test
    void createWithInvalidFieldsReturns400AndSkipsService() throws Exception {
        mvc.perform(post("/api/customers").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"\", \"lastName\": \"\", \"email\": \"mal\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").value("El nombre es obligatorio"))
                .andExpect(jsonPath("$.errors.lastName").value("El apellido es obligatorio"))
                .andExpect(jsonPath("$.errors.email").value("El email no tiene un formato válido"));

        verifyNoInteractions(service);
    }

    @Test
    void updateReturnsUpdatedCustomer() throws Exception {
        when(service.update(eq(1L), any(CustomerDto.class))).thenReturn(ana);

        mvc.perform(put("/api/customers/1").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Ana"));
    }

    @Test
    void deleteReturns204() throws Exception {
        mvc.perform(delete("/api/customers/1"))
                .andExpect(status().isNoContent());

        verify(service).delete(1L);
    }

    @Test
    void deleteNotFoundReturns404() throws Exception {
        doThrow(new ResourceNotFoundException("No existe un cliente con id 99")).when(service).delete(99L);

        mvc.perform(delete("/api/customers/99"))
                .andExpect(status().isNotFound());
    }
}
