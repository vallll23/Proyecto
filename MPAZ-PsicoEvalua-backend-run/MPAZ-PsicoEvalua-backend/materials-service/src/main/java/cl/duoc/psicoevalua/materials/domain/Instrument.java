package cl.duoc.psicoevalua.materials.domain;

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

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "instruments")
public class Instrument {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 160)
    private String name;
    @Column(nullable = false, length = 160)
    private String type;
    @Column(nullable = false, length = 2000)
    private String description;
    @Column(nullable = false, length = 160)
    private String ageRange;
    @Column(nullable = false)
    private int timeMinutes;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private InstrumentStatus status;
    @Column(nullable = false, length = 4000)
    private String instructions;
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "instrument_scales", joinColumns = @JoinColumn(name = "instrument_id"))
    @OrderColumn(name = "position")
    @Column(name = "option_text", nullable = false, length = 160)
    private List<String> scale = new ArrayList<>();
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "instrument_questions", joinColumns = @JoinColumn(name = "instrument_id"))
    @OrderColumn(name = "position")
    @Column(name = "question_text", nullable = false, length = 500)
    private List<String> questions = new ArrayList<>();
    @Column(nullable = false)
    private boolean scoreable;

    protected Instrument() {}

    public Instrument(String name, String type, String description, String ageRange, int timeMinutes,
                      InstrumentStatus status, String instructions, List<String> scale,
                      List<String> questions, boolean scoreable) {
        replace(name, type, description, ageRange, timeMinutes, status, instructions, scale, questions, scoreable);
    }

    public void replace(String name, String type, String description, String ageRange, int timeMinutes,
                        InstrumentStatus status, String instructions, List<String> scale,
                        List<String> questions, boolean scoreable) {
        this.name = name;
        this.type = type;
        this.description = description;
        this.ageRange = ageRange;
        this.timeMinutes = timeMinutes;
        this.status = status;
        this.instructions = instructions;
        this.scale = new ArrayList<>(scale);
        this.questions = new ArrayList<>(questions);
        this.scoreable = scoreable;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getType() { return type; }
    public String getDescription() { return description; }
    public String getAgeRange() { return ageRange; }
    public int getTimeMinutes() { return timeMinutes; }
    public InstrumentStatus getStatus() { return status; }
    public String getInstructions() { return instructions; }
    public List<String> getScale() { return List.copyOf(scale); }
    public List<String> getQuestions() { return List.copyOf(questions); }
    public boolean isScoreable() { return scoreable; }
}
