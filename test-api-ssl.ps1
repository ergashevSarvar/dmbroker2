# API SSL Test Script for deklarantlar.uz (PowerShell version)
# This script tests the SSL configuration and API connectivity

Write-Host "==========================================" -ForegroundColor Yellow
Write-Host "API SSL Configuration Test" -ForegroundColor Yellow
Write-Host "==========================================" -ForegroundColor Yellow

# Test 1: Check DNS resolution
Write-Host "`n1. Testing DNS resolution..." -ForegroundColor Yellow
try {
    $dnsResult = Resolve-DnsName -Name "api.deklarantlar.uz" -Type A -ErrorAction Stop
    Write-Host "✓ DNS resolution successful" -ForegroundColor Green
    Write-Host "IP Address: $($dnsResult.IPAddress)"
} catch {
    Write-Host "✗ DNS resolution failed" -ForegroundColor Red
    Write-Host "Please check your DNS configuration for api.deklarantlar.uz"
}

# Test 2: Check SSL certificate
Write-Host "`n2. Testing SSL certificate..." -ForegroundColor Yellow
try {
    $tcpClient = New-Object System.Net.Sockets.TcpClient
    $tcpClient.Connect("api.deklarantlar.uz", 443)
    $sslStream = New-Object System.Net.Security.SslStream($tcpClient.GetStream())
    $sslStream.AuthenticateAsClient("api.deklarantlar.uz")
    
    Write-Host "✓ SSL connection successful" -ForegroundColor Green
    Write-Host "Certificate Subject: $($sslStream.RemoteCertificate.Subject)"
    Write-Host "Certificate Valid Until: $($sslStream.RemoteCertificate.GetExpirationDateString())"
    
    $sslStream.Close()
    $tcpClient.Close()
} catch {
    Write-Host "✗ SSL connection failed" -ForegroundColor Red
    Write-Host "SSL certificate issue detected: $($_.Exception.Message)"
}

# Test 3: Check HTTP to HTTPS redirect
Write-Host "`n3. Testing HTTP to HTTPS redirect..." -ForegroundColor Yellow
try {
    $httpResponse = Invoke-WebRequest -Uri "http://api.deklarantlar.uz" -Method Head -MaximumRedirection 0 -ErrorAction SilentlyContinue
    if ($httpResponse.StatusCode -eq 301 -or $httpResponse.StatusCode -eq 302) {
        Write-Host "✓ HTTP to HTTPS redirect working ($($httpResponse.StatusCode))" -ForegroundColor Green
    } else {
        Write-Host "✗ HTTP to HTTPS redirect not working ($($httpResponse.StatusCode))" -ForegroundColor Red
    }
} catch {
    if ($_.Exception.Response.StatusCode -eq 301 -or $_.Exception.Response.StatusCode -eq 302) {
        Write-Host "✓ HTTP to HTTPS redirect working" -ForegroundColor Green
    } else {
        Write-Host "✗ HTTP to HTTPS redirect failed" -ForegroundColor Red
    }
}

# Test 4: Check HTTPS connectivity
Write-Host "`n4. Testing HTTPS connectivity..." -ForegroundColor Yellow
try {
    $httpsResponse = Invoke-WebRequest -Uri "https://api.deklarantlar.uz" -Method Head -ErrorAction Stop
    Write-Host "✓ HTTPS connection successful ($($httpsResponse.StatusCode))" -ForegroundColor Green
} catch {
    if ($_.Exception.Response) {
        $statusCode = $_.Exception.Response.StatusCode.value__
        if ($statusCode -eq 404 -or $statusCode -eq 405) {
            Write-Host "✓ HTTPS connection successful ($statusCode)" -ForegroundColor Green
        } else {
            Write-Host "✗ HTTPS connection failed ($statusCode)" -ForegroundColor Red
        }
    } else {
        Write-Host "✗ HTTPS connection failed: $($_.Exception.Message)" -ForegroundColor Red
    }
}

# Test 5: Test specific API endpoint
Write-Host "`n5. Testing API login endpoint..." -ForegroundColor Yellow
try {
    $body = @{
        username = "test"
        password = "test"
    } | ConvertTo-Json

    $headers = @{
        "Content-Type" = "application/json"
    }

    $loginResponse = Invoke-WebRequest -Uri "https://api.deklarantlar.uz/auth/login" -Method Post -Body $body -Headers $headers -ErrorAction Stop
    Write-Host "✓ API endpoint accessible ($($loginResponse.StatusCode))" -ForegroundColor Green
} catch {
    if ($_.Exception.Response) {
        $statusCode = $_.Exception.Response.StatusCode.value__
        if ($statusCode -eq 401 -or $statusCode -eq 400) {
            Write-Host "✓ API endpoint accessible ($statusCode)" -ForegroundColor Green
            Write-Host "Note: 401/400 is expected for invalid credentials"
        } else {
            Write-Host "✗ API endpoint not accessible ($statusCode)" -ForegroundColor Red
        }
    } else {
        Write-Host "✗ API endpoint failed: $($_.Exception.Message)" -ForegroundColor Red
    }
}

# Summary
Write-Host "`n==========================================" -ForegroundColor Yellow
Write-Host "Test Summary" -ForegroundColor Yellow
Write-Host "==========================================" -ForegroundColor Yellow
Write-Host "If all tests pass, your API should be accessible via HTTPS."
Write-Host "If any tests fail, check the deployment guide for troubleshooting steps."
Write-Host ""
Write-Host "For detailed instructions, see SSL-FIX-DEPLOYMENT-GUIDE.md"
Write-Host ""
Write-Host "To run this script on your server (Linux), use the bash version: test-api-ssl.sh"
