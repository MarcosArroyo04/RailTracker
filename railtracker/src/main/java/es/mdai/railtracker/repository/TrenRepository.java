package es.mdai.railtracker.repository;

import es.mdai.railtracker.dto.SalidaPanel;
import es.mdai.railtracker.model.EstadoTren;
import es.mdai.railtracker.model.Tren;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

/**
 * Acceso a la tabla {@code trenes}. Es solo una interfaz: Spring Data genera la
 * implementación al arrancar, tanto de los métodos heredados (findAll,
 * findById, save, count...) como de las consultas declaradas aquí. Todas
 * filtran en la base de datos, con un WHERE, en lugar de traer todos los
 * trenes y filtrarlos en Java.
 */
public interface TrenRepository extends JpaRepository<Tren, Long> {

    // -------------------------------------------------------------------------
    // Consultas derivadas: Spring Data construye la JPQL a partir del nombre.
    // -------------------------------------------------------------------------

    /** Filtro del listado: {@code where estado = ?}. */
    List<Tren> findByEstado(EstadoTren estado);

    /** Contador de cada chip de la barra de filtros: {@code select count(*) ... where estado = ?}. */
    long countByEstado(EstadoTren estado);

    /**
     * Panel de salidas y llegadas de una estación: el texto puede aparecer en
     * el origen o en el destino, sin distinguir mayúsculas, ordenado por hora.
     * Se pasa el mismo texto dos veces porque cada condición tiene su propio
     * parámetro.
     */
    List<Tren> findByOrigenContainingIgnoreCaseOrDestinoContainingIgnoreCaseOrderByHoraSalidaAsc(
            String origen, String destino);

    /** Trenes con al menos {@code minutos} de retraso, del más retrasado al menos. */
    List<Tren> findByRetrasoMinutosGreaterThanEqualOrderByRetrasoMinutosDesc(int minutos);

    // -------------------------------------------------------------------------
    // Consultas JPQL con @Query
    // -------------------------------------------------------------------------

    /**
     * Trenes cuyo retraso supera un porcentaje de la duración de su trayecto.
     * No se puede escribir como derivada porque compara dos atributos entre sí
     * con un cálculo: 15 min de retraso son poco en un Alvia de 5 h y mucho en
     * un Cercanías de 48 min. Se multiplica en lugar de dividir para trabajar
     * solo con enteros.
     */
    @Query("""
            select t from Tren t
            where t.retrasoMinutos * 100 >= :porcentaje * t.duracionMinutos
            order by t.retrasoMinutos * 100 / t.duracionMinutos desc
            """)
    List<Tren> buscarConRetrasoRelativo(@Param("porcentaje") int porcentaje);

    /**
     * Pantalla de salidas de una estación. Es una proyección: el
     * {@code select new} trae solo las columnas que muestra una pantalla de
     * andén, no el tren completo.
     */
    @Query("""
            select new es.mdai.railtracker.dto.SalidaPanel(
                t.horaSalida, t.codigo, t.destino, t.via, t.retrasoMinutos, t.estado)
            from Tren t
            where lower(t.origen) like lower(concat('%', :estacion, '%'))
            order by t.horaSalida
            """)
    List<SalidaPanel> buscarSalidasDesde(@Param("estacion") String estacion);
}
