-- Tabelas do planos-service (Servico A)
USE db_planos;

CREATE TABLE IF NOT EXISTS instrutores (
  id            BIGINT       NOT NULL AUTO_INCREMENT,
  nome          VARCHAR(120) NOT NULL,
  cref          VARCHAR(20)  NOT NULL,
  especialidade VARCHAR(80)  NOT NULL,
  ativo         BOOLEAN      NOT NULL DEFAULT TRUE,
  PRIMARY KEY (id),
  UNIQUE KEY uk_instrutores_cref (cref)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS modalidades (
  id           BIGINT       NOT NULL AUTO_INCREMENT,
  nome         VARCHAR(80)  NOT NULL,
  descricao    VARCHAR(255) NULL,
  instrutor_id BIGINT       NOT NULL,
  vagas_total  INT          NOT NULL,
  ativa        BOOLEAN      NOT NULL DEFAULT TRUE,
  PRIMARY KEY (id),
  UNIQUE KEY uk_modalidades_nome (nome),
  KEY ix_modalidades_instrutor (instrutor_id),
  CONSTRAINT fk_modalidades_instrutor FOREIGN KEY (instrutor_id) REFERENCES instrutores (id),
  CONSTRAINT ck_modalidades_vagas CHECK (vagas_total >= 1)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS planos (
  id                     BIGINT         NOT NULL AUTO_INCREMENT,
  nome                   VARCHAR(80)    NOT NULL,
  descricao              VARCHAR(255)   NULL,
  valor_mensal           DECIMAL(10, 2) NOT NULL,
  duracao_meses          INT            NOT NULL,
  limite_checkins_semana INT            NOT NULL,
  ativo                  BOOLEAN        NOT NULL DEFAULT TRUE,
  PRIMARY KEY (id),
  UNIQUE KEY uk_planos_nome (nome),
  CONSTRAINT ck_planos_valor CHECK (valor_mensal > 0),
  CONSTRAINT ck_planos_duracao CHECK (duracao_meses BETWEEN 1 AND 24),
  CONSTRAINT ck_planos_limite CHECK (limite_checkins_semana BETWEEN 1 AND 14)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS plano_modalidades (
  plano_id      BIGINT NOT NULL,
  modalidade_id BIGINT NOT NULL,
  PRIMARY KEY (plano_id, modalidade_id),
  KEY ix_plano_modalidades_modalidade (modalidade_id),
  CONSTRAINT fk_pm_plano FOREIGN KEY (plano_id) REFERENCES planos (id) ON DELETE CASCADE,
  CONSTRAINT fk_pm_modalidade FOREIGN KEY (modalidade_id) REFERENCES modalidades (id)
) ENGINE = InnoDB;

-- Uma linha por vaga ocupada. O codigo vem de quem reserva (idempotencia).
CREATE TABLE IF NOT EXISTS reservas_vaga (
  codigo        VARCHAR(36) NOT NULL,
  modalidade_id BIGINT      NOT NULL,
  criada_em     DATETIME(6) NOT NULL,
  PRIMARY KEY (codigo),
  KEY ix_reservas_modalidade (modalidade_id),
  CONSTRAINT fk_reservas_modalidade FOREIGN KEY (modalidade_id) REFERENCES modalidades (id)
) ENGINE = InnoDB;
