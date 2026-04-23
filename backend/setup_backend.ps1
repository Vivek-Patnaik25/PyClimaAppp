$ErrorActionPreference = 'Stop'

$backendRoot = Split-Path -Parent $MyInvocation.MyCommand.Path
$venvPython = Join-Path $backendRoot '.venv\Scripts\python.exe'

if (-not (Test-Path $venvPython)) {
    Write-Host 'Creating backend virtual environment...'
    python -m venv (Join-Path $backendRoot '.venv')
}

Write-Host 'Installing backend requirements...'
& $venvPython -m pip install --upgrade pip
& $venvPython -m pip install -r (Join-Path $backendRoot 'requirements.txt')

Write-Host "Backend environment ready: $venvPython"
