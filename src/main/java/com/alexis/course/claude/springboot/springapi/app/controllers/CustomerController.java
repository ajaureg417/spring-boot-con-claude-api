package com.alexis.course.claude.springboot.springapi.app.controllers;

import com.alexis.course.claude.springboot.springapi.app.converters.ExportMediaTypes;
import com.alexis.course.claude.springboot.springapi.app.dto.CustomerDto;
import com.alexis.course.claude.springboot.springapi.app.services.CustomerService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/customers")
public class CustomerController {

    private final CustomerService service;

    public CustomerController(CustomerService service) {
        this.service = service;
    }

    /**
     * Lista completa de clientes. Por content negotiation (cabecera Accept o parámetro ?format=)
     * responde en JSON (por defecto), CSV, Excel o PDF.
     */
    @GetMapping(produces = {
            MediaType.APPLICATION_JSON_VALUE,
            ExportMediaTypes.TEXT_CSV_VALUE,
            ExportMediaTypes.XLSX_VALUE,
            MediaType.APPLICATION_PDF_VALUE})
    public List<CustomerDto> findAll() {
        return service.findAll();
    }

    /**
     * Detalle de un cliente. Por content negotiation (cabecera Accept o parámetro ?format=)
     * responde en JSON (por defecto), CSV, Excel o PDF.
     */
    @GetMapping(value = "/{id}", produces = {
            MediaType.APPLICATION_JSON_VALUE,
            ExportMediaTypes.TEXT_CSV_VALUE,
            ExportMediaTypes.XLSX_VALUE,
            MediaType.APPLICATION_PDF_VALUE})
    public CustomerDto findById(@PathVariable Long id) {
        return service.findById(id);
    }

    @GetMapping("/email/{email}")
    public CustomerDto findByEmail(@PathVariable String email) {
        return service.findByEmail(email);
    }

    @PostMapping
    public ResponseEntity<CustomerDto> create(@Valid @RequestBody CustomerDto dto) {
        CustomerDto created = service.create(dto);
        return ResponseEntity.created(URI.create("/api/customers/" + created.id())).body(created);
    }

    @PutMapping("/{id}")
    public CustomerDto update(@PathVariable Long id, @Valid @RequestBody CustomerDto dto) {
        return service.update(id, dto);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
