package cl.duoc.psicoevalua.evaluation.domain;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "assignments")
public class Assignment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true, length = 32)
    private String code;
    @Column(nullable = false)
    private Long studentId;
    @Column(nullable = false, length = 120)
    private String studentName;
    @Column(nullable = false, length = 80)
    private String course;
    @Column(nullable = false)
    private Long instrumentId;
    private String instrumentName;
    private String instrumentType;
    @Column(length = 2000)
    private String instrumentDescription;
    private String instrumentAgeRange;
    private Integer instrumentTimeMinutes;
    @Column(length = 4000)
    private String instrumentInstructions;
    private Boolean instrumentScoreable;
    @Column(nullable = false)
    private Long psychologistId;
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "assignment_instrument_questions", joinColumns = @JoinColumn(name = "assignment_id"))
    @OrderColumn(name = "position")
    @Column(name = "question_text", nullable = false, length = 500)
    private List<String> instrumentQuestions = new ArrayList<>();
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "assignment_instrument_scale", joinColumns = @JoinColumn(name = "assignment_id"))
    @OrderColumn(name = "position")
    @Column(name = "option_text", nullable = false, length = 160)
    private List<String> instrumentScale = new ArrayList<>();
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "assignment_responses", joinColumns = @JoinColumn(name = "assignment_id"))
    @OrderColumn(name = "position")
    @Column(name = "option_index")
    private List<Integer> responses = new ArrayList<>();
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private AssignmentStatus status = AssignmentStatus.PENDIENTE;
    @Column(nullable = false)
    private float progress;
    @Column(nullable = false)
    private Instant startedAt;
    private Instant finishedAt;
    @Column(nullable = false, length = 4000)
    private String observation = "";
    @Column(nullable = false)
    private boolean reviewed;

    protected Assignment() {}

    public Assignment(String code, Long studentId, String studentName, String course, Long instrumentId,
                      Long psychologistId, String instrumentName, String instrumentType,
                      String instrumentDescription, String instrumentAgeRange, Integer instrumentTimeMinutes,
                      String instrumentInstructions, Boolean instrumentScoreable,
                      List<String> instrumentQuestions, List<String> instrumentScale) {
        this.code = code;
        this.studentId = studentId;
        this.studentName = studentName;
        this.course = course;
        this.instrumentId = instrumentId;
        this.psychologistId = psychologistId;
        this.instrumentName = instrumentName;
        this.instrumentType = instrumentType;
        this.instrumentDescription = instrumentDescription;
        this.instrumentAgeRange = instrumentAgeRange;
        this.instrumentTimeMinutes = instrumentTimeMinutes;
        this.instrumentInstructions = instrumentInstructions;
        this.instrumentScoreable = instrumentScoreable;
        this.instrumentQuestions = new ArrayList<>(instrumentQuestions);
        this.instrumentScale = new ArrayList<>(instrumentScale);
        this.status = AssignmentStatus.PENDIENTE;
        this.progress = 0f;
        this.startedAt = Instant.now();
    }

    public Long getId() { return id; }
    public String getCode() { return code; }
    public Long getStudentId() { return studentId; }
    public String getStudentName() { return studentName; }
    public String getCourse() { return course; }
    public Long getInstrumentId() { return instrumentId; }
    public String getInstrumentName() { return instrumentName; }
    public String getInstrumentType() { return instrumentType; }
    public String getInstrumentDescription() { return instrumentDescription; }
    public String getInstrumentAgeRange() { return instrumentAgeRange; }
    public Integer getInstrumentTimeMinutes() { return instrumentTimeMinutes; }
    public String getInstrumentInstructions() { return instrumentInstructions; }
    public Boolean getInstrumentScoreable() { return instrumentScoreable; }
    public Long getPsychologistId() { return psychologistId; }
    public List<String> getInstrumentQuestions() { return List.copyOf(instrumentQuestions); }
    public List<String> getInstrumentScale() { return List.copyOf(instrumentScale); }
    public List<Integer> getResponses() { return List.copyOf(responses); }
    public AssignmentStatus getStatus() { return status; }
    public float getProgress() { return progress; }
    public Instant getStartedAt() { return startedAt; }
    public Instant getFinishedAt() { return finishedAt; }
    public String getObservation() { return observation; }
    public boolean isReviewed() { return reviewed; }

    public boolean start(Long authenticatedStudentId) {
        if (!studentId.equals(authenticatedStudentId)) return false;
        if (status == AssignmentStatus.PENDIENTE || status == AssignmentStatus.EN_DESARROLLO) {
            status = AssignmentStatus.EN_DESARROLLO;
            return true;
        }
        return false;
    }

    public boolean submit(Long authenticatedStudentId, List<Integer> submittedResponses) {
        if (!studentId.equals(authenticatedStudentId) || status != AssignmentStatus.EN_DESARROLLO) return false;
        if (submittedResponses.size() != instrumentQuestions.size()) return false;
        if (submittedResponses.stream().anyMatch(index -> index < 0 || index >= instrumentScale.size())) return false;
        responses = new ArrayList<>(submittedResponses);
        status = AssignmentStatus.FINALIZADA;
        progress = 1f;
        finishedAt = Instant.now();
        return true;
    }

    public void observe(String observation, boolean markReviewed) {
        this.observation = observation.trim();
        if (markReviewed) {
            status = AssignmentStatus.REVISADA;
            reviewed = true;
        }
    }
}
