package es.mdai.railtracker.dto;

/** Respuesta de una incidencia aplicada: cuántos trenes han acumulado el retraso. */
public record IncidenciaAplicada(String estacion, int minutos, int trenesModificados) {
}
