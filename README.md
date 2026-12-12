# Plataforma de Psicólogos

Portal de uso exclusivo do psicólogo para organizar o consultório em um só lugar, substituindo planilhas e pastas. Os pacientes não têm acesso. Projeto de estudo em Java.

> Status: em desenvolvimento. Etapa 1 (pacientes) concluída.

## O que já funciona

- Cadastro, edição e exclusão de pacientes, com confirmação na tela antes de excluir
- Pacientes ativos e inativos, com filtro na lista
- Busca por nome que atualiza a lista enquanto você digita
- Atalho na lista para abrir a conversa no WhatsApp Web
- Observações por paciente
- CPF e observações criptografados no banco (AES-256-GCM)
- Consultas de paciente filtradas pelo psicólogo responsável
- Proteção contra CSRF nos formulários
- Aplicação acessível só pelo próprio computador (`127.0.0.1`)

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
3. Rode:
   ```bash
   mvn spring-boot:run
   ```
4. Acesse http://localhost:8080

Para mudar os dados do psicólogo padrão (provisório até o login), use `PSICOLOGO_NOME`, `PSICOLOGO_CRP` e `PSICOLOGO_EMAIL`.

## Testes

```bash
mvn test
```

## Estrutura

```
src/main/java                 → código da aplicação
src/main/resources/templates  → páginas HTML (Thymeleaf)
src/main/resources/static     → CSS, imagens e JS
src/main/resources/application.properties → configuração
src/test/java                 → testes
```

## Roadmap

- [x] Pacientes
- [ ] Sessões (prontuário)
- [ ] Agenda
- [ ] Financeiro
- [ ] Login
