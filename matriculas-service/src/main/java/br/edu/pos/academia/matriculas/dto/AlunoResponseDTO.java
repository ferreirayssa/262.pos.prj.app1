package br.edu.pos.academia.matriculas.dto;

import br.edu.pos.academia.matriculas.model.Aluno;

import java.time.LocalDate;

public record AlunoResponseDTO(Long id, String nome, String cpf, String email, String telefone,
                               LocalDate dataNascimento) {

    public static AlunoResponseDTO de(Aluno a) {
        return new AlunoResponseDTO(a.getId(), a.getNome(), a.getCpf(), a.getEmail(), a.getTelefone(),
                a.getDataNascimento());
    }
}
