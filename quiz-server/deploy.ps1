param([Parameter(Mandatory=$true)][string]$KeyPath)
$ErrorActionPreference = 'Stop'
$serverTarget = 'ubuntu@52.78.169.110'
$projectRoot = Split-Path $PSScriptRoot -Parent
$localConfig = [IO.File]::ReadAllText((Join-Path $projectRoot 'local.properties'))
$keyMatch = [regex]::Match($localConfig, '(?m)^ODII_SERVICE_KEY\s*=\s*([^\r\n]+)')
if (!$keyMatch.Success) { throw 'ODII_SERVICE_KEY missing in local.properties' }
$odiiKey = $keyMatch.Groups[1].Value.Trim().Replace('"', '')
if (!$odiiKey -or $odiiKey.Contains('`n')) { throw 'Invalid local Odii key' }
$sshOptions = @('-i', $KeyPath, '-o', 'BatchMode=yes', '-o', 'ConnectTimeout=15', '-o', 'StrictHostKeyChecking=accept-new')
$files = @('package.json','server.mjs','protection.mjs','odii.mjs','Dockerfile','deploy-server.sh') | ForEach-Object { Join-Path $PSScriptRoot $_ }
& scp @sshOptions @files "${serverTarget}:potquest-quiz/"
if ($LASTEXITCODE -ne 0) { throw 'Source upload failed' }
# Secret travels only over encrypted SSH stdin, never command arguments or logs.
$odiiKey | & ssh @sshOptions $serverTarget 'bash ~/potquest-quiz/deploy-server.sh'
$deployExit = $LASTEXITCODE
$odiiKey = $null; $localConfig = $null; $keyMatch = $null
if ($deployExit -ne 0) { throw 'Deployment failed; check safe status output' }
