param([switch]$Check)
. "$PSScriptRoot\BlueMoon.Common.ps1"
if (!(Test-Path $it) -and (Test-Path "$legacy\db\PG_VERSION")) { $db = "$legacy\db" }

function Get-BlueMoonProcess([int]$Port, [string]$Name, [string]$Pattern, [string]$ExpectedPath) {
    $owner = @($listeners | Where-Object {
        $_.LocalPort -eq $Port -and $_.LocalAddress -eq '127.0.0.1'
    } | Select-Object -ExpandProperty OwningProcess -Unique)
    if (!$owner.Count) { return }
    if ($owner.Count -ne 1) { throw "Khong xac dinh duoc tien trinh tren cong $Port." }
    $process = Get-Process -Id $owner[0]
    $item = Get-CimInstance Win32_Process -Filter "ProcessId=$($process.Id)"
    if ($item.Name -ne $Name -or !$item.CommandLine -or $item.CommandLine -notmatch $Pattern) {
        throw "Khong the xac minh cong $Port thuoc Blue Moon. Khong dung PID $($process.Id)."
    }
    $path = $Matches['path'].Trim('"')
    if (![IO.Path]::IsPathRooted($path) -or [IO.Path]::GetFullPath($path) -ne $ExpectedPath) {
        throw "Cong $Port khong dung duong dan cua du an. Khong dung PID $($process.Id)."
    }
    return $process
}

function Stop-BlueMoonProcess($Process, [string]$Label) {
    if (!$Process -or $Process.HasExited) {
        Write-Host "$Label - da tat."
        return
    }
    Write-Host "$Label - PID $($Process.Id)"
    if ($Check) { return }
    Stop-Process -InputObject $Process -Force -Confirm:$false
    if (!$Process.WaitForExit(10000)) { throw "$Label chua dung sau 10 giay." }
}

try {
    if ($Check) { Write-Host 'Kiem tra, khong tat dich vu.' }
    # Validate all targets first. Never kill a process solely by port or image name.
    $listeners = Get-NetTCPConnection -State Listen
    $vite = Get-BlueMoonProcess 5181 'node.exe' '\s(?<path>"[^"]*vite\.js"|[^\s"]*vite\.js)(?:\s|$)' (Join-Path $root 'frontend\node_modules\vite\bin\vite.js')
    $java = Get-BlueMoonProcess 8081 'java.exe' '\s-jar\s+(?<path>"[^"]+"|[^\s"]+)' (Join-Path $root 'backend\build\libs\backend-0.0.1-SNAPSHOT.jar')
    $postgres = Get-BlueMoonProcess 55481 'postgres.exe' '\s-D\s+(?<path>"[^"]+"|[^\s"]+)' $db
    if ($postgres) {
        $pgCtl = Join-Path (Find-PostgresBin) 'pg_ctl.exe'
        $cluster = Get-Content -LiteralPath (Join-Path $db 'postmaster.pid') -TotalCount 4
        if ($cluster[0] -ne "$($postgres.Id)" -or $cluster[3] -ne '55481' -or
            [IO.Path]::GetFullPath($cluster[1]) -ne $db -or !(Test-Path -LiteralPath $pgCtl)) {
            throw 'Khong xac minh duoc PostgreSQL cua Blue Moon.'
        }
        $dbProcess = Get-CimInstance Win32_Process -Filter "ProcessId=$($postgres.Id)"
        $owner = Invoke-CimMethod -InputObject $dbProcess -MethodName GetOwnerSid
        if ($owner.Sid -and $owner.Sid -ne [Security.Principal.WindowsIdentity]::GetCurrent().User.Value) {
            throw 'PostgreSQL dang chay bang tai khoan Windows khac. Hay dung Stop-BlueMoon.bat tu tai khoan da khoi dong database.'
        }
    }
    $target = '(?:\s--forward-to|\s-f)(?:\s+|=)"?' + [regex]::Escape($webhook) + '"?(?:\s|$)'
    $stripe = @(Get-CimInstance Win32_Process -Filter "Name='stripe.exe'" | Where-Object {
        $_.CommandLine -match '\slisten\s' -and $_.CommandLine -match $target -and
        $_.CommandLine -notmatch '--live\b|--print-secret'
    } | ForEach-Object { Get-Process -Id $_.ProcessId })

    Stop-BlueMoonProcess $vite '[1/4] Frontend'
    if (!$stripe.Count) { Write-Host '[2/4] Stripe CLI - da tat.' }
    foreach ($listener in $stripe) { Stop-BlueMoonProcess $listener '[2/4] Stripe CLI' }
    Stop-BlueMoonProcess $java '[3/4] Backend'
    if ($postgres -and !$postgres.HasExited) {
        Write-Host "[4/4] PostgreSQL 55481 - PID $($postgres.Id)"
        if (!$Check) {
            & $pgCtl -D $db -m fast -w -t 240 stop
            if ($LASTEXITCODE) { throw 'PostgreSQL chua dung. Kiem tra quyen truy cap va postgres.log.' }
        }
    } else { Write-Host '[4/4] PostgreSQL - da tat.' }
    if (!$Check) { Write-Host 'Da tat Blue Moon.' -ForegroundColor Green }
} catch {
    Write-Host $_.Exception.Message -ForegroundColor Red
    exit 1
}
