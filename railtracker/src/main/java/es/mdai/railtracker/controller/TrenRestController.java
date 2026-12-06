package es.mdai.railtracker.controller;

import es.mdai.railtracker.dto.IncidenciaAplicada;
import es.mdai.railtracker.dto.SalidaPanel;
import es.mdai.railtracker.dto.TrenDto;
import es.mdai.railtracker.model.EstadoTren;
import es.mdai.railtracker.model.Tren;
import es.mdai.railtracker.service.CirculacionService;
import es.mdai.railtracker.service.RetrasoExcesivoException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.util.Set;

/**
 * API REST de RailTracker: expone la circulación de trenes en JSON para otros
 * programas (una app móvil, un panel de estación...).
 *
 * <p>
 * Solo traduce entre HTTP y Java; toda la lógica está en
 * {@link CirculacionService}. Devuelve {@link TrenDto} en lugar de entidades
 * para que el JSON no arrastre el proxy perezoso del operador. Los errores de
 * conversión (un id que no es un número o un estado que no existe) los
 * convierte Spring en un 400 sin que tengamos que programarlo.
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
     * Campos por los que se puede ordenar. Spring pasa {@code sort} tal cual a
     * la consulta: un campo inexistente acabaría en una excepción de Spring
     * Data (un 500), y uno existente pero no pensado para ordenar expondría
     * detalles del modelo. Con una lista cerrada, cualquier otro es un 400.
     */
    private static final Set<String> CAMPOS_ORDENABLES = Set.of(
            "horaSalida", "codigo", "origen", "destino", "duracionMinutos", "retrasoMinutos");

    /**
     * GET /api/trenes → primera página, 5 trenes por hora de salida
     * GET /api/trenes?page=1&size=3&sort=retrasoMinutos,desc → otra página y otro orden
     * GET /api/trenes?estado=RETRASO_GRAVE&operador=Renfe → filtros, combinables con la paginación
     *
     * <p>
     * Devuelve un Page (y no un Slice) porque el cliente necesita el total de
     * elementos y de páginas para construir su paginador.
     */
    @GetMapping
    public Page<TrenDto> listar(@RequestParam(required = false) EstadoTren estado,
            @RequestParam(required = false) String operador,
            @PageableDefault(size = 5, sort = "horaSalida") Pageable pageable) {
        validarOrden(pageable.getSort());
        return circulacionService.listar(estado, operador, pageable).map(TrenDto::de);
    }

    /** GET /api/trenes/{id} → un tren, o 404 si no existe (nunca un 200 vacío). */
    @GetMapping("/{id}")
    public TrenDto obtener(@PathVariable Long id) {
        return circulacionService.buscarPorId(id)
                .map(TrenDto::de)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "No existe ningún tren con id " + id));
    }

    /**
     * GET /api/trenes/estacion?nombre=Madrid → salidas y llegadas de una estación.
     * Las rutas literales tienen prioridad sobre "/{id}", así que "estacion" no
     * se intenta convertir en un id.
     */
    @GetMapping("/estacion")
    public List<TrenDto> porEstacion(@RequestParam String nombre) {
        return aDto(circulacionService.buscarPorEstacion(nombre));
    }

    /**
     * GET /api/trenes/retrasados → trenes con 10 min o más de retraso
     * GET /api/trenes/retrasados?minutos=30 → con 30 min o más
     */
    @GetMapping("/retrasados")
    public List<TrenDto> retrasados(@RequestParam(defaultValue = "10") int minutos) {
        return aDto(circulacionService.buscarRetrasados(minutos));
    }

    /**
     * GET /api/trenes/retraso-relativo → trenes cuyo retraso es al menos el 10 %
     * de la duración del trayecto
     * GET /api/trenes/retraso-relativo?porcentaje=5 → al menos el 5 %
     */
    @GetMapping("/retraso-relativo")
    public List<TrenDto> retrasoRelativo(@RequestParam(defaultValue = "10") int porcentaje) {
        return aDto(circulacionService.buscarConRetrasoRelativo(porcentaje));
    }

    /** GET /api/trenes/salidas?estacion=Madrid → pantalla de salidas de una estación. */
    @GetMapping("/salidas")
    public List<SalidaPanel> salidas(@RequestParam String estacion) {
        return circulacionService.panelSalidas(estacion);
    }

    /**
     * POST /api/trenes/incidencia?estacion=Badajoz&minutos=20 → todos los trenes
     * que salen o llegan a esa estación acumulan 20 min más de retraso.
     * 200 con el número de trenes modificados; 409 si alguno superaría el
     * retraso máximo, y entonces no se modifica ninguno.
     */
    @PostMapping("/incidencia")
    public IncidenciaAplicada incidencia(@RequestParam String estacion, @RequestParam int minutos) {
        if (minutos <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Los minutos de retraso deben ser positivos");
        }
        try {
            int modificados = circulacionService.aplicarIncidencia(estacion, minutos);
            return new IncidenciaAplicada(estacion, minutos, modificados);
        } catch (RetrasoExcesivoException e) {
            // La regla de negocio se ha incumplido: el servicio ya ha deshecho la transacción.
            throw new ResponseStatusException(HttpStatus.CONFLICT, e.getMessage());
        }
    }

    private static void validarOrden(Sort sort) {
        for (Sort.Order orden : sort) {
            if (!CAMPOS_ORDENABLES.contains(orden.getProperty())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "No se puede ordenar por '" + orden.getProperty() + "'. Campos permitidos: "
                                + CAMPOS_ORDENABLES);
            }
        }
    }

    /** Convierte a DTO; los trenes ya traen su operador cargado desde el repositorio. */
    static List<TrenDto> aDto(List<Tren> trenes) {
        return trenes.stream().map(TrenDto::de).toList();
    }
}
