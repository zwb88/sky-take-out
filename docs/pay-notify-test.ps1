# 支付回调验签测试
#
# 用法（先启动项目，再拿一个处于「待付款」的订单号）：
#   .\docs\pay-notify-test.ps1 -OrderNumber 1794452077988 -Amount 20.00
#
# 脚本会打两次同一个接口：
#   1) 篡改签名  → 期望 401，业务一行不进
#   2) 正确签名  → 期望 code=1，订单被改成待接单

param(
    [Parameter(Mandatory = $true)][string]$OrderNumber,
    [Parameter(Mandatory = $true)][decimal]$Amount,
    [string]$BaseUrl = "http://localhost:8080",
    [string]$Secret = "sky-take-out-notify-2026"
)

$uri = "$BaseUrl/user/payment/notify"
$body = '{"orderNumber":"' + $OrderNumber + '","transactionId":"MOCK_TEST_001","status":"success","amount":' + $Amount + '}'
$ts = [string][DateTimeOffset]::UtcNow.ToUnixTimeSeconds()
$nonce = [guid]::NewGuid().ToString("N").Substring(0, 16)

function New-Signature([string]$secret, [string]$timestamp, [string]$nonce, [string]$payload) {
    $content = $timestamp + "`n" + $nonce + "`n" + $payload
    $hmac = New-Object System.Security.Cryptography.HMACSHA256
    $hmac.Key = [Text.Encoding]::UTF8.GetBytes($secret)
    return [Convert]::ToBase64String($hmac.ComputeHash([Text.Encoding]::UTF8.GetBytes($content)))
}

$goodSign = New-Signature $Secret $ts $nonce $body
$badSign = $goodSign.Substring(0, $goodSign.Length - 4) + "AAAA"

Write-Host "`n[1] 篡改签名，期望 401" -ForegroundColor Cyan
$r1 = Invoke-WebRequest -Uri $uri -Method Post -Body $body -ContentType "application/json" `
    -Headers @{
        "X-Pay-Timestamp" = $ts
        "X-Pay-Nonce"     = $nonce
        "X-Pay-Signature" = $badSign
    } -SkipHttpErrorCheck
Write-Host ("    HTTP " + $r1.StatusCode + "  " + $r1.Content) -ForegroundColor Yellow

Write-Host "`n[2] 正确签名，期望 code=1" -ForegroundColor Cyan
$r2 = Invoke-WebRequest -Uri $uri -Method Post -Body $body -ContentType "application/json" `
    -Headers @{
        "X-Pay-Timestamp" = $ts
        "X-Pay-Nonce"     = $nonce
        "X-Pay-Signature" = $goodSign
    } -SkipHttpErrorCheck
Write-Host ("    HTTP " + $r2.StatusCode + "  " + $r2.Content) -ForegroundColor Green

Write-Host "`n[3] 同一个包再打一次，验证幂等：订单不应被二次处理" -ForegroundColor Cyan
$r3 = Invoke-WebRequest -Uri $uri -Method Post -Body $body -ContentType "application/json" `
    -Headers @{
        "X-Pay-Timestamp" = $ts
        "X-Pay-Nonce"     = $nonce
        "X-Pay-Signature" = $goodSign
    } -SkipHttpErrorCheck
Write-Host ("    HTTP " + $r3.StatusCode + "  " + $r3.Content) -ForegroundColor Green
Write-Host "`n    看日志里两次的「是否首次处理」：第二次应为 false" -ForegroundColor Gray
