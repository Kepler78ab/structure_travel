# Structure Travel package script (Fabric mod jar; same file for client + server)
# Usage:
#   .\package.ps1
#   .\package.ps1 -Version 0.1.0
#   .\package.ps1 -SkipBuild
param(
	[string]$Version = "0.2.0",
	[switch]$SkipBuild
)

$ErrorActionPreference = "Stop"
$Root = $PSScriptRoot
$Dev = Join-Path $Root "dev"
$OutDir = Join-Path $Root "dist\$Version"

if (-not (Test-Path (Join-Path $Dev "gradlew.bat"))) {
	Write-Error "gradlew.bat not found under $Dev"
}

if (-not $env:JAVA_HOME -or -not (Test-Path (Join-Path $env:JAVA_HOME "bin\java.exe"))) {
	$candidates = @(
		"E:\dev\env\Java\JDK\25",
		"C:\Program Files\Java\jdk-25"
	)
	foreach ($c in $candidates) {
		if (Test-Path (Join-Path $c "bin\java.exe")) {
			$env:JAVA_HOME = $c
			break
		}
	}
	if (-not $env:JAVA_HOME) {
		$adopt = Get-ChildItem "C:\Program Files\Eclipse Adoptium" -Directory -Filter "jdk-25*" -ErrorAction SilentlyContinue |
			Select-Object -First 1
		if ($adopt -and (Test-Path (Join-Path $adopt.FullName "bin\java.exe"))) {
			$env:JAVA_HOME = $adopt.FullName
		}
	}
}

if (-not $env:JAVA_HOME -or -not (Test-Path (Join-Path $env:JAVA_HOME "bin\java.exe"))) {
	Write-Error "Valid JAVA_HOME (JDK 25) is required."
}

Write-Host "JAVA_HOME=$env:JAVA_HOME"
Write-Host "Version=$Version"
Write-Host "OutDir=$OutDir"

Push-Location $Dev
try {
	if (-not $SkipBuild) {
		# Loom 1.20: installable mod jar is produced by `jar` / `build` (no separate remapJar task)
		& .\gradlew.bat build -x test --no-daemon
		if ($LASTEXITCODE -ne 0) {
			throw "gradlew build failed (exit $LASTEXITCODE)"
		}
	}

	$libs = Join-Path $Dev "build\libs"
	$jar = Join-Path $libs "structuretravel-$Version.jar"
	if (-not (Test-Path $jar)) {
		$found = Get-ChildItem $libs -Filter "structuretravel-*.jar" -ErrorAction SilentlyContinue |
			Where-Object { $_.Name -notmatch '(sources|dev|javadoc)' } |
			Sort-Object LastWriteTime -Descending |
			Select-Object -First 1
		if ($found) {
			$jar = $found.FullName
		}
	}
	if (-not $jar -or -not (Test-Path $jar)) {
		throw "Installable jar not found in $libs"
	}

	New-Item -ItemType Directory -Force -Path $OutDir | Out-Null
	$destName = "structuretravel-$Version.jar"
	$dest = Join-Path $OutDir $destName
	Copy-Item -Force $jar $dest

	$readmeLines = @(
		"Structure Travel $Version",
		"========================",
		"Minecraft 26.3 / Fabric Loader 0.20.1 / Fabric API 0.169.0+26.3",
		"",
		"Install (SAME jar on client AND server):",
		"  1. Fabric Loader + Fabric API",
		"  2. Copy $destName to:",
		"     - Client: .minecraft/mods/",
		"     - Server: <server>/mods/",
		"  3. Keep versions matched",
		"",
		"Config (created on first launch):",
		"  config/structuretravel_config/effects.json",
		"  config/structuretravel_config/structure_config/default.json",
		"  <world>/serverconfig/structuretravel/discovered.json",
		"",
		"Repackage:",
		"  structure-travel\package.ps1",
		"  structure-travel\package.bat"
	)
	Set-Content -Path (Join-Path $OutDir "README.txt") -Value $readmeLines -Encoding UTF8

	Write-Host ""
	Write-Host "OK: $dest"
	Write-Host "Put this jar in both client and server mods/ (environment=*)."
}
finally {
	Pop-Location
}
