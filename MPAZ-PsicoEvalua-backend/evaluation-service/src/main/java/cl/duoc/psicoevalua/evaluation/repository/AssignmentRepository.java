package cl.duoc.psicoevalua.evaluation.repository;

import cl.duoc.psicoevalua.evaluation.domain.Assignment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.List;

public interface AssignmentRepository extends JpaRepository<Assignment, Long> {
    Optional<Assignment> findByCode(String code);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select a from Assignment a where a.code = :code")
    Optional<Assignment> findByCodeForUpdate(@Param("code") String code);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select a from Assignment a where a.id = :id")
    Optional<Assignment> findByIdForUpdate(@Param("id") Long id);
    List<Assignment> findAllByStudentIdOrderByIdDesc(Long studentId);
    List<Assignment> findAllByPsychologistIdOrderByIdDesc(Long psychologistId);
    boolean existsByCode(String code);
}
