package cl.duoc.psicoevalua.evaluation.service;

import cl.duoc.psicoevalua.evaluation.api.dto.AssignmentResponse;
import cl.duoc.psicoevalua.evaluation.api.dto.AuditEventResponse;
import cl.duoc.psicoevalua.evaluation.api.dto.CreateAssignmentRequest;
import cl.duoc.psicoevalua.evaluation.domain.AuditEvent;
import cl.duoc.psicoevalua.evaluation.domain.Assignment;
import cl.duoc.psicoevalua.evaluation.domain.AssignmentStatus;
import cl.duoc.psicoevalua.evaluation.repository.AssignmentRepository;
import cl.duoc.psicoevalua.evaluation.repository.AuditEventRepository;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.List;

@Service
public class EvaluationService {
    private static final char[] CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789".toCharArray();
    private final AssignmentRepository assignments;
    private final AuditEventRepository auditEvents;
    private final MaterialCatalogClient materials;
    private final StudentDirectoryClient students;
    private final SecureRandom random = new SecureRandom();

    public EvaluationService(AssignmentRepository assignments, AuditEventRepository auditEvents,
                             MaterialCatalogClient materials,
                             StudentDirectoryClient students) {
        this.assignments = assignments;
        this.auditEvents = auditEvents;
        this.materials = materials;
        this.students = students;
    }

