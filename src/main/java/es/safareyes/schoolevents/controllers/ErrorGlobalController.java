package es.safareyes.schoolevents.controllers;

import es.safareyes.schoolevents.exceptions.AccesoDenegado;
import es.safareyes.schoolevents.exceptions.ElementoDuplicado;
import es.safareyes.schoolevents.exceptions.ElementoNoEncontrado;
import es.safareyes.schoolevents.exceptions.ReglaNegocioException;
import es.safareyes.schoolevents.exceptions.RelacionNoEncontrada;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
@Slf4j
// Clase para gestionar los errores, haciendolo algo más intuitivo para el usuario
public class ErrorGlobalController {


    @ExceptionHandler(ReglaNegocioException.class)
    public ProblemDetail reglaNegocio(ReglaNegocioException e) {
        return construir(HttpStatus.UNPROCESSABLE_CONTENT, "Regla de negocio no cumplida",
                e.getMessage());
    }

    @ExceptionHandler(RelacionNoEncontrada.class)
    public ProblemDetail relacionNoEncontrada(RelacionNoEncontrada e) {
        return construir(HttpStatus.NOT_FOUND, "Relación no encontrada",
                e.getMessage());
    }

    @ExceptionHandler(ElementoNoEncontrado.class)
    public ProblemDetail elementoNoEncontrado(ElementoNoEncontrado e) {
        return construir(HttpStatus.NOT_FOUND, "Elemento no encontrado",
                e.getMessage());
    }

    @ExceptionHandler(ElementoDuplicado.class)
    public ProblemDetail elementoDuplicado(ElementoDuplicado e) {
        return construir(HttpStatus.CONFLICT, "Elemento duplicado",
                e.getMessage());
    }

    @ExceptionHandler(AccesoDenegado.class)
    public ProblemDetail accesoDenegado(AccesoDenegado e) {
        return construir(HttpStatus.FORBIDDEN, "Acceso denegado",
                e.getMessage());
    }

    @ExceptionHandler(BadCredentialsException.class)
    ProblemDetail credencialesIncorrectas(BadCredentialsException e) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(
                HttpStatus.UNAUTHORIZED, "El email o la contraseña no son correctos");
        problema.setTitle("Credenciales incorrectas");
        return problema;
    }

    @ExceptionHandler(DisabledException.class)
    ProblemDetail cuentaDesactivada(DisabledException e) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(
                HttpStatus.FORBIDDEN, "Esta cuenta está actualmente desactivada.");
        problema.setTitle("Cuenta desactivada");
        return problema;
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail erroresDTO(MethodArgumentNotValidException e) {
        Map<String, String> errores = new LinkedHashMap<>();
        e.getBindingResult().getFieldErrors()
                .forEach(error -> errores.put(error.getField(), error.getDefaultMessage()));


        ProblemDetail problema = construir(HttpStatus.BAD_REQUEST,
                "Datos no válidos", "Revisa los campos indicados");
        problema.setProperty("errores", errores);
        return problema;
    }


    private ProblemDetail construir(HttpStatus estado, String titulo, String detalle) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(estado, detalle);
        problema.setTitle(titulo);
        problema.setProperty("timestamp", LocalDateTime.now());
        return problema;
    }


}
