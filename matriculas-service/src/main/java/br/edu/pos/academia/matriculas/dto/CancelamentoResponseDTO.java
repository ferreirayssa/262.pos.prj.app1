package br.edu.pos.academia.matriculas.dto;

public record CancelamentoResponseDTO(MatriculaResponseDTO matricula, boolean vagaLiberada, String mensagem) {
}
