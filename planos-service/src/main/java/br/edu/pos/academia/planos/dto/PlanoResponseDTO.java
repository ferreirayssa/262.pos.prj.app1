package br.edu.pos.academia.planos.dto;

import br.edu.pos.academia.planos.model.Plano;

import java.math.BigDecimal;
import java.util.List;

public record PlanoResponseDTO(
        Long id,
        String nome,
        String descricao,
        BigDecimal valorMensal,
        Integer duracaoMeses,
        Integer limiteCheckinsSemana,
        boolean ativo,
        List<ModalidadeResumo> modalidades,
        String instanciaOrigem
) {
    public record ModalidadeResumo(Long id, String nome, boolean ativa) {
    }

    public static PlanoResponseDTO de(Plano p, String instanciaOrigem) {
        return new PlanoResponseDTO(p.getId(), p.getNome(), p.getDescricao(), p.getValorMensal(),
                p.getDuracaoMeses(), p.getLimiteCheckinsSemana(), p.isAtivo(),
                p.getModalidades().stream()
                        .map(m -> new ModalidadeResumo(m.getId(), m.getNome(), m.isAtiva()))
                        .toList(),
                instanciaOrigem);
    }
}
