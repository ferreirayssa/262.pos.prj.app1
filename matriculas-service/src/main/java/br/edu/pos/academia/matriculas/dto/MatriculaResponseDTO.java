package br.edu.pos.academia.matriculas.dto;

import br.edu.pos.academia.matriculas.model.Matricula;
import br.edu.pos.academia.matriculas.model.StatusMatricula;

import java.math.BigDecimal;
import java.time.LocalDate;

public record MatriculaResponseDTO(
        Long id,
        Long alunoId,
        String alunoNome,
        Long planoId,
        String planoNome,
        Long modalidadeId,
        String modalidadeNome,
        BigDecimal valorMensal,
        Integer limiteCheckinsSemana,
        String objetivo,
        Integer diaVencimento,
        LocalDate dataInicio,
        LocalDate dataFim,
        StatusMatricula status
) {
    public static MatriculaResponseDTO de(Matricula m) {
        return new MatriculaResponseDTO(m.getId(), m.getAluno().getId(), m.getAluno().getNome(),
                m.getPlanoId(), m.getPlanoNome(), m.getModalidadeId(), m.getModalidadeNome(),
                m.getValorMensal(), m.getLimiteCheckinsSemana(), m.getObjetivo(), m.getDiaVencimento(),
                m.getDataInicio(), m.getDataFim(), m.getStatus());
    }
}
