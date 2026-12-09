package cl.backlog.api.repository;

import cl.backlog.api.model.RegistroAvance;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RegistroAvanceRepository extends JpaRepository<RegistroAvance, Long> {

    List<RegistroAvance> findByObraIdOrderByRegistradoEnDesc(Long obraId);
}
