param([ValidateRange(1, 65535)][int]$Port = 8080)

$ErrorActionPreference = 'Stop'
$project = Split-Path -Parent $PSScriptRoot
$local = Join-Path $project '.foodmed-local'
$settingsFile = Join-Path $local 'settings.json'
$data = Join-Path $local 'mysql-data'
$jar = Join-Path $PSScriptRoot 'target/foodmed-0.1.0.jar'

if (!(Test-Path -LiteralPath $settingsFile) -or !(Test-Path -LiteralPath $data -PathType Container)) {
    throw 'The dedicated FoodMed database is missing. Follow the MySQL setup in README.md.'
}
if (!(Test-Path -LiteralPath $jar)) {
    throw 'Build the backend first with mvn -f backend/pom.xml package from the project root.'
}

function Test-LocalMySql {
    $client = [Net.Sockets.TcpClient]::new()
    try {
        return $client.ConnectAsync('127.0.0.1', 33318).Wait(1000) -and $client.Connected
    } catch {
        return $false
    } finally {
        $client.Dispose()
    }
}

if (!(Test-LocalMySql)) {
    $mysql = Start-Process mysqld -WindowStyle Hidden -PassThru -ArgumentList @(
        '--no-defaults', ('--datadir="' + $data + '"'),
        '--bind-address=127.0.0.1', '--port=33318', '--mysqlx=OFF', '--console'
    ) -RedirectStandardOutput (Join-Path $local 'mysql.out.log') `
        -RedirectStandardError (Join-Path $local 'mysql.err.log')
    for ($attempt = 0; $attempt -lt 15; $attempt++) {
        if ($mysql.HasExited) { break }
        if (Test-LocalMySql) { break }
        Start-Sleep -Seconds 1
    }
    if ($mysql.HasExited -or !(Test-LocalMySql)) {
        throw "MySQL did not start. Check $(Join-Path $local 'mysql.err.log')."
    }
}

$healthUrl = "http://127.0.0.1:${Port}/api/allergies"
try {
    $catalog = Invoke-RestMethod $healthUrl -TimeoutSec 2
} catch {
    $catalog = $null
}
if ($catalog.Count -gt 0 -and $catalog[0].name) {
    Write-Host "FoodMed is already running at $healthUrl"
    return
}

$settings = Get-Content -LiteralPath $settingsFile -Raw | ConvertFrom-Json
$jdkJava = if ($env:JAVA_HOME) { Join-Path $env:JAVA_HOME 'bin/java.exe' }
$installedJava = 'C:/Program Files/Java/jdk-24/bin/java.exe'
$java = if ($jdkJava -and (Test-Path -LiteralPath $jdkJava)) { $jdkJava }
    elseif (Test-Path -LiteralPath $installedJava) { $installedJava }
    else { 'java' }

# Keep secrets in the child environment and restore the caller's environment on exit.
$variables = @{
    FOODMED_DB_URL = 'jdbc:mysql://127.0.0.1:33318/foodmed_db'
    FOODMED_DB_USER = 'foodmed'
    FOODMED_DB_PASSWORD = $settings.password
    FOODMED_JWT_SECRET = $settings.jwt
}
$localTesseract = Join-Path $local 'Tesseract-OCR/tesseract.exe'
if (!$env:FOODMED_TESSERACT_PATH -and (Test-Path -LiteralPath $localTesseract -PathType Leaf)) {
    $variables.FOODMED_TESSERACT_PATH = $localTesseract
}
$previous = @{}
try {
    foreach ($name in $variables.Keys) {
        $previous[$name] = [Environment]::GetEnvironmentVariable($name)
        [Environment]::SetEnvironmentVariable($name, $variables[$name])
    }
    & $java -jar $jar '--server.address=127.0.0.1' "--server.port=$Port"
    if ($LASTEXITCODE -ne 0) { throw "FoodMed exited with code $LASTEXITCODE." }
} finally {
    foreach ($name in $previous.Keys) {
        [Environment]::SetEnvironmentVariable($name, $previous[$name])
    }
}
