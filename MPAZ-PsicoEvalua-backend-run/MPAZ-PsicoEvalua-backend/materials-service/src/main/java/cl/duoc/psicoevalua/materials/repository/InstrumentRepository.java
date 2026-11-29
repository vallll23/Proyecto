package cl.duoc.psicoevalua.materials.repository;

import cl.duoc.psicoevalua.materials.domain.Instrument;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InstrumentRepository extends JpaRepository<Instrument, Long> {
}
