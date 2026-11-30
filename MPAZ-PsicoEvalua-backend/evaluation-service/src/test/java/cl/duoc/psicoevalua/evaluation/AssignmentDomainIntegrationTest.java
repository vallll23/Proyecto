package cl.duoc.psicoevalua.evaluation;

import cl.duoc.psicoevalua.evaluation.domain.Assignment;
import cl.duoc.psicoevalua.evaluation.domain.AssignmentStatus;
import cl.duoc.psicoevalua.evaluation.repository.AssignmentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AssignmentDomainIntegrationTest {
    @Autowired MockMvc mockMvc;
    @Autowired AssignmentRepository assignments;

    @BeforeEach
    void cleanDatabase() {
        assignments.deleteAll();
    }

    @Test
    void anonymousCannotListAssignments() throws Exception {
        mockMvc.perform(get("/api/v1/assignments"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void ownerRestrictionsAndSubmissionStateAreEnforced() {
        Assignment assignment = new Assignment(
                "PSI-TEST1234",
                10L,
                "Alumno Prueba",
                "5.º básico",
                20L,
                30L,
                List.of("¿Pides ayuda?", "¿Te sientes seguro?"),
                List.of("Nunca", "A veces", "Siempre"));

        assertThat(assignment.start(11L)).isFalse();
        assertThat(assignment.getStatus()).isEqualTo(AssignmentStatus.PENDIENTE);
        assertThat(assignment.start(10L)).isTrue();
        assertThat(assignment.submit(11L, List.of(0, 1))).isFalse();
        assertThat(assignment.submit(10L, List.of(0, 1))).isTrue();
        assertThat(assignment.getStatus()).isEqualTo(AssignmentStatus.FINALIZADA);
        assertThat(assignment.getProgress()).isEqualTo(1f);
        assertThat(assignment.getResponses()).containsExactly(0, 1);

        assignment.observe("Alumno finalizó la evaluación.", true);
        assertThat(assignment.getStatus()).isEqualTo(AssignmentStatus.REVISADA);
        assertThat(assignment.isReviewed()).isTrue();
    }

    @Test
    void submissionRejectsWrongQuestionCountAndInvalidOptionIndex() {
        Assignment assignment = new Assignment(
                "PSI-TEST5678", 10L, "Alumno Prueba", "6.º básico", 20L, 30L,
                List.of("Pregunta uno", "Pregunta dos"),
                List.of("No", "Sí"));
        assertThat(assignment.start(10L)).isTrue();
        assertThat(assignment.submit(10L, List.of(1))).isFalse();
        assertThat(assignment.submit(10L, List.of(1, 2))).isFalse();
        assertThat(assignment.getStatus()).isEqualTo(AssignmentStatus.EN_DESARROLLO);
    }

    @Test
    void historicalUnassignedEvaluationCanBePersistedWithoutAssigningItToAStudent() {
        Assignment assignment = new Assignment(
                "PSI-HISTORY1", null, "Alumno histórico", "5.º básico", 20L, 30L,
                List.of("Pregunta uno"), List.of("No", "Sí"));

        Assignment saved = assignments.saveAndFlush(assignment);

        assertThat(assignments.findById(saved.getId()).orElseThrow().getStudentId()).isNull();
        assertThat(saved.start(10L)).isFalse();
        assertThat(saved.submit(10L, List.of(1))).isFalse();
        assertThat(saved.getStatus()).isEqualTo(AssignmentStatus.PENDIENTE);
        assertThat(saved.getStudentId()).isNull();
    }
}
