package br.edu.pos.academia.matriculas.model;

import br.edu.pos.academia.matriculas.dto.PlanoDTO;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Contrato do aluno. Guarda uma cópia das condições do plano no dia da matrícula: o preço
 * contratado não muda se o plano for reajustado, e o check-in funciona sem o planos-service.
 */
@Entity
@Table(name = "matriculas")
public class Matricula {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "aluno_id", nullable = false)
    private Aluno aluno;

    @Column(name = "plano_id", nullable = false)
    private Long planoId;

    @Column(name = "plano_nome", nullable = false, length = 80)
    private String planoNome;

    @Column(name = "modalidade_id", nullable = false)
    private Long modalidadeId;

    @Column(name = "modalidade_nome", nullable = false, length = 80)
    private String modalidadeNome;

    @Column(name = "valor_mensal", nullable = false, precision = 10, scale = 2)
    private BigDecimal valorMensal;

    @Column(name = "limite_checkins_semana", nullable = false)
    private Integer limiteCheckinsSemana;

    @Column(length = 120)
    private String objetivo;

    @Column(name = "dia_vencimento", nullable = false)
    private Integer diaVencimento;

    @Column(name = "data_inicio", nullable = false)
    private LocalDate dataInicio;

    @Column(name = "data_fim", nullable = false)
    private LocalDate dataFim;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private StatusMatricula status;

    @Column(name = "codigo_reserva", nullable = false, unique = true, length = 36)
    private String codigoReserva;

    protected Matricula() {
    }

    public Matricula(Aluno aluno, PlanoDTO plano, PlanoDTO.ModalidadeDTO modalidade, String objetivo,
                     int diaVencimento, LocalDate inicio, String codigoReserva) {
        this.aluno = aluno;
        this.planoId = plano.id();
        this.planoNome = plano.nome();
        this.modalidadeId = modalidade.id();
        this.modalidadeNome = modalidade.nome();
        this.valorMensal = plano.valorMensal();
        this.limiteCheckinsSemana = plano.limiteCheckinsSemana();
        this.objetivo = objetivo;
        this.diaVencimento = diaVencimento;
        this.dataInicio = inicio;
        this.dataFim = inicio.plusMonths(plano.duracaoMeses());
        this.status = StatusMatricula.ATIVA;
        this.codigoReserva = codigoReserva;
    }

    public Long getId() { return id; }
    public Aluno getAluno() { return aluno; }
    public Long getPlanoId() { return planoId; }
    public String getPlanoNome() { return planoNome; }
    public Long getModalidadeId() { return modalidadeId; }
    public String getModalidadeNome() { return modalidadeNome; }
    public BigDecimal getValorMensal() { return valorMensal; }
    public Integer getLimiteCheckinsSemana() { return limiteCheckinsSemana; }
    public String getObjetivo() { return objetivo; }
    public void setObjetivo(String objetivo) { this.objetivo = objetivo; }
    public Integer getDiaVencimento() { return diaVencimento; }
    public void setDiaVencimento(Integer diaVencimento) { this.diaVencimento = diaVencimento; }
    public LocalDate getDataInicio() { return dataInicio; }
    public LocalDate getDataFim() { return dataFim; }
    public StatusMatricula getStatus() { return status; }
    public void setStatus(StatusMatricula status) { this.status = status; }
    public String getCodigoReserva() { return codigoReserva; }
}
