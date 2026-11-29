package es.safareyes.schoolevents.controllers;

import es.safareyes.schoolevents.dtos.ParticipacionDTO;
import es.safareyes.schoolevents.services.InformeService;
import lombok.AllArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/informes")
@AllArgsConstructor
public class InformeController {

    private InformeService informeService;

    // Endpoint 16
    @GetMapping("/participacion")
    public List<ParticipacionDTO> consultarParticipantes(@RequestParam LocalDate desde, @RequestParam LocalDate hasta) {
        return informeService.participacion(desde, hasta);
    }
}
