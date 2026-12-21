param([switch]$Stripe, [switch]$AddResidents)
. "$PSScriptRoot\BlueMoon.Common.ps1"

function Initialize-LocalDatabase {
    if (Test-Path -LiteralPath $it) {
        if (!(Test-Path "$db\PG_VERSION") -or !(Test-Path "$it\pw")) {
            throw "Thieu database hoac pw trong $it. Dung de tranh ghi de du lieu."
        }
        Write-Host 'Giu nguyen database hien co. Khong chay lai schema va seed goc.'
        $folder = $it
    } else {
        # Publish only after SQL validation and a clean shutdown.
        $folder = Join-Path $local ('init-' + [guid]::NewGuid().ToString('N'))
        [IO.Directory]::CreateDirectory($folder) | Out-Null
        if (Test-Path -LiteralPath $legacy) {
            if (!(Test-Path "$legacy\db\PG_VERSION") -or !(Test-Path "$legacy\pw") -or
                (Test-Path "$legacy\db\postmaster.pid")) {
                throw 'Du lieu cu thieu file hoac dang chay. Dung database cu truoc khi Setup.'
            }
            Write-Host 'Sao chep database cu va chung tu. Giu nguyen ban goc.'
            foreach ($name in 'db','pw','proofs') {
                if (Test-Path -LiteralPath "$legacy\$name") {
                    Copy-Item -LiteralPath "$legacy\$name" -Destination $folder -Recurse -Force
                }
            }
        } else {
            $fresh = $true
            New-LocalSecret | Set-Content -LiteralPath "$folder\pw" -Encoding Ascii
            & "$pg\initdb.exe" -D "$folder\db" -U it --auth=scram-sha-256 "--pwfile=$folder\pw" --locale=C -E UTF8
            if ($LASTEXITCODE) { throw 'Khong the tao PostgreSQL cluster.' }
        }
    }
    Start-Cluster $folder
    try {
        Assert-Cluster $folder
        if ($fresh) {
            Write-Host 'Khoi tao bang va du lieu mau cho may moi.'
            Invoke-LocalSql $folder @('-f',"$root\schema.sql",'-f',"$root\database\seed.sql")
        } elseif ($AddResidents) {
            Write-Host 'Bo sung cu dan mau A102-A106 va B102-B106.'
            Invoke-LocalSql $folder @('-f',"$root\database\seed-residents.sql")
        }
        $counts = Invoke-LocalSql $folder @('-Atc','select (select count(*) from users),(select count(*) from invoices),(select count(*) from payments)')
        Write-Host "Users | Invoices | Payments = $counts"
        if ($fresh -and $counts -ne '15|2|0') { throw 'Du lieu mau khong day du.' }
    } finally {
        & "$pg\pg_ctl.exe" -D "$folder\db" -m fast -w -t 240 stop
        if ($LASTEXITCODE) { throw "Khong the dung cluster trong $folder." }
    }
    if ($folder -ne $it) { [IO.Directory]::Move($folder, $it) }
    if (!(Test-Path "$it\jwt.dpapi")) {
        $jwt = ConvertTo-SecureString (New-LocalSecret) -AsPlainText -Force
        $jwt | ConvertFrom-SecureString | Set-Content "$it\jwt.dpapi" -Encoding Ascii
    }
}

try {
    [IO.Directory]::CreateDirectory($local) | Out-Null
    $lock = [IO.File]::Open("$local\setup.lock",'OpenOrCreate','ReadWrite','None')
    foreach ($port in 55481,8081,5181) {
        if (Test-LocalPort $port) { throw "Cong $port dang ban. Chay Stop-BlueMoon.bat truoc khi Setup." }
    }
    Write-Host '[1/4] Kiem tra moi truong'
    $pg = Find-PostgresBin
    $jdk = Find-Jdk
    if (!(Get-Command node.exe -ErrorAction SilentlyContinue) -or !(Get-Command npm.cmd -ErrorAction SilentlyContinue)) {
        throw 'Can cai Node.js va npm.'
    }
    $node = [version](& node.exe -p 'process.versions.node')
    if ($node -lt [version]'22.12.0') { throw 'Can Node.js 22.12+ (khuyen dung Node 24 LTS).' }
    Write-Host "JDK $jdk, Node $node, PostgreSQL $pg"
    Write-Host '[2/4] Database'
    Initialize-LocalDatabase

    Write-Host '[3/4] Frontend'
    Push-Location -LiteralPath $frontend
    try {
        $signature = "$node/" + (Get-FileHash package-lock.json).Hash + (Get-FileHash package.json).Hash
        if (!(Test-Path 'node_modules\vite\bin\vite.js') -or !(Test-Path "$local\npm.version") -or
            (Get-Content "$local\npm.version" -First 1) -ne $signature) {
            & npm.cmd ci --include=dev --prefer-offline --no-audit --no-fund
            if ($LASTEXITCODE) { throw 'npm ci that bai. Dong cac cua so Vite va kiem tra ket noi mang.' }
            $signature | Set-Content "$local\npm.version" -Encoding Ascii
        } else { Write-Host 'Thu vien frontend da san sang.' }
    } finally { Pop-Location }

    Write-Host '[4/4] Spring Boot'
    Push-Location -LiteralPath "$root\backend"
    try {
        & .\gradlew.bat "-PblueMoonJdk=$jdk" bootJar
        if ($LASTEXITCODE -or !(Test-Path $jar)) { throw 'Build backend that bai.' }
    } finally { Pop-Location }

    $cli = Find-Stripe
    if ($Stripe) {
        if (!$cli) { throw 'Can cai Stripe CLI truoc khi dung -Stripe.' }
        & $cli login
        if ($LASTEXITCODE) { throw 'Dang nhap Stripe that bai.' }
        Save-StripeKey
    } elseif (!$cli -or !(Test-Path $keyFile)) {
        Write-Host 'Stripe tuy chon. De bat: Setup-BlueMoon.bat -Stripe'
    }
    Write-Host "San sang. Du lieu tai $it"
} catch {
    Write-Host $_.Exception.Message -ForegroundColor Red
    exit 1
} finally {
    if ($lock) { $lock.Dispose() }
}
