package cl.duoc.psicoevalua.identity.service;

public class StudentNotFoundException extends RuntimeException {
    public StudentNotFoundException() {
        super("La cuenta indicada no corresponde a un estudiante.");
    }
}
