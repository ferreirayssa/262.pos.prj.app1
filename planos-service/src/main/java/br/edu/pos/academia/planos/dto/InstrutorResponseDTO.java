package br.edu.pos.academia.planos.dto;

import br.edu.pos.academia.planos.model.Instrutor;

public record InstrutorResponseDTO(Long id, String nome, String cref, String especialidade, boolean ativo) {

    public static InstrutorResponseDTO de(Instrutor i) {
        return new InstrutorResponseDTO(i.getId(), i.getNome(), i.getCref(), i.getEspecialidade(), i.isAtivo());
    }
}
