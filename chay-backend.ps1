# Tạo database home_24h (chỉ lần đầu) rồi chạy backend. Mật khẩu chỉ nhập ở đây, không lưu lại.
$ErrorActionPreference = 'Stop'
$mysql = 'C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe'
$mvn   = "$env:USERPROFILE\.m2\wrapper\dists\apache-maven-3.9.16\0daed3be3ebd1c706f0e69e8b07c6b73f5cc4ea3dfce72a8d0ec2e849ca2ddb0\bin\mvn.cmd"
$be    = Join-Path $PSScriptRoot 'Real-estate-backend'
$db    = (Join-Path $be 'database') -replace '\\', '/'

$user = Read-Host 'MySQL user (Enter = root)'
if (-not $user) { $user = 'root' }
$sec = Read-Host "Mat khau MySQL cua $user" -AsSecureString
$env:DB_USER = $user
$env:DB_PASSWORD = [Runtime.InteropServices.Marshal]::PtrToStringAuto([Runtime.InteropServices.Marshal]::SecureStringToBSTR($sec))
$env:MYSQL_PWD = $env:DB_PASSWORD

$exists = & $mysql -u $user --host=127.0.0.1 -N -e "SHOW DATABASES LIKE 'home_24h'"
if ($LASTEXITCODE -ne 0) { throw 'Khong dang nhap duoc MySQL.' }
if ($exists) {
    Write-Host 'Database home_24h da co, bo qua buoc import.'
} else {
    # 02_upgrade.sql chi duoc chay mot lan, nen chi import khi database chua ton tai
    Write-Host 'Tao database home_24h va import du lieu...'
    & $mysql -u $user --host=127.0.0.1 --default-character-set=utf8mb4 -e "CREATE DATABASE home_24h CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci; USE home_24h; SOURCE $db/01_home_24h.sql; SOURCE $db/02_upgrade.sql;"
    if ($LASTEXITCODE -ne 0) { throw 'Import loi. Xoa database home_24h roi chay lai.' }
}
Remove-Item Env:MYSQL_PWD

Set-Location $be
& $mvn spring-boot:run
