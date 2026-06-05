#!/bin/bash
set -e

# ── Flags ─────────────────────────────────────────────────────────────────────
CLEAN=false
WITH_SIMULATOR=false

for arg in "$@"; do
  case $arg in
    --clean)      CLEAN=true ;;
    --simulator)  WITH_SIMULATOR=true ;;
    --help|-h)
      echo "Uso: ./start.sh [opcoes]"
      echo ""
      echo "  --clean       Recria o banco do zero (apaga volume Docker)"
      echo "  --simulator   Inicia o simulador junto e usa-o para configurar a garage"
      echo ""
      echo "Exemplos:"
      echo "  ./start.sh                         # MySQL + backend (dados do Flyway)"
      echo "  ./start.sh --simulator             # MySQL + simulador + backend"
      echo "  ./start.sh --clean --simulator     # tudo do zero via simulador"
      exit 0
      ;;
  esac
done

echo "=== Estapar Backend ==="
echo ""

# ── Detectar JDK 21 ──────────────────────────────────────────────────────────
# kotlin-maven-plugin 2.1.0 nao suporta JDK 25+. JDK 21 e obrigatorio.

java_major_version() {
  "$1/bin/java" -version 2>&1 | grep -oE '"[0-9]+' | head -1 | tr -d '"'
}

is_windows() {
  [[ "$OSTYPE" == "msys" || "$OSTYPE" == "cygwin" || "$OSTYPE" == "win32" ]]
}

resolve_java21() {
  # 1. JAVA_HOME ja aponta para JDK 21
  if [ -n "$JAVA_HOME" ] && [ -d "$JAVA_HOME" ]; then
    [ "$(java_major_version "$JAVA_HOME")" = "21" ] && echo "$JAVA_HOME" && return
  fi

  # 2. java no PATH ja e JDK 21
  if command -v java &>/dev/null; then
    local v; v=$(java -version 2>&1 | grep -oE '"[0-9]+' | head -1 | tr -d '"')
    if [ "$v" = "21" ]; then
      local bin; bin=$(command -v java)
      bin=$(readlink -f "$bin" 2>/dev/null || realpath "$bin" 2>/dev/null || echo "$bin")
      echo "$(dirname "$(dirname "$bin")")" && return
    fi
  fi

  # 3. SDKMAN
  local sdkman_dir="${SDKMAN_DIR:-$HOME/.sdkman}"
  local found; found=$(ls -d "$sdkman_dir/candidates/java/21."* 2>/dev/null | head -1)
  [ -n "$found" ] && echo "$found" && return

  # 4. macOS java_home
  if command -v /usr/libexec/java_home &>/dev/null; then
    local jh; jh=$(/usr/libexec/java_home -v 21 2>/dev/null)
    [ -n "$jh" ] && echo "$jh" && return
  fi

  # 5. Homebrew
  for brew_prefix in /opt/homebrew /usr/local; do
    for candidate in "$brew_prefix/opt/openjdk@21" "$brew_prefix/opt/temurin@21"; do
      [ -d "$candidate" ] && echo "$candidate" && return
    done
  done

  # 6. jenv
  if command -v jenv &>/dev/null; then
    local jenv_home; jenv_home=$(jenv prefix 2>/dev/null)
    [ -n "$jenv_home" ] && [ "$(java_major_version "$jenv_home")" = "21" ] && echo "$jenv_home" && return
  fi

  # 7. asdf
  if command -v asdf &>/dev/null; then
    local asdf_java; asdf_java=$(asdf where java 2>/dev/null | grep "21\." | head -1)
    [ -n "$asdf_java" ] && echo "$asdf_java" && return
  fi

  # 8. Git Bash / Cygwin no Windows
  if is_windows; then
    for win_base in "/c/Program Files/Eclipse Adoptium" "/c/Program Files/Java" "/c/Program Files/Zulu"; do
      [ -d "$win_base" ] || continue
      local found; found=$(ls -d "$win_base"/*21* 2>/dev/null | head -1)
      [ -n "$found" ] && [ "$(java_major_version "$found")" = "21" ] && echo "$found" && return
    done
  fi

  # 9. Linux padrao
  for candidate in /usr/lib/jvm/java-21-openjdk-amd64 /usr/lib/jvm/java-21-openjdk \
                   /usr/lib/jvm/java-21-openjdk-arm64 /usr/lib/jvm/temurin-21; do
    [ -d "$candidate" ] && echo "$candidate" && return
  done
}

JAVA21="$(resolve_java21)"
if [ -z "$JAVA21" ]; then
  echo "ERRO: JDK 21 nao encontrado."
  echo ""
  echo "Instale via SDKMAN:   sdk install java 21.0.10-zulu"
  echo "Instale via Homebrew: brew install --cask temurin@21"
  echo "Linux:                sudo apt install openjdk-21-jdk"
  echo "Ou defina:            export JAVA_HOME=/caminho/jdk-21"
  exit 1
fi

export JAVA_HOME="$JAVA21"
export PATH="$JAVA_HOME/bin:$PATH"
echo "Java:      $(java -version 2>&1 | head -1)"
echo "JAVA_HOME: $JAVA_HOME"
echo ""

# ── Docker Compose ────────────────────────────────────────────────────────────
COMPOSE_CMD="docker compose"
$COMPOSE_CMD version &>/dev/null || COMPOSE_CMD="docker-compose"

if $CLEAN; then
  echo "Limpando volumes (--clean)..."
  $COMPOSE_CMD down -v --remove-orphans 2>/dev/null || true
fi

if $WITH_SIMULATOR; then
  echo "Subindo MySQL + Simulador..."
  $COMPOSE_CMD up -d mysql simulator
else
  echo "Subindo MySQL..."
  $COMPOSE_CMD up -d mysql
fi

# ── Aguardar MySQL ────────────────────────────────────────────────────────────
echo ""
echo "Aguardando MySQL..."
RETRIES=30
until $COMPOSE_CMD exec -T mysql mysqladmin ping -uroot -proot --silent 2>/dev/null; do
  RETRIES=$((RETRIES - 1))
  [ "$RETRIES" -eq 0 ] && echo "ERRO: MySQL nao respondeu. Verifique: $COMPOSE_CMD logs mysql" && exit 1
  printf "."
  sleep 2
done
echo " pronto."

# ── Aguardar Simulador (se ativo) ─────────────────────────────────────────────
if $WITH_SIMULATOR; then
  echo "Aguardando Simulador..."
  RETRIES=20
  until curl -sf http://localhost:8085/health &>/dev/null; do
    RETRIES=$((RETRIES - 1))
    [ "$RETRIES" -eq 0 ] && echo "ERRO: Simulador nao respondeu. Verifique: $COMPOSE_CMD logs simulator" && exit 1
    printf "."
    sleep 2
  done
  echo " pronto."
fi

# ── Build & Run ───────────────────────────────────────────────────────────────
echo ""
echo "Compilando..."
mvn clean package -DskipTests -q

echo ""
if $WITH_SIMULATOR; then
  echo "Iniciando backend com simulador em http://localhost:8085..."
  SIMULATOR_URL_ARG="-Dsimulator.url=http://localhost:8085"
else
  echo "Iniciando backend (dados do Flyway)..."
  SIMULATOR_URL_ARG=""
fi

echo "Swagger:   http://localhost:8080/api/swagger-ui.html"
echo "Webhook:   POST http://localhost:8080/api/webhook"
echo "Revenue:   GET  http://localhost:8080/api/revenue?date=YYYY-MM-DD&sector=A"
echo ""

mvn spring-boot:run $SIMULATOR_URL_ARG
