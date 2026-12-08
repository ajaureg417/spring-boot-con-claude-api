package com.alexis.course.claude.springboot.springapi.app.converters;

import org.springframework.http.MediaType;

/**
 * Tipos de contenido que admite el detalle de cliente además de JSON.
 */
public final class ExportMediaTypes {

    public static final String TEXT_CSV_VALUE = "text/csv";
    public static final MediaType TEXT_CSV = MediaType.parseMediaType(TEXT_CSV_VALUE);

    public static final String XLSX_VALUE = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
    public static final MediaType XLSX = MediaType.parseMediaType(XLSX_VALUE);

    private ExportMediaTypes() {
    }
}
