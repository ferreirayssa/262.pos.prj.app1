-- Cria um banco e um usuario por servico (Database per Service).
-- Cada usuario so le e grava dados do proprio banco: nao cria nem apaga tabelas.
-- Senhas de laboratorio local, documentadas no README. Nao reutilize fora daqui.

CREATE DATABASE IF NOT EXISTS db_planos     CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS db_matriculas CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

CREATE USER IF NOT EXISTS 'user_planos'@'localhost'     IDENTIFIED BY 'planos_lab_123';
CREATE USER IF NOT EXISTS 'user_matriculas'@'localhost' IDENTIFIED BY 'matriculas_lab_123';

GRANT SELECT, INSERT, UPDATE, DELETE ON db_planos.*     TO 'user_planos'@'localhost';
GRANT SELECT, INSERT, UPDATE, DELETE ON db_matriculas.* TO 'user_matriculas'@'localhost';
