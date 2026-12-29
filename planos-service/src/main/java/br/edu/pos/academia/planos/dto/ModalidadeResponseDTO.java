package br.edu.pos.academia.planos.dto;

import br.edu.pos.academia.planos.model.Modalidade;

public record ModalidadeResponseDTO(
        Long id,
        String nome,
        String descricao,
        Long instrutorId,
        String instrutorNome,
        int vagasTotal,
        long vagasOcupadas,
        long vagasLivres,
        boolean ativa
) {
    public static ModalidadeResponseDTO de(Modalidade m, long ocupadas) {
        return new ModalidadeResponseDTO(m.getId(), m.getNome(), m.getDescricao(),
                m.getInstrutor().getId(), m.getInstrutor().getNome(),
                m.getVagasTotal(), ocupadas, m.getVagasTotal() - ocupadas, m.isAtiva());
    }
}
