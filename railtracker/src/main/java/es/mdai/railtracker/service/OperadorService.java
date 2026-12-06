package es.mdai.railtracker.service;

import es.mdai.railtracker.model.Operador;
import es.mdai.railtracker.repository.OperadorRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Optional;

/**
 * Operadores ferroviarios: el catálogo que comparten todos los trenes. Solo
 * lectura por defecto; el alta abre su propia transacción de escritura.
 */
@Service
@Transactional(readOnly = true)
public class OperadorService {
    private final OperadorRepository operadorRepository;

    public OperadorService(OperadorRepository operadorRepository) {
        this.operadorRepository = operadorRepository;
    }

    public List<Operador> listar() {
        return operadorRepository.findAllByOrderByNombreAsc();
    }

    public Optional<Operador> buscarPorId(Long id) {
        return operadorRepository.findById(id);
    }

    public boolean existe(Long id) {
        return operadorRepository.existsById(id);
    }

    /** Da de alta un operador; el id lo genera la base de datos. */
    @Transactional
    public Operador anadir(Operador operador) {
        operador.setId(null);
        return operadorRepository.save(operador);
    }
}
