# Plataforma de Psicólogos

Portal de uso exclusivo do psicólogo para organizar o consultório em um só lugar, substituindo planilhas e pastas. Os pacientes não têm acesso. Projeto de estudo em Java.

> Status: em desenvolvimento (etapa 1: pacientes).

## O que já funciona

- Cadastro, busca por nome e edição de pacientes
- CPF criptografado no banco (AES-256-GCM)
- Consultas de paciente filtradas pelo psicólogo responsável
- Proteção contra CSRF nos formulários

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
   Defina também a chave que criptografa o CPF. Gere **uma única vez** e guarde num gerenciador de senhas: se ela se perder ou mudar, os CPFs já gravados não podem mais ser lidos.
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

## Estrutura

```
src/main/java                 → código da aplicação
src/main/resources/templates  → páginas HTML (Thymeleaf)
src/main/resources/static     → CSS, imagens e JS
src/main/resources/application.properties → configuração
src/test/java                 → testes
```

## Roadmap

- [ ] Pacientes (em andamento: falta excluir e observações)
- [ ] Sessões (prontuário)
- [ ] Agenda
- [ ] Financeiro
- [ ] Login
