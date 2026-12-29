package br.edu.pos.academia.planos.service;

import br.edu.pos.academia.planos.dto.PlanoRequestDTO;
import br.edu.pos.academia.planos.dto.PlanoResponseDTO;
import br.edu.pos.academia.planos.exception.RecursoNaoEncontradoException;
import br.edu.pos.academia.planos.exception.RegraNegocioException;
import br.edu.pos.academia.planos.model.Modalidade;
import br.edu.pos.academia.planos.model.Plano;
import br.edu.pos.academia.planos.repository.ModalidadeRepository;
import br.edu.pos.academia.planos.repository.PlanoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.List;

@Service
public class PlanoService {

    private final PlanoRepository repository;
    private final ModalidadeRepository modalidades;
    private final InstanciaAtual instancia;

    public PlanoService(PlanoRepository repository, ModalidadeRepository modalidades, InstanciaAtual instancia) {
        this.repository = repository;
        this.modalidades = modalidades;
        this.instancia = instancia;
    }

    @Transactional(readOnly = true)
    public List<PlanoResponseDTO> listar() {
        return repository.findAll().stream().map(p -> PlanoResponseDTO.de(p, instancia.nome())).toList();
    }

    @Transactional(readOnly = true)
    public PlanoResponseDTO buscar(Long id) {
        return PlanoResponseDTO.de(obter(id), instancia.nome());
    }

    @Transactional
    public PlanoResponseDTO criar(PlanoRequestDTO dto) {
        return salvar(new Plano(), dto);
    }

    @Transactional
    public PlanoResponseDTO atualizar(Long id, PlanoRequestDTO dto) {
        return salvar(obter(id), dto);
    }

    @Transactional
    public void excluir(Long id) {
        repository.delete(obter(id));
    }

    private Plano obter(Long id) {
        return repository.findById(id).orElseThrow(() -> new RecursoNaoEncontradoException("Plano", id));
    }

    private PlanoResponseDTO salvar(Plano p, PlanoRequestDTO dto) {
        List<Modalidade> encontradas = modalidades.findAllById(dto.modalidadeIds());
        if (encontradas.size() != dto.modalidadeIds().size()) {
            throw new RegraNegocioException("Uma ou mais modalidades informadas não existem.");
        }
        p.setNome(dto.nome());
        p.setDescricao(dto.descricao());
        p.setValorMensal(dto.valorMensal());
        p.setDuracaoMeses(dto.duracaoMeses());
        p.setLimiteCheckinsSemana(dto.limiteCheckinsSemana());
        p.setAtivo(dto.ativo());
        p.setModalidades(new LinkedHashSet<>(encontradas));
        return PlanoResponseDTO.de(repository.save(p), instancia.nome());
    }
}
