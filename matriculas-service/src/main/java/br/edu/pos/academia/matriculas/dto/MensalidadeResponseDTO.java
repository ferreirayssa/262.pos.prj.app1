package br.edu.pos.academia.matriculas.dto;

import br.edu.pos.academia.matriculas.model.Mensalidade;
import br.edu.pos.academia.matriculas.model.StatusMensalidade;

import java.math.BigDecimal;
import java.time.LocalDate;

public record MensalidadeResponseDTO(Long id, Long matriculaId, Integer numero, BigDecimal valor,
                                     LocalDate vencimento, StatusMensalidade status, boolean vencida,
                                     LocalDate dataPagamento) {

    public static MensalidadeResponseDTO de(Mensalidade m) {
        boolean vencida = m.getStatus() == StatusMensalidade.PENDENTE && m.getVencimento().isBefore(LocalDate.now());
        return new MensalidadeResponseDTO(m.getId(), m.getMatriculaId(), m.getNumero(), m.getValor(),
                m.getVencimento(), m.getStatus(), vencida, m.getDataPagamento());
    }
}
