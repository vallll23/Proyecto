package cl.duoc.psicoevalua.evaluation.repository;

import cl.duoc.psicoevalua.evaluation.domain.TraceEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TraceEventRepository extends JpaRepository<TraceEvent, Long> {
    List<TraceEvent> findAllByOrderByEventTimeDesc();
}
