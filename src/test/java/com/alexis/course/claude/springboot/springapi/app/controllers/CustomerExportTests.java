package com.alexis.course.claude.springboot.springapi.app.controllers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.alexis.course.claude.springboot.springapi.app.converters.CustomerCsvConverter;
import com.alexis.course.claude.springboot.springapi.app.converters.CustomerExcelConverter;
import com.alexis.course.claude.springboot.springapi.app.converters.CustomerPdfConverter;
import com.alexis.course.claude.springboot.springapi.app.converters.ExportMediaTypes;
import com.alexis.course.claude.springboot.springapi.app.dto.CustomerDto;
import com.alexis.course.claude.springboot.springapi.app.exceptions.GlobalExceptionHandler;
import com.alexis.course.claude.springboot.springapi.app.exceptions.ResourceNotFoundException;
import com.alexis.course.claude.springboot.springapi.app.services.CustomerService;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.accept.ContentNegotiationManager;
import org.springframework.web.accept.HeaderContentNegotiationStrategy;
import org.springframework.web.accept.ParameterContentNegotiationStrategy;

/**
 * Content negotiation del detalle de cliente: JSON por defecto, CSV, Excel y PDF
 * (por cabecera Accept o por ?format=). Sin base de datos.
 */
class CustomerExportTests {

    private final CustomerDto ana =
            new CustomerDto(1L, "Ana", "Pérez", "ana@mail.com", "+56 9 1234 5678", "Av. Providencia 1234, Santiago");

    private final CustomerDto carlos =
            new CustomerDto(2L, "Carlos", "González", "carlos@mail.com", null, "Calle Merced 456");

    private MockMvc mvc;
    private CustomerService service;

    @BeforeEach
    void setUp() {
        service = mock(CustomerService.class);
        when(service.findAll()).thenReturn(List.of(ana, carlos));
        when(service.findById(1L)).thenReturn(ana);
        when(service.findById(99L)).thenThrow(new ResourceNotFoundException("No existe un cliente con id 99"));

        ParameterContentNegotiationStrategy byParameter = new ParameterContentNegotiationStrategy(Map.of(
                "json", MediaType.APPLICATION_JSON,
                "csv", ExportMediaTypes.TEXT_CSV,
                "xlsx", ExportMediaTypes.XLSX,
                "pdf", MediaType.APPLICATION_PDF));
        byParameter.setParameterName("format");

        mvc = MockMvcBuilders.standaloneSetup(new CustomerController(service))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setContentNegotiationManager(new ContentNegotiationManager(byParameter, new HeaderContentNegotiationStrategy()))
                .setMessageConverters(new JacksonJsonHttpMessageConverter(),
                        new CustomerCsvConverter(), new CustomerExcelConverter(), new CustomerPdfConverter())
                .build();
    }

