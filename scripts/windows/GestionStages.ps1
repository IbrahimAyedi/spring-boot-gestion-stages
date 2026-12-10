#Requires -Version 5.1
[CmdletBinding()]
param(
    [Parameter(Mandatory, Position = 0)]
    [ValidateSet('secrets', 'install', 'start', 'stop', 'restart', 'status', 'logs')]
    [string]$Action,
    [switch]$AtBoot,
    [switch]$Follow,
    [string]$Jar
)

. (Join-Path $PSScriptRoot 'Common.ps1')

function Install-GestionStages {
    $identity = [Security.Principal.WindowsIdentity]::GetCurrent()
    if ($AtBoot -and -not ([Security.Principal.WindowsPrincipal]$identity).IsInRole('Administrator')) {
        throw 'Le declencheur Au demarrage exige une console administrateur du meme compte Windows.'
    }
    $existing = Get-GestionStagesTask
    if ($existing -and $existing.State -in @('Running', 'Queued')) {
        throw 'Arretez GestionStages avant de deployer le JAR.'
    }
    if (-not $Jar) { $Jar = Join-Path $projectRoot 'target/gestion-stages-0.0.1-SNAPSHOT.jar' }
    $build = (Resolve-Path -LiteralPath $Jar).Path
    $java = (Get-Command java.exe -CommandType Application -ErrorAction Stop | Select-Object -First 1).Source

    Initialize-DataDirectory
    $stagedJar = Join-Path $dataDir ('{0}.jar.tmp' -f [guid]::NewGuid())
    try {
        Copy-Item -LiteralPath $build -Destination $stagedJar
        Publish-LocalFile $stagedJar $jarPath
    } finally {
        Remove-Item -LiteralPath $stagedJar -ErrorAction SilentlyContinue
    }
    Set-Content -LiteralPath (Join-Path $dataDir 'java-path.txt') -Value $java -Encoding UTF8

    if ($existing) {
        Write-Output "JAR $build installe. La configuration existante de la tache $taskName est conservee."
        return
    }

    $powerShell = Join-Path $env:SystemRoot 'System32/WindowsPowerShell/v1.0/powershell.exe'
    $taskAction = New-ScheduledTaskAction -Execute $powerShell -Argument $taskArguments -WorkingDirectory $dataDir
    $settings = New-ScheduledTaskSettingsSet -MultipleInstances IgnoreNew -ExecutionTimeLimit ([TimeSpan]::Zero) `
        -RestartCount 10 -RestartInterval ([TimeSpan]::FromMinutes(1)) `
        -StartWhenAvailable -AllowStartIfOnBatteries -DontStopIfGoingOnBatteries
    if ($AtBoot) {
        $trigger = New-ScheduledTaskTrigger -AtStartup
        $trigger.Delay = 'PT30S'
        $password = Read-Host "Mot de passe Windows pour $($identity.Name)" -AsSecureString
        try {
            Register-ScheduledTask -TaskName $taskName -TaskPath '\' -Action $taskAction -Settings $settings `
                -Trigger $trigger -User $identity.Name -RunLevel Limited -Force `
                -Password ([Net.NetworkCredential]::new('', $password).Password) | Out-Null
        } finally {
            $password.Dispose()
        }
    } else {
        $trigger = New-ScheduledTaskTrigger -AtLogOn -User $identity.Name
        $principal = New-ScheduledTaskPrincipal -UserId $identity.Name -LogonType Interactive -RunLevel Limited
        Register-ScheduledTask -TaskName $taskName -TaskPath '\' -Action $taskAction -Settings $settings `
            -Trigger $trigger -Principal $principal -Force | Out-Null
    }
    Write-Output "Tache $taskName enregistree pour $($identity.Name)."
}

function Start-GestionStages {
    $task = Get-GestionStagesTask
    if (-not $task) { throw 'Executez install avant start.' }
    if ($task.State -in @('Running', 'Queued')) {
        if (Test-Path -LiteralPath $stopPath) { throw 'Un arret est en cours. Attendez la fin avant start.' }
        Write-Output 'La tache est deja en cours.'
        return
    }
    $null = Read-Vault
    if (Test-Port8081) { throw 'Le port 8081 est occupe. Identifiez son proprietaire avant de continuer.' }
    if (Test-Path -LiteralPath $stopPath) { Remove-Item -LiteralPath $stopPath }
    $task | Start-ScheduledTask
    Write-Output 'Demarrage demande. Utilisez status et logs pour verifier la disponibilite.'
}

function Stop-GestionStages {
    $task = Get-GestionStagesTask
    if (-not $task) { throw 'Tache GestionStages introuvable.' }
    [IO.File]::WriteAllText($stopPath, '')
    $deadline = (Get-Date).AddSeconds(90)
    do {
        $task = Get-GestionStagesTask
        $taskStopped = $task.State -notin @('Running', 'Queued')
        $portListening = Test-Port8081
        $managedProcessRunning = $false

        if (Test-Path -LiteralPath $pidPath -PathType Leaf) {
            $pidText = (Get-Content -LiteralPath $pidPath -Raw).Trim()
            $managedPid = 0
            if (-not [int]::TryParse($pidText, [ref]$managedPid) -or $managedPid -le 0) {
                throw 'Le fichier PID de GestionStages est invalide. Verifiez le processus avant de continuer.'
            }

            $process = Get-CimInstance -ClassName Win32_Process -Filter "ProcessId = $managedPid" -ErrorAction Stop
            if ($process) {
                $javaPathFile = Join-Path $dataDir 'java-path.txt'
                if (-not (Test-Path -LiteralPath $javaPathFile -PathType Leaf)) {
                    throw 'Le chemin Java gere est introuvable; impossible de confirmer le PID.'
                }

                $expectedJava = (Get-Content -LiteralPath $javaPathFile -Raw).Trim()
                if ([string]::IsNullOrWhiteSpace($process.ExecutablePath) -or
                    [string]::IsNullOrWhiteSpace($process.CommandLine)) {
                    $managedProcessRunning = $true
                } else {
                    $isExpectedJava = [string]::Equals(
                        $process.ExecutablePath,
                        $expectedJava,
                        [StringComparison]::OrdinalIgnoreCase
                    )
                    $runsManagedJar = $process.CommandLine.IndexOf(
                        $jarPath,
                        [StringComparison]::OrdinalIgnoreCase
                    ) -ge 0
                    $managedProcessRunning = $isExpectedJava -and $runsManagedJar
                }
            }
        }

        if ($taskStopped -and -not $portListening -and -not $managedProcessRunning) {
            if (Test-Path -LiteralPath $pidPath -PathType Leaf) {
                Remove-Item -LiteralPath $pidPath -ErrorAction Stop
                Write-Output "Ancien fichier PID supprime apres confirmation de l'arret du processus gere."
            }
            Write-Output 'GestionStages est arrete.'
            return
        }
        Start-Sleep -Seconds 1
    } while ((Get-Date) -lt $deadline)
    throw 'Arret non confirme apres 90 secondes. Consultez status et logs.'
}

switch ($Action) {
    'secrets' {
        Initialize-DataDirectory
        $vault = @{}
        $pending = Join-Path $dataDir ('secrets-{0}.tmp' -f [guid]::NewGuid())
        try {
            foreach ($name in $secretNames) {
                $vault[$name] = Read-Host $name -AsSecureString
                if ($vault[$name].Length -eq 0) { throw "Secret vide : $name" }
            }
            Export-Clixml -InputObject $vault -LiteralPath $pending
            Publish-LocalFile $pending $vaultPath
            Write-Output 'Coffre DPAPI enregistre. Redemarrez la tache pour appliquer une mise a jour.'
        } finally {
            Remove-Item -LiteralPath $pending -ErrorAction SilentlyContinue
            foreach ($secret in $vault.Values) { $secret.Dispose() }
        }
    }
    'install' { Install-GestionStages }
    'start' { Start-GestionStages }
    'stop' { Stop-GestionStages }
    'restart' { Stop-GestionStages; Start-GestionStages }
    'status' {
        $task = Get-GestionStagesTask
        $taskInfo = if ($task) { $task | Get-ScheduledTaskInfo }
        $listener = Get-NetTCPConnection -LocalPort 8081 -State Listen -ErrorAction SilentlyContinue
        [pscustomobject]@{
            Tache = $(if ($task) { $task.State } else { 'Absente' })
            Compte = $task.Principal.UserId
            DernierResultat = $taskInfo.LastTaskResult
            ArretDemande = (Test-Path -LiteralPath $stopPath)
            CoffrePresent = (Test-Path -LiteralPath $vaultPath)
            PidJavaGere = $(if (Test-Path -LiteralPath $pidPath) { Get-Content -LiteralPath $pidPath })
            Port8081 = (Test-Port8081)
            PidEcoute8081 = ($listener.OwningProcess | Sort-Object -Unique) -join ', '
            Journal = $logPath
        } | Format-List
    }
    'logs' {
        if (Test-Path -LiteralPath $launcherLog) { Get-Content -LiteralPath $launcherLog -Tail 15 -Encoding UTF8 }
        if (Test-Path -LiteralPath $logPath) {
            Get-Content -LiteralPath $logPath -Tail 80 -Wait:$Follow -Encoding UTF8
        } elseif ($Follow -and (Test-Path -LiteralPath $launcherLog)) {
            Get-Content -LiteralPath $launcherLog -Tail 0 -Wait -Encoding UTF8
        } else {
            Write-Output 'Journal Spring Boot indisponible. Consultez status.'
        }
    }
}
