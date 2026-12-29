package br.edu.pos.academia.planos.model;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.util.LinkedHashSet;
import java.util.Set;

@Entity
@Table(name = "planos")
public class Plano {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 80)
    private String nome;

    @Column(length = 255)
    private String descricao;

    @Column(name = "valor_mensal", nullable = false, precision = 10, scale = 2)
    private BigDecimal valorMensal;

    @Column(name = "duracao_meses", nullable = false)
    private Integer duracaoMeses;

    @Column(name = "limite_checkins_semana", nullable = false)
    private Integer limiteCheckinsSemana;

    @Column(nullable = false)
    private boolean ativo;

    @ManyToMany
    @JoinTable(name = "plano_modalidades",
            joinColumns = @JoinColumn(name = "plano_id"),
            inverseJoinColumns = @JoinColumn(name = "modalidade_id"))
    @OrderBy("id")
    private Set<Modalidade> modalidades = new LinkedHashSet<>();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }
    public String getDescricao() { return descricao; }
    public void setDescricao(String descricao) { this.descricao = descricao; }
    public BigDecimal getValorMensal() { return valorMensal; }
    public void setValorMensal(BigDecimal valorMensal) { this.valorMensal = valorMensal; }
    public Integer getDuracaoMeses() { return duracaoMeses; }
    public void setDuracaoMeses(Integer duracaoMeses) { this.duracaoMeses = duracaoMeses; }
    public Integer getLimiteCheckinsSemana() { return limiteCheckinsSemana; }
    public void setLimiteCheckinsSemana(Integer limite) { this.limiteCheckinsSemana = limite; }
    public boolean isAtivo() { return ativo; }
    public void setAtivo(boolean ativo) { this.ativo = ativo; }
    public Set<Modalidade> getModalidades() { return modalidades; }
    public void setModalidades(Set<Modalidade> modalidades) { this.modalidades = modalidades; }
}
