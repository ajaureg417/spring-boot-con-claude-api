package com.alexis.course.claude.springboot.springapi.app.exceptions;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.alexis.course.claude.springboot.springapi.app.dto.CustomerDto;
import jakarta.validation.Valid;
import java.sql.SQLException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import org.springframework.web.bind.annotation.*;

/**
 * Prueba el GlobalExceptionHandler sin base de datos, con un controller de prueba
 * que lanza cada excepción.
 */
class GlobalExceptionHandlerTests {

    @RestController
    @RequestMapping("/test/customers")
    static class TestController {

        @GetMapping("/missing")
        CustomerDto missing() {
            throw new ResourceNotFoundException("No existe un cliente con id 99");
        }

        @GetMapping("/duplicate")
        CustomerDto duplicate() {
            throw new DuplicateResourceException("El email ana@mail.com ya está en uso");
        }

        @GetMapping("/db-duplicate")
        CustomerDto dbDuplicate() {
            throw new DataIntegrityViolationException("could not execute statement",
                    new SQLException("duplicate key value violates unique constraint \"uk_customers_email\" Key (email)=(ana@mail.com)"));
        }

        @PostMapping
        CustomerDto create(@Valid @RequestBody CustomerDto dto) {
            return dto;
        }
    }

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();
        mvc = MockMvcBuilders.standaloneSetup(new TestController())
                .setControllerAdvice(new GlobalExceptionHandler())
                .setValidator(validator)
                .build();
    }

    @Test
    void notFoundReturns404() throws Exception {
        mvc.perform(get("/test/customers/missing"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.detail").value("No existe un cliente con id 99"));
    }

    @Test
    void duplicateEmailReturns409() throws Exception {
        mvc.perform(get("/test/customers/duplicate"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("El email ana@mail.com ya está en uso"));
    }

    @Test
    void databaseUniqueEmailReturns409() throws Exception {
        mvc.perform(get("/test/customers/db-duplicate"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("El email ya está en uso"));
    }

    @Test
    void invalidFieldsReturn400WithMessages() throws Exception {
        String body = """
                {"name": "", "lastName": "Pérez", "email": "no-es-email", "phone": "abc"}
                """;
        mvc.perform(post("/test/customers").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").value("El nombre es obligatorio"))
                .andExpect(jsonPath("$.errors.email").value("El email no tiene un formato válido"))
                .andExpect(jsonPath("$.errors.phone").exists())
                .andExpect(jsonPath("$.errors.lastName").doesNotExist());
    }

    @Test
    void malformedJsonReturns400() throws Exception {
        mvc.perform(post("/test/customers").contentType(MediaType.APPLICATION_JSON).content("{ no json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("El cuerpo de la petición no es un JSON válido"));
    }
}
