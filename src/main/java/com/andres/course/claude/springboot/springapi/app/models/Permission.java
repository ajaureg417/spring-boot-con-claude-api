package com.andres.course.claude.springboot.springapi.app.models;

import java.util.EnumSet;
import java.util.Set;

/**
 * Lo que un rol permite hacer. Es un enum y no una tabla porque cada permiso corresponde a
 * una regla de SecurityConfig: uno nuevo solo tiene sentido junto con su código.
 *
 * Administrar usuarios y roles no está aquí a propósito: queda reservado al rol ADMIN,
 * para que nadie pueda ampliarse el acceso.
 */
public enum Permission {
    CUSTOMERS_READ,
    CUSTOMERS_WRITE,
    INVOICES_READ,
    INVOICES_WRITE;

    /** Copia del conjunto en la que escribir incluye leer. */
    public static Set<Permission> withImplied(Set<Permission> permissions) {
        Set<Permission> result = EnumSet.noneOf(Permission.class);
        result.addAll(permissions);
        if (result.contains(CUSTOMERS_WRITE)) {
            result.add(CUSTOMERS_READ);
        }
        if (result.contains(INVOICES_WRITE)) {
            result.add(INVOICES_READ);
        }
        return result;
    }
}
