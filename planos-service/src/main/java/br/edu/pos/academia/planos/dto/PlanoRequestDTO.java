package br.edu.pos.academia.planos.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.util.Set;

public record PlanoRequestDTO(
        @NotBlank(message = "O nome é obrigatório")
        @Size(max = 80, message = "O nome deve ter no máximo 80 caracteres")
        String nome,

        @Size(max = 255, message = "A descrição deve ter no máximo 255 caracteres")
        String descricao,

        @NotNull(message = "O valor mensal é obrigatório")
        @DecimalMin(value = "0.01", message = "O valor mensal deve ser maior que zero")
        @Digits(integer = 8, fraction = 2, message = "O valor mensal aceita no máximo 2 casas decimais")
        BigDecimal valorMensal,

        @NotNull(message = "A duração em meses é obrigatória")
        @Min(value = 1, message = "A duração mínima é de 1 mês")
        @Max(value = 24, message = "A duração máxima é de 24 meses")
        Integer duracaoMeses,

        @NotNull(message = "O limite semanal de check-ins é obrigatório")
        @Min(value = 1, message = "O limite mínimo é de 1 check-in por semana")
        @Max(value = 14, message = "O limite máximo é de 14 check-ins por semana")
        Integer limiteCheckinsSemana,

        @NotNull(message = "Informe se o plano está ativo")
        Boolean ativo,

        @NotEmpty(message = "O plano precisa de pelo menos uma modalidade")
        Set<@NotNull(message = "O ID da modalidade não pode ser nulo") Long> modalidadeIds
) {
}
