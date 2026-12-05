package es.mdai.railtracker.controller;

import es.mdai.railtracker.dto.OperadorDto;
import es.mdai.railtracker.dto.TrenDto;
import es.mdai.railtracker.service.CirculacionService;
import es.mdai.railtracker.service.OperadorService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;

/** API REST de los operadores ferroviarios y de los trenes de cada uno. */
@RestController
@RequestMapping("/api/operadores")
public class OperadorRestController {
    private final OperadorService operadorService;
    private final CirculacionService circulacionService;

    public OperadorRestController(OperadorService operadorService, CirculacionService circulacionService) {
        this.operadorService = operadorService;
        this.circulacionService = circulacionService;
    }

    /** GET /api/operadores → todos los operadores, por orden alfabético. */
    @GetMapping
    public List<OperadorDto> listar() {
        return operadorService.listar().stream().map(OperadorDto::de).toList();
    }

    /** GET /api/operadores/{id} → un operador, o 404 si no existe. */
    @GetMapping("/{id}")
    public OperadorDto obtener(@PathVariable Long id) {
        return operadorService.buscarPorId(id)
                .map(OperadorDto::de)
                .orElseThrow(() -> noExiste(id));
    }

    /**
     * GET /api/operadores/{id}/trenes → trenes del operador por hora de salida.
     * Un operador inexistente es un 404, no una lista vacía: la lista vacía
     * significaría "existe, pero hoy no tiene trenes".
     */
    @GetMapping("/{id}/trenes")
    public List<TrenDto> trenes(@PathVariable Long id) {
        if (!operadorService.existe(id)) {
            throw noExiste(id);
        }
        return TrenRestController.aDto(circulacionService.trenesDeOperador(id));
    }

    private static ResponseStatusException noExiste(Long id) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "No existe ningún operador con id " + id);
    }
}
