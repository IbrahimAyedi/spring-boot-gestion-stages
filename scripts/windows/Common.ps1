$ErrorActionPreference = 'Stop'

$taskName = 'GestionStages'
$projectRoot = (Resolve-Path -LiteralPath (Join-Path $PSScriptRoot '../..')).Path
$dataDir = Join-Path ([Environment]::GetFolderPath('LocalApplicationData')) 'GestionStages'
$vaultPath = Join-Path $dataDir 'secrets.clixml'
$jarPath = Join-Path $dataDir 'gestion-stages.jar'
$stopPath = Join-Path $dataDir 'stopped'
$pidPath = Join-Path $dataDir 'java.pid'
$logPath = Join-Path $dataDir 'application.log'
$launcherLog = Join-Path $dataDir 'launcher.log'
$secretNames = @('DB_PASSWORD', 'APP_ADMIN_PASSWORD', 'APP_ENSEIGNANT_PASSWORD', 'APP_ETUDIANT_PASSWORD')
$taskArguments = '-NoProfile -NonInteractive -WindowStyle Hidden -ExecutionPolicy RemoteSigned -File "{0}"' -f (Join-Path $PSScriptRoot 'Run-GestionStages.ps1')

function Set-PrivateDacl([IO.FileSystemInfo]$Item) {
    if ($Item.Attributes -band [IO.FileAttributes]::ReparsePoint) {
        throw "La DACL ne peut pas etre appliquee a un lien : $($Item.FullName)"
    }

    $access = [Security.AccessControl.AccessControlSections]::Access
    $userSid = [Security.Principal.WindowsIdentity]::GetCurrent().User
    $systemSid = [Security.Principal.SecurityIdentifier]::new('S-1-5-18')
    if ($Item -is [IO.DirectoryInfo]) {
        $acl = [Security.AccessControl.DirectorySecurity]::new()
        $inherit = 'OICI'
    } else {
        $acl = [Security.AccessControl.FileSecurity]::new()
        $inherit = ''
    }

    # D:P protege la DACL. Seule la section Access est marquee pour ecriture.
    $dacl = 'D:P(A;{0};FA;;;{1})(A;{0};FA;;;{2})' -f $inherit, $userSid.Value, $systemSid.Value
    $acl.SetSecurityDescriptorSddlForm($dacl, $access)
    $Item.SetAccessControl($acl)

    $actual = $Item.GetAccessControl($access)
    $rules = $actual.GetAccessRules($true, $true, [Security.Principal.SecurityIdentifier])
    $allowed = @($userSid.Value, $systemSid.Value)
    $validRules = @($rules | Where-Object {
        $_.IdentityReference.Value -in $allowed -and $_.AccessControlType -eq 'Allow' -and
        $_.FileSystemRights -eq 'FullControl' -and -not $_.IsInherited
    })
    if (-not $actual.AreAccessRulesProtected -or $rules.Count -ne 2 -or
        @($validRules | Select-Object -ExpandProperty IdentityReference -Unique).Count -ne 2) {
        throw "Echec de la verification de la DACL : $($Item.FullName)"
    }
}

function Initialize-DataDirectory {
    $directory = [IO.Directory]::CreateDirectory($dataDir)
    Set-PrivateDacl $directory

    # File.Replace conserve la DACL du fichier de destination existant.
    if (Test-Path -LiteralPath $vaultPath) {
        $vaultFile = Get-Item -LiteralPath $vaultPath -Force
        if ($vaultFile -isnot [IO.FileInfo]) { throw "Le coffre doit etre un fichier : $vaultPath" }
        Set-PrivateDacl $vaultFile
    }
}

function Publish-LocalFile([string]$Source, [string]$Destination) {
    if ([IO.File]::Exists($Destination)) {
        [IO.File]::Replace($Source, $Destination, [NullString]::Value)
    } else {
        [IO.File]::Move($Source, $Destination)
    }
}

function Read-Vault {
    if (-not (Test-Path -LiteralPath $vaultPath -PathType Leaf)) {
        throw 'Coffre absent. Executez GestionStages.ps1 secrets sous le compte de la tache.'
    }
    try {
        $vault = Import-Clixml -LiteralPath $vaultPath
    } catch {
        throw 'Coffre DPAPI illisible sous ce compte Windows.'
    }
    foreach ($name in $secretNames) {
        if ($vault[$name] -isnot [Security.SecureString] -or $vault[$name].Length -eq 0) {
            throw "Secret absent du coffre : $name"
        }
    }
    $vault
}

function Test-Port8081 {
    $listeners = [Net.NetworkInformation.IPGlobalProperties]::GetIPGlobalProperties().GetActiveTcpListeners()
    [bool]($listeners | Where-Object Port -eq 8081)
}

function Get-GestionStagesTask {
    $task = Get-ScheduledTask -TaskPath '\' -ErrorAction Stop | Where-Object TaskName -eq $taskName
    if ($task -and ($task.Actions.Count -ne 1 -or $task.Actions[0].Arguments -ne $taskArguments)) {
        throw 'Une tache GestionStages est deja enregistree avec une autre commande.'
    }
    $task
}
