package es.mdai.railtracker.model;

/**
 * Estado de circulación de un tren. Es la base del código de colores de la
 * aplicación (a tiempo, retraso leve, retraso grave, detenido).
 *
 * <p>
 * Usamos un enum en lugar de un String para que solo existan estos cuatro
 * valores: si alguien pide {@code ?estado=VOLANDO}, Spring no puede
 * convertirlo y responde 400 sin que tengamos que validarlo a mano.
 */
public enum EstadoTren {
    PUNTUAL("Puntual"),
    RETRASO_LEVE("Retraso leve"),
    RETRASO_GRAVE("Retraso grave"),
    DETENIDO("Detenido");

    /** Texto legible para las vistas; en el JSON se sigue usando el nombre del enum. */
    private final String etiqueta;

    EstadoTren(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
