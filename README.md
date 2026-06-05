# Estapar Backend

Sistema de gerenciamento de estacionamento com registro de veículos, cálculo de preço dinâmico e relatórios de receita.

---

## Stack

| Tecnologia | Versão |
|---|---|
| Kotlin | 2.1.0 |
| Spring Boot | 4.0.6 |
| Java | 21 |
| MySQL | 8.0 |
| Flyway | (gerenciado pelo Spring Boot) |
| SpringDoc OpenAPI | 2.8.6 |
| MockK | 1.13.10 |
| Maven | 3.9+ |
| Docker / Docker Compose | — |

---

## Arquitetura

O projeto segue **Clean Architecture** com separação clara de responsabilidades:

```
src/main/kotlin/com/estapar/backend/
│
├── domain/                        ← Regras de negócio puras
│   ├── entity/                    ← Entidades JPA
│   │   ├── Garage.kt
│   │   ├── Sector.kt
│   │   ├── ParkingSpot.kt
│   │   ├── Vehicle.kt
│   │   ├── Revenue.kt
│   │   └── VehicleStatus.kt       ← Enum: ENTRY, PARKED, EXIT
│   ├── repository/                ← Interfaces JpaRepository
│   │   ├── GarageRepository.kt
│   │   ├── SectorRepository.kt
│   │   ├── ParkingSpotRepository.kt
│   │   ├── VehicleRepository.kt
│   │   └── RevenueRepository.kt
│   └── exception/                 ← Exceções de domínio
│       ├── GarageException.kt
│       ├── SectorFullException.kt
│       └── VehicleNotFoundException.kt
│
├── application/                   ← Casos de uso / Serviços
│   ├── service/
│   │   ├── VehicleService.kt      ← handleEntry, handleParked, handleExit
│   │   ├── PricingService.kt      ← Cálculo de preço + preço dinâmico
│   │   ├── RevenueService.kt      ← Registro e consulta de receita
│   │   └── GarageService.kt       ← Inicialização da garage via simulador
│   └── dto/
│       ├── WebhookEventDTO.kt
│       ├── WebhookResponseDTO.kt
│       └── RevenueResponseDTO.kt
│
└── infrastructure/                ← Adaptadores externos
    ├── controller/
    │   ├── WebhookController.kt   ← POST /api/webhook
    │   └── RevenueController.kt   ← GET  /api/revenue
    ├── config/
    │   └── GlobalExceptionHandler.kt
    └── client/
        └── SimulatorClient.kt     ← Integração com simulador externo
```

---

## Modelo de Dados

```
garages ──< sectors ──< parking_spots
                   └──< vehicles ──> parking_spots
                   └──< revenues ──> vehicles
```

| Tabela | Descrição |
|---|---|
| `garages` | Garage raiz do sistema |
| `sectors` | Setores (A, B, C…) com preço base e capacidade |
| `parking_spots` | Vagas individuais com coordenadas (lat, lng) |
| `vehicles` | Veículos com status e histórico de entrada/saída |
| `revenues` | Registro de receita por setor e data |

---

## Regras de Negócio

### Fluxo de eventos

```
ENTRY → PARKED → EXIT
```

1. **ENTRY** — veículo registrado em um setor; setor cheio rejeita a entrada (HTTP 409)
2. **PARKED** — vaga identificada por coordenadas (lat, lng) marcada como ocupada
3. **EXIT** — preço calculado, vaga liberada, receita registrada

### Cálculo de preço

| Situação | Valor |
|---|---|
| ≤ 30 minutos | R$ 0,00 (gratuito) |
| > 30 minutos | `ceil((duração - 30) / 60)` horas × tarifa dinâmica |

### Preço dinâmico (por ocupação do setor)

| Ocupação | Ajuste |
|---|---|
| < 25% | −10% (desconto) |
| 25% – 49% | 0% (preço base) |
| 50% – 74% | +10% |
| ≥ 75% | +25% |

---

## Pré-requisitos

- **Java 21** (obrigatório — o `kotlin-maven-plugin 2.1.0` não é compatível com JDK 25+)
- **Maven 3.9+**
- **Docker** e **Docker Compose**

