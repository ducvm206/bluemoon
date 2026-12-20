# Shared Windows PowerShell 5.1 helpers. Only parse known, non-secret .env keys.
$ErrorActionPreference = 'Stop'
# Avoid importing a PowerShell 7 module into Windows PowerShell 5.1.
$env:PSModulePath = "$PSHOME\Modules;$env:ProgramFiles\WindowsPowerShell\Modules"
$root = Split-Path -Parent $PSScriptRoot
Set-Location -LiteralPath $root
$local = Join-Path $root '.bluemoon'
$it = Join-Path $local 'data'
$legacy = Join-Path $root 'backend\build\it'
$db = Join-Path $it 'db'
$frontend = Join-Path $root 'frontend'
$jar = Join-Path $root 'backend\build\libs\backend-0.0.1-SNAPSHOT.jar'
$site = 'http://127.0.0.1:5181'
$api = 'http://127.0.0.1:8081/api/v1'
$webhook = "$api/payments/stripe/webhook"
$keyFile = Join-Path $env:LOCALAPPDATA 'BlueMoon\stripe-test.dpapi'
$config = @{}
if (Test-Path -LiteralPath "$root\.env") {
    foreach ($line in Get-Content -LiteralPath "$root\.env" -Encoding UTF8) {
        if ($line -match '^\s*BLUEMOON_(PG_BIN|JDK|STRIPE_CLI|STRIPE)\s*=(.*)$') {
            $config[$Matches[1]] = $Matches[2].Trim().Trim('"')
        }
    }
}

function Test-LocalPort([int]$Port) {
    $client = New-Object Net.Sockets.TcpClient
    try {
        $task = $client.ConnectAsync('127.0.0.1', $Port)
        return ($task.Wait(350) -and $client.Connected)
    } catch { return $false } finally { $client.Dispose() }
}

function Find-PostgresBin {
    $version = $null
    foreach ($folder in @($it,$legacy)) {
        if (Test-Path -LiteralPath "$folder\db\PG_VERSION") {
            $version = Get-Content -LiteralPath "$folder\db\PG_VERSION" -First 1
            break
        }
    }
    $candidates = @($config.PG_BIN)
    if (!$config.PG_BIN) {
        $candidates += Get-ChildItem "$env:ProgramFiles\PostgreSQL" -Directory -ErrorAction SilentlyContinue |
            Where-Object Name -Match '^\d+$' | Sort-Object {[int]$_.Name} -Descending |
            ForEach-Object { Join-Path $_.FullName 'bin' }
        $candidates += (Get-Command pg_ctl.exe -ErrorAction SilentlyContinue).Source | ForEach-Object { if ($_) { Split-Path $_ } }
    }
    foreach ($dir in $candidates) {
        if (!$dir -or !(Test-Path -LiteralPath "$dir\pg_ctl.exe")) { continue }
        $info = & "$dir\pg_ctl.exe" --version
        if ($info -match 'PostgreSQL\D+(\d+)' -and [int]$Matches[1] -ge 14 -and (!$version -or $version -eq $Matches[1])) {
            foreach ($tool in 'postgres','initdb','psql') {
                if (!(Test-Path -LiteralPath "$dir\$tool.exe")) { throw "Thieu $tool.exe trong $dir" }
            }
            return $dir
        }
    }
    if (!$version) { $version = '14+' }
    throw "Can PostgreSQL $version. Kiem tra BLUEMOON_PG_BIN trong .env."
}

