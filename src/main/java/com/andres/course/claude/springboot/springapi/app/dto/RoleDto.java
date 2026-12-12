package com.andres.course.claude.springboot.springapi.app.dto;

import com.andres.course.claude.springboot.springapi.app.models.Permission;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.Set;

/** DTO único de Role para request y response. El nombre no cambia después de crear el rol. */
public record RoleDto(
        @JsonProperty(access = JsonProperty.Access.READ_ONLY)
        Long id,

        @NotBlank(message = "El nombre es obligatorio")
        @Size(min = 2, max = 20, message = "El nombre debe tener entre {min} y {max} caracteres")
        @Pattern(regexp = "^[A-Z][A-Z0-9_]*$",
                message = "El nombre solo admite mayúsculas sin tilde, números y guion bajo, y empieza con una letra")
        String name,

        @Size(max = 150, message = "La descripción no puede superar los {max} caracteres")
        String description,

        @NotEmpty(message = "Elige al menos un permiso")
        Set<Permission> permissions,

        // Solo lectura: USER y ADMIN; no se editan ni se eliminan.
        @JsonProperty(access = JsonProperty.Access.READ_ONLY)
        Boolean system,

        // Solo lectura: cuántos usuarios lo tienen asignado.
        @JsonProperty(access = JsonProperty.Access.READ_ONLY)
        Long userCount,

        @JsonProperty(access = JsonProperty.Access.READ_ONLY)
        LocalDateTime createdAt,

        @JsonProperty(access = JsonProperty.Access.READ_ONLY)
        LocalDateTime updatedAt
) {
}
