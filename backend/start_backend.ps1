$ErrorActionPreference = 'Stop'

param(
    [string]$Host = '127.0.0.1',
    [int]$Port = 8000
)

$backendRoot = Split-Path -Parent $MyInvocation.MyCommand.Path
$venvPython = Join-Path $backendRoot '.venv\Scripts\python.exe'

if (-not (Test-Path $venvPython)) {
    throw "Backend virtual environment not found at '$venvPython'. Run .\\setup_backend.ps1 first."
}

Set-Location $backendRoot
& $venvPython -m uvicorn main:app --host $Host --port $Port
