package es.mdai.railtracker.model;

import java.time.LocalTime;

/**
 * Un tren en circulación dentro de la red ferroviaria: la entidad principal de
 * RailTracker.
 *
 * <p>
 * Es un POJO sin ninguna anotación de Spring: el modelo describe el dominio
 * ferroviario y no debe depender de la tecnología web. Jackson (JSON) y
 * Thymeleaf (vistas) leen sus datos a través de los getters.
 */
public class Tren {
    private Long id;
    private String codigo; // número comercial, p. ej. "AVE 03063"
    private String operador; // "Renfe", "Iryo", "Ouigo"...
    private String tipo; // "AVE", "Alvia", "Media Distancia", "Cercanías"...
    private String origen;
    private String destino;
    private LocalTime horaSalida; // hora de salida según el horario oficial
    private int duracionMinutos; // duración programada del trayecto
    private int retrasoMinutos; // negativo si el tren va adelantado
    private boolean detenido; // parado en plena vía por una incidencia

    /*
     * El estado no se pasa en el constructor: lo decide el servicio aplicando
     * los umbrales de retraso configurados en application.properties. El POJO
     * no puede leer la configuración, y así la regla de negocio queda en un
     * único sitio.
     */
    private EstadoTren estado;

    /** Necesario para que Jackson y Spring puedan crear el objeto vacío y rellenarlo. */
    public Tren() {
    }

    public Tren(Long id, String codigo, String operador, String tipo, String origen, String destino,
            LocalTime horaSalida, int duracionMinutos, int retrasoMinutos, boolean detenido) {
        this.id = id;
        this.codigo = codigo;
        this.operador = operador;
        this.tipo = tipo;
        this.origen = origen;
        this.destino = destino;
        this.horaSalida = horaSalida;
        this.duracionMinutos = duracionMinutos;
        this.retrasoMinutos = retrasoMinutos;
        this.detenido = detenido;
    }

    // -------------------------------------------------------------------------
    // Valores calculados: no son atributos, pero Jackson los incluye en el JSON
    // porque tienen getter ("horaLlegadaProgramada", "horaLlegadaEstimada").
    // -------------------------------------------------------------------------

    /** Hora de llegada según el horario oficial. */
    public LocalTime getHoraLlegadaProgramada() {
        return horaSalida.plusMinutes(duracionMinutos);
    }

    /** Hora estimada de llegada (ETA): la programada más el retraso acumulado. */
    public LocalTime getHoraLlegadaEstimada() {
        return getHoraLlegadaProgramada().plusMinutes(retrasoMinutos);
    }

    // -------------------------------------------------------------------------
    // Getters y setters
    // -------------------------------------------------------------------------
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCodigo() {
        return codigo;
    }

    public void setCodigo(String codigo) {
        this.codigo = codigo;
    }

    public String getOperador() {
        return operador;
    }

    public void setOperador(String operador) {
        this.operador = operador;
    }

    public String getTipo() {
        return tipo;
    }

    public void setTipo(String tipo) {
        this.tipo = tipo;
    }

    public String getOrigen() {
        return origen;
    }

    public void setOrigen(String origen) {
        this.origen = origen;
    }

    public String getDestino() {
        return destino;
    }

    public void setDestino(String destino) {
        this.destino = destino;
    }

    public LocalTime getHoraSalida() {
        return horaSalida;
    }

    public void setHoraSalida(LocalTime horaSalida) {
        this.horaSalida = horaSalida;
    }

    public int getDuracionMinutos() {
        return duracionMinutos;
    }

    public void setDuracionMinutos(int duracionMinutos) {
        this.duracionMinutos = duracionMinutos;
    }

    public int getRetrasoMinutos() {
        return retrasoMinutos;
    }

    public void setRetrasoMinutos(int retrasoMinutos) {
        this.retrasoMinutos = retrasoMinutos;
    }

    public boolean isDetenido() {
        return detenido;
    }

    public void setDetenido(boolean detenido) {
        this.detenido = detenido;
    }

    public EstadoTren getEstado() {
        return estado;
    }

    public void setEstado(EstadoTren estado) {
        this.estado = estado;
    }

    @Override
    public String toString() {
        return "Tren{id=" + id + ", codigo='" + codigo + "', " + origen + " -> " + destino
                + ", retraso=" + retrasoMinutos + " min, estado=" + estado + "}";
    }
}
