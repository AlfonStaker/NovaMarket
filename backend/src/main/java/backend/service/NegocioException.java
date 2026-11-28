package backend.service;

import org.springframework.http.HttpStatus;

/** Error de regla de negocio con el código HTTP que corresponde. */
public class NegocioException extends RuntimeException {

    private final HttpStatus estado;

    public NegocioException(HttpStatus estado, String mensaje) {
        super(mensaje);
        this.estado = estado;
    }

    public HttpStatus getEstado() {
        return estado;
    }
}