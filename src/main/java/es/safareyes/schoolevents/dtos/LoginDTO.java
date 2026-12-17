package es.safareyes.schoolevents.dtos;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record LoginDTO(
        @NotBlank(message = "El email es obligatorio")
        @Email(message = "El email no tiene formato válido")
        String email,

        @NotBlank(message = "La contraseña es obligatoria.")
        String password) { }
