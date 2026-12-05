package es.mdai.railtracker.repository;

import es.mdai.railtracker.model.Tren;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Acceso a la tabla {@code trenes}. Es solo una interfaz: Spring Data genera la
 * implementación al arrancar (findAll, findById, save, count...), así que no
 * hay ninguna clase que la implemente.
 */
public interface TrenRepository extends JpaRepository<Tren, Long> {
}
