package es.mdai.railtracker.controller;

import es.mdai.railtracker.model.EstadoTren;
import es.mdai.railtracker.model.Operador;
import es.mdai.railtracker.model.Tren;
import es.mdai.railtracker.service.CirculacionService;
import es.mdai.railtracker.service.OperadorService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.util.Optional;

/**
 * Vistas HTML de RailTracker (patrón MVC con Thymeleaf).
 *
 * <p>
 * Usa el mismo bean {@link CirculacionService} que la API REST: una única
 * lógica de negocio con dos presentaciones, JSON para programas y HTML para
 * personas.
 */
@Controller
public class TrenController {
    private static final int TRENES_POR_PAGINA = 5;

    private final CirculacionService circulacionService;
    private final OperadorService operadorService;
    private final String nombreApp;
    private final String red;

    public TrenController(CirculacionService circulacionService, OperadorService operadorService,
            @Value("${railtracker.nombre}") String nombreApp,
            @Value("${railtracker.red}") String red) {
        this.circulacionService = circulacionService;
        this.operadorService = operadorService;
        this.nombreApp = nombreApp;
        this.red = red;
    }

    /**
     * GET /trenes → primera página del panel de circulación
     * GET /trenes?estado=RETRASO_LEVE → panel filtrado por estado
     * GET /trenes?operador=Iryo&page=1 → filtrado por operador, segunda página
     *
     * <p>
     * La vista no admite {@code size} ni {@code sort} en la URL: el panel
     * siempre muestra {@link #TRENES_POR_PAGINA} trenes por hora de salida,
     * como una pantalla de estación. Usa Page porque muestra "Página X de Y",
     * y para eso hace falta el total.
     */
    @GetMapping("/trenes")
    public String listado(@RequestParam(required = false) EstadoTren estado,
            @RequestParam(required = false) String operador,
            @RequestParam(defaultValue = "0") int page, Model model) {
        // Una página negativa no tiene sentido: se muestra la primera.
        Pageable pageable = PageRequest.of(Math.max(page, 0), TRENES_POR_PAGINA, Sort.by("horaSalida"));
        Page<Tren> pagina = circulacionService.listar(estado, operador, pageable);
        anadirCabecera(model);
        model.addAttribute("estados", EstadoTren.values());
        model.addAttribute("conteos", circulacionService.contarPorEstado());
        // La barra de operadores se genera con los que hay en la base de datos.
        model.addAttribute("operadores", operadorService.listar());
        model.addAttribute("estado", estado);
        model.addAttribute("operador", operador == null || operador.isBlank() ? null : operador);
        model.addAttribute("pagina", pagina);
        model.addAttribute("trenes", pagina.getContent());
        model.addAttribute("margenPuntualidad", circulacionService.getMargenPuntualidad());
        model.addAttribute("umbralRetrasoGrave", circulacionService.getUmbralRetrasoGrave());
        return "trenes";
    }

    /** GET /trenes/{id} → ficha de un tren; 404 si no existe, igual que en la API. */
    @GetMapping("/trenes/{id}")
    public String detalle(@PathVariable Long id, Model model) {
        Tren tren = circulacionService.buscarPorId(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "No existe ningún tren con id " + id));
        anadirCabecera(model);
        model.addAttribute("tren", tren);
        return "tren";
    }

    /** GET /trenes/nuevo → formulario de alta vacío. */
    @GetMapping("/trenes/nuevo")
    public String formularioNuevo(Model model) {
        anadirFormulario(model, null);
        model.addAttribute("tren", new Tren());
        return "nuevo-tren";
    }

    /**
     * POST /trenes/nuevo → guarda el tren y redirige al listado
     * (Post/Redirect/Get): si el usuario pulsa F5 se recarga el listado y no se
     * reenvía el formulario, así que el tren no se duplica.
     *
     * <p>
     * El operador llega como {@code operadorId}, el valor del desplegable, y
     * no dentro del Tren: el formulario solo puede enviar su id, y el tren
     * necesita el operador real de la base de datos.
     *
     * <p>
     * Los atributos {@code required} del HTML los puede saltar cualquiera (por
     * ejemplo, enviando el POST con curl), así que lo imprescindible para que
     * el tren tenga sentido se comprueba también aquí. Si falla, se devuelve la
     * vista del formulario, con lo que el usuario ya había escrito, en vez de
     * redirigir.
     */
    @PostMapping("/trenes/nuevo")
    public String guardarNuevo(@ModelAttribute Tren tren, @RequestParam(required = false) Long operadorId,
            Model model, RedirectAttributes redirectAttributes) {
        Optional<Operador> operador = operadorId == null ? Optional.empty() : operadorService.buscarPorId(operadorId);
        if (operador.isEmpty() || tren.getHoraSalida() == null || tren.getDuracionMinutos() <= 0) {
            anadirFormulario(model, operadorId);
            model.addAttribute("error", "Elige un operador e indica la hora de salida y una duración mayor que cero.");
            return "nuevo-tren";
        }
        tren.setOperador(operador.get());
        Tren guardado = circulacionService.anadir(tren);
        redirectAttributes.addFlashAttribute("mensaje",
                "Tren " + guardado.getCodigo() + " dado de alta con el id " + guardado.getId() + ".");
        return "redirect:/trenes";
    }

    /** Datos del formulario de alta: cabecera, operadores del desplegable y el elegido. */
    private void anadirFormulario(Model model, Long operadorId) {
        anadirCabecera(model);
        model.addAttribute("operadores", operadorService.listar());
        model.addAttribute("operadorId", operadorId);
    }

    /** Datos comunes a todas las vistas (cabecera de la página). */
    private void anadirCabecera(Model model) {
        model.addAttribute("nombreApp", nombreApp);
        model.addAttribute("red", red);
    }
}
