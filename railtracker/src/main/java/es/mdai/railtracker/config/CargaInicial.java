package es.mdai.railtracker.config;

import es.mdai.railtracker.model.Operador;
import es.mdai.railtracker.model.Tren;
import es.mdai.railtracker.service.CirculacionService;
import es.mdai.railtracker.service.OperadorService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import java.time.LocalTime;

/**
 * Carga los operadores y los trenes de ejemplo la primera vez que arranca la
 * aplicación.
 *
 * <p>
 * Es idempotente: como la base de datos vive en un fichero, en los siguientes
 * arranques los datos ya están ahí y no se vuelven a insertar (se duplicarían
 * en cada reinicio, y el nombre único de los operadores haría fallar el
 * arranque). Se hace en Java y no con data.sql para que cada alta pase por los
 * servicios, que son quienes asignan el estado de cada tren según los umbrales.
 */
@Component
public class CargaInicial implements CommandLineRunner {
    private static final Logger log = LoggerFactory.getLogger(CargaInicial.class);

    private final CirculacionService circulacionService;
    private final OperadorService operadorService;

    public CargaInicial(CirculacionService circulacionService, OperadorService operadorService) {
        this.circulacionService = circulacionService;
        this.operadorService = operadorService;
    }

    @Override
    public void run(String... args) {
        long existentes = circulacionService.contarTrenes();
        if (existentes > 0) {
            // Los umbrales pueden haber cambiado desde el arranque anterior.
            int reclasificados = circulacionService.reclasificarTodos();
            log.info("La base de datos ya tiene {} trenes: no se carga nada ({} reclasificados con los umbrales actuales)",
                    existentes, reclasificados);
            return;
        }
        cargarDatos();
        log.info("Carga inicial completada: {} operadores y {} trenes (puntual hasta {} min, retraso grave desde {} min)",
                operadorService.listar().size(), circulacionService.contarTrenes(),
                circulacionService.getMargenPuntualidad(), circulacionService.getUmbralRetrasoGrave());
    }

    /** Cada operador tiene al menos un tren. */
    private void cargarDatos() {
        Operador renfe = operadorService.anadir(new Operador("Renfe", "Renfe Viajeros S.M.E., S.A.", "Madrid",
                "https://www.renfe.com"));
        Operador iryo = operadorService.anadir(new Operador("Iryo", "Intermodalidad de Levante, S.A.", "Madrid",
                "https://iryo.eu"));
        Operador ouigo = operadorService.anadir(new Operador("Ouigo", "OUIGO España, S.A.U.", "Madrid",
                "https://www.ouigo.com"));
        Operador fgc = operadorService.anadir(new Operador("FGC", "Ferrocarrils de la Generalitat de Catalunya",
                "Barcelona", "https://www.fgc.cat"));

        circulacionService.anadir(new Tren(null, "AVE 03063", renfe, "AVE", "Madrid-Puerta de Atocha",
                "Sevilla-Santa Justa", LocalTime.of(8, 0), 155, 0, false, 3));
        circulacionService.anadir(new Tren(null, "Alvia 04150", renfe, "Alvia", "Madrid-Chamartín", "Gijón",
                LocalTime.of(9, 5), 330, 8, false, 12));
        circulacionService.anadir(new Tren(null, "Iryo 06271", iryo, "Alta Velocidad", "Madrid-Puerta de Atocha",
                "Barcelona-Sants", LocalTime.of(10, 30), 165, 22, false, 5));
        circulacionService.anadir(new Tren(null, "Ouigo 06481", ouigo, "Alta Velocidad", "Madrid-Chamartín",
                "Valencia-Joaquín Sorolla", LocalTime.of(11, 15), 115, -2, false, 17));
        circulacionService.anadir(new Tren(null, "Avlo 06103", renfe, "Avlo", "Barcelona-Sants",
                "Madrid-Puerta de Atocha", LocalTime.of(12, 0), 150, 12, true, 8));
        circulacionService.anadir(new Tren(null, "Cercanías C-3 23514", renfe, "Cercanías", "Aranjuez", "Madrid-Sol",
                LocalTime.of(7, 42), 48, 2, false, 1));
        circulacionService.anadir(new Tren(null, "MD 17602", renfe, "Media Distancia", "Mérida", "Sevilla-Santa Justa",
                LocalTime.of(13, 10), 225, 35, false, null)); // vía aún sin asignar
        circulacionService.anadir(new Tren(null, "Regional 17701", renfe, "Regional", "Cáceres", "Badajoz",
                LocalTime.of(14, 20), 95, 9, false, 2));
        circulacionService.anadir(new Tren(null, "Intercity 00191", renfe, "Intercity", "Badajoz",
                "Madrid-Puerta de Atocha", LocalTime.of(6, 30), 320, 18, false, 1));
        circulacionService.anadir(new Tren(null, "Euromed 01171", renfe, "Euromed", "Barcelona-Sants", "Alicante",
                LocalTime.of(15, 0), 280, 0, false, null)); // vía aún sin asignar
        circulacionService.anadir(new Tren(null, "FGC R5 51023", fgc, "Regional", "Barcelona-Plaça Espanya",
                "Manresa-Baixador", LocalTime.of(8, 15), 75, 4, false, 2));
    }
}
