package es.mdai.railtracker.service;

import es.mdai.railtracker.model.EstadoTren;
import es.mdai.railtracker.model.Tren;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import java.text.Normalizer;
import java.time.LocalTime;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Lógica de negocio sobre la circulación de trenes: clasificación por estado,
 * filtros y consultas.
 *
 * <p>
 * Los controladores REST y web comparten esta misma instancia (singleton), y
 * cada petición HTTP se atiende en un hilo distinto. Por eso los datos en
 * memoria se guardan en colecciones seguras ante accesos concurrentes.
 * En la entrega 2 esta lista se sustituirá por un repositorio JPA, y solo
 * cambiará esta clase.
 */
@Service
public class CirculacionService {
    private static final Logger log = LoggerFactory.getLogger(CirculacionService.class);

    private final List<Tren> trenes = new CopyOnWriteArrayList<>();
    /** Genera ids únicos sin necesidad de sincronizar; en la entrega 2 lo hará la base de datos. */
    private final AtomicLong secuenciaId = new AtomicLong();

    /** Retraso máximo (min) con el que un tren sigue considerándose puntual. */
    private final int margenPuntualidad;
    /** A partir de este retraso (min) el retraso pasa a ser grave. */
    private final int umbralRetrasoGrave;

    /**
     * Los umbrales se reciben en el constructor (y no con {@code @Value} sobre
     * los atributos) porque se usan aquí mismo para clasificar los trenes de
     * ejemplo: los atributos anotados aún no tendrían valor en este punto.
     */
    public CirculacionService(@Value("${railtracker.retraso.margen-puntualidad:5}") int margenPuntualidad,
            @Value("${railtracker.retraso.umbral-grave:15}") int umbralRetrasoGrave) {
        this.margenPuntualidad = margenPuntualidad;
        this.umbralRetrasoGrave = umbralRetrasoGrave;
        cargarDatosDeEjemplo();
        log.info("CirculacionService listo con {} trenes (puntual hasta {} min, retraso grave desde {} min)",
                trenes.size(), margenPuntualidad, umbralRetrasoGrave);
    }

    /** Todos los trenes o, si se indica un estado, solo los que están en él. */
    public List<Tren> listar(EstadoTren estado) {
        if (estado == null) {
            return List.copyOf(trenes);
        }
        return trenes.stream()
                .filter(tren -> tren.getEstado() == estado)
                .toList();
    }

    public Optional<Tren> buscarPorId(Long id) {
        return trenes.stream()
                .filter(tren -> tren.getId().equals(id))
                .findFirst();
    }

    /**
     * Trenes que salen de una estación o llegan a ella: el equivalente al panel
     * de salidas y llegadas. Se ignoran mayúsculas y tildes para que "caceres"
     * encuentre "Cáceres", que es como escribe la gente en un buscador.
     */
    public List<Tren> buscarPorEstacion(String estacion) {
        String buscado = normalizar(estacion);
        return trenes.stream()
                .filter(tren -> normalizar(tren.getOrigen()).contains(buscado)
                        || normalizar(tren.getDestino()).contains(buscado))
                .sorted(Comparator.comparing(Tren::getHoraSalida))
                .toList();
    }

    /** Trenes con al menos {@code minutos} de retraso, del más retrasado al menos. */
    public List<Tren> buscarRetrasados(int minutos) {
        return trenes.stream()
                .filter(tren -> tren.getRetrasoMinutos() >= minutos)
                .sorted(Comparator.comparingInt(Tren::getRetrasoMinutos).reversed())
                .toList();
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
     * Da de alta un tren y lo devuelve con su id y su estado. Ambos los decide
     * el servidor aunque el cliente los envíe: el id debe ser único y el estado
     * depende de los umbrales configurados, no de lo que diga el formulario.
     */
    public Tren anadir(Tren tren) {
        tren.setId(secuenciaId.incrementAndGet());
        tren.setEstado(clasificar(tren));
        trenes.add(tren);
        log.info("Nuevo tren dado de alta: {}", tren);
        return tren;
    }

    /** Quita tildes y pasa a minúsculas para comparar textos como lo haría una persona. */
    private static String normalizar(String texto) {
        return Normalizer.normalize(texto, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase();
    }

    private void cargarDatosDeEjemplo() {
        anadir(new Tren(null, "AVE 03063", "Renfe", "AVE", "Madrid-Puerta de Atocha", "Sevilla-Santa Justa",
                LocalTime.of(8, 0), 155, 0, false, 3));
        anadir(new Tren(null, "Alvia 04150", "Renfe", "Alvia", "Madrid-Chamartín", "Gijón",
                LocalTime.of(9, 5), 330, 8, false, 12));
        anadir(new Tren(null, "Iryo 06271", "Iryo", "Alta Velocidad", "Madrid-Puerta de Atocha", "Barcelona-Sants",
                LocalTime.of(10, 30), 165, 22, false, 5));
        anadir(new Tren(null, "Ouigo 06481", "Ouigo", "Alta Velocidad", "Madrid-Chamartín", "Valencia-Joaquín Sorolla",
                LocalTime.of(11, 15), 115, -2, false, 17));
        anadir(new Tren(null, "Avlo 06103", "Renfe", "Avlo", "Barcelona-Sants", "Madrid-Puerta de Atocha",
                LocalTime.of(12, 0), 150, 12, true, 8));
        anadir(new Tren(null, "Cercanías C-3 23514", "Renfe", "Cercanías", "Aranjuez", "Madrid-Sol",
                LocalTime.of(7, 42), 48, 2, false, 1));
        anadir(new Tren(null, "MD 17602", "Renfe", "Media Distancia", "Mérida", "Sevilla-Santa Justa",
                LocalTime.of(13, 10), 225, 35, false, null)); // vía aún sin asignar
        anadir(new Tren(null, "Regional 17701", "Renfe", "Regional", "Cáceres", "Badajoz",
                LocalTime.of(14, 20), 95, 9, false, 2));
        anadir(new Tren(null, "Intercity 00191", "Renfe", "Intercity", "Badajoz", "Madrid-Puerta de Atocha",
                LocalTime.of(6, 30), 320, 18, false, 1));
        anadir(new Tren(null, "Euromed 01171", "Renfe", "Euromed", "Barcelona-Sants", "Alicante",
                LocalTime.of(15, 0), 280, 0, false, null)); // vía aún sin asignar
    }
}
