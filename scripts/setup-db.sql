-- Executa todos os scripts na ordem certa. Rode a partir da raiz do projeto.
SOURCE scripts/init-db.sql
SOURCE scripts/schema-planos.sql
SOURCE scripts/schema-matriculas.sql
SOURCE scripts/data-planos.sql
SOURCE scripts/data-matriculas.sql
SELECT 'Bancos db_planos e db_matriculas prontos.' AS resultado;
