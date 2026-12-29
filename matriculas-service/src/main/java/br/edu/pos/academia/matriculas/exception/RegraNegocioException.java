package br.edu.pos.academia.matriculas.exception;

/** Uma regra da academia impede a operação. Vira HTTP 422. */
public class RegraNegocioException extends RuntimeException {
    public RegraNegocioException(String mensagem) {
        super(mensagem);
    }
}
