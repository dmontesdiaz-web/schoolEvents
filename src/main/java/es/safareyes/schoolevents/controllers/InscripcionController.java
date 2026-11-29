package es.safareyes.schoolevents.controllers;

import es.safareyes.schoolevents.dtos.AgendaEventoDTO;
import es.safareyes.schoolevents.dtos.AsistenciaDTO;
import es.safareyes.schoolevents.dtos.InscripcionCreateDTO;
import es.safareyes.schoolevents.dtos.InscripcionDTO;
import es.safareyes.schoolevents.entities.TipoInscripcion;
import es.safareyes.schoolevents.services.InscripcionService;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
@AllArgsConstructor
public class InscripcionController {

    private InscripcionService inscripcionService;

    // Endpoint 9
    @PostMapping("/eventos/{id}/inscripciones")
    public InscripcionDTO inscribirse(@PathVariable Integer id,
                                      @RequestParam Integer idUsuario,
                                      @Valid @RequestBody InscripcionCreateDTO dto) {
        return inscripcionService.inscribirse(id, dto.tipo(), idUsuario);
    }

    // Endpoint 10
    @DeleteMapping("/eventos/{id}/inscripciones/me")
    public void borrarse(@PathVariable Integer id,
                         @RequestParam Integer idUsuario) {
        inscripcionService.borrarse(id, idUsuario);
    }

    // Endpoint 11
    @GetMapping("/usuarios/me/eventos")
    public List<AgendaEventoDTO> consultarAgenda(@RequestParam Integer idUsuario,
                                                 @RequestParam(required = false) TipoInscripcion tipo) {
        return inscripcionService.agenda(idUsuario, tipo);
    }

    // Endpoint 12
    @GetMapping("/eventos/{id}/inscripciones")
    public Page<InscripcionDTO> consultarInscritos(@PathVariable Integer id,
                                                   @RequestParam Integer idUsuario,
                                                   @PageableDefault(size = 20,
                                                           sort = {"tipo", "estado", "posicionEspera", "creadoEn"})
                                                   Pageable pageable) {
        return inscripcionService.inscritos(id, idUsuario, pageable);
    }

    //Endpoint 13
    @PatchMapping("/eventos/{id}/inscripciones/{inscripcionId}/asistencia")
    public InscripcionDTO pasarLista(@PathVariable Integer id,
                                     @PathVariable Integer inscripcionId,
                                     @RequestParam Integer idUsuario,
                                     @Valid @RequestBody AsistenciaDTO dto) {
        return inscripcionService.pasarLista(id, inscripcionId, dto.asistencia(), idUsuario);
    }
}
