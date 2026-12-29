package br.edu.pos.academia.matriculas.exception;

/** Vira HTTP 404. */
public class RecursoNaoEncontradoException extends RuntimeException {
    public RecursoNaoEncontradoException(String recurso, Object id) {
        super(recurso + " não encontrado(a) com ID: " + id);
    }
}
