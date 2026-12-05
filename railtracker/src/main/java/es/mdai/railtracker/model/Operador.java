package es.mdai.railtracker.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Empresa ferroviaria que explota los trenes (Renfe, Iryo, Ouigo...).
 *
 * <p>
 * En la entrega 1 el operador era un texto que se repetía en cada tren; ahora
 * es una entidad propia en la tabla {@code operadores} y cada tren guarda solo
 * la clave ajena. Así el nombre se escribe una sola vez y no puede haber
 * "Renfe" y "RENFE" como si fueran operadores distintos.
 *
 * <p>
 * La relación es unidireccional: el operador no conoce sus trenes. Los trenes
 * de un operador se piden al repositorio de trenes, que es quien tiene la
 * clave ajena.
 */
@Entity
@Table(name = "operadores")
public class Operador {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Nombre comercial; es único porque identifica al operador en filtros y URL. */
    @Column(nullable = false, unique = true, length = 40)
    private String nombre;

    /** Nombre legal de la empresa, p. ej. "Renfe Viajeros S.M.E., S.A.". */
    @Column(nullable = false, length = 80)
    private String razonSocial;

    /** Ciudad donde tiene la sede. */
    @Column(nullable = false, length = 40)
    private String sede;

    /** Web oficial; puede no conocerse, así que admite null. */
    @Column(length = 100)
    private String web;

    /** Necesario para que JPA pueda crear el objeto vacío y rellenarlo. */
    public Operador() {
    }

    public Operador(String nombre, String razonSocial, String sede, String web) {
        this.nombre = nombre;
        this.razonSocial = razonSocial;
        this.sede = sede;
        this.web = web;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getRazonSocial() {
        return razonSocial;
    }

    public void setRazonSocial(String razonSocial) {
        this.razonSocial = razonSocial;
    }

    public String getSede() {
        return sede;
    }

    public void setSede(String sede) {
        this.sede = sede;
    }

    public String getWeb() {
        return web;
    }

    public void setWeb(String web) {
        this.web = web;
    }

    @Override
    public String toString() {
        return "Operador{id=" + id + ", nombre='" + nombre + "'}";
    }
}
