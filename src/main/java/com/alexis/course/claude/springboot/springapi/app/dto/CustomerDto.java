package com.alexis.course.claude.springboot.springapi.app.dto;

import jakarta.validation.constraints.*;

public record CustomerDto(
        Long id,

        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 80, message = "El nombre no puede superar los {max} caracteres")
        String name,

        @NotBlank(message = "El apellido es obligatorio")
        @Size(max = 80, message = "El apellido no puede superar los {max} caracteres")
        String lastName,

        @NotBlank(message = "El email es obligatorio")
        @Email(message = "El email no tiene un formato válido")
        @Size(max = 160, message = "El email no puede superar los {max} caracteres")
        String email,

        @Size(max = 20, message = "El teléfono no puede superar los {max} caracteres")
        @Pattern(regexp = "^\\+?[0-9 ()-]*$", message = "El teléfono solo puede contener números, espacios, +, - y paréntesis")
        String phone,

        @Size(max = 200, message = "La dirección no puede superar los {max} caracteres")
        String address
) {
}
