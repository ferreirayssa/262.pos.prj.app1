package br.edu.pos.academia.planos.service;

import br.edu.pos.academia.planos.dto.InstrutorRequestDTO;
import br.edu.pos.academia.planos.dto.InstrutorResponseDTO;
import br.edu.pos.academia.planos.exception.RecursoNaoEncontradoException;
import br.edu.pos.academia.planos.model.Instrutor;
import br.edu.pos.academia.planos.repository.InstrutorRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class InstrutorService {

    private final InstrutorRepository repository;

    public InstrutorService(InstrutorRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<InstrutorResponseDTO> listar() {
        return repository.findAll().stream().map(InstrutorResponseDTO::de).toList();
    }

    @Transactional(readOnly = true)
    public InstrutorResponseDTO buscar(Long id) {
        return InstrutorResponseDTO.de(obter(id));
    }

    @Transactional
    public InstrutorResponseDTO criar(InstrutorRequestDTO dto) {
        return salvar(new Instrutor(), dto);
    }

    @Transactional
    public InstrutorResponseDTO atualizar(Long id, InstrutorRequestDTO dto) {
        return salvar(obter(id), dto);
    }

    /** Se o instrutor ainda dá aula em alguma modalidade, a chave estrangeira impede e vira 409. */
    @Transactional
    public void excluir(Long id) {
        repository.delete(obter(id));
    }

    private Instrutor obter(Long id) {
        return repository.findById(id).orElseThrow(() -> new RecursoNaoEncontradoException("Instrutor", id));
    }

    private InstrutorResponseDTO salvar(Instrutor i, InstrutorRequestDTO dto) {
        i.setNome(dto.nome());
        i.setCref(dto.cref());
        i.setEspecialidade(dto.especialidade());
        i.setAtivo(dto.ativo());
        return InstrutorResponseDTO.de(repository.save(i));
    }
}
