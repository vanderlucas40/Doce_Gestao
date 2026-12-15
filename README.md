# Doce Gestão

[![CI](https://github.com/vanderlucas40/Doce_Gestao/actions/workflows/ci.yml/badge.svg)](https://github.com/vanderlucas40/Doce_Gestao/actions/workflows/ci.yml)

Sistema web de gestão multi-loja para confeitarias: PDV, estoque, ficha técnica e produção em lote (fornada multissabor).

Repositório: https://github.com/vanderlucas40/Doce_Gestao · Equipe: Vandemberg Lucas Lima Melo e Ítalo de Farias Costa · Professor: Jeremias Araújo

## Entrega da Fase 4 — Deployment, Documentação e Apresentação Final

| Artefato | Onde |
|---|---|
| 01. Apresentação (slides) | [`docs/apresentacao/`](docs/apresentacao/) |
| 02. Aplicação implantada | **https://163-176-37-79.sslip.io** (Oracle Cloud, VM Ampere A1 em São Paulo, HTTPS) · usuários de avaliação: `admin` / `admin123` e `operador.centro` / `operador123` |
| 03. README (instalação, configuração, execução e manutenção) | este arquivo: [Instalação](#1-instalação) · [Configuração](#2-configuração) · [Execução](#3-execução) · [Manutenção](#4-manutenção) |
| 04. Manual do Usuário | [`Manual_do_Usuário.pdf`](Manual_do_Usuário.pdf) |
| 05. Relatório de Utilização de IA | [`Relatório_de_Utilização_de_IA.pdf`](Relatório_de_Utilização_de_IA.pdf) |

Versão entregue: tag `v7.0.0`. A entrega da Fase 3 continua preservada na tag [`v6.0.0`](https://github.com/vanderlucas40/Doce_Gestao/tree/v6.0.0) ([detalhes abaixo](#fases-anteriores)).

## Arquitetura de execução

```
Navegador ──HTTPS──▶ Caddy (80/443, certificado Let's Encrypt automático)
                       └─▶ Nginx (frontend React compilado)
                             └─ /api/ ─▶ Spring Boot (8080, rede interna)
                                           └─▶ MySQL 8 (3306, rede interna, volume db_data)
```

| Camada | Tecnologia |
|---|---|
| Backend | Java 21, Spring Boot 3.2, Spring Security + JWT, JPA, Flyway |
| Banco | MySQL 8 |
| Frontend | React 18, Vite 8, Tailwind CSS, Axios |
| Infra | Docker, Docker Compose, Nginx, Caddy (produção), GitHub Actions |

Há dois arquivos de Compose:

| Arquivo | Uso | Portas abertas |
|---|---|---|
| `docker-compose.yml` | desenvolvimento e avaliação local | 3000 (frontend), 8080 (API), 3306 (MySQL) |
| `docker-compose.prod.yml` | servidor público | só 80 e 443 (Caddy); API e banco ficam na rede interna |

## 1. Instalação

### Pré-requisitos

| Para | Precisa de |
|---|---|
| Rodar com Docker (recomendado) | Git e Docker com Compose v2 (Docker Desktop no Windows/macOS; Docker Engine no Linux) |
| Desenvolver sem Docker | Java 21, Maven 3.9+, Node.js 22.12+ e MySQL 8 em `localhost:3306` |
| Servidor de produção | VM Linux (testado em Ubuntu 24.04, ARM ou x86) com 2 GB de RAM ou mais, IP público e portas 80/443 liberadas |

### Obter o código
```bash
git clone https://github.com/vanderlucas40/Doce_Gestao.git
cd Doce_Gestao
cp .env.example .env        # Windows (PowerShell): Copy-Item .env.example .env
```

## 2. Configuração

Toda a configuração fica no arquivo `.env` (nunca versionado). Os dois Compose leem dele e param com mensagem clara se faltar um valor obrigatório.

| Variável | Obrigatória | Para que serve | Exemplo / padrão |
|---|---|---|---|
| `MYSQL_ROOT_PASSWORD` | sim | senha do usuário root do MySQL | troque o valor do exemplo |
| `MYSQL_DATABASE` | não | nome do banco | `docegestao` |
| `SPRING_DATASOURCE_URL` | sim | conexão JDBC da API com o banco | já pronta no `.env.example` (host `db`) |
| `SPRING_DATASOURCE_USERNAME` | não | usuário do banco | `root` |
| `SPRING_DATASOURCE_PASSWORD` | sim | senha do banco (igual a `MYSQL_ROOT_PASSWORD`) | — |
| `JWT_SECRET` | sim | chave de assinatura dos tokens; mínimo 32 bytes, a API não sobe sem ela | gerar (abaixo) |
| `JWT_EXPIRATION_MS` | não | validade da sessão | `86400000` (24 h) |
| `APP_SEED_ENABLED` | não | cria lojas, produtos, insumos e os usuários `admin` e `operador.centro` na primeira execução | `true` no exemplo; `false` em uso real |
| `DOMAIN` | só produção | domínio público com HTTPS | `203-0-113-10.sslip.io` |
| `APP_CORS_ALLOWED_ORIGINS` | não | origens liberadas para CORS em desenvolvimento | `http://localhost:3000,http://localhost:5173` |

Gerar o `JWT_SECRET` (cole o resultado numa linha só):
```bash
openssl rand -base64 64 | tr -d '\n'
```
```powershell
# Windows (PowerShell)
$b = New-Object byte[] 64; [Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($b); [Convert]::ToBase64String($b)
```

**Sem domínio próprio:** o serviço gratuito sslip.io transforma o IP em nome. Para o IP `203.0.113.10`, use `DOMAIN=203-0-113-10.sslip.io`; o Caddy emite o certificado HTTPS sozinho.

## 3. Execução

### 3.1 Local com Docker (avaliação)
```bash
docker compose up -d --build --wait    # sobe banco, API e frontend e espera ficarem saudáveis
```
Acesse http://localhost:3000 com `admin` / `admin123` (administrador) ou `operador.centro` / `operador123` (operador).
```bash
docker compose logs -f backend         # acompanhar a API
docker compose down                    # parar (mantém os dados)
docker compose down -v                 # parar e apagar o banco
```

### 3.2 Desenvolvimento sem Docker
Com MySQL 8 em `localhost:3306` e o banco `docegestao` criado:
```bash
cd backend  && JWT_SECRET=... APP_SEED_ENABLED=true mvn spring-boot:run   # API em http://localhost:8080/api
cd frontend && npm install && npm run dev                                  # http://localhost:3000 (proxy /api → :8080)
```

### 3.3 Produção (servidor com IP público)
Os comandos abaixo são os usados na VM da Oracle Cloud (Ubuntu 24.04, ARM). Em outro provedor, só o passo 1 muda.

1. **Rede:** liberar entrada TCP 80 e 443 de `0.0.0.0/0` no firewall do provedor (na Oracle: *Subnet → Security List → Add Ingress Rules*).
2. **Firewall do sistema** (as imagens Ubuntu da Oracle bloqueiam tudo exceto SSH):
   ```bash
   sudo iptables -I INPUT 6 -m state --state NEW -p tcp --dport 80 -j ACCEPT
   sudo iptables -I INPUT 6 -m state --state NEW -p tcp --dport 443 -j ACCEPT
   sudo netfilter-persistent save
   ```
3. **Docker:**
   ```bash
   curl -fsSL https://get.docker.com | sudo sh
   sudo usermod -aG docker $USER && newgrp docker
   ```
4. **Código e configuração:**
   ```bash
   git clone https://github.com/vanderlucas40/Doce_Gestao.git && cd Doce_Gestao
   cp .env.example .env && nano .env     # senhas fortes, JWT_SECRET gerado, DOMAIN=<ip-com-traços>.sslip.io
   ```
5. **Subir:**
   ```bash
   docker compose -f docker-compose.prod.yml up -d --build --wait
   docker compose -f docker-compose.prod.yml ps        # db, backend e frontend "healthy"; caddy "running"
   ```
6. **Conferir:** abrir `https://<DOMAIN>`, fazer login e ver o cadeado do navegador. Se o certificado demorar, ver `docker compose -f docker-compose.prod.yml logs caddy`.

A cada pull request, o job *Smoke test (produção, HTTPS)* do CI sobe exatamente essa pilha e confere redirecionamento HTTP→HTTPS, portas publicadas, login, 401 sem token, cabeçalho HSTS e backup.

## 4. Manutenção

Nos comandos abaixo, `dc` significa `docker compose -f docker-compose.prod.yml` (no servidor, crie o atalho com `alias dc='docker compose -f docker-compose.prod.yml'`).

### Rotina

| Tarefa | Como | Quando |
|---|---|---|
| Backup do banco | `deploy/backup.sh` (gera `backups/docegestao-AAAA-MM-DD-HHMM.sql.gz` e apaga os com mais de 14 dias) | diário, pelo cron |
| Ver se está tudo no ar | `dc ps` e `curl -I https://<DOMAIN>` | após qualquer mudança |
| Uso de disco e memória | `df -h`, `docker system df`, `docker stats --no-stream` | semanal |
| Limpar imagens antigas | `docker image prune -f` | após atualizações |
| Certificado HTTPS | renovado automaticamente pelo Caddy | — |

Agendar o backup diário às 3h:
```bash
crontab -e
# adicionar a linha:
0 3 * * * cd /home/ubuntu/Doce_Gestao && deploy/backup.sh >> backups/backup.log 2>&1
```

### Atualizar para uma nova versão
```bash
deploy/backup.sh                         # sempre antes de atualizar
git pull                                 # ou: git checkout v7.0.0
dc up -d --build --wait                  # reconstrói e troca os contêineres; o banco é preservado
```
As migrações Flyway novas rodam sozinhas quando a API sobe.

### Voltar à versão anterior (rollback)
```bash
git checkout <tag-anterior>              # ex.: v6.0.0
dc up -d --build --wait
```
Se a versão nova já tiver aplicado uma migração, restaure também o backup feito antes da atualização (abaixo): o Flyway não desfaz migrações.

### Restaurar um backup
```bash
deploy/restore.sh backups/docegestao-2026-12-16-0300.sql.gz   # pede confirmação digitando RESTAURAR
```
O script para a API, recarrega o banco e sobe a API de novo.

### Mudanças no banco
Somente por **nova** migração Flyway em `backend/src/main/resources/db/migration` (`V5__descricao.sql`, `V6__...`). Nunca editar uma migração já aplicada: o Flyway recusa a subida por divergência de checksum. O Hibernate só valida o esquema (`ddl-auto=validate`).

### Logs
```bash
dc logs -f --tail=200 backend    # API (erros de negócio e de banco)
dc logs -f caddy                 # acessos e emissão de certificado
dc logs db                       # MySQL
```

### Senhas e segredos
- **Trocar a senha de um usuário** (administrador autenticado):
  ```bash
  curl -X PATCH https://<DOMAIN>/api/users/<id>/password \
       -H "Authorization: Bearer <token>" -H 'Content-Type: application/json' \
       -d '{"newPassword":"<nova-senha>"}'
  ```
- **Trocar o `JWT_SECRET`:** editar o `.env` e rodar `dc up -d backend`. Todas as sessões abertas expiram e os usuários fazem login de novo.
- **Dados de demonstração em servidor público:** com `APP_SEED_ENABLED=true`, os usuários de exemplo têm senhas conhecidas (mostradas na tela de login). Para uso real, suba com `APP_SEED_ENABLED=false` e cadastre os usuários pelo administrador.

### Solução de problemas

| Sintoma | Causa provável | O que fazer |
|---|---|---|
| `dc up` para com "defina ... no .env" | variável obrigatória vazia | preencher o `.env` (seção 2) |
| API reinicia em loop; log fala em `JWT_SECRET` | segredo ausente ou com menos de 32 bytes | gerar de novo (seção 2) |
| API não sobe; log fala em Flyway/checksum | migração aplicada foi editada | desfazer a edição e criar uma migração nova |
| Navegador não abre `https://<DOMAIN>` | portas 80/443 bloqueadas no provedor ou no iptables | conferir os passos 1 e 2 da seção 3.3 |
| Caddy não emite o certificado | `DOMAIN` não aponta para o IP do servidor | testar `ping <DOMAIN>`; corrigir o `DOMAIN` e rodar `dc up -d caddy` |
| Tela de login sem resposta, erro 502 | API ainda subindo ou caiu | `dc ps` e `dc logs backend` |
| Windows: `error during connect ... docker_engine` | Docker Desktop fechado | abrir o Docker Desktop e esperar "Engine running" |

## Testes
```bash
cd backend && mvn test     # 61 testes; os de integração usam MySQL real via Testcontainers (Docker ativo)
cd frontend && npm test    # 23 testes (Vitest + jsdom)
```
A cada push e pull request na `main`, o GitHub Actions roda os testes, o build, o smoke test do `docker-compose.yml` e o da pilha de produção. Plano completo em [`TestCasePlan.md`](TestCasePlan.md).

## Estrutura
```
backend/     API Spring Boot (controller, service, repository, entity, dto, security, config)
frontend/    SPA React (api, components, hooks, pages)
deploy/      Caddyfile e scripts de backup/restauração da produção
docs/        artefatos das fases, evidências e apresentação
```

## Padrões
- Código e API em inglês; textos de interface em português.
- Mudança de banco apenas por nova migração Flyway.
- Frontend: somente componentes de `ui.jsx`; chamadas HTTP via `src/api/`.
- Commits semânticos (`feat`, `fix`, `docs`, `test`, `chore`); desde a Fase 3, cada mudança entra por pull request com CI verde.

## Fases anteriores

| Fase | Artefatos |
|---|---|
| 1 — Concepção e Requisitos ([docs/fase1](docs/fase1)) | Documento de Visão · Especificação de Requisitos · Histórias de Usuário · Product Backlog · Plano de Utilização de IA |
| 2 — Arquitetura e Modelagem ([docs/fase2](docs/fase2)) | Documento de Arquitetura · Diagramas · Modelo de Dados · Protótipos · Estrutura Técnica |
| 3 — Desenvolvimento, Integração e Garantia da Qualidade (tag [`v6.0.0`](https://github.com/vanderlucas40/Doce_Gestao/tree/v6.0.0)) | [`TestCasePlan.md`](TestCasePlan.md) (84 casos automatizados + roteiro manual) · [`docs/Defeitos.md`](docs/Defeitos.md) (DEF-01 a 21) · [`Registro_de_Utilização_da_IA.pdf`](Registro_de_Utilização_da_IA.pdf) · [`docs/evidencias/`](docs/evidencias/README.md) · [`docs/Checklist_Entrega_Fase3.md`](docs/Checklist_Entrega_Fase3.md) |

Os identificadores de risco (R01–R10) seguem o Documento de Arquitetura (fase 2).

## Equipe
Vandemberg Lucas Lima Melo (2112090004) · Ítalo de Farias Costa (2515050012) — Professor: Jeremias Araújo.
