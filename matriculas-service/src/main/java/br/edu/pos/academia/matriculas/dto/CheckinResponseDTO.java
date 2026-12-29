package br.edu.pos.academia.matriculas.dto;

import br.edu.pos.academia.matriculas.model.Checkin;

import java.time.LocalDateTime;

public record CheckinResponseDTO(Long id, Long matriculaId, LocalDateTime dataHora) {

    public static CheckinResponseDTO de(Checkin c) {
        return new CheckinResponseDTO(c.getId(), c.getMatriculaId(), c.getDataHora());
    }
}