function Find-Jdk {
    $homes = @($config.JDK)
    if (!$config.JDK) {
        $homes += $env:JAVA_HOME
        $compiler = Get-Command javac.exe -ErrorAction SilentlyContinue
        if ($compiler) { $homes += Split-Path (Split-Path $compiler.Source) }
        foreach ($vendor in 'Java','Eclipse Adoptium','Microsoft','Amazon Corretto','Zulu') {
            $homes += (Get-ChildItem "$env:ProgramFiles\$vendor" -Directory -ErrorAction SilentlyContinue).FullName
        }
        $homes += (Get-ChildItem "$HOME\.jdks" -Directory -ErrorAction SilentlyContinue).FullName
    }
    foreach ($dir in $homes) {
        if (!$dir -or !(Test-Path -LiteralPath "$dir\bin\javac.exe" -ErrorAction SilentlyContinue) -or !(Test-Path -LiteralPath "$dir\release" -ErrorAction SilentlyContinue)) { continue }
        $release = Get-Content -LiteralPath "$dir\release" -Raw
        if ($release -match '(?m)^JAVA_VERSION="(\d+)' -and [int]$Matches[1] -ge 17 -and [int]$Matches[1] -le 25) {
            $env:JAVA_HOME = $dir
            return [int]$Matches[1]
        }
    }
    throw 'Can JDK 17-25. Dat JAVA_HOME hoac BLUEMOON_JDK trong .env.'
}

function Find-Stripe {
    if ($config.STRIPE_CLI) {
        if (Test-Path -LiteralPath $config.STRIPE_CLI) { return $config.STRIPE_CLI }
        return
    }
    $cmd = Get-Command stripe.exe -ErrorAction SilentlyContinue
    if ($cmd) { return $cmd.Source }
    if (Test-Path 'C:\stripe\stripe.exe') { return 'C:\stripe\stripe.exe' }
}

function Save-StripeKey {
    $secure = Read-Host 'Dan Stripe Secret Key (sk_test_...) roi nhan Enter' -AsSecureString
    if ([Net.NetworkCredential]::new('', $secure).Password -cnotmatch '^sk_test_[a-zA-Z0-9]+$') {
        throw 'Chi chap nhan sk_test_.'
    }
    [IO.Directory]::CreateDirectory((Split-Path $keyFile)) | Out-Null
    $secure | ConvertFrom-SecureString | Set-Content -LiteralPath $keyFile -Encoding Ascii
}

function New-LocalSecret {
    $rng = [Security.Cryptography.RandomNumberGenerator]::Create()
    $bytes = New-Object byte[] 48
    try { $rng.GetBytes($bytes) } finally { $rng.Dispose() }
    return [Convert]::ToBase64String($bytes)
}

function Start-Cluster([string]$Folder) {
    & "$pg\pg_ctl.exe" -D "$Folder\db" -l "$Folder\postgres.log" -o '-h 127.0.0.1 -p 55481' -w -t 240 start
    if ($LASTEXITCODE) { throw "Khong khoi dong duoc PostgreSQL. Xem $Folder\postgres.log" }
}

function Invoke-LocalSql([string]$Folder, [string[]]$Options) {
    $oldPassword = $env:PGPASSWORD
    $oldEncoding = $env:PGCLIENTENCODING
    try {
        $env:PGPASSWORD = Get-Content -LiteralPath "$Folder\pw" -First 1
        $env:PGCLIENTENCODING = 'UTF8'
        $output = & "$pg\psql.exe" -X -q -w -h 127.0.0.1 -p 55481 -U it -d postgres -v ON_ERROR_STOP=1 @Options
        if ($LASTEXITCODE) { throw 'PostgreSQL bao loi. Kiem tra log va du lieu.' }
        return $output
    } finally {
        $env:PGPASSWORD = $oldPassword
        $env:PGCLIENTENCODING = $oldEncoding
    }
}

function Assert-Cluster([string]$Folder) {
    $lines = Get-Content -LiteralPath "$Folder\db\postmaster.pid" -TotalCount 4 -Encoding UTF8
    if ($lines[3] -ne '55481' -or [IO.Path]::GetFullPath($lines[1]) -ne "$Folder\db") {
        throw 'Cong 55481 khong thuoc database cua ban sao du an nay.'
    }
    $pidOnDisk = $lines[0]
    $matchesCluster = Invoke-LocalSql $Folder @('-Atc',"select split_part(pg_read_file('postmaster.pid'),chr(10),1)::int = $pidOnDisk")
    if ($matchesCluster -ne 't') { throw 'Sai PostgreSQL cluster.' }
}
