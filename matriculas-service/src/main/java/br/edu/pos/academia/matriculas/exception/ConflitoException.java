package br.edu.pos.academia.matriculas.exception;

/** O pedido é válido, mas conflita com o estado atual do recurso. Vira HTTP 409. */
public class ConflitoException extends RuntimeException {
    public ConflitoException(String mensagem) {
        super(mensagem);
    }
}
