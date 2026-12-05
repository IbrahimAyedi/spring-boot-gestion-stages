#Requires -Version 5.1
[CmdletBinding()]
param([string]$Psql = 'C:/Program Files/PostgreSQL/17/bin/psql.exe')

. (Join-Path $PSScriptRoot 'Common.ps1')
$vault = Read-Vault

function Assert-Verification([bool]$Condition, [string]$Name) {
    if (-not $Condition) { throw "FAIL $Name" }
    Write-Output "PASS $Name"
}

function New-LocalHttpClient {
    $handler = [Net.Http.HttpClientHandler]::new()
    $handler.UseProxy = $false
    $handler.AllowAutoRedirect = $false
    $client = [Net.Http.HttpClient]::new($handler)
    $client.BaseAddress = [uri]'http://localhost:8081'
    $client.Timeout = [TimeSpan]::FromSeconds(10)
    $client
}

function Request-Local([Net.Http.HttpClient]$Client, [string]$Path, [hashtable]$Form) {
    $content = $null
    if ($null -eq $Form) {
        $response = $Client.GetAsync($Path).GetAwaiter().GetResult()
    } else {
        $fields = [Collections.Generic.Dictionary[string, string]]::new()
        foreach ($entry in $Form.GetEnumerator()) { $fields.Add($entry.Key, $entry.Value) }
        $content = [Net.Http.FormUrlEncodedContent]::new($fields)
    }
    try {
        if ($content) { $response = $Client.PostAsync($Path, $content).GetAwaiter().GetResult() }
        [pscustomobject]@{
            Status = [int]$response.StatusCode
            Location = [string]$response.Headers.Location
            Body = $response.Content.ReadAsStringAsync().GetAwaiter().GetResult()
        }
    } finally {
        if ($response) { $response.Dispose() }
        if ($content) { $content.Dispose() }
    }
}

function Get-CsrfToken([string]$Html) {
    $token = [regex]::Match($Html, '<input\b(?=[^>]*\bname="_csrf")[^>]*\bvalue="([^"]+)"')
    if (-not $token.Success) { throw 'FAIL jeton CSRF introuvable.' }
    [Net.WebUtility]::HtmlDecode($token.Groups[1].Value)
}

