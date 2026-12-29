-- Tabelas do matriculas-service (Servico B)
-- plano_id e modalidade_id nao tem chave estrangeira: pertencem ao banco de outro servico.
USE db_matriculas;

CREATE TABLE IF NOT EXISTS alunos (
  id              BIGINT       NOT NULL AUTO_INCREMENT,
  nome            VARCHAR(120) NOT NULL,
  cpf             VARCHAR(11)  NOT NULL,
  email           VARCHAR(120) NOT NULL,
  telefone        VARCHAR(20)  NULL,
  data_nascimento DATE         NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_alunos_cpf (cpf),
  UNIQUE KEY uk_alunos_email (email)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS matriculas (
  id                     BIGINT         NOT NULL AUTO_INCREMENT,
  aluno_id               BIGINT         NOT NULL,
  plano_id               BIGINT         NOT NULL,
  plano_nome             VARCHAR(80)    NOT NULL,
  modalidade_id          BIGINT         NOT NULL,
  modalidade_nome        VARCHAR(80)    NOT NULL,
  valor_mensal           DECIMAL(10, 2) NOT NULL,
  limite_checkins_semana INT            NOT NULL,
  objetivo               VARCHAR(120)   NULL,
  dia_vencimento         INT            NOT NULL,
  data_inicio            DATE           NOT NULL,
  data_fim               DATE           NOT NULL,
  status                 VARCHAR(20)    NOT NULL,
  codigo_reserva         VARCHAR(36)    NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_matriculas_reserva (codigo_reserva),
  KEY ix_matriculas_aluno_status (aluno_id, status),
  KEY ix_matriculas_status_fim (status, data_fim),
  CONSTRAINT fk_matriculas_aluno FOREIGN KEY (aluno_id) REFERENCES alunos (id),
  CONSTRAINT ck_matriculas_status CHECK (status IN ('ATIVA', 'CANCELADA', 'ENCERRADA')),
  CONSTRAINT ck_matriculas_dia CHECK (dia_vencimento BETWEEN 1 AND 28),
  CONSTRAINT ck_matriculas_periodo CHECK (data_fim > data_inicio)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS mensalidades (
  id             BIGINT         NOT NULL AUTO_INCREMENT,
  matricula_id   BIGINT         NOT NULL,
  numero         INT            NOT NULL,
  valor          DECIMAL(10, 2) NOT NULL,
  vencimento     DATE           NOT NULL,
  status         VARCHAR(20)    NOT NULL,
  data_pagamento DATE           NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_mensalidades_numero (matricula_id, numero),
  KEY ix_mensalidades_situacao (matricula_id, status, vencimento),
  CONSTRAINT fk_mensalidades_matricula FOREIGN KEY (matricula_id) REFERENCES matriculas (id) ON DELETE CASCADE,
  CONSTRAINT ck_mensalidades_status CHECK (status IN ('PENDENTE', 'PAGA', 'CANCELADA')),
  CONSTRAINT ck_mensalidades_valor CHECK (valor > 0)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS checkins (
  id           BIGINT      NOT NULL AUTO_INCREMENT,
  matricula_id BIGINT      NOT NULL,
  data_hora    DATETIME(6) NOT NULL,
  PRIMARY KEY (id),
  KEY ix_checkins_matricula_data (matricula_id, data_hora),
  CONSTRAINT fk_checkins_matricula FOREIGN KEY (matricula_id) REFERENCES matriculas (id) ON DELETE CASCADE
) ENGINE = InnoDB;

-- Vagas que o planos-service ainda precisa liberar (ele estava fora do ar na hora)
CREATE TABLE IF NOT EXISTS liberacoes_pendentes (
  codigo_reserva VARCHAR(36) NOT NULL,
  criada_em      DATETIME(6) NOT NULL,
  PRIMARY KEY (codigo_reserva)
) ENGINE = InnoDB;
