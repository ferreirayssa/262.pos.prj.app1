package br.edu.pos.academia.matriculas.model;

/** ATIVA -> CANCELADA (pelo aluno) ou ATIVA -> ENCERRADA (fim do prazo). Não há volta. */
public enum StatusMatricula {
    ATIVA, CANCELADA, ENCERRADA
}
