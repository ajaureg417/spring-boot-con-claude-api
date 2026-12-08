package com.alexis.course.claude.springboot.springapi.app.converters;

import com.alexis.course.claude.springboot.springapi.app.dto.CustomerDto;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;

/**
 * Clientes en CSV (text/csv): una fila de cabecera y una fila por cliente, UTF-8 con BOM
 * para que Excel muestre bien las tildes.
 */
@Component
public class CustomerCsvConverter extends CustomerExportConverter {

    private static final byte[] UTF8_BOM = {(byte) 0xEF, (byte) 0xBB, (byte) 0xBF};

    public CustomerCsvConverter() {
        super(new MediaType(ExportMediaTypes.TEXT_CSV, StandardCharsets.UTF_8), "csv", false);
    }

    @Override
    protected void writeOne(CustomerDto customer, OutputStream out) throws IOException {
        writeList(List.of(customer), out);
    }

    @Override
    protected void writeList(List<CustomerDto> customers, OutputStream out) throws IOException {
        StringBuilder csv = new StringBuilder(line(LABELS)).append("\r\n");
        for (CustomerDto customer : customers) {
            csv.append(line(values(customer))).append("\r\n");
        }
        out.write(UTF8_BOM);
        out.write(csv.toString().getBytes(StandardCharsets.UTF_8));
    }

    private static String line(Collection<String> values) {
        return values.stream().map(CustomerCsvConverter::escape).collect(Collectors.joining(","));
    }

    /** Entre comillas si el valor tiene coma, comillas o saltos de línea (RFC 4180). */
    private static String escape(String value) {
        if (value.contains(",") || value.contains("\"") || value.contains("\n") || value.contains("\r")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}
