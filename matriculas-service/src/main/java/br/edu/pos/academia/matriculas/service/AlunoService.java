package br.edu.pos.academia.matriculas.service;

import br.edu.pos.academia.matriculas.dto.AlunoRequestDTO;
import br.edu.pos.academia.matriculas.dto.AlunoResponseDTO;
import br.edu.pos.academia.matriculas.exception.RecursoNaoEncontradoException;
import br.edu.pos.academia.matriculas.model.Aluno;
import br.edu.pos.academia.matriculas.repository.AlunoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AlunoService {

    private final AlunoRepository repository;

    public AlunoService(AlunoRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<AlunoResponseDTO> listar() {
        return repository.findAll().stream().map(AlunoResponseDTO::de).toList();
    }

    @Transactional(readOnly = true)
    public AlunoResponseDTO buscar(Long id) {
        return AlunoResponseDTO.de(obter(id));
    }

    @Transactional
    public AlunoResponseDTO criar(AlunoRequestDTO dto) {
        return salvar(new Aluno(), dto);
    }

    @Transactional
    public AlunoResponseDTO atualizar(Long id, AlunoRequestDTO dto) {
        return salvar(obter(id), dto);
    }

    /** Aluno com histórico de matrícula não é apagado: a chave estrangeira impede e vira 409. */
    @Transactional
    public void excluir(Long id) {
        repository.delete(obter(id));
    }

    private Aluno obter(Long id) {
        return repository.findById(id).orElseThrow(() -> new RecursoNaoEncontradoException("Aluno", id));
    }

    private AlunoResponseDTO salvar(Aluno a, AlunoRequestDTO dto) {
        a.setNome(dto.nome());
        a.setCpf(dto.cpf());
        a.setEmail(dto.email());
        a.setTelefone(dto.telefone());
        a.setDataNascimento(dto.dataNascimento());
        return AlunoResponseDTO.de(repository.save(a));
    }
}
