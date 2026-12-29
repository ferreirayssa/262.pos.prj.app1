package br.edu.pos.academia.matriculas.exception;

/** O planos-service não respondeu e a operação não pode seguir sem ele. Vira HTTP 503. */
public class ServicoIndisponivelException extends RuntimeException {
    public ServicoIndisponivelException(String mensagem) {
        super(mensagem);
    }
}
