package com.alexis.course.claude.springboot.springapi.app.converters;

import com.alexis.course.claude.springboot.springapi.app.dto.CustomerDto;
import java.io.IOException;
import java.io.OutputStream;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.core.ResolvableType;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpInputMessage;
import org.springframework.http.HttpOutputMessage;
import org.springframework.http.MediaType;
import org.springframework.http.converter.AbstractSmartHttpMessageConverter;
import org.springframework.http.converter.HttpMessageNotReadableException;

/**
 * Base de los conversores que exportan clientes (CSV, Excel, PDF). Escriben tanto el detalle
 * ({@link CustomerDto}) como la lista completa ({@code List<CustomerDto>}); para saber que una lista
 * es de clientes usan el tipo genérico declarado en el controller. Solo escriben: la entrada sigue en JSON.
 */
public abstract class CustomerExportConverter extends AbstractSmartHttpMessageConverter<Object> {

    /** Etiquetas de las columnas, en el mismo orden que {@link #values(CustomerDto)}. */
    protected static final List<String> LABELS = List.of("ID", "Nombre", "Apellido", "Email", "Teléfono", "Dirección");

    private final String extension;
    private final boolean inline;

    protected CustomerExportConverter(MediaType mediaType, String extension, boolean inline) {
        super(mediaType);
        this.extension = extension;
        this.inline = inline;
    }

    /** Campos de un cliente (etiqueta → valor) en el orden en que los muestran todos los formatos. */
    protected static Map<String, String> fields(CustomerDto customer) {
        Map<String, String> fields = new LinkedHashMap<>();
        List<String> values = values(customer);
        for (int i = 0; i < LABELS.size(); i++) {
            fields.put(LABELS.get(i), values.get(i));
        }
        return fields;
    }

    /** Valores de un cliente en el orden de {@link #LABELS}; los nulos como cadena vacía. */
    protected static List<String> values(CustomerDto customer) {
        return List.of(
                valueOf(customer.id()),
                valueOf(customer.name()),
                valueOf(customer.lastName()),
                valueOf(customer.email()),
                valueOf(customer.phone()),
                valueOf(customer.address()));
    }

    private static String valueOf(Object value) {
        return value == null ? "" : value.toString();
    }

    /** Escribe el detalle de un cliente. */
    protected abstract void writeOne(CustomerDto customer, OutputStream out) throws IOException;

    /** Escribe la lista completa de clientes. */
    protected abstract void writeList(List<CustomerDto> customers, OutputStream out) throws IOException;

    @Override
    public boolean canWrite(ResolvableType type, Class<?> valueClass, MediaType mediaType) {
        if (!canWrite(mediaType)) {
            return false;
        }
        if (CustomerDto.class.isAssignableFrom(valueClass)) {
            return true;
        }
        return Collection.class.isAssignableFrom(valueClass)
                && type.asCollection().resolveGeneric(0) == CustomerDto.class;
    }

    @Override
    public boolean canRead(ResolvableType type, MediaType mediaType) {
        return false;
    }

    @Override
    public Object read(ResolvableType type, HttpInputMessage inputMessage, Map<String, Object> hints) {
        throw new HttpMessageNotReadableException("Formato solo de salida", inputMessage);
    }

    @Override
    @SuppressWarnings("unchecked")
    protected void writeInternal(Object body, ResolvableType type, HttpOutputMessage outputMessage,
            Map<String, Object> hints) throws IOException {
        if (body instanceof CustomerDto customer) {
            setFilename(outputMessage, "cliente-" + customer.id());
            writeOne(customer, outputMessage.getBody());
        } else {
            setFilename(outputMessage, "clientes");
            writeList(List.copyOf((Collection<CustomerDto>) body), outputMessage.getBody());
        }
    }

    private void setFilename(HttpOutputMessage outputMessage, String name) {
        ContentDisposition.Builder disposition = inline ? ContentDisposition.inline() : ContentDisposition.attachment();
        outputMessage.getHeaders().setContentDisposition(disposition.filename(name + "." + extension).build());
    }
}
