$ErrorActionPreference = 'Stop'
. (Join-Path $PSScriptRoot 'Common.ps1')

function Write-LauncherLog([string]$Message) {
    if ((Test-Path -LiteralPath $launcherLog) -and (Get-Item -LiteralPath $launcherLog).Length -gt 1MB) {
        Move-Item -LiteralPath $launcherLog -Destination "$launcherLog.1" -Force
    }
    Add-Content -LiteralPath $launcherLog -Value "$(Get-Date -Format o) $Message" -Encoding UTF8
}

if (-not (Test-Path -LiteralPath $dataDir -PathType Container)) { exit 1 }
try {
    $runLock = [IO.File]::Open((Join-Path $dataDir 'run.lock'), 'OpenOrCreate', 'ReadWrite', 'None')
} catch [IO.IOException] {
    exit 1
}

$child = $null
$result = 1
try {
    if ((Test-Path -LiteralPath $stopPath) -or -not (Test-Path -LiteralPath $vaultPath)) {
        Write-LauncherLog 'Demarrage suspendu ou coffre DPAPI absent.'
        exit 0
    }
    if (Test-Port8081) { throw 'Port 8081 deja occupe.' }
    if (-not (Test-Path -LiteralPath $jarPath -PathType Leaf)) { throw 'JAR deploye introuvable.' }
    $javaPath = Get-Content -LiteralPath (Join-Path $dataDir 'java-path.txt') -Encoding UTF8 -TotalCount 1
    if (-not (Test-Path -LiteralPath $javaPath -PathType Leaf)) { throw 'java.exe introuvable. Relancez install.' }
    $vault = Read-Vault

    $launch = [Diagnostics.ProcessStartInfo]::new()
    $launch.FileName = $javaPath
    $launch.WorkingDirectory = $dataDir
    $launch.UseShellExecute = $false
    $launch.CreateNoWindow = $true
    $launch.Arguments = @(
        '-jar', ('"{0}"' -f $jarPath), ('"--gestion-stages.stop-file={0}"' -f $stopPath),
        ('"--logging.file.name={0}"' -f $logPath), '--server.address=localhost', '--server.port=8081',
        '--spring.datasource.url=jdbc:postgresql://localhost:5433/gestion_stages_db',
        '--spring.datasource.username=gestion_stages_app'
    ) -join ' '
    try {
        foreach ($name in $secretNames) {
            $launch.EnvironmentVariables[$name] = [Net.NetworkCredential]::new('', $vault[$name]).Password
        }
        $child = [Diagnostics.Process]::Start($launch)
    } finally {
        foreach ($name in $secretNames) { $launch.EnvironmentVariables.Remove($name) }
    }

    try {
        Set-Content -LiteralPath $pidPath -Value $child.Id -Encoding ASCII
        Write-LauncherLog "JVM demarree (PID $($child.Id))."
        $child.WaitForExit()
        $result = $child.ExitCode
        if ($result -eq 0 -and -not (Test-Path -LiteralPath $stopPath)) { $result = 1 }
        Write-LauncherLog "JVM arretee (code $($child.ExitCode), resultat tache $result)."
    } finally {
        $child.Dispose()
        Remove-Item -LiteralPath $pidPath -ErrorAction SilentlyContinue
    }
} catch {
    Write-LauncherLog $_.Exception.Message
} finally {
    $runLock.Dispose()
}
exit $result
