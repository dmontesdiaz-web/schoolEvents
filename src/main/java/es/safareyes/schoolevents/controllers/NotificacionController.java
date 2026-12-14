package es.safareyes.schoolevents.controllers;

import es.safareyes.schoolevents.dtos.NotificacionDTO;
import es.safareyes.schoolevents.services.NotificacionService;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@AllArgsConstructor
public class NotificacionController {
    private NotificacionService notificacionService;

    @GetMapping("/usuarios/me/notificaciones")
    public Page<NotificacionDTO> listar(@RequestParam Integer idUsuario,
                                        @PageableDefault(size = 20, sort = "notificacion.creadaEn",direction = Sort.Direction.DESC)
                                        Pageable pageable) {
        return notificacionService.listar(idUsuario, pageable);
    }
}
