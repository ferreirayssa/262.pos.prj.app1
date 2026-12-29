package br.edu.pos.academia.matriculas.service;

import br.edu.pos.academia.matriculas.client.PlanosClient;
import br.edu.pos.academia.matriculas.dto.*;
import br.edu.pos.academia.matriculas.exception.RecursoNaoEncontradoException;
import br.edu.pos.academia.matriculas.exception.RegraNegocioException;
import br.edu.pos.academia.matriculas.exception.ServicoIndisponivelException;
import br.edu.pos.academia.matriculas.model.StatusMatricula;
import br.edu.pos.academia.matriculas.repository.MatriculaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/** Coordena a matrícula entre este serviço e o planos-service. */
@Service
public class MatriculaService {

    private final PlanosClient planos;
    private final MatriculaRegistro registro;
    private final LiberacaoService liberacao;
    private final MatriculaRepository repository;

    public MatriculaService(PlanosClient planos, MatriculaRegistro registro, LiberacaoService liberacao,
                            MatriculaRepository repository) {
        this.planos = planos;
        this.registro = registro;
        this.liberacao = liberacao;
        this.repository = repository;
    }

    public MatriculaResponseDTO matricular(MatriculaRequestDTO dto) {
        registro.conferirAluno(dto.alunoId());

        PlanoDTO plano = consultarPlanoParaMatricula(dto.planoId());
        PlanoDTO.ModalidadeDTO modalidade = validar(plano, dto.modalidadeId());

        String codigo = UUID.randomUUID().toString();
        try {
            planos.reservarVaga(modalidade.id(), codigo);
        } catch (ServicoIndisponivelException ex) {
            // Sem resposta, não sabemos se a vaga chegou a ser ocupada: agenda a liberação por garantia
            registro.registrarLiberacaoPendente(codigo);
            throw ex;
        }

        try {
            return registro.gravar(dto, plano, modalidade, codigo);
        } catch (RuntimeException ex) {
            // Compensação: a vaga foi ocupada, mas a matrícula não foi gravada
            registro.registrarLiberacaoPendente(codigo);
            liberacao.tentar(codigo);
            throw ex;
        }
    }

    public CancelamentoResponseDTO cancelar(Long id) {
        MatriculaRegistro.Encerramento e = registro.encerrar(id, StatusMatricula.CANCELADA);
        boolean liberada = liberacao.tentar(e.codigoReserva());
        return new CancelamentoResponseDTO(e.matricula(), liberada, liberada
                ? "Matrícula cancelada e vaga liberada."
                : "Matrícula cancelada. A vaga será liberada assim que o serviço de planos voltar.");
    }

    @Transactional(readOnly = true)
    public List<MatriculaResponseDTO> listar(Long alunoId, StatusMatricula status) {
        return repository.filtrar(alunoId, status).stream().map(MatriculaResponseDTO::de).toList();
    }

    @Transactional(readOnly = true)
    public MatriculaResponseDTO buscar(Long id) {
        return repository.findById(id).map(MatriculaResponseDTO::de)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Matrícula", id));
    }

    public MatriculaResponseDTO atualizar(Long id, MatriculaUpdateDTO dto) {
        return registro.atualizar(id, dto);
    }

    public void excluir(Long id) {
        registro.excluir(id);
    }

    /** Consulta simples: aqui um dado do cache local ainda é útil. */
    public PlanoDTO consultarPlano(Long planoId) {
        return planos.buscarPlano(planoId);
    }

    private PlanoDTO consultarPlanoParaMatricula(Long planoId) {
        PlanoDTO plano;
        try {
            plano = planos.buscarPlano(planoId);
        } catch (RecursoNaoEncontradoException ex) {
            throw new RegraNegocioException("O plano " + planoId + " não existe.");
        }
        // Preço e situação do plano podem ter mudado: não se fecha contrato com dado do cache
        if (plano.veioDoCache()) {
            throw new ServicoIndisponivelException(
                    "O catálogo de planos está fora do ar. A matrícula não foi feita; tente novamente em instantes.");
        }
        return plano;
    }

    private static PlanoDTO.ModalidadeDTO validar(PlanoDTO plano, Long modalidadeId) {
        if (!plano.ativo()) {
            throw new RegraNegocioException("O plano '" + plano.nome() + "' não está mais à venda.");
        }
        PlanoDTO.ModalidadeDTO modalidade = plano.modalidades().stream()
                .filter(m -> m.id().equals(modalidadeId))
                .findFirst()
                .orElseThrow(() -> new RegraNegocioException(
                        "O plano '" + plano.nome() + "' não inclui a modalidade " + modalidadeId + "."));
        if (!modalidade.ativa()) {
            throw new RegraNegocioException("A modalidade '" + modalidade.nome() + "' está inativa.");
        }
        return modalidade;
    }
}
