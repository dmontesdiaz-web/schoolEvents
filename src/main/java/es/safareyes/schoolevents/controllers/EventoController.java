package es.safareyes.schoolevents.controllers;

import es.safareyes.schoolevents.dtos.*;
import es.safareyes.schoolevents.services.EventoService;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/eventos")
@AllArgsConstructor
public class EventoController {

    private EventoService eventoService;

    // Endpoint 1
    @GetMapping
    public Page<EventoResumenDTO> consultarEventos(
            @RequestParam(required = false) Integer categoria,
            @RequestParam(required = false) Integer curso,
            @RequestParam(required = false) String texto,
            @RequestParam(required = false) LocalDate desde,
            @RequestParam(required = false) LocalDate hasta,
            @PageableDefault(size = 10, sort = {"fechaInicio", "horaInicio"}) Pageable pageable) {
        return eventoService.filtrar(categoria, curso, texto, desde, hasta, pageable);
    }

    // Endpoint 2
    @GetMapping("/calendario")
    public List<DiaCalendarioDTO> consultarCalendario(@RequestParam Integer mes,
                                                      @RequestParam Integer anio) {
        return eventoService.calendario(mes, anio);
    }

    // Endpoint 3
    @GetMapping("/{id}")
    public EventoDetalleDTO consultarEvento(@PathVariable Integer id) {
        return eventoService.buscarPorId(id);
    }

    // Endpoint 4
    @PostMapping
    public EventoDetalleDTO crearEvento(@RequestParam Integer idUsuario,
                                        @Valid @RequestBody EventoCreateDTO dto) {
        return eventoService.crear(dto, idUsuario);
    }

    // Endpoint 5
    @PutMapping("/{id}")
    public EventoDetalleDTO editarEvento(@PathVariable Integer id,
                                         @RequestParam Integer idUsuario,
                                         @Valid @RequestBody EditarEventoDTO dto) {
        return eventoService.actualizar(id, dto, idUsuario);
    }

    // Endpoint 6
    @PatchMapping("/{id}/estado")
    public EventoDetalleDTO cambiarEstado(@PathVariable Integer id,
                                          @RequestParam Integer idUsuario,
                                          @Valid @RequestBody CambioEstadoDTO dto) {
        return eventoService.cambiarEstado(id, dto.estado(), idUsuario);
    }

}
