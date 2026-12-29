package br.edu.pos.academia.matriculas.service;

import br.edu.pos.academia.matriculas.dto.CheckinResponseDTO;
import br.edu.pos.academia.matriculas.exception.RecursoNaoEncontradoException;
import br.edu.pos.academia.matriculas.exception.RegraNegocioException;
import br.edu.pos.academia.matriculas.model.Checkin;
import br.edu.pos.academia.matriculas.model.Matricula;
import br.edu.pos.academia.matriculas.model.StatusMatricula;
import br.edu.pos.academia.matriculas.model.StatusMensalidade;
import br.edu.pos.academia.matriculas.repository.CheckinRepository;
import br.edu.pos.academia.matriculas.repository.MatriculaRepository;
import br.edu.pos.academia.matriculas.repository.MensalidadeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.List;

/** Entrada do aluno na academia. Não depende do planos-service: a catraca nunca para. */
@Service
public class CheckinService {

    private final CheckinRepository checkins;
    private final MatriculaRepository matriculas;
    private final MensalidadeRepository mensalidades;

    public CheckinService(CheckinRepository checkins, MatriculaRepository matriculas,
                          MensalidadeRepository mensalidades) {
        this.checkins = checkins;
        this.matriculas = matriculas;
        this.mensalidades = mensalidades;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public CheckinResponseDTO registrar(Long matriculaId) {
        // O bloqueio impede que dois check-ins simultâneos ultrapassem o limite da semana
        Matricula m = matriculas.buscarComBloqueio(matriculaId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Matrícula", matriculaId));
        LocalDate hoje = LocalDate.now();

        if (m.getStatus() != StatusMatricula.ATIVA || hoje.isAfter(m.getDataFim())) {
            throw new RegraNegocioException("Check-in recusado: a matrícula não está ativa.");
        }
        if (mensalidades.existsByMatriculaIdAndStatusAndVencimentoBefore(
                matriculaId, StatusMensalidade.PENDENTE, hoje)) {
            throw new RegraNegocioException("Check-in recusado: há mensalidade vencida.");
        }
        LocalDateTime segunda = hoje.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).atStartOfDay();
        long naSemana = checkins.countByMatriculaIdAndDataHoraGreaterThanEqual(matriculaId, segunda);
        if (naSemana >= m.getLimiteCheckinsSemana()) {
            throw new RegraNegocioException("Check-in recusado: o plano permite "
                    + m.getLimiteCheckinsSemana() + " check-in(s) por semana.");
        }
        return CheckinResponseDTO.de(checkins.save(new Checkin(matriculaId, LocalDateTime.now())));
    }

    @Transactional(readOnly = true)
    public List<CheckinResponseDTO> listar(Long matriculaId) {
        if (!matriculas.existsById(matriculaId)) {
            throw new RecursoNaoEncontradoException("Matrícula", matriculaId);
        }
        return checkins.findByMatriculaIdOrderByDataHoraDesc(matriculaId).stream()
                .map(CheckinResponseDTO::de).toList();
    }
}