> Se você usa [SDKMAN](https://sdkman.io/), ative o JDK 21:
> ```bash
> sdk use java 21.0.10-zulu
> ```

---

## Como Executar

### Opção 1 — Ambiente mínimo (MySQL + backend)

Banco populado automaticamente pelo Flyway (seed data).

```bash
chmod +x start.sh
./start.sh
```

### Opção 2 — Ambiente completo (MySQL + Simulador + backend)

O simulador sobe junto no Docker. O backend chama `GET /garage` no simulador para configurar a garage.

```bash
# Primeira vez: banco vazio → simulador configura a garage
./start.sh --simulator

# Recriar tudo do zero (apaga volume) e usar o simulador
./start.sh --clean --simulator
```

### Flags disponíveis

| Flag | Efeito |
|---|---|
| *(nenhuma)* | MySQL + backend com dados do Flyway |
| `--simulator` | MySQL + Simulador (Docker) + backend integrado |
| `--clean` | Apaga o volume do MySQL antes de subir (banco vazio) |
| `--clean --simulator` | Ambiente 100% limpo com configuração via simulador |
| `--help` | Exibe a ajuda |

### Opção 3 — Manual

```bash
# 1. Subir infraestrutura
docker compose up -d mysql simulator   # com simulador
docker compose up -d mysql             # sem simulador

# 2. Compilar e rodar (com JDK 21)
export JAVA_HOME=/caminho/para/jdk-21

# Com simulador:
mvn spring-boot:run -Dsimulator.url=http://localhost:8085

# Sem simulador (dados do Flyway):
mvn spring-boot:run
```

A aplicação inicia na porta **8080** com context path `/api`.

### Arquitetura dos serviços

```
┌─────────────────────────────────────────────┐
│              Docker Compose                 │
│                                             │
│   ┌──────────────┐   ┌──────────────────┐  │
│   │  MySQL :3306 │   │ Simulator :8085  │  │
│   └──────────────┘   └──────────────────┘  │
└─────────────────────────────────────────────┘
             ▲                  ▲
             │                  │ GET /garage (init)
             │            POST /simulate/*
             │                  │
       ┌─────┴──────────────────┴──────┐
       │   Spring Boot :8080 (host)    │
       │   POST /api/webhook           │
       │   GET  /api/revenue           │
       └───────────────────────────────┘
```

---

## Como Testar

### Testes unitários

```bash
export JAVA_HOME=/caminho/para/jdk-21
mvn test
```

Resultado esperado: **21 testes, 0 falhas**

| Suite de Testes | Testes |
|---|---|
| `PricingServiceTest` | 8 |
| `VehicleServiceTest` | 5 |
| `RevenueServiceTest` | 3 |
| `WebhookControllerTest` | 5 |

### Cobertura por suite

- **PricingService** — gratuidade ≤30min, desconto <25%, ajuste <75%, aumento ≥75%, `applyDynamicPricing`
- **VehicleService** — entrada com sucesso, setor cheio, parked, saída com cálculo, veículo não encontrado
- **RevenueService** — registro, consulta com resultado, consulta sem resultado
- **WebhookController** — ENTRY, PARKED, EXIT com amount, evento desconhecido (400)

---

## URLs de Acesso

| Recurso | URL |
|---|---|
| Swagger UI | `http://localhost:8080/api/swagger-ui.html` |
| OpenAPI JSON | `http://localhost:8080/api/api-docs` |
| Webhook (POST) | `http://localhost:8080/api/webhook` |
| Revenue (GET) | `http://localhost:8080/api/revenue?date=2025-01-01&sector=A` |

---

## Endpoints

### POST /api/webhook

Recebe eventos de entrada, parada e saída de veículos.

**Evento ENTRY**
```json
{
  "event_type": "ENTRY",
  "license_plate": "ABC1234",
  "entry_time": "2025-01-01T10:00:00",
  "sector": "A"
}
```

**Evento PARKED**
```json
{
  "event_type": "PARKED",
  "license_plate": "ABC1234",
  "lat": -23.561684,
  "lng": -46.655981
}
```

**Evento EXIT**
```json
{
  "event_type": "EXIT",
  "license_plate": "ABC1234",
  "exit_time": "2025-01-01T12:30:00"
}
```

**Resposta (EXIT)**
```json
{
  "status": "OK",
  "amount": 18.00
}
```

---

### GET /api/revenue

Retorna a receita total de um setor em uma data específica.

```
GET /api/revenue?date=2025-01-01&sector=A
```

**Resposta**
```json
{
  "amount": 75.00,
  "currency": "BRL",
  "timestamp": "2025-01-01T18:00:00"
}
```

---

## Testes com cURL

> Pré-requisito: aplicação rodando em `http://localhost:8080`.  
> Os exemplos usam as vagas e setores criados pelo **V6__seed_data.sql**.

### Variáveis de ambiente (opcional, simplifica os comandos)

```bash
BASE="http://localhost:8080/api"
```

---

### Cenário 1 — Fluxo completo: ENTRY → PARKED → EXIT

Veículo **ABC1234** entra no setor **A**, estaciona na primeira vaga e sai após **2 horas**.  
Cálculo esperado: ocupação 10% → desconto −10% → `ceil(90/60) × R$10,00 × 0,90 = R$18,00`

**Passo 1 — ENTRY**
```bash
curl -s -X POST "$BASE/webhook" \
  -H "Content-Type: application/json" \
  -d '{
    "event_type": "ENTRY",
    "license_plate": "ABC1234",
    "entry_time": "2025-06-05T10:00:00",
    "sector": "A"
  }' | jq .
```
```json
{ "status": "OK", "amount": null }
```

**Passo 2 — PARKED**
```bash
curl -s -X POST "$BASE/webhook" \
  -H "Content-Type: application/json" \
  -d '{
    "event_type": "PARKED",
    "license_plate": "ABC1234",
    "lat": -23.561684,
    "lng": -46.655981
  }' | jq .
```
```json
{ "status": "OK", "amount": null }
```

**Passo 3 — EXIT**
```bash
curl -s -X POST "$BASE/webhook" \
  -H "Content-Type: application/json" \
  -d '{
    "event_type": "EXIT",
    "license_plate": "ABC1234",
    "exit_time": "2025-06-05T12:00:00"
  }' | jq .
```
```json
{ "status": "OK", "amount": 18.00 }
```

---

### Cenário 2 — Período gratuito (≤ 30 minutos)

Veículo **XYZ9999** entra e sai em **20 minutos** → preço R$ 0,00.

```bash
# ENTRY
curl -s -X POST "$BASE/webhook" \
  -H "Content-Type: application/json" \
  -d '{
    "event_type": "ENTRY",
    "license_plate": "XYZ9999",
    "entry_time": "2025-06-05T14:00:00",
    "sector": "B"
  }' | jq .

# PARKED
curl -s -X POST "$BASE/webhook" \
  -H "Content-Type: application/json" \
  -d '{
    "event_type": "PARKED",
    "license_plate": "XYZ9999",
    "lat": -23.561684,
    "lng": -46.657981
  }' | jq .

# EXIT (20 min depois)
curl -s -X POST "$BASE/webhook" \
  -H "Content-Type: application/json" \
  -d '{
    "event_type": "EXIT",
    "license_plate": "XYZ9999",
    "exit_time": "2025-06-05T14:20:00"
  }' | jq .
```
```json
{ "status": "OK", "amount": 0.00 }
```

---

### Cenário 3 — Alta ocupação (≥ 75% → +25%)

Setor **C** tem capacidade máxima de **5 vagas**. Com 4 veículos já estacionados (80%),  
o próximo cálculo aplica +25%.  
Cálculo esperado: `ceil(90/60) × R$20,00 × 1,25 = R$50,00`

```bash
# Estacionar 3 veículos para simular alta ocupação (75%+ de 5 vagas)
for i in 1 2 3; do
  PLATE="FILL00$i"
  LAT=$(echo "-23.56178$i" | bc)

  curl -s -X POST "$BASE/webhook" -H "Content-Type: application/json" \
    -d "{\"event_type\":\"ENTRY\",\"license_plate\":\"$PLATE\",\"entry_time\":\"2025-06-05T08:00:00\",\"sector\":\"C\"}" > /dev/null

  curl -s -X POST "$BASE/webhook" -H "Content-Type: application/json" \
    -d "{\"event_type\":\"PARKED\",\"license_plate\":\"$PLATE\",\"lat\":-23.56178$i,\"lng\":-46.660081}" > /dev/null
done

# Veículo principal entra com setor 60%+ ocupado
curl -s -X POST "$BASE/webhook" \
  -H "Content-Type: application/json" \
  -d '{
    "event_type": "ENTRY",
    "license_plate": "HIGH001",
    "entry_time": "2025-06-05T09:00:00",
    "sector": "C"
  }' | jq .

curl -s -X POST "$BASE/webhook" \
  -H "Content-Type: application/json" \
  -d '{
    "event_type": "PARKED",
    "license_plate": "HIGH001",
    "lat": -23.561684,
    "lng": -46.659981
  }' | jq .

# EXIT após 2h com ocupação alta
curl -s -X POST "$BASE/webhook" \
  -H "Content-Type: application/json" \
  -d '{
    "event_type": "EXIT",
    "license_plate": "HIGH001",
    "exit_time": "2025-06-05T11:00:00"
  }' | jq .
```

---

### Cenário 4 — Consulta de receita

```bash
# Receita do setor A em uma data
curl -s "$BASE/revenue?date=2025-06-05&sector=A" | jq .
```
```json
{
  "amount": 18.00,
  "currency": "BRL",
  "timestamp": "2025-06-05T12:35:00"
}
```

```bash
# Receita de todos os setores no mesmo dia
for sector in A B C; do
  echo "=== Setor $sector ==="
  curl -s "$BASE/revenue?date=2025-06-05&sector=$sector" | jq .amount
done
```

---

### Cenário 5 — Erros esperados

**Setor inexistente (400)**
```bash
curl -s -X POST "$BASE/webhook" \
  -H "Content-Type: application/json" \
  -d '{
    "event_type": "ENTRY",
    "license_plate": "ERR0001",
    "entry_time": "2025-06-05T10:00:00",
    "sector": "Z"
  }' | jq .
```
```json
{ "error": "Sector 'Z' not found" }
```

**Veículo não encontrado no EXIT (404)**
```bash
curl -s -o /dev/null -w "%{http_code}" \
  -X POST "$BASE/webhook" \
  -H "Content-Type: application/json" \
  -d '{
    "event_type": "EXIT",
    "license_plate": "NOTEXIST",
    "exit_time": "2025-06-05T10:00:00"
  }'
# Retorna: 404
```

**Setor lotado (409)**
```bash
# Setor C tem 5 vagas — após 5 entradas, a 6ª é rejeitada
curl -s -o /dev/null -w "%{http_code}" \
  -X POST "$BASE/webhook" \
  -H "Content-Type: application/json" \
  -d '{
    "event_type": "ENTRY",
    "license_plate": "OVERFLOW",
    "entry_time": "2025-06-05T10:00:00",
    "sector": "C"
  }'
# Retorna: 409
```

**Evento desconhecido (400)**
```bash
curl -s -X POST "$BASE/webhook" \
  -H "Content-Type: application/json" \
  -d '{
    "event_type": "INVALID",
    "license_plate": "ABC1234"
  }' | jq .
```
```json
{ "status": "ERROR" }
```

**Campo obrigatório ausente (400)**
```bash
curl -s -X POST "$BASE/webhook" \
  -H "Content-Type: application/json" \
  -d '{}' | jq .
```
```json
{ "error": "eventType: event_type is required" }
```

---

### Nota para Windows (PowerShell)

No PowerShell, substitua as aspas simples por duplas e escape o JSON:

```powershell
$BASE = "http://localhost:8080/api"

# ENTRY
Invoke-RestMethod -Method Post -Uri "$BASE/webhook" `
  -ContentType "application/json" `
  -Body '{"event_type":"ENTRY","license_plate":"ABC1234","entry_time":"2025-06-05T10:00:00","sector":"A"}'

# EXIT
Invoke-RestMethod -Method Post -Uri "$BASE/webhook" `
  -ContentType "application/json" `
  -Body '{"event_type":"EXIT","license_plate":"ABC1234","exit_time":"2025-06-05T12:00:00"}'

# Revenue
Invoke-RestMethod -Uri "$BASE/revenue?date=2025-06-05&sector=A"
```

---

## Tratamento de Erros

| Situação | HTTP | Mensagem |
|---|---|---|
| Setor lotado | `409 Conflict` | `Sector 'A' is at full capacity` |
| Veículo não encontrado | `404 Not Found` | `Vehicle with plate 'XYZ' not found` |
| Parâmetro inválido | `400 Bad Request` | descrição do campo inválido |
| Erro interno | `500 Internal Server Error` | `Internal server error` |

---

## Integração com Simulador

### Como funciona

O simulador é um **sistema externo** que representa o hardware da garage (catracas, sensores, câmeras). A integração funciona em duas direções:

```
┌─────────────────────────────────────────────────────────┐
│                     INICIALIZAÇÃO                       │
│                                                         │
│  Backend  ──GET /garage──▶  Simulador (:8085)           │
│           ◀── config ──────  (setores, vagas, preços)   │
└─────────────────────────────────────────────────────────┘

┌─────────────────────────────────────────────────────────┐
│                   OPERAÇÃO (eventos)                    │
│                                                         │
│  Simulador ──POST /webhook──▶  Backend (:8080)          │
│  (veículo entra)               event_type: ENTRY        │
│  (veículo estaciona)           event_type: PARKED       │
│  (veículo sai)                 event_type: EXIT         │
└─────────────────────────────────────────────────────────┘
```

1. **Na inicialização** — se o banco estiver vazio, o backend chama `GET /garage` no simulador para criar a garage, setores e vagas automaticamente.
2. **Na operação** — o simulador detecta movimentos físicos e envia eventos para `POST /api/webhook` do backend.

---

### Contrato da API do Simulador

#### `GET /garage` — Configuração da garage

O backend chama este endpoint para inicializar a estrutura de dados.

**Resposta esperada:**
```json
{
  "sectors": [
    {
      "name": "A",
      "base_price": 10.00,
      "max_capacity": 10,
      "open_hour": "08:00",
      "close_hour": "22:00",
      "duration_limit_minutes": 480,
      "spots": [
        { "id": 1, "sector": "A", "lat": -23.561684, "lng": -46.655981 },
        { "id": 2, "sector": "A", "lat": -23.561784, "lng": -46.655981 },
        { "id": 3, "sector": "A", "lat": -23.561884, "lng": -46.655981 }
      ]
    },
    {
      "name": "B",
      "base_price": 15.00,
      "max_capacity": 8,
      "open_hour": "08:00",
      "close_hour": "22:00",
      "duration_limit_minutes": 480,
      "spots": [
        { "id": 11, "sector": "B", "lat": -23.561684, "lng": -46.657981 }
      ]
    }
  ]
}
```

#### `POST /api/webhook` — Eventos enviados pelo simulador ao backend

```json
// Veículo detectado na entrada do setor
{ "event_type": "ENTRY",  "license_plate": "ABC1234", "entry_time": "2025-06-05T10:00:00", "sector": "A" }

// Sensor confirma vaga ocupada (lat/lng da vaga física)
{ "event_type": "PARKED", "license_plate": "ABC1234", "lat": -23.561684, "lng": -46.655981 }

// Veículo detectado na saída
{ "event_type": "EXIT",   "license_plate": "ABC1234", "exit_time": "2025-06-05T12:30:00" }
```

---

### Mock do Simulador

O projeto inclui `simulator-mock.py` — um servidor Python que simula o hardware sem dependências externas.

**Iniciar o mock:**
```bash
python3 simulator-mock.py
```

```
=======================================================
  Mock Simulator Estapar — http://localhost:8085
=======================================================
  GET  /garage                → config da garage
  POST /simulate/entry        → dispara ENTRY
  POST /simulate/parked       → dispara PARKED
  POST /simulate/exit         → dispara EXIT
  POST /simulate/flow         → fluxo completo
=======================================================
```

---

### cURLs do Simulador

> Pré-requisito: simulador rodando em `:8085` e backend em `:8080`.

**1. Verificar configuração da garage**
```bash
curl -s http://localhost:8085/garage | jq '{
  total_sectors: (.sectors | length),
  sectors: [.sectors[] | {name, base_price, max_capacity, total_spots: (.spots | length)}]
}'
```
```json
{
  "total_sectors": 3,
  "sectors": [
    { "name": "A", "base_price": 10.0, "max_capacity": 10, "total_spots": 10 },
    { "name": "B", "base_price": 15.0, "max_capacity": 8,  "total_spots": 8  },
    { "name": "C", "base_price": 20.0, "max_capacity": 5,  "total_spots": 5  }
  ]
}
```

**2. Simulador dispara evento ENTRY ao backend**
```bash
curl -s -X POST http://localhost:8085/simulate/entry \
  -H "Content-Type: application/json" \
  -d '{
    "license_plate": "SIM1234",
    "sector": "A",
    "entry_time": "2025-06-05T10:00:00"
  }' | jq .
```
```json
{
  "sent": {
    "event_type": "ENTRY",
    "license_plate": "SIM1234",
    "entry_time": "2025-06-05T10:00:00",
    "sector": "A"
  },
  "backend_response": { "status": "OK", "amount": null }
}
```

**3. Simulador dispara evento PARKED ao backend**
```bash
curl -s -X POST http://localhost:8085/simulate/parked \
  -H "Content-Type: application/json" \
  -d '{
    "license_plate": "SIM1234",
    "sector": "A"
  }' | jq .
```
```json
{
  "sent": {
    "event_type": "PARKED",
    "license_plate": "SIM1234",
    "lat": -23.561684,
    "lng": -46.655981
  },
  "backend_response": { "status": "OK", "amount": null }
}
```

**4. Simulador dispara evento EXIT ao backend**
```bash
curl -s -X POST http://localhost:8085/simulate/exit \
  -H "Content-Type: application/json" \
  -d '{
    "license_plate": "SIM1234",
    "exit_time": "2025-06-05T12:00:00"
  }' | jq .
```
```json
{
  "sent": {
    "event_type": "EXIT",
    "license_plate": "SIM1234",
    "exit_time": "2025-06-05T12:00:00"
  },
  "backend_response": { "status": "OK", "amount": 18.00 }
}
```

**5. Fluxo completo em uma única chamada**
```bash
curl -s -X POST http://localhost:8085/simulate/flow \
  -H "Content-Type: application/json" \
  -d '{
    "license_plate": "SIM9999",
    "sector": "B",
    "entry_time": "2025-06-05T09:00:00",
    "exit_time": "2025-06-05T11:30:00"
  }' | jq '.flow[] | {event: .sent.event_type, response: .backend_response}'
```
```json
{ "event": "ENTRY",  "response": { "status": "OK", "amount": null  } }
{ "event": "PARKED", "response": { "status": "OK", "amount": null  } }
{ "event": "EXIT",   "response": { "status": "OK", "amount": 37.50 } }
```

> **Cálculo:** setor B = R$15,00/h. 2,5h totais − 30min = 2h faturáveis = `ceil(2)` × R$15,00 × 1,00 (ocupação 12%) = **R$30,00**  
> *(o valor real depende do preço dinâmico no momento do EXIT)*

---

### Usar o simulador para inicializar a garage

Por padrão, o banco é populado pelo **Flyway** (V6__seed_data.sql). Para usar o simulador no lugar:

```bash
# 1. Apagar dados existentes
docker compose down -v && docker compose up -d

# 2. Iniciar o mock do simulador
python3 simulator-mock.py &

# 3. Iniciar o backend apontando para o simulador
export JAVA_HOME=/caminho/para/jdk-21
mvn spring-boot:run -Dsimulator.url=http://localhost:8085
```

O log de inicialização mostrará:
```
INFO  GarageService : Fetching garage configuration from simulator at http://localhost:8085
INFO  GarageService : Sector 'A' created with 10 spots
INFO  GarageService : Sector 'B' created with 8 spots
INFO  GarageService : Sector 'C' created with 5 spots
INFO  GarageService : Garage initialized from simulator with 3 sectors
```

---

## Estrutura de Recursos

```
src/main/resources/
├── application.yml
└── db/migration/
    ├── V1__create_garage_tables.sql
    ├── V2__create_sector_tables.sql
    ├── V3__create_parking_spot_tables.sql
    ├── V4__create_vehicle_tables.sql
    ├── V5__create_revenue_tables.sql
    └── V6__seed_data.sql          ← Dados iniciais (garage + setores + vagas)
```

---

## Troubleshooting

**Erro de compilação com JDK 25+**
```
IllegalArgumentException: 25.0.2
```
O `kotlin-maven-plugin 2.1.0` não suporta JDK 25. Use JDK 21 conforme instruído acima.

**MySQL não conecta**
```bash
docker-compose ps          # verificar se o container está UP
docker-compose logs mysql  # ver logs do banco
```

**Porta 3306 já em uso**
```bash
lsof -i :3306              # identificar processo
```
Altere a porta no `docker-compose.yml` se necessário: `"3307:3306"`, e atualize `application.yml`.

**Tabelas não encontradas / banco em estado inconsistente**

Se o Flyway deixou o banco em estado corrompido (ex: migrations parcialmente aplicadas), recriar o volume resolve:
```bash
docker compose down -v   # apaga o volume com todos os dados
docker compose up -d     # sobe MySQL limpo
# As migrations rodam automaticamente no próximo start da aplicação
```
