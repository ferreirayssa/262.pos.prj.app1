-- Apaga TODOS os dados dos dois bancos e recarrega os exemplos, para repetir os testes.
-- Rode a partir da raiz do projeto.
SET FOREIGN_KEY_CHECKS = 0;
TRUNCATE TABLE db_planos.reservas_vaga;
TRUNCATE TABLE db_planos.plano_modalidades;
TRUNCATE TABLE db_planos.planos;
TRUNCATE TABLE db_planos.modalidades;
TRUNCATE TABLE db_planos.instrutores;
TRUNCATE TABLE db_matriculas.liberacoes_pendentes;
TRUNCATE TABLE db_matriculas.checkins;
TRUNCATE TABLE db_matriculas.mensalidades;
TRUNCATE TABLE db_matriculas.matriculas;
TRUNCATE TABLE db_matriculas.alunos;
SET FOREIGN_KEY_CHECKS = 1;
SOURCE scripts/data-planos.sql
SOURCE scripts/data-matriculas.sql
SELECT 'Dados de exemplo restaurados.' AS resultado;
