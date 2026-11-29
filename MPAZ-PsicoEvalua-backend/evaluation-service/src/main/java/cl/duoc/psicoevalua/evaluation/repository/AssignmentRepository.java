package cl.duoc.psicoevalua.evaluation.repository;

import cl.duoc.psicoevalua.evaluation.domain.Assignment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.List;

public interface AssignmentRepository extends JpaRepository<Assignment, Long> {
    Optional<Assignment> findByCode(String code);
    List<Assignment> findAllByStudentIdOrderByIdDesc(Long studentId);
    List<Assignment> findAllByPsychologistIdOrderByIdDesc(Long psychologistId);
    boolean existsByCode(String code);
}
