# vehicle-sales-service — Serviço de Venda de Veículos

Microsserviço da plataforma de revenda de veículos (Tech Challenge SOAT — Fase 4, trabalho substitutivo) responsável
pelos endpoints de **maior volume de chamadas**: **listagens de veículos** e **compras**. Ele roda isolado, com o seu
**próprio banco PostgreSQL (`sales_db`)**, e escala horizontalmente (HPA) para suportar picos de acesso.

O cadastro e a edição de veículos, e o webhook de pagamento, ficam no serviço principal
[`vehicle-core-service`](https://github.com/rafaellarosa07/vehicle-core-service), que se comunica com este serviço via HTTP.

## Arquitetura

```mermaid
flowchart LR
    FE[Frontend] -->|cadastro / edição| CORE[vehicle-core-service]
    PAY[Entidade de pagamento] -->|webhook PAID / CANCELED| CORE
    FE -->|listagens / compra| SALES[vehicle-sales-service]
    CORE -->|HTTP /internal/** + X-Internal-Token| SALES
    CORE --- COREDB[(core_db)]
    SALES --- SALESDB[(sales_db)]
```

| Responsabilidade | Serviço |
|---|---|
| Cadastrar / editar veículo (fonte da verdade do cadastro) | core |
| Webhook da entidade de pagamento | core → repassa ao sales |
| Listagem à venda e de vendidos (ordenadas por preço) | **sales** |
| Efetuar a venda (CPF + data) e gerar o código de pagamento | **sales** |
| Efetivar/cancelar a venda com base no pagamento | **sales** |

### Endpoints

Públicos (frontend):

| Método | Rota | Descrição |
|---|---|---|
| GET | `/vehicles/available` | Veículos à venda, do mais barato para o mais caro |
| GET | `/vehicles/sold` | Veículos vendidos (pagamento confirmado), do mais barato para o mais caro |
| POST | `/sales` | Efetua a venda: `{ "vehicleId", "buyerCpf", "saleDate" }` → devolve `paymentCode` (venda `PENDING`) |
| GET | `/sales/{id}` | Consulta uma venda |

Internos (somente o serviço principal, header `X-Internal-Token`):

| Método | Rota | Descrição |
|---|---|---|
| PUT | `/internal/vehicles/{id}` | Cria/atualiza a projeção do veículo cadastrado no core |
| POST | `/internal/payments/{paymentCode}` | `{ "status": "PAID" \| "CANCELED" }` — efetiva ou cancela a venda |

Documentação interativa (Swagger): `http://localhost:8081/swagger-ui.html` · Health: `/actuator/health`

### Modelagem

- **vehicles**: `id`, `brand`, `model`, `manufacture_year`, `color`, `price`, `status` (`AVAILABLE` → `RESERVED` → `SOLD`), timestamps.
- **sales**: `id`, `vehicle_id`, `buyer_cpf`, `sale_date`, `price` (preço praticado), `payment_code` (único), `status` (`PENDING` → `PAID` | `CANCELED`), timestamps.

Campos/regras que não estavam no enunciado e foram modelados:
- **Código de pagamento** (`paymentCode`) gerado na venda — é a chave usada pelo webhook.
- **Status do veículo** com estado intermediário `RESERVED`: a compra reserva o veículo de forma **atômica**
  (`UPDATE ... WHERE status = 'AVAILABLE'`), impedindo venda dupla em acessos concorrentes.
- Pagamento `CANCELED` devolve o veículo para `AVAILABLE`; `PAID` o marca como `SOLD`. Reenvio do mesmo status é **idempotente**.
- Veículo reservado ou vendido **não pode ser editado** (409).
- **CPF validado** (dígitos verificadores) e armazenado normalizado; data da venda não pode ser futura (padrão: hoje).

### Stack

Java 21 · Spring Boot 3.5 (Web, Data JPA, Validation, Actuator) · PostgreSQL 16 · Flyway · springdoc-openapi ·
JUnit 5 + MockMvc + H2 (testes) · JaCoCo (gate de cobertura ≥ 80%) · Docker · Kubernetes · GitHub Actions.

## Como rodar localmente

**Opção 1 — sem Docker (banco H2 em memória):**

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=local
# Windows: mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=local
```

**Opção 2 — Docker Compose (PostgreSQL isolado):**

```bash
docker compose up --build
```

> Para a solução completa (core + vendas, cada um com seu banco), use o `docker-compose.yml` do repositório
> `vehicle-core-service`.

**Opção 3 — Kubernetes local (Docker Desktop / kind / minikube):**

```bash
docker build -t ghcr.io/rafaellarosa07/vehicle-sales-service:latest .
kubectl apply -f k8s/namespace.yaml && kubectl apply -f k8s/
kubectl -n vehicle-platform get pods,svc,hpa
# Service NodePort: http://localhost:30081 (Docker Desktop)
```

Variáveis de ambiente: `DATABASE_URL`, `DATABASE_USERNAME`, `DATABASE_PASSWORD`, `INTERNAL_API_TOKEN`, `PORT` (padrão 8081).

## Como testar

```bash
./mvnw verify
```

Roda os testes unitários e de integração (API completa com MockMvc + H2) e **falha o build se a cobertura de
linhas ou branches ficar abaixo de 80%**. O relatório fica em `target/site/jacoco/index.html`.

Cobertura atual: **~98% de linhas e 100% de branches** (17 testes).

Smoke test contra o serviço rodando:

```bash
SALES_URL=http://localhost:8081 INTERNAL_API_TOKEN=<token> bash scripts/smoke-test.sh
```

Exemplo manual:

```bash
curl http://localhost:8081/vehicles/available
curl -X POST http://localhost:8081/sales -H 'Content-Type: application/json' \
  -d '{"vehicleId":"<id>","buyerCpf":"529.982.247-25","saleDate":"2026-12-11"}'
curl http://localhost:8081/vehicles/sold
```

## CI/CD

Todas as mudanças entram por **Pull Request** na `main` (branch protegida, exige o check de CI).

- **CI** (`.github/workflows/ci.yml`) — em todo PR: build, testes, **gate de cobertura ≥ 80%**, resumo da cobertura no
  job e relatório JaCoCo como artefato, e validação do build da imagem Docker.
- **CD** (`.github/workflows/cd.yml`) — no **merge na `main`**: reexecuta o CI, publica a imagem no GitHub Container
  Registry (`ghcr.io/rafaellarosa07/vehicle-sales-service:<sha>` e `:latest`), sobe um cluster Kubernetes (kind),
  aplica os manifests de `k8s/` (banco isolado, deployment, service, HPA), aguarda o rollout e executa o smoke test.
  Opcionalmente faz deploy em um cluster externo (variável `DEPLOY_TARGET=cluster` + secret `KUBE_CONFIG`).
