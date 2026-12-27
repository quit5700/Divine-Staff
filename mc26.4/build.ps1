param([string[]]$GradleTasks = @('build'))
$ErrorActionPreference = 'Stop'
[Console]::OutputEncoding = [Text.UTF8Encoding]::new($false)
$OutputEncoding = [Console]::OutputEncoding
$PSDefaultParameterValues['Out-File:Encoding'] = 'utf8'
$env:JAVA_TOOL_OPTIONS = (($env:JAVA_TOOL_OPTIONS + ' -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 -Dsun.stdout.encoding=UTF-8 -Dsun.stderr.encoding=UTF-8').Trim())
$env:GRADLE_USER_HOME = 'H:/CodexWork/q5-gradle-cache'
$env:TEMP = 'H:/CodexWork/staff-tmp'
$env:TMP = $env:TEMP
New-Item -ItemType Directory -Path $env:TEMP -Force | Out-Null
$javaLine = Get-Content -LiteralPath (Join-Path $PSScriptRoot 'gradle.properties') -Encoding UTF8 | Where-Object { $_.StartsWith('org.gradle.java.home=') }
$env:JAVA_HOME = $javaLine.Substring('org.gradle.java.home='.Length)
Push-Location -LiteralPath $PSScriptRoot
try { & .\gradlew.bat @GradleTasks --no-daemon; $buildCode = $LASTEXITCODE } finally { Pop-Location }
exit $buildCode
