package cl.duoc.psicoevalua.evaluation.service;

public final class EvaluationExceptions {
    private EvaluationExceptions() {}

    public static class AssignmentNotFoundException extends RuntimeException {
        public AssignmentNotFoundException(Long id) { super("Asignación no encontrada: " + id); }
    }

    public static class CodeNotFoundException extends RuntimeException {
        public CodeNotFoundException() { super("El código de evaluación no existe."); }
    }

    public static class AssignmentOwnershipException extends RuntimeException {
        public AssignmentOwnershipException() { super("El código no corresponde a este estudiante."); }
    }

    public static class InvalidAssignmentStateException extends RuntimeException {
        public InvalidAssignmentStateException(String message) { super(message); }
    }

    public static class InvalidInstrumentException extends RuntimeException {
        public InvalidInstrumentException() { super("El instrumento no está disponible para asignación."); }
    }

    public static class InstrumentServiceException extends RuntimeException {
        public InstrumentServiceException() { super("No se pudo consultar el instrumento asociado."); }
    }

    public static class StudentNotFoundException extends RuntimeException {
        public StudentNotFoundException() { super("El estudiante seleccionado no existe o no está disponible."); }
    }

    public static class IdentityServiceException extends RuntimeException {
        public IdentityServiceException() { super("No se pudo validar la cuenta del estudiante."); }
    }
}