    @Transactional
    public AssignmentResponse create(CreateAssignmentRequest request, Jwt psychologistJwt) {
        String psychologistToken = "Bearer " + psychologistJwt.getTokenValue();
        StudentDirectoryClient.StudentProfile student =
                students.getStudent(request.studentId(), psychologistToken);
        MaterialCatalogClient.MaterialSnapshot material =
                materials.getMaterial(request.instrumentId(), psychologistToken);
        if (!"DISPONIBLE".equals(material.status())) {
            throw new EvaluationExceptions.InvalidInstrumentException();
        }
        if (material.questions() == null || material.questions().isEmpty()) {
            throw new EvaluationExceptions.InvalidInstrumentException();
        }

        Long psychologistId = Long.parseLong(psychologistJwt.getSubject());
        Assignment assignment = new Assignment(
                generateUniqueCode(),
                student.id(),
                student.name(),
                request.course().trim(),
                request.instrumentId(),
                psychologistId,
                material.name(),
                material.type(),
                material.description(),
                material.ageRange(),
                material.timeMinutes(),
                material.instructions(),
                material.scoreable(),
                material.questions(),
                material.scale());
        Assignment saved = assignments.save(assignment);
        auditEvents.save(new AuditEvent(psychologistId, "ASSIGNMENT_CREATED", saved.getId()));
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<AssignmentResponse> listForPsychologist(Jwt jwt) {
        Long psychologistId = Long.parseLong(jwt.getSubject());
        return assignments.findAllByPsychologistIdOrderByIdDesc(psychologistId)
                .stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<AssignmentResponse> listForStudent(Jwt jwt) {
        Long studentId = Long.parseLong(jwt.getSubject());
        return assignments.findAllByStudentIdOrderByIdDesc(studentId)
                .stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<AuditEventResponse> auditHistory(Jwt jwt) {
        Long psychologistId = Long.parseLong(jwt.getSubject());
        return auditEvents.findAllForPsychologist(psychologistId).stream()
                .map(event -> new AuditEventResponse(event.getId(), event.getOccurredAt(),
                        event.getActorId(), event.getAction(), event.getAssignmentId()))
                .toList();
    }

    @Transactional(readOnly = true)
    public AssignmentResponse getForPsychologist(Long id, Jwt jwt) {
        Assignment assignment = assignments.findById(id)
                .orElseThrow(() -> new EvaluationExceptions.AssignmentNotFoundException(id));
        requirePsychologistOwner(assignment, jwt);
        return toResponse(assignment);
    }

    @Transactional(readOnly = true)
    public AssignmentResponse getForStudent(Long id, Jwt jwt) {
        Long studentId = Long.parseLong(jwt.getSubject());
        Assignment assignment = assignments.findById(id)
                .orElseThrow(() -> new EvaluationExceptions.AssignmentNotFoundException(id));
        if (!assignment.getStudentId().equals(studentId)) {
            throw new EvaluationExceptions.AssignmentOwnershipException();
        }
        return toResponse(assignment);
    }

    @Transactional
    public AssignmentResponse redeem(String code, Jwt jwt) {
        Long studentId = Long.parseLong(jwt.getSubject());
        Assignment assignment = assignments.findByCodeForUpdate(code.trim().toUpperCase())
                .orElseThrow(EvaluationExceptions.CodeNotFoundException::new);
        if (!assignment.getStudentId().equals(studentId)) {
            throw new EvaluationExceptions.AssignmentOwnershipException();
        }
        if (assignment.getStatus() == AssignmentStatus.FINALIZADA
                || assignment.getStatus() == AssignmentStatus.REVISADA) {
            throw new EvaluationExceptions.InvalidAssignmentStateException("Esta evaluación ya fue utilizada.");
        }
        assignment.start(studentId);
        Assignment saved = assignments.save(assignment);
        auditEvents.save(new AuditEvent(studentId, "CODE_REDEEMED", saved.getId()));
        return toResponse(saved);
    }

    @Transactional
    public AssignmentResponse submit(Long id, List<Integer> responses, Jwt jwt) {
        Long studentId = Long.parseLong(jwt.getSubject());
        Assignment assignment = assignments.findByIdForUpdate(id)
                .orElseThrow(() -> new EvaluationExceptions.AssignmentNotFoundException(id));
        if (!assignment.submit(studentId, responses)) {
            if (!assignment.getStudentId().equals(studentId)) {
                throw new EvaluationExceptions.AssignmentOwnershipException();
            }
            throw new EvaluationExceptions.InvalidAssignmentStateException(
                    "La evaluación no está en desarrollo o las respuestas no son válidas.");
        }
        Assignment saved = assignments.save(assignment);
        auditEvents.save(new AuditEvent(studentId, "RESPONSES_SUBMITTED", saved.getId()));
        return toResponse(saved);
    }

    @Transactional
    public AssignmentResponse observe(Long id, String observation, boolean markReviewed, Jwt jwt) {
        Assignment assignment = assignments.findByIdForUpdate(id)
                .orElseThrow(() -> new EvaluationExceptions.AssignmentNotFoundException(id));
        requirePsychologistOwner(assignment, jwt);
        assignment.observe(observation, markReviewed);
        Assignment saved = assignments.save(assignment);
        auditEvents.save(new AuditEvent(Long.parseLong(jwt.getSubject()),
                markReviewed ? "OBSERVATION_REVIEWED" : "OBSERVATION_SAVED", saved.getId()));
        return toResponse(saved);
    }

    private void requirePsychologistOwner(Assignment assignment, Jwt jwt) {
        Long psychologistId = Long.parseLong(jwt.getSubject());
        if (!assignment.getPsychologistId().equals(psychologistId)) {
            throw new EvaluationExceptions.AssignmentOwnershipException();
        }
    }

    private String generateUniqueCode() {
        String code;
        do {
            StringBuilder builder = new StringBuilder("PSI-");
            for (int i = 0; i < 8; i++) {
                builder.append(CODE_CHARS[random.nextInt(CODE_CHARS.length)]);
            }
            code = builder.toString();
        } while (assignments.existsByCode(code));
        return code;
    }

    private AssignmentResponse toResponse(Assignment assignment) {
        return new AssignmentResponse(
                assignment.getId(), assignment.getCode(), assignment.getStudentId(),
                assignment.getStudentName(), assignment.getCourse(), assignment.getInstrumentId(),
                assignment.getPsychologistId(), assignment.getInstrumentName(), assignment.getInstrumentType(),
                assignment.getInstrumentDescription(), assignment.getInstrumentAgeRange(),
                assignment.getInstrumentTimeMinutes(), assignment.getInstrumentInstructions(),
                assignment.getInstrumentScoreable(), assignment.getInstrumentQuestions(),
                assignment.getInstrumentScale(), assignment.getResponses(), assignment.getStatus(),
                assignment.getProgress(), assignment.getStartedAt(), assignment.getFinishedAt(),
                assignment.getObservation(), assignment.isReviewed());
    }
}
