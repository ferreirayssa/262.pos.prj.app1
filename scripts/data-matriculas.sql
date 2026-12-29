-- Carga inicial do matriculas-service. INSERT IGNORE: pode ser executada mais de uma vez.
-- Pessoas ficticias. As datas sao relativas a hoje para que o cenario funcione em qualquer dia.
USE db_matriculas;

INSERT IGNORE INTO alunos (id, nome, cpf, email, telefone, data_nascimento) VALUES
(1, 'Larissa Monteiro Alves', '00000010154', 'larissa.alves@exemplo.com', '(62) 90000-0001', '1998-03-14'),
(2, 'Pedro Henrique Barros', '00000010235', 'pedro.barros@exemplo.com', '(62) 90000-0002', '1991-11-02'),
(3, 'Sofia Cardoso Mendes', '00000010316', 'sofia.mendes@exemplo.com', '(62) 90000-0003', '1985-07-23'),
(4, 'Gustavo Ferraz Pinto', '00000010405', 'gustavo.pinto@exemplo.com', '(62) 90000-0004', '1979-01-30'),
(5, 'Isabela Rezende Castro', '00000010588', 'isabela.castro@exemplo.com', '(61) 90000-0005', '2001-09-09'),
(6, 'Diego Matos Ribeiro', '00000010669', 'diego.ribeiro@exemplo.com', '(61) 90000-0006', '1995-05-17'),
(7, 'Helena Souto Braga', '00000010740', 'helena.braga@exemplo.com', '(62) 90000-0007', '1993-12-05');

-- Alunos 6 e 7 ficam sem matricula, livres para os testes
INSERT IGNORE INTO matriculas
  (id, aluno_id, plano_id, plano_nome, modalidade_id, modalidade_nome, valor_mensal, limite_checkins_semana,
   objetivo, dia_vencimento, data_inicio, data_fim, status, codigo_reserva) VALUES
(1, 1, 3, 'Black Anual',     1, 'Musculação',   189.90, 14, 'Hipertrofia',              10, CURDATE() - INTERVAL 20 DAY, CURDATE() - INTERVAL 20 DAY + INTERVAL 12 MONTH, 'ATIVA', '00000000-0000-4000-8000-000000000001'),
(2, 2, 2, 'Fit Trimestral',  3, 'Spinning',     139.90, 5,  'Condicionamento',          5,  CURDATE() - INTERVAL 40 DAY, CURDATE() - INTERVAL 40 DAY + INTERVAL 3 MONTH,  'ATIVA', '00000000-0000-4000-8000-000000000002'),
(3, 3, 4, 'Corpo e Mente',   2, 'Pilates Solo', 159.90, 2,  'Postura e dor lombar',     15, CURDATE() - INTERVAL 10 DAY, CURDATE() - INTERVAL 10 DAY + INTERVAL 6 MONTH,  'ATIVA', '00000000-0000-4000-8000-000000000003'),
(4, 4, 3, 'Black Anual',     2, 'Pilates Solo', 189.90, 14, 'Mobilidade',               20, CURDATE() - INTERVAL 5 DAY,  CURDATE() - INTERVAL 5 DAY  + INTERVAL 12 MONTH, 'ATIVA', '00000000-0000-4000-8000-000000000004'),
(5, 5, 5, 'Lutas Semestral', 5, 'Muay Thai',    149.90, 4,  'Defesa pessoal',           10, CURDATE() - INTERVAL 15 DAY, CURDATE() - INTERVAL 15 DAY + INTERVAL 6 MONTH,  'ATIVA', '00000000-0000-4000-8000-000000000005');

-- Matricula 2 tem uma parcela vencida, para demonstrar o check-in recusado
INSERT IGNORE INTO mensalidades (id, matricula_id, numero, valor, vencimento, status, data_pagamento) VALUES
(1, 1, 1, 189.90, CURDATE() - INTERVAL 2 DAY,  'PAGA',     CURDATE() - INTERVAL 3 DAY),
(2, 1, 2, 189.90, CURDATE() + INTERVAL 28 DAY, 'PENDENTE', NULL),
(3, 2, 1, 139.90, CURDATE() - INTERVAL 10 DAY, 'PENDENTE', NULL),
(4, 2, 2, 139.90, CURDATE() + INTERVAL 20 DAY, 'PENDENTE', NULL),
(5, 3, 1, 159.90, CURDATE() + INTERVAL 12 DAY, 'PENDENTE', NULL),
(6, 4, 1, 189.90, CURDATE() + INTERVAL 18 DAY, 'PENDENTE', NULL),
(7, 5, 1, 149.90, CURDATE() + INTERVAL 9 DAY,  'PENDENTE', NULL);

-- Todos com mais de 7 dias: nao contam no limite da semana atual
INSERT IGNORE INTO checkins (id, matricula_id, data_hora) VALUES
(1, 1, CURDATE() - INTERVAL 12 DAY + INTERVAL 7 HOUR),
(2, 1, CURDATE() - INTERVAL 10 DAY + INTERVAL 7 HOUR),
(3, 2, CURDATE() - INTERVAL 30 DAY + INTERVAL 18 HOUR),
(4, 3, CURDATE() - INTERVAL 9 DAY  + INTERVAL 9 HOUR),
(5, 5, CURDATE() - INTERVAL 11 DAY + INTERVAL 19 HOUR),
(6, 5, CURDATE() - INTERVAL 9 DAY  + INTERVAL 19 HOUR);
