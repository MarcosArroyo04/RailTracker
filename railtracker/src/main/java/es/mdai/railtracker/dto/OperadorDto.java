package es.mdai.railtracker.dto;

import es.mdai.railtracker.model.Operador;

/** Lo que la API REST devuelve de un operador. */
public record OperadorDto(Long id, String nombre, String razonSocial, String sede, String web) {

    public static OperadorDto de(Operador operador) {
        return new OperadorDto(operador.getId(), operador.getNombre(), operador.getRazonSocial(),
                operador.getSede(), operador.getWeb());
    }
}
