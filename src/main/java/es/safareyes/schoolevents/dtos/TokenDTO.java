package es.safareyes.schoolevents.dtos;

public record TokenDTO(
        String token,
        String tipo,
        long expiraEn,
        String nombre,
        String rol) {
}
