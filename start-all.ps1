# Start the AI Interviewer backend + frontend.
# Run this from your own terminal so the servers survive independently of any chat session.
#
#   powershell -ExecutionPolicy Bypass -File start-all.ps1
#
# Prerequisites: JDK 21+ and Maven on PATH (or set $JdkHome / $MavenHome below).

param(
    [string]$JdkHome    = "C:\Users\user\Desktop\interview_java\.tools\jdk-21.0.5+11",
    [string]$MavenHome  = "C:\Users\user\Desktop\interview_java\.tools\apache-maven-3.9.9",
    [string]$OpenAiKey  = $env:OPENAI_API_KEY
)

$root = Split-Path -Parent $MyInvocation.MyCommand.Path

if (-not $OpenAiKey) {
    Write-Host "OPENAI_API_KEY is not set. Paste your key (input is visible):" -ForegroundColor Yellow
    $OpenAiKey = Read-Host "OpenAI / OpenRouter API key"
}

$env:JAVA_HOME          = $JdkHome
$env:Path               = "$JdkHome\bin;$MavenHome\bin;$env:Path"
$env:OPENAI_API_KEY     = $OpenAiKey
$env:OPENAI_BASE_URL    = "https://openrouter.ai/api"   # OpenRouter; use https://api.openai.com for OpenAI
$env:OPENAI_CHAT_MODEL  = "openai/gpt-4o-mini"

# Backend in a new window
Start-Process powershell -ArgumentList "-NoExit", "-ExecutionPolicy", "Bypass", "-Command", @"
`$env:JAVA_HOME='$JdkHome'; `$env:Path='$JdkHome\bin;$MavenHome\bin;'+`$env:Path;
`$env:OPENAI_API_KEY='$OpenAiKey';
`$env:OPENAI_BASE_URL='https://openrouter.ai/api';
`$env:OPENAI_CHAT_MODEL='openai/gpt-4o-mini';
Set-Location '$root\backend';
mvn spring-boot:run
"@

# Frontend in a new window
Start-Process powershell -ArgumentList "-NoExit", "-ExecutionPolicy", "Bypass", "-Command",
    "Set-Location '$root\frontend'; npm run dev"

Write-Host "Backend starting on http://localhost:8080 and frontend on http://localhost:5173 ..." -ForegroundColor Green
Write-Host "Open http://localhost:5173 in your browser."