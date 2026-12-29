package br.edu.pos.academia.matriculas.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "checkins")
public class Checkin {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "matricula_id", nullable = false)
    private Long matriculaId;

    @Column(name = "data_hora", nullable = false)
    private LocalDateTime dataHora;

    protected Checkin() {
    }

    public Checkin(Long matriculaId, LocalDateTime dataHora) {
        this.matriculaId = matriculaId;
        this.dataHora = dataHora;
    }

    public Long getId() { return id; }
    public Long getMatriculaId() { return matriculaId; }
    public LocalDateTime getDataHora() { return dataHora; }
}
