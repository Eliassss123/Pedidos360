package cl.duoc.pedidos360.common.web;

/** Regla de negocio violada (transición de estado inválida, stock insuficiente, etc.). */
public class ConflictException extends RuntimeException {
    public ConflictException(String message) {
        super(message);
    }
}
