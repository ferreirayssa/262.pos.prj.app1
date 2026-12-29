package br.edu.pos.academia.planos.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/**
 * Uma vaga ocupada. O código é gerado por quem pede a reserva: repetir o pedido com o
 * mesmo código não ocupa outra vaga, o que torna seguro o Retry do matriculas-service.
 */
@Entity
@Table(name = "reservas_vaga")
public class ReservaVaga {

    @Id
    @Column(length = 36)
    private String codigo;

    @Column(name = "modalidade_id", nullable = false)
    private Long modalidadeId;

    @Column(name = "criada_em", nullable = false)
    private LocalDateTime criadaEm;

    protected ReservaVaga() {
    }

    public ReservaVaga(String codigo, Long modalidadeId) {
        this.codigo = codigo;
        this.modalidadeId = modalidadeId;
        this.criadaEm = LocalDateTime.now();
    }

    public String getCodigo() { return codigo; }
    public Long getModalidadeId() { return modalidadeId; }
    public LocalDateTime getCriadaEm() { return criadaEm; }
}
