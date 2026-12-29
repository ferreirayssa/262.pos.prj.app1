package br.edu.pos.academia.matriculas.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record MatriculaRequestDTO(
        @NotNull(message = "O aluno é obrigatório")
        Long alunoId,

        @NotNull(message = "O plano é obrigatório")
        Long planoId,

        @NotNull(message = "A modalidade é obrigatória")
        Long modalidadeId,

        @NotNull(message = "O dia de vencimento é obrigatório")
        @Min(value = 1, message = "O dia de vencimento deve ficar entre 1 e 28")
        @Max(value = 28, message = "O dia de vencimento deve ficar entre 1 e 28")
        Integer diaVencimento,

        @Size(max = 120, message = "O objetivo deve ter no máximo 120 caracteres")
        String objetivo
) {
}
