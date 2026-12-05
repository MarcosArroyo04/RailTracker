package es.mdai.railtracker.controller;

import es.mdai.railtracker.dto.SalidaPanel;
import es.mdai.railtracker.model.EstadoTren;
import es.mdai.railtracker.model.Tren;
import es.mdai.railtracker.service.CirculacionService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;

/**
 * API REST de RailTracker: expone la circulación de trenes en JSON para otros
 * programas (una app móvil, un panel de estación...).
 *
 * <p>
 * Solo traduce entre HTTP y Java; toda la lógica está en
 * {@link CirculacionService}. Los errores de conversión (un id que no es un
 * número o un estado que no existe) los convierte Spring en un 400 sin que
 * tengamos que programarlo.
 */
@RestController
@RequestMapping("/api/trenes")
public class TrenRestController {
    private final CirculacionService circulacionService;

    /** Inyección por constructor: Spring nos entrega el único bean del servicio. */
    public TrenRestController(CirculacionService circulacionService) {
        this.circulacionService = circulacionService;
    }

    /**
     * GET /api/trenes → todos los trenes
     * GET /api/trenes?estado=RETRASO_GRAVE → solo los que están en ese estado
     */
    @GetMapping
    public List<Tren> listar(@RequestParam(required = false) EstadoTren estado) {
        return circulacionService.listar(estado);
    }

    /** GET /api/trenes/{id} → un tren, o 404 si no existe (nunca un 200 vacío). */
    @GetMapping("/{id}")
    public Tren obtener(@PathVariable Long id) {
        return circulacionService.buscarPorId(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "No existe ningún tren con id " + id));
    }

    /**
     * GET /api/trenes/estacion?nombre=Madrid → salidas y llegadas de una estación.
     * Las rutas literales tienen prioridad sobre "/{id}", así que "estacion" no
     * se intenta convertir en un id.
     */
    @GetMapping("/estacion")
    public List<Tren> porEstacion(@RequestParam String nombre) {
        return circulacionService.buscarPorEstacion(nombre);
    }

    /**
     * GET /api/trenes/retrasados → trenes con 10 min o más de retraso
     * GET /api/trenes/retrasados?minutos=30 → con 30 min o más
     */
    @GetMapping("/retrasados")
    public List<Tren> retrasados(@RequestParam(defaultValue = "10") int minutos) {
        return circulacionService.buscarRetrasados(minutos);
    }

    /**
     * GET /api/trenes/retraso-relativo → trenes cuyo retraso es al menos el 10 %
     * de la duración del trayecto
     * GET /api/trenes/retraso-relativo?porcentaje=20 → al menos el 20 %
     */
    @GetMapping("/retraso-relativo")
    public List<Tren> retrasoRelativo(@RequestParam(defaultValue = "10") int porcentaje) {
        return circulacionService.buscarConRetrasoRelativo(porcentaje);
    }

    /** GET /api/trenes/salidas?estacion=Madrid → pantalla de salidas de una estación. */
    @GetMapping("/salidas")
    public List<SalidaPanel> salidas(@RequestParam String estacion) {
        return circulacionService.panelSalidas(estacion);
    }
}
