package com.andres.course.claude.springboot.springapi.app.dto;

import com.andres.course.claude.springboot.springapi.app.models.Permission;

import java.time.LocalDateTime;
import java.util.Set;

/**
 * Usuario de la sesión: lo que devuelven login, refresh y /me. Son los datos de UserDto más los
 * permisos de su rol. Es un DTO aparte porque en UserDto obligaría a consultar el rol de cada
 * usuario del listado. Solo sale en respuestas, por eso no lleva validaciones.
 */
public record SessionUserDto(
        Long id,
        String email,
        String role,
        Set<Permission> permissions,
        Boolean enabled,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
