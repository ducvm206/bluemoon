param([switch]$Check, [switch]$ResetStripeKey, [switch]$NoBrowser, [switch]$NoStripe)
. "$PSScriptRoot\BlueMoon.Common.ps1"

function Wait-ServicePort($Process, [int]$Port) {
    $until = (Get-Date).AddSeconds(240)
    do {
        if ($Process.HasExited) { throw "Tien trinh da dung truoc khi mo cong $Port." }
        if (Test-LocalPort $Port) { return }
        Start-Sleep -Milliseconds 750
    } while ((Get-Date) -lt $until)
    throw "Qua thoi gian cho cong $Port."
}

function Start-Database {
    Write-Host '[1/4] PostgreSQL - 55481'
    if (!(Test-LocalPort 55481)) {
        if ($Check) { throw 'PostgreSQL chua chay.' }
        Start-Cluster $it
    }
    Assert-Cluster $it
}

function Start-StripeListener {
    Write-Host '[2/4] Stripe CLI'
    if ($NoStripe -or $config.STRIPE -eq 'off' -or !(Test-Path $keyFile)) {
        Write-Host 'Stripe tat. Co the dung thanh toan thu cong.'
        return
    }
    $stripe = Find-Stripe
    if (!$stripe) {
        Write-Warning 'Thieu Stripe CLI. Tiep tuc khong co Stripe.'
        return
    }
    $running = Get-CimInstance Win32_Process -Filter "Name='stripe.exe'" | Where-Object {
        $_.CommandLine -match '\blisten\b' -and $_.CommandLine.Contains($webhook) -and
        $_.CommandLine -notmatch '--live\b|--print-secret' -and $_.CommandLine -match '--all-snapshot\b'
    }
    if ($Check) {
        if (!$running) { throw 'Stripe da cau hinh nhung listener chua chay.' }
        return
    }
    try {
        $secret = (& $stripe listen --all-snapshot --print-secret 2>$null | Out-String).Trim()
        if ($LASTEXITCODE -or $secret -cnotmatch '^whsec_[a-zA-Z0-9]+$') { throw 'Stripe login' }
        $secure = Get-Content $keyFile -First 1 | ConvertTo-SecureString
        $key = [Net.NetworkCredential]::new('', $secure).Password
        if ($key -cnotmatch '^sk_test_[a-zA-Z0-9]+$') { throw 'Invalid test key' }
        if (!$running) {
            $listener = Start-Process -FilePath $stripe -ArgumentList 'listen','--all-snapshot','--forward-to',$webhook -PassThru
            Start-Sleep -Seconds 3
            if ($listener.HasExited) { throw 'Stripe CLI' }
        }
        $script:stripeKey = $key
        $script:signingSecret = $secret
    } catch {
        Write-Warning 'Stripe khong san sang. Tiep tuc khong co Stripe. Chay Setup-BlueMoon.bat -Stripe de cau hinh lai.'
    }
}

function Start-Backend {
    Write-Host '[3/4] Spring Boot - 8081'
    if (!(Test-LocalPort 8081)) {
        if ($Check) { throw 'Backend chua chay.' }
        if (!(Test-Path $jar)) { throw "Chua co $jar. Hay build bootJar truoc." }
        $null = Find-Jdk
        $java = Join-Path $env:JAVA_HOME 'bin\java.exe'
        $jwt = Get-Content "$it\jwt.dpapi" -First 1 | ConvertTo-SecureString
        # Limit secrets to the Java child, never Vite or the browser.
        $info = New-Object Diagnostics.ProcessStartInfo
        $info.FileName = $java
        $info.Arguments = '-jar "' + $jar + '"'
        $info.WorkingDirectory = $root
        $info.UseShellExecute = $false
        $vars = $info.EnvironmentVariables
        $vars['SPRING_DATASOURCE_URL'] = 'jdbc:postgresql://127.0.0.1:55481/postgres'
        $vars['SPRING_DATASOURCE_USERNAME'] = 'it'
        $vars['SPRING_DATASOURCE_PASSWORD'] = Get-Content "$it\pw" -First 1
        $vars['JWT_SECRET'] = [Net.NetworkCredential]::new('', $jwt).Password
        $vars['SERVER_ADDRESS'] = '127.0.0.1'
        $vars['SERVER_PORT'] = '8081'
        $vars['CORS_ALLOWED_ORIGINS'] = $site
        $vars['SPRING_SERVLET_MULTIPART_MAX_FILE_SIZE'] = '10MB'
        $vars['SPRING_SERVLET_MULTIPART_MAX_REQUEST_SIZE'] = '11MB'
        $vars['PAYMENT_PROOF_STORAGE_DIRECTORY'] = "$it\proofs"
        $vars['STRIPE_SUCCESS_URL'] = "$site/payments/success"
        $vars['STRIPE_CANCEL_URL'] = "$site/payments/cancel"
        $vars['STRIPE_WEBHOOK_SECRET'] = [string]$signingSecret
        $vars['STRIPE_SECRET_KEY'] = [string]$stripeKey
        $script:backend = [Diagnostics.Process]::Start($info)
        Wait-ServicePort $backend 8081
    }
    try {
        $null = Invoke-WebRequest "$api/auth/me" -UseBasicParsing -TimeoutSec 60
        throw 'API khong yeu cau dang nhap. Kiem tra cong 8081.'
    } catch {
        if ([int]$_.Exception.Response.StatusCode -ne 401) { throw }
    }
}

function Start-Frontend {
    Write-Host '[4/4] Vite - 5181'
    if (!(Test-LocalPort 5181)) {
        if ($Check) { throw 'Frontend chua chay.' }
        if (!(Test-Path "$frontend\node_modules\vite\bin\vite.js")) {
            throw "Hay chay npm install trong $frontend."
        }
        $env:VITE_API_BASE_URL = $api
        # Use an absolute path so the stop script can verify project ownership.
        $viteEntry = '"' + (Join-Path $frontend 'node_modules\vite\bin\vite.js') + '"'
        $vite = Start-Process -FilePath (Get-Command node.exe).Source -WorkingDirectory $frontend -ArgumentList $viteEntry,'--host','127.0.0.1','--port','5181','--strictPort' -PassThru
        Wait-ServicePort $vite 5181
    }
    $page = Invoke-WebRequest "$site/" -UseBasicParsing -TimeoutSec 60
    if ($page.Content -notmatch '<title>Blue Moon') { throw 'Cong 5181 dang dung cho ung dung khac.' }
}

try {
    if ($ResetStripeKey) {
        Save-StripeKey
        Write-Host 'Da luu khoa. Khoi dong lai backend de ap dung.'
        exit 0
    }
    foreach ($file in @("$db\PG_VERSION","$it\pw","$it\jwt.dpapi",$jar,"$frontend\node_modules\vite\bin\vite.js")) {
        if (!(Test-Path -LiteralPath $file)) { throw "Thieu $file. Chay Setup-BlueMoon.bat truoc." }
    }
    $pg = Find-PostgresBin
    $lock = [IO.File]::Open("$local\setup.lock",'OpenOrCreate','ReadWrite','None')
    Start-Database
    Start-StripeListener
    Start-Backend
    Start-Frontend
    $lock.Dispose()
    Write-Host "Blue Moon OK - $site" -ForegroundColor Green
    if (!$Check -and !$NoBrowser) { Start-Process $site }
    if ($backend) {
        Write-Host 'Giu cua so nay mo khi dung backend. Nhan Ctrl+C de dung.'
        $backend.WaitForExit()
    }
} catch {
    Write-Host $_.Exception.Message -ForegroundColor Red
    exit 1
}
