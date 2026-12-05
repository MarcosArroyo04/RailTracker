package es.mdai.railtracker.controller;

import es.mdai.railtracker.model.EstadoTren;
import es.mdai.railtracker.model.Tren;
import es.mdai.railtracker.service.CirculacionService;
import org.springframework.beans.factory.annotation.Value;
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
    private final CirculacionService circulacionService;
    private final String nombreApp;
    private final String red;

    public TrenController(CirculacionService circulacionService,
            @Value("${railtracker.nombre}") String nombreApp,
            @Value("${railtracker.red}") String red) {
        this.circulacionService = circulacionService;
        this.nombreApp = nombreApp;
        this.red = red;
    }

    /**
     * GET /trenes → panel con toda la circulación
     * GET /trenes?estado=RETRASO_LEVE → panel filtrado por estado
     */
    @GetMapping("/trenes")
    public String listado(@RequestParam(required = false) EstadoTren estado, Model model) {
        anadirCabecera(model);
        model.addAttribute("estados", EstadoTren.values());
        model.addAttribute("conteos", circulacionService.contarPorEstado());
        model.addAttribute("estado", estado);
        model.addAttribute("trenes", circulacionService.listar(estado));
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
        anadirCabecera(model);
        model.addAttribute("tren", new Tren());
        return "nuevo-tren";
    }

    /**
     * POST /trenes/nuevo → guarda el tren y redirige al listado
     * (Post/Redirect/Get): si el usuario pulsa F5 se recarga el listado y no se
     * reenvía el formulario, así que el tren no se duplica.
     *
     * <p>
     * Los atributos {@code required} del HTML los puede saltar cualquiera (por
     * ejemplo, enviando el POST con curl), así que lo imprescindible para que
     * el tren tenga sentido se comprueba también aquí. Si falla, se devuelve la
     * vista del formulario, con lo que el usuario ya había escrito, en vez de
     * redirigir.
     */
    @PostMapping("/trenes/nuevo")
    public String guardarNuevo(@ModelAttribute Tren tren, Model model, RedirectAttributes redirectAttributes) {
        if (tren.getHoraSalida() == null || tren.getDuracionMinutos() <= 0) {
            anadirCabecera(model);
            model.addAttribute("error", "Indica la hora de salida y una duración mayor que cero.");
            return "nuevo-tren";
        }
        Tren guardado = circulacionService.anadir(tren);
        redirectAttributes.addFlashAttribute("mensaje",
                "Tren " + guardado.getCodigo() + " dado de alta con el id " + guardado.getId() + ".");
        return "redirect:/trenes";
    }

    /** Datos comunes a todas las vistas (cabecera de la página). */
    private void anadirCabecera(Model model) {
        model.addAttribute("nombreApp", nombreApp);
        model.addAttribute("red", red);
    }
}
