package br.edu.pos.academia.matriculas.service;

import br.edu.pos.academia.matriculas.dto.MatriculaRequestDTO;
import br.edu.pos.academia.matriculas.dto.MatriculaResponseDTO;
import br.edu.pos.academia.matriculas.dto.MatriculaUpdateDTO;
import br.edu.pos.academia.matriculas.dto.PlanoDTO;
import br.edu.pos.academia.matriculas.exception.ConflitoException;
import br.edu.pos.academia.matriculas.exception.RecursoNaoEncontradoException;
import br.edu.pos.academia.matriculas.model.*;
import br.edu.pos.academia.matriculas.repository.*;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Gravações da matrícula, cada uma em sua transação curta. Fica separado do MatriculaService
 * para que nenhuma transação de banco permaneça aberta durante uma chamada HTTP.
 */
@Component
public class MatriculaRegistro {

    private final AlunoRepository alunos;
    private final MatriculaRepository matriculas;
    private final MensalidadeRepository mensalidades;
    private final LiberacaoPendenteRepository liberacoes;

    public MatriculaRegistro(AlunoRepository alunos, MatriculaRepository matriculas,
                             MensalidadeRepository mensalidades, LiberacaoPendenteRepository liberacoes) {
        this.alunos = alunos;
        this.matriculas = matriculas;
        this.mensalidades = mensalidades;
        this.liberacoes = liberacoes;
    }

    @Transactional(readOnly = true)
    public void conferirAluno(Long alunoId) {
        if (!alunos.existsById(alunoId)) {
            throw new RecursoNaoEncontradoException("Aluno", alunoId);
        }
        recusarSeJaMatriculado(alunoId);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public MatriculaResponseDTO gravar(MatriculaRequestDTO dto, PlanoDTO plano,
                                       PlanoDTO.ModalidadeDTO modalidade, String codigoReserva) {
        // Bloqueia o aluno e confere de novo: dois pedidos simultâneos não geram duas matrículas
        Aluno aluno = alunos.buscarComBloqueio(dto.alunoId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Aluno", dto.alunoId()));
        recusarSeJaMatriculado(aluno.getId());

        LocalDate hoje = LocalDate.now();
        Matricula m = matriculas.save(new Matricula(aluno, plano, modalidade, dto.objetivo(),
                dto.diaVencimento(), hoje, codigoReserva));

        LocalDate primeiro = primeiroVencimento(hoje, dto.diaVencimento());
        List<Mensalidade> parcelas = new ArrayList<>();
        for (int n = 1; n <= plano.duracaoMeses(); n++) {
            parcelas.add(new Mensalidade(m.getId(), n, plano.valorMensal(), primeiro.plusMonths(n - 1L)));
        }
        mensalidades.saveAll(parcelas);
        return MatriculaResponseDTO.de(m);
    }

    @Transactional
    public MatriculaResponseDTO atualizar(Long id, MatriculaUpdateDTO dto) {
        Matricula m = obterAtiva(id);
        m.setObjetivo(dto.objetivo());
        m.setDiaVencimento(dto.diaVencimento());
        LocalDate hoje = LocalDate.now();
        for (Mensalidade p : aVencer(id, hoje)) {
            LocalDate nova = p.getVencimento().withDayOfMonth(dto.diaVencimento());
            // Se a nova data já passou, a parcela do mês fica como estava
            if (!nova.isBefore(hoje)) {
                p.setVencimento(nova);
            }
        }
        return MatriculaResponseDTO.de(m);
    }

    /**
     * Encerra o contrato e, na mesma transação, registra que a vaga precisa ser liberada.
     * Se o planos-service estiver fora do ar, o registro continua lá para nova tentativa.
     */
    @Transactional
    public Encerramento encerrar(Long id, StatusMatricula novoStatus) {
        Matricula m = obterAtiva(id);
        m.setStatus(novoStatus);
        // Parcelas já vencidas continuam em aberto: são dívida do período utilizado
        aVencer(id, LocalDate.now()).forEach(p -> p.setStatus(StatusMensalidade.CANCELADA));
        liberacoes.save(new LiberacaoPendente(m.getCodigoReserva()));
        return new Encerramento(MatriculaResponseDTO.de(m), m.getCodigoReserva());
    }

    @Transactional
    public void registrarLiberacaoPendente(String codigoReserva) {
        liberacoes.save(new LiberacaoPendente(codigoReserva));
    }

    @Transactional
    public void excluir(Long id) {
        Matricula m = matriculas.buscarComBloqueio(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Matrícula", id));
        if (m.getStatus() == StatusMatricula.ATIVA) {
            throw new ConflitoException("Cancele a matrícula antes de excluí-la.");
        }
        matriculas.delete(m);
    }

    public record Encerramento(MatriculaResponseDTO matricula, String codigoReserva) {
    }

    /** Próxima ocorrência do dia escolhido, sempre depois do início. */
    static LocalDate primeiroVencimento(LocalDate inicio, int dia) {
        LocalDate candidato = inicio.withDayOfMonth(dia);
        return candidato.isAfter(inicio) ? candidato : candidato.plusMonths(1);
    }

    private List<Mensalidade> aVencer(Long matriculaId, LocalDate hoje) {
        return mensalidades.findByMatriculaIdAndStatusAndVencimentoGreaterThanEqual(
                matriculaId, StatusMensalidade.PENDENTE, hoje);
    }

    private Matricula obterAtiva(Long id) {
        Matricula m = matriculas.buscarComBloqueio(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Matrícula", id));
        if (m.getStatus() != StatusMatricula.ATIVA) {
            throw new ConflitoException("A matrícula já está " + m.getStatus() + ".");
        }
        return m;
    }

    private void recusarSeJaMatriculado(Long alunoId) {
        if (matriculas.existsByAlunoIdAndStatus(alunoId, StatusMatricula.ATIVA)) {
            throw new ConflitoException("O aluno já possui uma matrícula ativa.");
        }
    }
}
