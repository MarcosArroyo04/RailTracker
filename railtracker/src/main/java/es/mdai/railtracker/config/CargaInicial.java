package es.mdai.railtracker.config;

import es.mdai.railtracker.model.Tren;
import es.mdai.railtracker.service.CirculacionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import java.time.LocalTime;

/**
 * Carga los trenes de ejemplo la primera vez que arranca la aplicación.
 *
 * <p>
 * Es idempotente: como la base de datos vive en un fichero, en los siguientes
 * arranques los trenes ya están ahí y no se vuelven a insertar (se duplicarían
 * en cada reinicio). Se hace en Java y no con data.sql para que cada alta pase
 * por el servicio, que es quien asigna el estado según los umbrales.
 */
@Component
public class CargaInicial implements CommandLineRunner {
    private static final Logger log = LoggerFactory.getLogger(CargaInicial.class);

    private final CirculacionService circulacionService;

    public CargaInicial(CirculacionService circulacionService) {
        this.circulacionService = circulacionService;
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
        cargarTrenes();
        log.info("Carga inicial completada: {} trenes (puntual hasta {} min, retraso grave desde {} min)",
                circulacionService.contarTrenes(), circulacionService.getMargenPuntualidad(),
                circulacionService.getUmbralRetrasoGrave());
    }

    private void cargarTrenes() {
        circulacionService.anadir(new Tren(null, "AVE 03063", "Renfe", "AVE", "Madrid-Puerta de Atocha", "Sevilla-Santa Justa",
                LocalTime.of(8, 0), 155, 0, false, 3));
        circulacionService.anadir(new Tren(null, "Alvia 04150", "Renfe", "Alvia", "Madrid-Chamartín", "Gijón",
                LocalTime.of(9, 5), 330, 8, false, 12));
        circulacionService.anadir(new Tren(null, "Iryo 06271", "Iryo", "Alta Velocidad", "Madrid-Puerta de Atocha", "Barcelona-Sants",
                LocalTime.of(10, 30), 165, 22, false, 5));
        circulacionService.anadir(new Tren(null, "Ouigo 06481", "Ouigo", "Alta Velocidad", "Madrid-Chamartín", "Valencia-Joaquín Sorolla",
                LocalTime.of(11, 15), 115, -2, false, 17));
        circulacionService.anadir(new Tren(null, "Avlo 06103", "Renfe", "Avlo", "Barcelona-Sants", "Madrid-Puerta de Atocha",
                LocalTime.of(12, 0), 150, 12, true, 8));
        circulacionService.anadir(new Tren(null, "Cercanías C-3 23514", "Renfe", "Cercanías", "Aranjuez", "Madrid-Sol",
                LocalTime.of(7, 42), 48, 2, false, 1));
        circulacionService.anadir(new Tren(null, "MD 17602", "Renfe", "Media Distancia", "Mérida", "Sevilla-Santa Justa",
                LocalTime.of(13, 10), 225, 35, false, null)); // vía aún sin asignar
        circulacionService.anadir(new Tren(null, "Regional 17701", "Renfe", "Regional", "Cáceres", "Badajoz",
                LocalTime.of(14, 20), 95, 9, false, 2));
        circulacionService.anadir(new Tren(null, "Intercity 00191", "Renfe", "Intercity", "Badajoz", "Madrid-Puerta de Atocha",
                LocalTime.of(6, 30), 320, 18, false, 1));
        circulacionService.anadir(new Tren(null, "Euromed 01171", "Renfe", "Euromed", "Barcelona-Sants", "Alicante",
                LocalTime.of(15, 0), 280, 0, false, null)); // vía aún sin asignar
    }
}