function Test-LocalDatabase {
    $oldPassword = [Environment]::GetEnvironmentVariable('PGPASSWORD')
    $oldTimeout = [Environment]::GetEnvironmentVariable('PGCONNECT_TIMEOUT')
    try {
        $env:PGPASSWORD = [Net.NetworkCredential]::new('', $vault['DB_PASSWORD']).Password
        $env:PGCONNECT_TIMEOUT = '5'
        $connection = @('-X', '-w', '-A', '-t', '-v', 'ON_ERROR_STOP=1', '-h', 'localhost', '-p', '5433',
            '-U', 'gestion_stages_app', '-d', 'gestion_stages_db')
        $connected = & $Psql @connection -c "SELECT current_database() || '|' || current_user || '|' || inet_server_port()"
        Assert-Verification ($LASTEXITCODE -eq 0 -and $connected -eq 'gestion_stages_db|gestion_stages_app|5433') 'connexion PostgreSQL'

        $schema = & $Psql @connection -f (Join-Path $PSScriptRoot 'verify-utilisateurs.sql')
        Assert-Verification ($LASTEXITCODE -eq 0 -and $schema -eq 't') 'table utilisateurs, colonnes, types et contraintes'

        $ownership = & $Psql @connection -c "SELECT u.username || '|' || COALESCE(u.enseignant_id::text, 'NULL') || '|' || COALESCE(s.id::text, 'NULL') || '|' || COALESCE(s.enseignant_id::text, 'NULL') FROM public.utilisateurs u LEFT JOIN public.stages s ON s.id IN (1, 2) WHERE u.username = 'enseignant' ORDER BY s.id"
        Assert-Verification ($LASTEXITCODE -eq 0 -and
            ($ownership -join ';') -eq 'enseignant|2|1|3;enseignant|2|2|2') `
            'enseignant 2, stage 1 enseignant 3, stage 2 enseignant 2'

        $studentOwnership = & $Psql @connection -c "SELECT u.username || '|' || COALESCE(u.etudiant_id::text, 'NULL') || '|' || COALESCE(s.id::text, 'NULL') || '|' || COALESCE(s.etudiant_id::text, 'NULL') FROM public.utilisateurs u LEFT JOIN public.stages s ON s.id IN (1, 2) WHERE u.username = 'etudiant' ORDER BY s.id"
        Assert-Verification ($LASTEXITCODE -eq 0 -and
            ($studentOwnership -join ';') -eq 'etudiant|1|1|2;etudiant|1|2|4') `
            'etudiant 1, stage 1 etudiant 2, stage 2 etudiant 4'

        $studentStages = & $Psql @connection -c "SELECT u.username || '|' || u.etudiant_id::text || '|' || COUNT(s.id)::text FROM public.utilisateurs u LEFT JOIN public.stages s ON s.etudiant_id = u.etudiant_id WHERE u.username = 'etudiant' GROUP BY u.username, u.etudiant_id"
        Assert-Verification ($LASTEXITCODE -eq 0 -and
            $studentStages -eq 'etudiant|1|0') `
            'etudiant 1 sans stage attribue'
    } finally {
        [Environment]::SetEnvironmentVariable('PGPASSWORD', $oldPassword)
        [Environment]::SetEnvironmentVariable('PGCONNECT_TIMEOUT', $oldTimeout)
    }
}

function Test-LocalHttp {
    Add-Type -AssemblyName System.Net.Http
    $listeners = @(Get-NetTCPConnection -LocalPort 8081 -State Listen -ErrorAction SilentlyContinue |
        Select-Object -ExpandProperty OwningProcess -Unique)
    $managedPid = if (Test-Path -LiteralPath $pidPath) { Get-Content -LiteralPath $pidPath -TotalCount 1 }
    Assert-Verification ($listeners.Count -eq 1 -and $listeners[0] -eq $managedPid) 'port 8081, un seul processus GestionStages'

    $admin = New-LocalHttpClient
    $teacher = New-LocalHttpClient
    $student = New-LocalHttpClient
    try {
        $login = Request-Local $admin '/login'
        Assert-Verification ($login.Status -eq 200) 'GET /login HTTP 200'
        $anonymous = Request-Local $admin '/dashboard'
        Assert-Verification ($anonymous.Status -eq 302 -and $anonymous.Location -match '/login$') 'dashboard anonyme redirige vers login'
        $anonymous = Request-Local $admin '/mes-stages'
        Assert-Verification ($anonymous.Status -eq 302 -and $anonymous.Location -match '/login$') 'mes stages anonyme redirige vers login'
        $anonymousStudentPortal = Request-Local $admin '/mon-stage'
        $anonymousStudentStage = Request-Local $admin '/mon-stage/1'
        Assert-Verification ($anonymousStudentPortal.Status -eq 302 -and
            $anonymousStudentPortal.Location -match '/login$' -and
            $anonymousStudentStage.Status -eq 302 -and
            $anonymousStudentStage.Location -match '/login$') `
            'portail et detail etudiant anonymes rediriges vers login'
        $anonymousReunions = Request-Local $admin '/stages/2/reunions'
        $anonymousReunionForm = Request-Local $admin '/stages/2/reunions/nouveau'
        $anonymousObservations = Request-Local $admin '/stages/2/observations'
        $anonymousObservationForm = Request-Local $admin '/stages/2/observations/nouveau'
        Assert-Verification ($anonymousReunions.Status -eq 302 -and $anonymousReunions.Location -match '/login$' -and
            $anonymousReunionForm.Status -eq 302 -and $anonymousReunionForm.Location -match '/login$' -and
            $anonymousObservations.Status -eq 302 -and $anonymousObservations.Location -match '/login$' -and
            $anonymousObservationForm.Status -eq 302 -and $anonymousObservationForm.Location -match '/login$') `
            'listes et formulaires anonymes rediriges vers login'

        $response = Request-Local $admin '/login' @{
            username = 'admin'
            password = [Net.NetworkCredential]::new('', $vault['APP_ADMIN_PASSWORD']).Password
            _csrf = Get-CsrfToken (Request-Local $admin '/login').Body
        }
        $dashboard = Request-Local $admin '/dashboard'
        $adminMesStages = Request-Local $admin '/mes-stages'
        $adminMonStage = Request-Local $admin '/mon-stage'
        $adminEtudiants = Request-Local $admin '/etudiants'
        $adminEtudiantForm = Request-Local $admin '/etudiants/nouveau'
        $adminEtudiantEdit = Request-Local $admin '/etudiants/1/modifier'
        $adminStages = Request-Local $admin '/stages'
        $adminStageForm = Request-Local $admin '/stages/nouveau'
        $adminStageEdit = Request-Local $admin '/stages/2/modifier'
        $adminMeetings = Request-Local $admin '/stages/2/reunions'
        $adminMeetingForm = Request-Local $admin '/stages/2/reunions/nouveau'
        $adminObservations = Request-Local $admin '/stages/2/observations'
        $adminObservationForm = Request-Local $admin '/stages/2/observations/nouveau'
        $adminMeetingEdit = Request-Local $admin '/stages/2/reunions/4/modifier'
        $adminObservationEdit = Request-Local $admin '/stages/2/observations/1/modifier'
        Assert-Verification ($response.Status -eq 302 -and $response.Location -match '/dashboard$' -and
            $dashboard.Status -eq 200 -and $adminEtudiants.Status -eq 200 -and
            $adminEtudiantForm.Status -eq 200 -and $adminEtudiantEdit.Status -eq 200 -and
            $adminStages.Status -eq 200 -and $adminStageForm.Status -eq 200 -and
            $adminStageEdit.Status -eq 200 -and $adminMesStages.Status -eq 403 -and
            $adminMonStage.Status -eq 403 -and
            $adminMeetings.Status -eq 200 -and $adminMeetingForm.Status -eq 200 -and
            $adminObservations.Status -eq 200 -and $adminObservationForm.Status -eq 200 -and
            $adminMeetingEdit.Status -eq 200 -and $adminObservationEdit.Status -eq 302) `
            'ADMIN dashboard, CRUD existant et acces aux listes/formulaires de suivi et modification'

        $response = Request-Local $teacher '/login' @{
            username = 'enseignant'
            password = [Net.NetworkCredential]::new('', $vault['APP_ENSEIGNANT_PASSWORD']).Password
            _csrf = Get-CsrfToken (Request-Local $teacher '/login').Body
        }
        $teacherMesStages = Request-Local $teacher '/mes-stages'
        $teacherMonStage = Request-Local $teacher '/mon-stage'
        $teacherReunions2 = Request-Local $teacher '/stages/2/reunions'
        $teacherReunions1 = Request-Local $teacher '/stages/1/reunions'
        $teacherReunionForm2 = Request-Local $teacher '/stages/2/reunions/nouveau'
        $teacherReunionForm1 = Request-Local $teacher '/stages/1/reunions/nouveau'
        $teacherObservations2 = Request-Local $teacher '/stages/2/observations'
        $teacherObservations1 = Request-Local $teacher '/stages/1/observations'
        $teacherObservationForm2 = Request-Local $teacher '/stages/2/observations/nouveau'
        $teacherObservationForm1 = Request-Local $teacher '/stages/1/observations/nouveau'
        $teacherEtapes = Request-Local $teacher '/stages/2/etapes'
        $teacherLivrables = Request-Local $teacher '/stages/2/livrables'
        $teacherReunions = Request-Local $teacher '/stages/2/reunions'
        $teacherObservations = Request-Local $teacher '/stages/2/observations'
        $teacherMeetingEdit = Request-Local $teacher '/stages/2/reunions/4/modifier'
        $teacherObservationEdit = Request-Local $teacher '/stages/2/observations/1/modifier'
        $teacherCsrf = Get-CsrfToken (Request-Local $teacher '/login').Body
        $teacherMeetingEditPost = Request-Local $teacher '/stages/2/reunions/4/modifier' @{
            _csrf = $teacherCsrf
        }
        $teacherMeetingDelete = Request-Local $teacher '/stages/2/reunions/4/supprimer' @{
            _csrf = $teacherCsrf
        }
        $teacherObservationEditPost = Request-Local $teacher '/stages/2/observations/1/modifier' @{
            _csrf = $teacherCsrf
        }
        $teacherObservationDelete = Request-Local $teacher '/stages/2/observations/1/supprimer' @{
            _csrf = $teacherCsrf
        }
        Assert-Verification ($response.Status -eq 302 -and $response.Location -match '/dashboard$' -and
            (Request-Local $teacher '/dashboard').Status -eq 200 -and
            (Request-Local $teacher '/etudiants').Status -eq 403 -and
            $teacherMesStages.Status -eq 200 -and $teacherMonStage.Status -eq 403 -and
            $teacherMesStages.Body -match '<td>\s*2\s*</td>' -and
            $teacherMesStages.Body -notmatch '<td>\s*1\s*</td>' -and
            $teacherMesStages.Body -match '/stages/2/reunions' -and
            $teacherMesStages.Body -match '/stages/2/observations' -and
            $teacherReunions2.Status -eq 200 -and $teacherReunions1.Status -eq 403 -and
            $teacherReunionForm2.Status -eq 200 -and $teacherReunionForm1.Status -eq 403 -and
            $teacherObservations2.Status -eq 200 -and $teacherObservations1.Status -eq 403 -and
            $teacherObservationForm2.Status -eq 200 -and $teacherObservationForm1.Status -eq 403 -and
            $teacherReunions2.Body -match 'href="/mes-stages"' -and
            $teacherObservationForm2.Body -match 'href="/mes-stages"' -and
            $teacherEtapes.Status -eq 403 -and $teacherLivrables.Status -eq 403 -and
            $teacherMeetingEdit.Status -eq 403 -and $teacherObservationEdit.Status -eq 403 -and
            $teacherMeetingEditPost.Status -eq 403 -and $teacherMeetingDelete.Status -eq 403 -and
            $teacherObservationEditPost.Status -eq 403 -and $teacherObservationDelete.Status -eq 403) `
            'enseignant accede au suivi de son stage, est refuse sur stage 1 et les mutations'

        $response = Request-Local $student '/login' @{
            username = 'etudiant'
            password = [Net.NetworkCredential]::new('', $vault['APP_ETUDIANT_PASSWORD']).Password
            _csrf = Get-CsrfToken (Request-Local $student '/login').Body
        }
        $studentDashboard = Request-Local $student '/dashboard'
        $studentPortal = Request-Local $student '/mon-stage'
        $studentStage1 = Request-Local $student '/mon-stage/1'
        $studentStage2 = Request-Local $student '/mon-stage/2'
        $studentDeliverableForm = Request-Local $student '/mon-stage/1/livrables/nouveau'
        Assert-Verification ($response.Status -eq 302 -and $response.Location -match '/dashboard$' -and
            $studentDashboard.Status -eq 200 -and $studentPortal.Status -eq 200) `
            'connexion et dashboard etudiant'
        $emptyStatePhrase = 'Aucun stage ne vous est attribu' + [char]0x00E9 + ' pour le moment.'
        $emptyStateVisible = $studentPortal.Body.Contains($emptyStatePhrase)
        Assert-Verification $emptyStateVisible `
            'empty state etudiant sans stage'
        $hasStudentMutationOrUploadLink = $studentPortal.Body.Contains('type="file"') -or
            $studentPortal.Body.Contains('/livrables/nouveau') -or
            $studentPortal.Body.Contains('/modifier') -or
            $studentPortal.Body.Contains('/supprimer')
        Assert-Verification (-not $hasStudentMutationOrUploadLink) `
            'aucune action de modification, suppression ou upload dans la page etudiant'
        Assert-Verification ($studentStage1.Status -eq 403 -and $studentStage2.Status -eq 403 -and
            $studentDeliverableForm.Status -eq 403) `
            'etudiant refuse sur les stages appartenant a d autres comptes'
        $studentMesStages = Request-Local $student '/mes-stages'
        $studentReunions = Request-Local $student '/stages/2/reunions'
        $studentReunionForm = Request-Local $student '/stages/2/reunions/nouveau'
        $studentObservations = Request-Local $student '/stages/2/observations'
        $studentObservationForm = Request-Local $student '/stages/2/observations/nouveau'
        Assert-Verification ($studentMesStages.Status -eq 403 -and $studentReunions.Status -eq 403 -and
            $studentReunionForm.Status -eq 403 -and $studentObservations.Status -eq 403 -and
            $studentObservationForm.Status -eq 403) `
            'etudiant refuse sur les routes enseignant'

        Assert-Verification ((Request-Local $admin '/logout' @{}).Status -eq 403) 'protection CSRF du logout'
        $logout = Request-Local $admin '/logout' @{ _csrf = Get-CsrfToken $dashboard.Body }
        $anonymous = Request-Local $admin '/dashboard'
        Assert-Verification ($logout.Status -eq 302 -and $logout.Location -match '/login\?logout$' -and
            $anonymous.Status -eq 302 -and $anonymous.Location -match '/login$') 'deconnexion et fin de session'
    } finally {
        $admin.Dispose()
        $teacher.Dispose()
        $student.Dispose()
    }
}

$failed = $false
try {
    foreach ($test in @('Test-LocalDatabase', 'Test-LocalHttp')) {
        try { & $test } catch { $failed = $true; Write-Output $_.Exception.Message }
    }
} finally {
    foreach ($secret in $vault.Values) { $secret.Dispose() }
}
if ($failed) { exit 1 }
