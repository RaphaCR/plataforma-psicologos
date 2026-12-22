-- Rode uma vez em bancos criados antes da etapa 3.
-- O ddl-auto=update não atualiza o CHECK que o Hibernate criou com os status antigos,
-- e sem isto o PostgreSQL recusa sessões com status AGENDADA. Nenhum dado é alterado.
BEGIN;
ALTER TABLE sessoes DROP CONSTRAINT IF EXISTS sessoes_status_check;
ALTER TABLE sessoes ADD CONSTRAINT sessoes_status_check
    CHECK (status IN ('AGENDADA', 'REALIZADA', 'FALTOU', 'REAGENDADA'));
COMMIT;
