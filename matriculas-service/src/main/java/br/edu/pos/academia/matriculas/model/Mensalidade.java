package br.edu.pos.academia.matriculas.model;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "mensalidades")
public class Mensalidade {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "matricula_id", nullable = false)
    private Long matriculaId;

    @Column(nullable = false)
    private Integer numero;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal valor;

    @Column(nullable = false)
    private LocalDate vencimento;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private StatusMensalidade status;

    @Column(name = "data_pagamento")
    private LocalDate dataPagamento;

    protected Mensalidade() {
    }

    public Mensalidade(Long matriculaId, int numero, BigDecimal valor, LocalDate vencimento) {
        this.matriculaId = matriculaId;
        this.numero = numero;
        this.valor = valor;
        this.vencimento = vencimento;
        this.status = StatusMensalidade.PENDENTE;
    }

    public Long getId() { return id; }
    public Long getMatriculaId() { return matriculaId; }
    public Integer getNumero() { return numero; }
    public BigDecimal getValor() { return valor; }
    public LocalDate getVencimento() { return vencimento; }
    public void setVencimento(LocalDate vencimento) { this.vencimento = vencimento; }
    public StatusMensalidade getStatus() { return status; }
    public void setStatus(StatusMensalidade status) { this.status = status; }
    public LocalDate getDataPagamento() { return dataPagamento; }
    public void setDataPagamento(LocalDate dataPagamento) { this.dataPagamento = dataPagamento; }
}
