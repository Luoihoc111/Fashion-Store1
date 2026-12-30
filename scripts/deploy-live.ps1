param(
    [string]$FrontendPath = ""
)

$ErrorActionPreference = "Stop"
$RepoRoot = Split-Path -Parent $PSScriptRoot
Set-Location $RepoRoot

# Tu dong tim thu muc Frontend (ho tro ca Fashion-Store1-FE va Fashion-Store-FE)
if (-not $FrontendPath) {
    $parentDir = Split-Path -Parent $RepoRoot
    if (Test-Path (Join-Path $parentDir "Fashion-Store-FE")) {
        $FrontendPath = "../Fashion-Store-FE"
    } elseif (Test-Path (Join-Path $parentDir "Fashion-Store1-FE")) {
        $FrontendPath = "../Fashion-Store1-FE"
    } else {
        throw "Khong tim thay thu muc Frontend (Fashion-Store-FE / Fashion-Store1-FE) canh $RepoRoot"
    }
}

$env:FE_CONTEXT = $FrontendPath
Write-Host "Su dung Frontend context: $env:FE_CONTEXT"

# Kiem tra Docker Engine san sang
$serverVer = docker version --format '{{.Server.Version}}' 2>$null
if ($LASTEXITCODE -ne 0 -or -not $serverVer) {
    throw "Docker Engine chua chay. Hay mo Docker Desktop truoc khi deploy."
}
Write-Host "Docker Server: $serverVer"

# Build va khoi chay stack (Backend + Frontend Nginx + Cloudflare Tunnel)
docker compose up -d --build
if ($LASTEXITCODE -ne 0) {
    throw "docker compose up that bai!"
}

# Cho Backend + Nginx tra HTTP 200 (toi da 90 giay)
$localOk = $false
for ($i = 0; $i -lt 30; $i++) {
    try {
        $rFe = Invoke-WebRequest -UseBasicParsing -Uri "http://localhost:3000/" -TimeoutSec 5
        $rApi = Invoke-WebRequest -UseBasicParsing -Uri "http://localhost:3000/api/v1/products/public/thumbnails" -TimeoutSec 5
        if ($rFe.StatusCode -eq 200 -and $rApi.StatusCode -eq 200) {
            $localOk = $true
            break
        }
    } catch {
        Start-Sleep -Seconds 3
    }
}

if (-not $localOk) {
    Write-Warning "Local http://localhost:3000 chua san sang sau 90s; hay kiem tra docker logs fashionstore-backend."
} else {
    Write-Host "Local OK: http://localhost:3000 (FE=200, API=200)"
}

# Lay link public tu Cloudflare Quick Tunnel
$tunnelUrl = ""
for ($i = 0; $i -lt 15; $i++) {
    $logs = docker logs fashionstore-tunnel 2>&1
    $match = ($logs | Select-String -Pattern "https://[a-zA-Z0-9-]+\.trycloudflare\.com" | Select-Object -Last 1)
    if ($match) {
        $tunnelUrl = $match.Matches[0].Value
        break
    }
    Start-Sleep -Seconds 2
}

if ($tunnelUrl) {
    $tunnelHost = $tunnelUrl -replace "^https://", ""
    # Cho toi da 90s de DNS trycloudflare.com cap nhat toan cau truoc khi test HTTP
    $publicOk = $false
    for ($i = 0; $i -lt 15; $i++) {
        Start-Sleep -Seconds 6
        try {
            $dns = (Invoke-WebRequest -UseBasicParsing -Uri "https://dns.google/resolve?name=$tunnelHost&type=A" -TimeoutSec 5).Content | ConvertFrom-Json
            if ($dns.Status -eq 0 -and $dns.Answer) {
                ipconfig /flushdns | Out-Null
                $rPubFe = Invoke-WebRequest -UseBasicParsing -Uri "$tunnelUrl/" -TimeoutSec 10
                $rPubApi = Invoke-WebRequest -UseBasicParsing -Uri "$tunnelUrl/api/v1/products/public/thumbnails" -TimeoutSec 10
                if ($rPubFe.StatusCode -eq 200 -and $rPubApi.StatusCode -eq 200) {
                    $publicOk = $true
                    break
                }
            }
        } catch {
        }
    }

    Write-Host "========================================"
    Write-Host "LIVE WEB URL: $tunnelUrl (Verified=$publicOk)"
    Write-Host "========================================"
    if ($env:GITHUB_STEP_SUMMARY) {
        @"
## FashionStore CD - Trien khai thanh cong

- **Web Public URL (Cloudflare Tunnel):** [$tunnelUrl]($tunnelUrl) (Verified=$publicOk)
- **Local URL:** http://localhost:3000
- **API Health:** [$tunnelUrl/actuator/health]($tunnelUrl/actuator/health)
"@ | Out-File -FilePath $env:GITHUB_STEP_SUMMARY -Encoding utf8 -Append
    }
} else {
    Write-Warning "Chua doc duoc URL trycloudflare.com tu fashionstore-tunnel."
}
