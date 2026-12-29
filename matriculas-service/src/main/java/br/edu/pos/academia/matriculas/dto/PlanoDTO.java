package br.edu.pos.academia.matriculas.dto;

import java.math.BigDecimal;
import java.util.List;

/** Visão que este serviço tem de um plano. Os dados pertencem ao planos-service. */
public record PlanoDTO(
        Long id,
        String nome,
        BigDecimal valorMensal,
        Integer duracaoMeses,
        Integer limiteCheckinsSemana,
        boolean ativo,
        List<ModalidadeDTO> modalidades,
        String instanciaOrigem
) {
    public static final String ORIGEM_CACHE = "CACHE-LOCAL";

    public record ModalidadeDTO(Long id, String nome, boolean ativa) {
    }

    /** Cópia marcada como possivelmente desatualizada. */
    public PlanoDTO comoCache() {
        return new PlanoDTO(id, nome, valorMensal, duracaoMeses, limiteCheckinsSemana, ativo, modalidades, ORIGEM_CACHE);
    }

    public boolean veioDoCache() {
        return ORIGEM_CACHE.equals(instanciaOrigem);
    }
}
