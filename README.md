# Plataforma de Psicólogos

Portal de uso exclusivo do psicólogo para organizar o consultório em um só lugar, substituindo planilhas e pastas. Os pacientes não têm acesso. Projeto de estudo em Java.

> Status: em desenvolvimento. Etapas 1 (pacientes), 2 (sessões) e 3 (agenda) concluídas.

## O que já funciona

- Cadastro, edição e exclusão de pacientes, com confirmação na tela antes de excluir
- Pacientes ativos e inativos, com filtro na lista
- Busca por nome que atualiza a lista enquanto você digita
- Atalho na lista para abrir a conversa no WhatsApp Web
- Observações por paciente
- Aba Sessões com um fichário por paciente, que expande e encolhe
- Agenda por dia, semana ou mês, sem dois atendimentos no mesmo horário
- Atendimento que se repete toda semana, nos dias marcados
- Envio dos atendimentos para o Google Agenda (opcional), só com o primeiro nome do paciente
- Conclusão de um atendimento da agenda, com o prontuário importado do computador
- Documentação do paciente (contrato, testes e outros)
- Arquivos PDF, DOCX, JPG e PNG de até 10 MB, criptografados no disco
- Paciente com sessões ou documentos não pode ser excluído, só inativado
- CPF e observações criptografados no banco (AES-256-GCM)
- Consultas de paciente filtradas pelo psicólogo responsável
- Proteção contra CSRF nos formulários
- Aplicação acessível só pelo próprio computador (`127.0.0.1`)
- Testes das regras de negócio (CPF repetido, acesso a dados de outro psicólogo, arquivos aceitos, lixeira)

> Ainda não há login: rode apenas localmente e com dados fictícios.

## Tecnologias

- Java 21
- Spring Boot 4 (Web MVC, Thymeleaf, Data JPA, Validation)
- Spring Security
- PostgreSQL
- Maven

## Como rodar

Pré-requisitos: JDK 21, Maven e PostgreSQL instalados.

1. Crie o banco no PostgreSQL:
   ```sql
   CREATE DATABASE plataforma_psicologos;
   ```
2. Defina a senha do banco numa variável de ambiente (ela não fica no código):
   ```powershell
   $env:DB_PASSWORD = "sua-senha"
   ```
   Opcionais: `DB_URL` (padrão `jdbc:postgresql://localhost:5432/plataforma_psicologos`) e `DB_USER` (padrão `postgres`).
   Defina também a chave que criptografa o CPF e as observações. Gere **uma única vez** e guarde num gerenciador de senhas: se ela se perder ou mudar, os CPFs e as observações já gravados não podem mais ser lidos.
   ```powershell
   $b = New-Object byte[] 32
   [Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($b)
   [Convert]::ToBase64String($b)
   ```
   ```powershell
   $env:CPF_CHAVE = "chave-gerada"
   ```
3. Rode (no mesmo terminal em que definiu as variáveis):
   ```bash
   mvn spring-boot:run
   ```
4. Acesse http://localhost:8080

Se o seu banco foi criado antes da etapa 3 (Agenda), rode `banco/etapa-3-agenda.sql` uma vez nele. Sem isso, o PostgreSQL recusa as sessões agendadas.

Os arquivos importados ficam em `plataforma-psicologos-arquivos`, na sua pasta de usuário (mude com `ARQUIVOS_PASTA`). O backup precisa de **três coisas**: o banco, essa pasta e a chave.

Para mudar os dados do psicólogo padrão (provisório até o login), use `PSICOLOGO_NOME`, `PSICOLOGO_CRP` e `PSICOLOGO_EMAIL`.

## Google Agenda (opcional)

A plataforma envia os atendimentos para uma agenda separada, "Consultório", na conta Google de quem conectar. Mudanças feitas no Google não voltam.

1. Com a **mesma conta Google** que vai receber os atendimentos, abra a [configuração do modo Personal](https://console.cloud.google.com/auth/overview/personal). Ele só aceita a conta que criou o projeto, não expira a cada 7 dias e não pode ser trocado depois. A tela comum do OAuth só oferece "Interno" e "Externo".
2. Crie um projeto novo e escolha o tipo **Aplicativo da Web**.
3. Use este URI de redirecionamento: `http://localhost:8080/google/retorno`. Copie o ID e a chave secreta antes de fechar a janela: a chave não aparece de novo.
4. Ative a [Google Calendar API](https://console.cloud.google.com/apis/library/calendar-json.googleapis.com) nesse mesmo projeto.
5. Defina as credenciais no terminal, antes de rodar. Elas nunca vão para o código:
   ```powershell
   $env:GOOGLE_CLIENT_ID = "id-do-cliente"
   $env:GOOGLE_CLIENT_SECRET = "chave-secreta"
   ```
6. Abra http://localhost:8080/google (use `localhost`, não `127.0.0.1`) e clique em **Conectar**.

## Testes

```bash
mvn test
```

Os testes não precisam do banco.

## Estrutura

```
src/main/java                 → código da aplicação
src/main/resources/templates  → páginas HTML (Thymeleaf)
src/main/resources/static     → CSS, imagens e JS
src/main/resources/application.properties → configuração
src/test/java                 → testes
banco                         → scripts SQL para atualizar bancos já criados
```

## Roadmap

- [x] Pacientes
- [x] Sessões (prontuário)
- [x] Agenda
- [ ] Financeiro
- [ ] Login
