package es.mdai.railtracker.service;

import es.mdai.railtracker.model.EstadoTren;
import es.mdai.railtracker.model.Tren;
import es.mdai.railtracker.repository.TrenRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.text.Normalizer;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Lógica de negocio sobre la circulación de trenes: clasificación por estado,
 * filtros y consultas.
 *
 * <p>
 * Los datos viven en la base de datos y se acceden a través de
 * {@link TrenRepository}; el servicio no guarda ningún estado propio. Los
 * controladores siguen hablando solo con esta clase, así que no han tenido que
 * cambiar al pasar de la lista en memoria a JPA.
 */
@Service
public class CirculacionService {
    private static final Logger log = LoggerFactory.getLogger(CirculacionService.class);

    private final TrenRepository trenRepository;

    /** Retraso máximo (min) con el que un tren sigue considerándose puntual. */
    private final int margenPuntualidad;
    /** A partir de este retraso (min) el retraso pasa a ser grave. */
    private final int umbralRetrasoGrave;

    public CirculacionService(TrenRepository trenRepository,
            @Value("${railtracker.retraso.margen-puntualidad:5}") int margenPuntualidad,
            @Value("${railtracker.retraso.umbral-grave:15}") int umbralRetrasoGrave) {
        this.trenRepository = trenRepository;
        this.margenPuntualidad = margenPuntualidad;
        this.umbralRetrasoGrave = umbralRetrasoGrave;
    }

    /** Todos los trenes o, si se indica un estado, solo los que están en él. */
    public List<Tren> listar(EstadoTren estado) {
        if (estado == null) {
            return trenRepository.findAll();
        }
        return trenRepository.findAll().stream()
                .filter(tren -> tren.getEstado() == estado)
                .toList();
    }

    public Optional<Tren> buscarPorId(Long id) {
        return trenRepository.findById(id);
    }

    /**
     * Trenes que salen de una estación o llegan a ella: el equivalente al panel
     * de salidas y llegadas. Se ignoran mayúsculas y tildes para que "caceres"
     * encuentre "Cáceres", que es como escribe la gente en un buscador.
     */
    public List<Tren> buscarPorEstacion(String estacion) {
        String buscado = normalizar(estacion);
        return trenRepository.findAll().stream()
                .filter(tren -> normalizar(tren.getOrigen()).contains(buscado)
                        || normalizar(tren.getDestino()).contains(buscado))
                .sorted(Comparator.comparing(Tren::getHoraSalida))
                .toList();
    }

    /** Trenes con al menos {@code minutos} de retraso, del más retrasado al menos. */
    public List<Tren> buscarRetrasados(int minutos) {
        return trenRepository.findAll().stream()
                .filter(tren -> tren.getRetrasoMinutos() >= minutos)
                .sorted(Comparator.comparingInt(Tren::getRetrasoMinutos).reversed())
                .toList();
    }

    public long contarTrenes() {
        return trenRepository.count();
    }

    public int getMargenPuntualidad() {
        return margenPuntualidad;
    }

    public int getUmbralRetrasoGrave() {
        return umbralRetrasoGrave;
    }

    /**
     * Regla de negocio del código de colores. Un tren detenido lo está aunque
     * aún no acumule retraso, por eso se comprueba primero.
     */
    private EstadoTren clasificar(Tren tren) {
        if (tren.isDetenido()) {
            return EstadoTren.DETENIDO;
        }
        if (tren.getRetrasoMinutos() <= margenPuntualidad) {
            return EstadoTren.PUNTUAL;
        }
        if (tren.getRetrasoMinutos() < umbralRetrasoGrave) {
            return EstadoTren.RETRASO_LEVE;
        }
        return EstadoTren.RETRASO_GRAVE;
    }

    /**
     * Da de alta un tren y lo devuelve con su id y su estado. El id lo genera
     * la base de datos: se descarta el que pudiera enviar el cliente, porque
     * con un id existente {@code save} sobrescribiría ese tren en lugar de
     * crear uno nuevo. El estado depende de los umbrales configurados, no de lo
     * que diga el formulario.
     */
    public Tren anadir(Tren tren) {
        tren.setId(null);
        tren.setEstado(clasificar(tren));
        Tren guardado = trenRepository.save(tren);
        log.info("Nuevo tren dado de alta: {}", guardado);
        return guardado;
    }

    /**
     * Vuelve a calcular el estado de todos los trenes guardados con los
     * umbrales actuales. El estado se guarda en la tabla, así que sin esto un
     * arranque con otro {@code railtracker.retraso.umbral-grave} seguiría
     * mostrando la clasificación del arranque anterior.
     *
     * <p>
     * Es transaccional para aprovechar el dirty checking: los trenes leídos
     * quedan gestionados y Hibernate lanza un UPDATE por cada uno que haya
     * cambiado al confirmar, sin llamar a {@code save}.
     *
     * @return número de trenes cuyo estado ha cambiado
     */
    @Transactional
    public int reclasificarTodos() {
        int cambiados = 0;
        for (Tren tren : trenRepository.findAll()) {
            EstadoTren nuevo = clasificar(tren);
            if (tren.getEstado() != nuevo) {
                tren.setEstado(nuevo);
                cambiados++;
            }
        }
        return cambiados;
    }

    /** Quita tildes y pasa a minúsculas para comparar textos como lo haría una persona. */
    private static String normalizar(String texto) {
        return Normalizer.normalize(texto, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase();
    }
}
