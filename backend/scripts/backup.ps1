# Saves a copy of the database in the backups folder, checks it can be read, and keeps the newest 14.
# These files hold everyone's records, so keep them private.
param([string]$Database = 'employee_hrm', [int]$Keep = 14)
$ErrorActionPreference = 'Stop'

$settings = Join-Path $PSScriptRoot '..\local.properties'
$setting = { param($name) (Select-String -Path $settings -Pattern "^spring\.datasource\.$name=(.*)$").Matches[0].Groups[1].Value }
$tools = Get-ChildItem 'C:\Program Files\PostgreSQL\*\bin\pg_dump.exe' | Sort-Object { [int]$_.Directory.Parent.Name } | Select-Object -Last 1
if (-not $tools) { throw 'PostgreSQL was not found in C:\Program Files\PostgreSQL.' }

$folder = Join-Path $PSScriptRoot '..\..\backups'
New-Item -ItemType Directory -Force $folder | Out-Null
$file = Join-Path (Resolve-Path $folder) ("{0}-{1}.dump" -f $Database, (Get-Date -Format 'yyyy-MM-dd-HHmmss'))

$env:PGPASSWORD = & $setting 'password'
try {
    & $tools.FullName -h localhost -U (& $setting 'username') -Fc -f $file $Database
    if ($LASTEXITCODE -ne 0) { throw 'The backup failed.' }
    & (Join-Path $tools.DirectoryName 'pg_restore.exe') --list $file | Out-Null
    if ($LASTEXITCODE -ne 0) { throw 'The backup was written but cannot be read.' }
} finally {
    Remove-Item Env:PGPASSWORD
}

# Only this script's own files for this database.
Get-ChildItem $folder -Filter "$Database-????-??-??-??????.dump" | Sort-Object Name -Descending | Select-Object -Skip $Keep | Remove-Item
Write-Output "Saved $file ($([math]::Round((Get-Item $file).Length / 1MB, 1)) MB)"
