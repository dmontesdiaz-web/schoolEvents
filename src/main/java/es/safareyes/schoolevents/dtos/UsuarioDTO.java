package es.safareyes.schoolevents.dtos;

public record UsuarioDTO(
        Integer id,
        String codigo,
        String nombre,
        String email,
        String rol,
        String curso
) {}
