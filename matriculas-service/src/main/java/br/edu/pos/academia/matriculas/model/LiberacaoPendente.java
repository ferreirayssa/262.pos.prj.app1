package br.edu.pos.academia.matriculas.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/** Vaga que o planos-service ainda precisa liberar. A linha some quando ele confirma. */
@Entity
@Table(name = "liberacoes_pendentes")
public class LiberacaoPendente {

    @Id
    @Column(name = "codigo_reserva", length = 36)
    private String codigoReserva;

    @Column(name = "criada_em", nullable = false)
    private LocalDateTime criadaEm;

    protected LiberacaoPendente() {
    }

    public LiberacaoPendente(String codigoReserva) {
        this.codigoReserva = codigoReserva;
        this.criadaEm = LocalDateTime.now();
    }

    public String getCodigoReserva() { return codigoReserva; }
    public LocalDateTime getCriadaEm() { return criadaEm; }
}
