package es.mdai.railtracker.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalTime;

/**
 * Un tren en circulación dentro de la red ferroviaria: la entidad principal de
 * RailTracker, guardada en la tabla {@code trenes}.
 *
 * <p>
 * Solo lleva anotaciones de JPA (jakarta.persistence), ninguna de Spring: el
 * modelo describe el dominio ferroviario y cómo se guarda, pero no depende de
 * la capa web. Jackson (JSON) y Thymeleaf (vistas) siguen leyendo sus datos a
 * través de los getters.
 *
 * <p>
 * Las anotaciones van sobre los atributos, así que Hibernate accede por campo:
 * los getters calculados ({@link #getHoraLlegadaEstimada()}) no generan
 * columnas.
 */
@Entity
@Table(name = "trenes")
public class Tren {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Número comercial, p. ej. "AVE 03063". */
    @Column(nullable = false, length = 30)
    private String codigo;

    /** "Renfe", "Iryo", "Ouigo"... Texto repetido: en el nivel 4 pasará a ser la entidad Operador. */
    @Column(nullable = false, length = 40)
    private String operador;

    /** "AVE", "Alvia", "Media Distancia", "Cercanías"... */
    @Column(nullable = false, length = 30)
    private String tipo;

    // Nombres oficiales como "Madrid-Puerta de Atocha" caben de sobra en 80.
    @Column(nullable = false, length = 80)
    private String origen;

    @Column(nullable = false, length = 80)
    private String destino;

    /** Hora de salida según el horario oficial: sin ella no se puede calcular la llegada. */
    @Column(nullable = false)
    private LocalTime horaSalida;

    /*
     * Primitivos frente a envoltorios: duración, retraso y detenido siempre
     * tienen valor (un tren sin incidencias lleva 0 min de retraso), así que
     * son int/boolean y Hibernate genera columnas "not null". La vía, en
     * cambio, puede no estar asignada todavía, y eso no es lo mismo que la vía
     * 0: por eso es Integer y su columna admite null.
     */
    private int duracionMinutos; // duración programada del trayecto
    private int retrasoMinutos; // negativo si el tren va adelantado
    private boolean detenido; // parado en plena vía por una incidencia
    private Integer via; // vía de salida; null mientras no se haya asignado

    /*
     * El estado no se pasa en el constructor: lo decide el servicio aplicando
     * los umbrales de retraso configurados en application.properties. El
     * modelo no puede leer la configuración, y así la regla de negocio queda en
     * un único sitio.
     *
     * Se guarda por nombre (STRING) y no por ordinal: si algún día se añade o
     * reordena un estado, los datos ya guardados siguen significando lo mismo.
     */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoTren estado;

    /** Necesario para que JPA, Jackson y Spring puedan crear el objeto vacío y rellenarlo. */
    public Tren() {
    }

    public Tren(Long id, String codigo, String operador, String tipo, String origen, String destino,
            LocalTime horaSalida, int duracionMinutos, int retrasoMinutos, boolean detenido, Integer via) {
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
        this.via = via;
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

    public Integer getVia() {
        return via;
    }

    public void setVia(Integer via) {
        this.via = via;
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
