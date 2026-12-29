package br.edu.pos.academia.planos.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record InstrutorRequestDTO(
        @NotBlank(message = "O nome é obrigatório")
        @Size(max = 120, message = "O nome deve ter no máximo 120 caracteres")
        String nome,

        @NotBlank(message = "O CREF é obrigatório")
        @Pattern(regexp = "\\d{6}-[GP]/[A-Z]{2}", message = "O CREF deve seguir o formato 123456-G/GO")
        String cref,

        @NotBlank(message = "A especialidade é obrigatória")
        @Size(max = 80, message = "A especialidade deve ter no máximo 80 caracteres")
        String especialidade,

        @NotNull(message = "Informe se o instrutor está ativo")
        Boolean ativo
) {
}
