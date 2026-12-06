package es.mdai.railtracker.service;

import es.mdai.railtracker.model.Tren;

/**
 * Una incidencia dejaría algún tren por encima del retraso máximo permitido.
 *
 * <p>
 * Es no comprobada (extiende RuntimeException) a propósito: por defecto,
 * {@code @Transactional} solo deshace la transacción ante excepciones no
 * comprobadas. Con una excepción comprobada se confirmarían los cambios hechos
 * hasta ese momento.
 */
public class RetrasoExcesivoException extends RuntimeException {

    public RetrasoExcesivoException(Tren tren, int retrasoMaximo) {
        super("El tren " + tren.getCodigo() + " acumularía " + tren.getRetrasoMinutos()
                + " min de retraso (máximo " + retrasoMaximo + "): la incidencia no se aplica a ningún tren");
    }
}
