package es.mdai.railtracker.service;

import es.mdai.railtracker.dto.SalidaPanel;
import es.mdai.railtracker.model.EstadoTren;
import es.mdai.railtracker.model.Tren;
import es.mdai.railtracker.repository.TrenRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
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
 *
 * <p>
 * Transacciones: por defecto todos los métodos son de solo lectura
 * ({@code readOnly = true} en la clase), así que Hibernate no revisa cambios
 * ni hace flush al terminar. Los que escriben lo declaran con
 * {@code @Transactional}, que sustituye al de la clase. Se llaman siempre
 * desde otro bean (controladores, carga inicial): una llamada interna con
 * {@code this} no pasaría por el proxy de Spring y no abriría la transacción.
 */
@Service
@Transactional(readOnly = true)
public class CirculacionService {
    private static final Logger log = LoggerFactory.getLogger(CirculacionService.class);

    private final TrenRepository trenRepository;

    /** Retraso máximo (min) con el que un tren sigue considerándose puntual. */
    private final int margenPuntualidad;
    /** A partir de este retraso (min) el retraso pasa a ser grave. */
    private final int umbralRetrasoGrave;
    /**
     * Retraso máximo (min) que admite una incidencia: por encima, el tren no
     * se retrasa sino que se cancela o se sustituye, y eso es otra operación.
     */
    private final int retrasoMaximo;

    public CirculacionService(TrenRepository trenRepository,
            @Value("${railtracker.retraso.margen-puntualidad:5}") int margenPuntualidad,
            @Value("${railtracker.retraso.umbral-grave:15}") int umbralRetrasoGrave,
            @Value("${railtracker.retraso.maximo:90}") int retrasoMaximo) {
        this.trenRepository = trenRepository;
        this.margenPuntualidad = margenPuntualidad;
        this.umbralRetrasoGrave = umbralRetrasoGrave;
        this.retrasoMaximo = retrasoMaximo;
    }

    /**
     * Una página de trenes filtrados por estado y por nombre de operador;
     * cualquiera de los dos puede faltar. Un operador vacío ("?operador=")
     * cuenta como ausente. El filtro, el orden y el corte de la página los
     * hace la base de datos (WHERE, ORDER BY y LIMIT/OFFSET).
     */
    public Page<Tren> listar(EstadoTren estado, String operador, Pageable pageable) {
        boolean porOperador = operador != null && !operador.isBlank();
        if (estado != null && porOperador) {
            return trenRepository.findByEstadoAndOperadorNombre(estado, operador, pageable);
        }
        if (estado != null) {
            return trenRepository.findByEstado(estado, pageable);
        }
        if (porOperador) {
            return trenRepository.findByOperadorNombre(operador, pageable);
        }
        return trenRepository.findAll(pageable);
    }

    /** Trenes de un operador por hora de salida (el operador debe existir: lo comprueba quien llama). */
    public List<Tren> trenesDeOperador(Long operadorId) {
        return trenRepository.findByOperadorIdOrderByHoraSalidaAsc(operadorId);
    }

    public Optional<Tren> buscarPorId(Long id) {
        return trenRepository.findById(id);
    }

    /**
     * Trenes que salen de una estación o llegan a ella, por hora de salida: el
     * equivalente al panel de salidas y llegadas. No distingue mayúsculas,
     * pero sí tildes: el filtro lo hace la base de datos con LIKE, y H2 no
     * tiene una función estándar para quitarlas.
     */
    public List<Tren> buscarPorEstacion(String estacion) {
        return trenRepository.findByOrigenContainingIgnoreCaseOrDestinoContainingIgnoreCaseOrderByHoraSalidaAsc(
                estacion, estacion);
    }

    /** Trenes con al menos {@code minutos} de retraso, del más retrasado al menos. */
    public List<Tren> buscarRetrasados(int minutos) {
        return trenRepository.findByRetrasoMinutosGreaterThanEqualOrderByRetrasoMinutosDesc(minutos);
    }

    /** Trenes cuyo retraso es al menos {@code porcentaje} % de la duración del trayecto. */
    public List<Tren> buscarConRetrasoRelativo(int porcentaje) {
        return trenRepository.buscarConRetrasoRelativo(porcentaje);
    }

    /** Pantalla de salidas de una estación (solo las columnas que se muestran). */
    public List<SalidaPanel> panelSalidas(String estacion) {
        return trenRepository.buscarSalidasDesde(estacion);
    }

    /**
     * Número de trenes en cada estado, para la barra de filtros. Un COUNT por
     * estado: son cuatro consultas pequeñas en lugar de traer todos los trenes
     * para contarlos en Java.
     */
    public Map<EstadoTren, Long> contarPorEstado() {
        Map<EstadoTren, Long> conteos = new EnumMap<>(EstadoTren.class);
        for (EstadoTren estado : EstadoTren.values()) {
            conteos.put(estado, trenRepository.countByEstado(estado));
        }
        return conteos;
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
    @Transactional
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

    /**
     * Registra una incidencia en una estación (una avería, obras, un
     * temporal...): todos los trenes que salen de ella o llegan a ella acumulan
     * {@code minutos} más de retraso y se reclasifican.
     *
     * <p>
     * Es una operación «todo o nada»: si algún tren superase el retraso máximo
     * configurado, ese tren no debería retrasarse sino cancelarse, así que la
     * incidencia no se aplica a ninguno. Se lanza
     * {@link RetrasoExcesivoException} (no comprobada) y Spring deshace la
     * transacción completa, incluidos los trenes que ya se habían modificado
     * en este mismo bucle. Sin la transacción, los primeros trenes quedarían
     * retrasados y los demás no, y el panel mostraría una incidencia a medias.
     *
     * <p>
     * No hay ningún {@code save}: los trenes leídos dentro de la transacción
     * están gestionados, y al confirmar Hibernate lanza un UPDATE por cada uno
     * que haya cambiado (dirty checking).
     *
     * @return número de trenes modificados
     * @throws RetrasoExcesivoException si algún tren superaría el retraso máximo
     */
    @Transactional
    public int aplicarIncidencia(String estacion, int minutos) {
        List<Tren> afectados = trenRepository
                .findByOrigenContainingIgnoreCaseOrDestinoContainingIgnoreCaseOrderByHoraSalidaAsc(estacion, estacion);
        for (Tren tren : afectados) {
            tren.setRetrasoMinutos(tren.getRetrasoMinutos() + minutos);
            tren.setEstado(clasificar(tren));
            if (tren.getRetrasoMinutos() > retrasoMaximo) {
                throw new RetrasoExcesivoException(tren, retrasoMaximo);
            }
        }
        log.info("Incidencia en '{}': {} trenes acumulan {} min más de retraso", estacion, afectados.size(), minutos);
        return afectados.size();
    }
}
