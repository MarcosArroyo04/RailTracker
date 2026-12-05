package es.mdai.railtracker.dto;

import es.mdai.railtracker.model.EstadoTren;
import es.mdai.railtracker.model.Tren;
import java.time.LocalTime;

/**
 * Lo que la API REST devuelve de un tren. Se usa un record en lugar de la
 * entidad para que el JSON no dependa del mapeo JPA: del operador solo viajan
 * su id y su nombre, y nunca aparecen el proxy perezoso de Hibernate
 * ("hibernateLazyInitializer") ni el resto de sus columnas.
 */
public record TrenDto(
        Long id,
        String codigo,
        Long operadorId,
        String operador,
        String tipo,
        String origen,
        String destino,
        LocalTime horaSalida,
        int duracionMinutos,
        int retrasoMinutos,
        boolean detenido,
        Integer via,
        EstadoTren estado,
        LocalTime horaLlegadaProgramada,
        LocalTime horaLlegadaEstimada) {

    /**
     * Copia los datos del tren. El operador debe venir cargado (los métodos del
     * repositorio lo traen con @EntityGraph o JOIN FETCH).
     */
    public static TrenDto de(Tren tren) {
        return new TrenDto(tren.getId(), tren.getCodigo(), tren.getOperador().getId(),
                tren.getOperador().getNombre(), tren.getTipo(), tren.getOrigen(), tren.getDestino(),
                tren.getHoraSalida(), tren.getDuracionMinutos(), tren.getRetrasoMinutos(), tren.isDetenido(),
                tren.getVia(), tren.getEstado(), tren.getHoraLlegadaProgramada(), tren.getHoraLlegadaEstimada());
    }
}
