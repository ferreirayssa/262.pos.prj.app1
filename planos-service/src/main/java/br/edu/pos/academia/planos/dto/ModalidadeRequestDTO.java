package br.edu.pos.academia.planos.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ModalidadeRequestDTO(
        @NotBlank(message = "O nome é obrigatório")
        @Size(max = 80, message = "O nome deve ter no máximo 80 caracteres")
        String nome,

        @Size(max = 255, message = "A descrição deve ter no máximo 255 caracteres")
        String descricao,

        @NotNull(message = "O instrutor é obrigatório")
        Long instrutorId,

        @NotNull(message = "O total de vagas é obrigatório")
        @Min(value = 1, message = "A modalidade precisa de pelo menos 1 vaga")
        @Max(value = 1000, message = "O total de vagas não pode passar de 1000")
        Integer vagasTotal,

        @NotNull(message = "Informe se a modalidade está ativa")
        Boolean ativa
) {
}