    @Test
    void jsonIsTheDefault() throws Exception {
        mvc.perform(get("/api/customers/1"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.lastName").value("Pérez"));
    }

    @Test
    void csvByAcceptHeader() throws Exception {
        byte[] body = mvc.perform(get("/api/customers/1").accept(ExportMediaTypes.TEXT_CSV))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(ExportMediaTypes.TEXT_CSV))
                .andExpect(header().string("Content-Disposition", "attachment; filename=\"cliente-1.csv\""))
                .andReturn().getResponse().getContentAsByteArray();

        String csv = new String(body, StandardCharsets.UTF_8);
        assertThat(csv).startsWith("﻿ID,Nombre,Apellido,Email,Teléfono,Dirección\r\n");
        assertThat(csv).contains("1,Ana,Pérez,ana@mail.com,+56 9 1234 5678,\"Av. Providencia 1234, Santiago\"");
    }

    @Test
    void excelByFormatParameter() throws Exception {
        byte[] body = mvc.perform(get("/api/customers/1").param("format", "xlsx"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(ExportMediaTypes.XLSX))
                .andExpect(header().string("Content-Disposition", "attachment; filename=\"cliente-1.xlsx\""))
                .andReturn().getResponse().getContentAsByteArray();

        try (XSSFWorkbook workbook = new XSSFWorkbook(new ByteArrayInputStream(body))) {
            Sheet sheet = workbook.getSheet("Cliente");
            assertThat(sheet.getRow(0).getCell(0).getStringCellValue()).isEqualTo("Ficha de cliente #1");
            assertThat(sheet.getRow(3).getCell(1).getStringCellValue()).isEqualTo("1");
            assertThat(sheet.getRow(5).getCell(1).getStringCellValue()).isEqualTo("Pérez");
            assertThat(sheet.getRow(8).getCell(0).getStringCellValue()).isEqualTo("Dirección");
        }
    }

    @Test
    void pdfByAcceptHeaderIsAttachment() throws Exception {
        byte[] body = mvc.perform(get("/api/customers/1").accept(MediaType.APPLICATION_PDF))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(header().string("Content-Disposition", "attachment; filename=\"cliente-1.pdf\""))
                .andReturn().getResponse().getContentAsByteArray();

        assertThat(new String(body, 0, 5, StandardCharsets.US_ASCII)).isEqualTo("%PDF-");
    }

    @Test
    void missingCustomerAsPdfStillReturnsProblemJson() throws Exception {
        mvc.perform(get("/api/customers/99").accept(MediaType.APPLICATION_PDF))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("No existe un cliente con id 99"));
    }

    // --- Lista completa: GET /api/customers ---

    @Test
    void listJsonIsTheDefault() throws Exception {
        mvc.perform(get("/api/customers"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[1].lastName").value("González"));
    }

    @Test
    void listAsCsvHasOneRowPerCustomer() throws Exception {
        byte[] body = mvc.perform(get("/api/customers").accept(ExportMediaTypes.TEXT_CSV))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", "attachment; filename=\"clientes.csv\""))
                .andReturn().getResponse().getContentAsByteArray();

        String[] lines = new String(body, StandardCharsets.UTF_8).split("\r\n");
        assertThat(lines).hasSize(3);
        assertThat(lines[0]).isEqualTo("﻿ID,Nombre,Apellido,Email,Teléfono,Dirección");
        assertThat(lines[2]).isEqualTo("2,Carlos,González,carlos@mail.com,,Calle Merced 456");
    }

    @Test
    void listAsExcelHasHeaderAndRows() throws Exception {
        byte[] body = mvc.perform(get("/api/customers").param("format", "xlsx"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(ExportMediaTypes.XLSX))
                .andExpect(header().string("Content-Disposition", "attachment; filename=\"clientes.xlsx\""))
                .andReturn().getResponse().getContentAsByteArray();

        try (XSSFWorkbook workbook = new XSSFWorkbook(new ByteArrayInputStream(body))) {
            Sheet sheet = workbook.getSheet("Clientes");
            assertThat(sheet.getRow(0).getCell(0).getStringCellValue()).isEqualTo("Listado de clientes (2)");
            assertThat(sheet.getRow(2).getCell(3).getStringCellValue()).isEqualTo("Email");
            assertThat(sheet.getRow(3).getCell(2).getStringCellValue()).isEqualTo("Pérez");
            assertThat(sheet.getRow(4).getCell(0).getStringCellValue()).isEqualTo("2");
            assertThat(sheet.getLastRowNum()).isEqualTo(4);
        }
    }

    @Test
    void listAsPdfIsAttachment() throws Exception {
        byte[] body = mvc.perform(get("/api/customers").accept(MediaType.APPLICATION_PDF))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(header().string("Content-Disposition", "attachment; filename=\"clientes.pdf\""))
                .andReturn().getResponse().getContentAsByteArray();

        assertThat(new String(body, 0, 5, StandardCharsets.US_ASCII)).isEqualTo("%PDF-");
    }

    @Test
    void emptyListAsPdfStillWorks() throws Exception {
        when(service.findAll()).thenReturn(List.of());

        mvc.perform(get("/api/customers").param("format", "pdf"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF));
    }

    @Test
    void unsupportedFormatReturns406() throws Exception {
        mvc.perform(get("/api/customers/1").accept(MediaType.APPLICATION_XML))
                .andExpect(status().isNotAcceptable());
    }
}
