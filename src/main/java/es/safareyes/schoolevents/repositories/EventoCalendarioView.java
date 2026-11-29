package es.safareyes.schoolevents.repositories;

import java.time.LocalDate;
import java.time.LocalTime;

public interface EventoCalendarioView {

    LocalDate getDia();

    Integer getId();

    String getTitulo();

    LocalTime getHoraInicio();

    LocalTime getHoraFin();

    String getLugar();

    String getCategoria();

    String getIcono();

    String getColor();
}
