-- Carga inicial do planos-service. INSERT IGNORE: pode ser executada mais de uma vez.
USE db_planos;

INSERT IGNORE INTO instrutores (id, nome, cref, especialidade, ativo) VALUES
(1, 'Marcos Vinícius Teixeira', '012345-G/GO', 'Musculação e hipertrofia', TRUE),
(2, 'Juliana Prado Nogueira',   '023456-G/GO', 'Pilates e reabilitação',   TRUE),
(3, 'Rafael Antunes Lima',      '034567-G/GO', 'Ciclismo indoor',          TRUE),
(4, 'Camila Duarte Rocha',      '045678-G/DF', 'Treinamento funcional',    TRUE),
(5, 'Thiago Moreira Santos',    '056789-G/GO', 'Artes marciais',           TRUE),
(6, 'Beatriz Farias Gomes',     '067890-P/GO', 'Hidroginástica',           FALSE);

-- Pilates Solo comeca lotado (2 vagas, 2 reservas) para demonstrar a recusa por falta de vaga
INSERT IGNORE INTO modalidades (id, nome, descricao, instrutor_id, vagas_total, ativa) VALUES
(1, 'Musculação',     'Treino de força com ficha individual',           1, 60, TRUE),
(2, 'Pilates Solo',   'Turma reduzida, foco em postura e mobilidade',   2, 2,  TRUE),
(3, 'Spinning',       'Aulas de 45 minutos em bicicleta estacionária',  3, 20, TRUE),
(4, 'Funcional',      'Circuito com peso corporal e acessórios',        4, 15, TRUE),
(5, 'Muay Thai',      'Técnica, condicionamento e defesa pessoal',      5, 12, TRUE),
(6, 'Hidroginástica', 'Suspensa durante a reforma da piscina',          6, 10, FALSE);

INSERT IGNORE INTO planos (id, nome, descricao, valor_mensal, duracao_meses, limite_checkins_semana, ativo) VALUES
(1, 'Essencial Mensal',    'Musculação, sem fidelidade',                99.90,  1,  3,  TRUE),
(2, 'Fit Trimestral',      'Musculação, spinning ou funcional',         139.90, 3,  5,  TRUE),
(3, 'Black Anual',         'Todas as modalidades, acesso todos os dias', 189.90, 12, 14, TRUE),
(4, 'Corpo e Mente',       'Pilates ou funcional',                      159.90, 6,  2,  TRUE),
(5, 'Lutas Semestral',     'Muay Thai com acesso à musculação',         149.90, 6,  4,  TRUE),
(6, 'Promo Verão Passado', 'Promoção encerrada',                        79.90,  3,  3,  FALSE);

INSERT IGNORE INTO plano_modalidades (plano_id, modalidade_id) VALUES
(1, 1),
(2, 1), (2, 3), (2, 4),
(3, 1), (3, 2), (3, 3), (3, 4), (3, 5), (3, 6),
(4, 2), (4, 4),
(5, 1), (5, 5),
(6, 1);

-- Vagas das matriculas ativas de data-matriculas.sql (mesmos codigos)
INSERT IGNORE INTO reservas_vaga (codigo, modalidade_id, criada_em) VALUES
('00000000-0000-4000-8000-000000000001', 1, NOW(6)),
('00000000-0000-4000-8000-000000000002', 3, NOW(6)),
('00000000-0000-4000-8000-000000000003', 2, NOW(6)),
('00000000-0000-4000-8000-000000000004', 2, NOW(6)),
('00000000-0000-4000-8000-000000000005', 5, NOW(6));
