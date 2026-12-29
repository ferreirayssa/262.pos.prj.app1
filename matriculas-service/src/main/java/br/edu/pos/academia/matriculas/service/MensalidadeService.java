package br.edu.pos.academia.matriculas.service;

import br.edu.pos.academia.matriculas.dto.MensalidadeResponseDTO;
import br.edu.pos.academia.matriculas.exception.ConflitoException;
import br.edu.pos.academia.matriculas.exception.RecursoNaoEncontradoException;
import br.edu.pos.academia.matriculas.model.Mensalidade;
import br.edu.pos.academia.matriculas.model.StatusMensalidade;
import br.edu.pos.academia.matriculas.repository.MatriculaRepository;
import br.edu.pos.academia.matriculas.repository.MensalidadeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class MensalidadeService {

    private final MensalidadeRepository repository;
    private final MatriculaRepository matriculas;

    public MensalidadeService(MensalidadeRepository repository, MatriculaRepository matriculas) {
        this.repository = repository;
        this.matriculas = matriculas;
    }

    @Transactional(readOnly = true)
    public List<MensalidadeResponseDTO> listar(Long matriculaId) {
        if (!matriculas.existsById(matriculaId)) {
            throw new RecursoNaoEncontradoException("Matrícula", matriculaId);
        }
        return repository.findByMatriculaIdOrderByNumero(matriculaId).stream()
                .map(MensalidadeResponseDTO::de).toList();
    }

    @Transactional
    public MensalidadeResponseDTO pagar(Long id) {
        Mensalidade m = repository.buscarComBloqueio(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Mensalidade", id));
        if (m.getStatus() != StatusMensalidade.PENDENTE) {
            throw new ConflitoException("A mensalidade já está " + m.getStatus() + ".");
        }
        m.setStatus(StatusMensalidade.PAGA);
        m.setDataPagamento(LocalDate.now());
        return MensalidadeResponseDTO.de(m);
    }
}
