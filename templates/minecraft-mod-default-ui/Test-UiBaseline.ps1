[CmdletBinding()]
param()

$ErrorActionPreference = 'Stop'
$templateRoot = [System.IO.Path]::GetFullPath($PSScriptRoot)
$manifestPath = Join-Path $templateRoot 'BASELINE_SHA256.txt'
$failures = [System.Collections.Generic.List[string]]::new()

foreach ($line in Get-Content -LiteralPath $manifestPath -Encoding UTF8) {
    if ([string]::IsNullOrWhiteSpace($line)) {
        continue
    }

    if ($line -notmatch '^([0-9a-fA-F]{64})\s{2}(.+)$') {
        $failures.Add("校验清单格式错误：$line")
        continue
    }

    $expectedHash = $Matches[1].ToUpperInvariant()
    $relativePath = $Matches[2].Replace('/', [System.IO.Path]::DirectorySeparatorChar)
    $fullPath = [System.IO.Path]::GetFullPath((Join-Path $templateRoot $relativePath))
    if (-not $fullPath.StartsWith($templateRoot, [System.StringComparison]::OrdinalIgnoreCase)) {
        $failures.Add("文件路径超出模板目录：$relativePath")
        continue
    }
    if (-not (Test-Path -LiteralPath $fullPath -PathType Leaf)) {
        $failures.Add("缺少文件：$relativePath")
        continue
    }

    $actualHash = (Get-FileHash -Algorithm SHA256 -LiteralPath $fullPath).Hash
    if ($actualHash -ne $expectedHash) {
        $failures.Add("文件校验失败：$relativePath")
    }
}

if ($failures.Count -gt 0) {
    $failures | ForEach-Object { Write-Error $_ }
    throw "默认 UI 模板完整性检查失败，共 $($failures.Count) 项。"
}

Write-Host '默认 UI 模板完整性检查通过。'
