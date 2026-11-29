package cl.duoc.psicoevalua.materials.service;

public class InstrumentNotFoundException extends RuntimeException {
    public InstrumentNotFoundException(Long id) {
        super("Instrumento no encontrado: " + id);
    }
}
