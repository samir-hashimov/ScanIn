$ErrorActionPreference = 'Stop'

$backupDirectory = Join-Path $PSScriptRoot '..\backups'
New-Item -ItemType Directory -Force -Path $backupDirectory | Out-Null
$backupName = 'scanin-' + (Get-Date -Format 'yyyyMMdd-HHmmss') + '.dump'
$backupPath = Join-Path $backupDirectory $backupName
$containerPath = '/tmp/scanin-backup.dump'

docker compose exec -T postgres-db sh -c 'pg_dump -U "$POSTGRES_USER" -d "$POSTGRES_DB" --format=custom --file=/tmp/scanin-backup.dump'
if ($LASTEXITCODE -ne 0) { throw 'pg_dump alınmadı.' }

docker compose cp "postgres-db:$containerPath" $backupPath
if ($LASTEXITCODE -ne 0) { throw 'Backup faylı hosta köçürülmədi.' }

docker compose exec -T postgres-db rm -f $containerPath
Write-Output "Backup yaradıldı: $backupPath"
