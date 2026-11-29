package cl.duoc.psicoevalua.materials.service;

import cl.duoc.psicoevalua.materials.api.dto.InstrumentRequest;
import cl.duoc.psicoevalua.materials.api.dto.InstrumentResponse;
import cl.duoc.psicoevalua.materials.domain.Instrument;
import cl.duoc.psicoevalua.materials.domain.InstrumentStatus;
import cl.duoc.psicoevalua.materials.repository.InstrumentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class InstrumentService {
    private final InstrumentRepository instruments;

    public InstrumentService(InstrumentRepository instruments) {
        this.instruments = instruments;
    }

    @Transactional(readOnly = true)
    public List<InstrumentResponse> findAll() {
        return instruments.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public InstrumentResponse findById(Long id) {
        return instruments.findById(id).map(this::toResponse)
                .orElseThrow(() -> new InstrumentNotFoundException(id));
    }

    @Transactional
    public InstrumentResponse create(InstrumentRequest request) {
        validateQuestionsForAvailableStatus(request);
        Instrument instrument = new Instrument(
                request.name().trim(), request.type().trim(), request.description().trim(),
                request.ageRange().trim(), request.timeMinutes(), request.status(),
                request.instructions().trim(), normalize(request.scale()),
                normalize(request.questions()), Boolean.TRUE.equals(request.scoreable()));
        return toResponse(instruments.save(instrument));
    }

    @Transactional
    public InstrumentResponse update(Long id, InstrumentRequest request) {
        Instrument instrument = instruments.findById(id)
                .orElseThrow(() -> new InstrumentNotFoundException(id));
        validateQuestionsForAvailableStatus(request);
        instrument.replace(
                request.name().trim(), request.type().trim(), request.description().trim(),
                request.ageRange().trim(), request.timeMinutes(), request.status(),
                request.instructions().trim(), normalize(request.scale()),
                normalize(request.questions()), Boolean.TRUE.equals(request.scoreable()));
        return toResponse(instruments.save(instrument));
    }

    private void validateQuestionsForAvailableStatus(InstrumentRequest request) {
        if (request.status() == InstrumentStatus.DISPONIBLE && request.questions().isEmpty()) {
            throw new InvalidInstrumentException("Un instrumento disponible debe tener preguntas.");
        }
    }

    private List<String> normalize(List<String> values) {
        return values.stream().map(String::trim).filter(value -> !value.isEmpty()).toList();
    }

    private InstrumentResponse toResponse(Instrument instrument) {
        return new InstrumentResponse(
                instrument.getId(), instrument.getName(), instrument.getType(),
                instrument.getDescription(), instrument.getAgeRange(), instrument.getTimeMinutes(),
                instrument.getStatus(), instrument.getInstructions(), instrument.getScale(),
                instrument.getQuestions(), instrument.isScoreable());
    }
}
