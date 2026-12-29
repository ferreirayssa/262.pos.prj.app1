package br.edu.pos.academia.planos.service;

import br.edu.pos.academia.planos.dto.ModalidadeRequestDTO;
import br.edu.pos.academia.planos.dto.ModalidadeResponseDTO;
import br.edu.pos.academia.planos.exception.RecursoNaoEncontradoException;
import br.edu.pos.academia.planos.exception.RegraNegocioException;
import br.edu.pos.academia.planos.model.Instrutor;
import br.edu.pos.academia.planos.model.Modalidade;
import br.edu.pos.academia.planos.repository.InstrutorRepository;
import br.edu.pos.academia.planos.repository.ModalidadeRepository;
import br.edu.pos.academia.planos.repository.ReservaVagaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class ModalidadeService {

    private final ModalidadeRepository repository;
    private final InstrutorRepository instrutores;
    private final ReservaVagaRepository reservas;

    public ModalidadeService(ModalidadeRepository repository, InstrutorRepository instrutores,
                             ReservaVagaRepository reservas) {
        this.repository = repository;
        this.instrutores = instrutores;
        this.reservas = reservas;
    }

    @Transactional(readOnly = true)
    public List<ModalidadeResponseDTO> listar() {
        Map<Long, Long> ocupadas = reservas.contarPorModalidade().stream()
                .collect(Collectors.toMap(ReservaVagaRepository.Ocupacao::getModalidadeId,
                        ReservaVagaRepository.Ocupacao::getOcupadas));
        return repository.findAll().stream()
                .map(m -> ModalidadeResponseDTO.de(m, ocupadas.getOrDefault(m.getId(), 0L)))
                .toList();
    }

    @Transactional(readOnly = true)
    public ModalidadeResponseDTO buscar(Long id) {
        Modalidade m = repository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Modalidade", id));
        return ModalidadeResponseDTO.de(m, reservas.countByModalidadeId(id));
    }

    @Transactional
    public ModalidadeResponseDTO criar(ModalidadeRequestDTO dto) {
        Modalidade m = new Modalidade();
        preencher(m, dto);
        return ModalidadeResponseDTO.de(repository.save(m), 0);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ModalidadeResponseDTO atualizar(Long id, ModalidadeRequestDTO dto) {
        // Bloqueia a linha para que ninguém reserve vaga enquanto o total está mudando
        Modalidade m = repository.buscarComBloqueio(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Modalidade", id));
        long ocupadas = reservas.countByModalidadeId(id);
        if (dto.vagasTotal() < ocupadas) {
            throw new RegraNegocioException("Há " + ocupadas
                    + " vagas ocupadas; o total não pode ser reduzido para " + dto.vagasTotal() + ".");
        }
        preencher(m, dto);
        return ModalidadeResponseDTO.de(repository.save(m), ocupadas);
    }

    /** Com vagas ocupadas ou incluída em algum plano, a chave estrangeira impede e vira 409. */
    @Transactional
    public void excluir(Long id) {
        repository.delete(repository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Modalidade", id)));
    }

    private void preencher(Modalidade m, ModalidadeRequestDTO dto) {
        Instrutor instrutor = instrutores.findById(dto.instrutorId())
                .orElseThrow(() -> new RegraNegocioException("O instrutor " + dto.instrutorId() + " não existe."));
        if (dto.ativa() && !instrutor.isAtivo()) {
            throw new RegraNegocioException("Uma modalidade ativa precisa de um instrutor ativo.");
        }
        m.setNome(dto.nome());
        m.setDescricao(dto.descricao());
        m.setInstrutor(instrutor);
        m.setVagasTotal(dto.vagasTotal());
        m.setAtiva(dto.ativa());
    }
}
