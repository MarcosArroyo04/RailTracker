package es.mdai.railtracker.repository;

import es.mdai.railtracker.dto.SalidaPanel;
import es.mdai.railtracker.model.EstadoTren;
import es.mdai.railtracker.model.Tren;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

/**
 * Acceso a la tabla {@code trenes}. Es solo una interfaz: Spring Data genera la
 * implementación al arrancar, tanto de los métodos heredados (findAll,
 * findById, save, count...) como de las consultas declaradas aquí. Todas
 * filtran en la base de datos, con un WHERE, en lugar de traer todos los
 * trenes y filtrarlos en Java.
 *
 * <p>
 * El operador es LAZY, pero las vistas y la API siempre lo muestran. Por eso
 * los métodos que devuelven trenes llevan {@code @EntityGraph(attributePaths =
 * "operador")} (o JOIN FETCH en la JPQL): el operador llega en la misma
 * consulta con un JOIN, sin una consulta extra por tren (N+1) y sin
 * LazyInitializationException al usarlo fuera de la transacción.
 */
public interface TrenRepository extends JpaRepository<Tren, Long> {

    // -------------------------------------------------------------------------
    // Métodos heredados, redeclarados para traer el operador en el mismo JOIN.
    // -------------------------------------------------------------------------

    @Override
    @EntityGraph(attributePaths = "operador")
    List<Tren> findAll();

    @Override
    @EntityGraph(attributePaths = "operador")
    Optional<Tren> findById(Long id);

    /**
     * Listado paginado sin filtros. Con un @ManyToOne el JOIN no multiplica
     * filas, así que el LIMIT/OFFSET se aplica en la base de datos; Spring Data
     * lanza además un COUNT para saber cuántas páginas hay.
     */
    @Override
    @EntityGraph(attributePaths = "operador")
    Page<Tren> findAll(Pageable pageable);

    // -------------------------------------------------------------------------
    // Consultas derivadas: Spring Data construye la JPQL a partir del nombre.
    // -------------------------------------------------------------------------

    /** Filtro del listado: {@code where estado = ?}. */
    @EntityGraph(attributePaths = "operador")
    Page<Tren> findByEstado(EstadoTren estado, Pageable pageable);

    /**
     * Filtro del listado por operador. Navega por la relación
     * (Operador.nombre), así que Spring Data genera un JOIN con operadores.
     */
    @EntityGraph(attributePaths = "operador")
    Page<Tren> findByOperadorNombre(String nombre, Pageable pageable);

    /** Los dos filtros del listado a la vez. */
    @EntityGraph(attributePaths = "operador")
    Page<Tren> findByEstadoAndOperadorNombre(EstadoTren estado, String nombre, Pageable pageable);

    /**
     * Trenes de un operador, por hora de salida. Navega por la relación hasta
     * Operador.id, que es la propia clave ajena: el WHERE no necesita JOIN.
     */
    @EntityGraph(attributePaths = "operador")
    List<Tren> findByOperadorIdOrderByHoraSalidaAsc(Long operadorId);

    /** Contador de cada chip de la barra de filtros: {@code select count(*) ... where estado = ?}. */
    long countByEstado(EstadoTren estado);

    /**
     * Panel de salidas y llegadas de una estación: el texto puede aparecer en
     * el origen o en el destino, sin distinguir mayúsculas, ordenado por hora.
     * Se pasa el mismo texto dos veces porque cada condición tiene su propio
     * parámetro.
     */
    @EntityGraph(attributePaths = "operador")
    List<Tren> findByOrigenContainingIgnoreCaseOrDestinoContainingIgnoreCaseOrderByHoraSalidaAsc(
            String origen, String destino);

    /** Trenes con al menos {@code minutos} de retraso, del más retrasado al menos. */
    @EntityGraph(attributePaths = "operador")
    List<Tren> findByRetrasoMinutosGreaterThanEqualOrderByRetrasoMinutosDesc(int minutos);

    // -------------------------------------------------------------------------
    // Consultas JPQL con @Query
    // -------------------------------------------------------------------------

    /**
     * Trenes cuyo retraso supera un porcentaje de la duración de su trayecto.
     * No se puede escribir como derivada porque compara dos atributos entre sí
     * con un cálculo: 15 min de retraso son poco en un Alvia de 5 h y mucho en
     * un Cercanías de 48 min. Se multiplica en lugar de dividir para trabajar
     * solo con enteros. El JOIN FETCH trae el operador en la misma consulta.
     */
    @Query("""
            select t from Tren t join fetch t.operador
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
