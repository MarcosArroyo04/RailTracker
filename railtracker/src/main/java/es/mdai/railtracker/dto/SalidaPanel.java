package es.mdai.railtracker.dto;

import es.mdai.railtracker.model.EstadoTren;
import java.time.LocalTime;

/**
 * Una línea de la pantalla de salidas de una estación: solo lo que ve el
 * pasajero en el andén. La rellena directamente la consulta JPQL con
 * {@code select new}, así que Hibernate no carga el resto de columnas del tren.
 */
public record SalidaPanel(LocalTime hora, String codigo, String destino, Integer via, int retrasoMinutos,
        EstadoTren estado) {
}
