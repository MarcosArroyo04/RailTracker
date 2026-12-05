package es.mdai.railtracker.repository;

import es.mdai.railtracker.model.Operador;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

/** Acceso a la tabla {@code operadores}. */
public interface OperadorRepository extends JpaRepository<Operador, Long> {

    /** Operadores por orden alfabético, para la barra de filtros y la API. */
    List<Operador> findAllByOrderByNombreAsc();
}
