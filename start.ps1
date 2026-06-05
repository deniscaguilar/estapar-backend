# start.ps1 — Windows (PowerShell 5.1+)
# Se receber erro de politica de execucao, rode primeiro:
#   Set-ExecutionPolicy -Scope CurrentUser -ExecutionPolicy RemoteSigned

$ErrorActionPreference = "Stop"
Write-Host "=== Estapar Backend ===" -ForegroundColor Cyan

# ── Detectar JDK 21 ──────────────────────────────────────────────────────────
function Get-JavaMajorVersion($javaHome) {
    try {
        $out = & "$javaHome\bin\java.exe" -version 2>&1
        if ($out -match '"(\d+)') { return [int]$Matches[1] }
    } catch {}
    return 0
}

function Find-Java21 {
    # 1. JAVA_HOME ja aponta para JDK 21
    if ($env:JAVA_HOME -and (Test-Path $env:JAVA_HOME)) {
        if ((Get-JavaMajorVersion $env:JAVA_HOME) -eq 21) { return $env:JAVA_HOME }
    }

    # 2. java.exe no PATH ja e JDK 21
    $javaCmd = Get-Command java -ErrorAction SilentlyContinue
    if ($javaCmd) {
        $out = & java -version 2>&1
        if ($out -match '"(\d+)' -and [int]$Matches[1] -eq 21) {
            return (Get-Item $javaCmd.Source).Directory.Parent.FullName
        }
    }

    # 3. Caminhos padrao Windows (Adoptium, Oracle, Zulu, Corretto, MS, Liberica)
    $bases = @(
        "$env:ProgramFiles\Eclipse Adoptium",
        "$env:ProgramFiles\Java",
        "$env:ProgramFiles\Zulu",
        "$env:ProgramFiles\Amazon Corretto",
        "$env:ProgramFiles\Microsoft",
        "$env:ProgramFiles\BellSoft",
        "$env:ProgramFiles\SapMachine"
    )
    foreach ($base in $bases) {
        if (-not (Test-Path $base)) { continue }
        $found = Get-ChildItem $base -Directory -ErrorAction SilentlyContinue |
                 Where-Object { $_.Name -match "21[\.\-]" -or $_.Name -match "jdk-21$" } |
                 Select-Object -First 1
        if ($found -and (Get-JavaMajorVersion $found.FullName) -eq 21) {
            return $found.FullName
        }
    }

    # 4. Chocolatey
    $chocoLib = "$env:ProgramData\chocolatey\lib"
    if (Test-Path $chocoLib) {
        $pkg = Get-ChildItem $chocoLib -Directory -ErrorAction SilentlyContinue |
               Where-Object { $_.Name -match "temurin21|adoptopenjdk21|jdk21" } |
               Select-Object -First 1
        if ($pkg) {
            $tools = Join-Path $pkg.FullName "tools"
            if ((Test-Path $tools) -and (Get-JavaMajorVersion $tools) -eq 21) { return $tools }
        }
    }

    # 5. Scoop
    $scoopRoot = if ($env:SCOOP) { $env:SCOOP } else { "$env:USERPROFILE\scoop" }
    if (Test-Path "$scoopRoot\apps") {
        $pkg = Get-ChildItem "$scoopRoot\apps" -Directory -ErrorAction SilentlyContinue |
               Where-Object { $_.Name -match "temurin21|openjdk21|java21" } |
               Select-Object -First 1
        if ($pkg) {
            $current = Join-Path $pkg.FullName "current"
            if ((Test-Path $current) -and (Get-JavaMajorVersion $current) -eq 21) { return $current }
        }
    }

    # 6. SDKMAN (via WSL ou Git Bash — caminho Windows equivalente)
    $sdkman = "$env:USERPROFILE\.sdkman\candidates\java"
    if (Test-Path $sdkman) {
        $found = Get-ChildItem $sdkman -Directory -ErrorAction SilentlyContinue |
                 Where-Object { $_.Name -match "^21\." } |
                 Select-Object -First 1
        if ($found -and (Get-JavaMajorVersion $found.FullName) -eq 21) { return $found.FullName }
    }

    return $null
}

$java21 = Find-Java21

if (-not $java21) {
    Write-Host ""
    Write-Host "ERRO: JDK 21 nao encontrado." -ForegroundColor Red
    Write-Host ""
    Write-Host "O kotlin-maven-plugin 2.1.0 e incompativel com JDK 25+." -ForegroundColor Yellow
    Write-Host "Instale o JDK 21 por um dos metodos abaixo:"
    Write-Host ""
    Write-Host "  WinGet:      winget install EclipseAdoptium.Temurin.21.JDK"
    Write-Host "  Chocolatey:  choco install temurin21"
    Write-Host "  Scoop:       scoop bucket add java; scoop install temurin21"
    Write-Host "  Download:    https://adoptium.net/temurin/releases/?version=21"
    Write-Host ""
    Write-Host "Apos instalar, defina JAVA_HOME e rode novamente:"
    Write-Host '  $env:JAVA_HOME = "C:\caminho\para\jdk-21"'
    Write-Host "  .\start.ps1"
    exit 1
}

$env:JAVA_HOME = $java21
$env:PATH      = "$java21\bin;$env:PATH"
$jv = (& java -version 2>&1)[0]
Write-Host "Java:      $jv"
Write-Host "JAVA_HOME: $java21"

# ── Docker / MySQL ───────────────────────────────────────────────────────────
Write-Host ""
Write-Host "Subindo MySQL..."
try   { docker compose up -d }
catch { docker-compose up -d }

Write-Host "Aguardando MySQL ficar pronto..."
$retries = 30
$ready   = $false
while ($retries -gt 0 -and -not $ready) {
    try {
        $out = docker compose exec -T mysql mysqladmin ping -h localhost 2>&1
        if ($out -match "alive") { $ready = $true; break }
    } catch {}
    $retries--
    Write-Host "  aguardando... ($retries tentativas restantes)"
    Start-Sleep -Seconds 2
}

if (-not $ready) {
    Write-Host "ERRO: MySQL nao respondeu. Verifique: docker compose logs mysql" -ForegroundColor Red
    exit 1
}
Write-Host "MySQL pronto."

# ── Build & Run ──────────────────────────────────────────────────────────────
Write-Host ""
Write-Host "Compilando..."
mvn clean package "-DskipTests" -q

Write-Host ""
Write-Host "Swagger: http://localhost:8080/api/swagger-ui.html" -ForegroundColor Green
Write-Host ""
mvn spring-boot:run
