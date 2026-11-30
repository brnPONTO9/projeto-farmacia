# Compila, testa e gera o JAR. Com -Executavel, gera tambem o Farmacia.exe com Java embutido.
param([switch]$Executavel)

$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot

function Find-Jdk {
    $candidatos = @($env:JAVA_HOME)
    $javac = Get-Command javac -ErrorAction SilentlyContinue
    if ($javac) { $candidatos += Split-Path (Split-Path $javac.Source) }
    $candidatos += "$env:ProgramFiles\Android\Android Studio\jbr"
    foreach ($pasta in $candidatos) {
        if ($pasta -and (Test-Path "$pasta\bin\javac.exe") -and (Test-Path "$pasta\bin\jar.exe")) { return $pasta }
    }
    throw 'JDK 17 ou superior nao encontrado. Instale um JDK ou defina a variavel JAVA_HOME.'
}

function Invoke-Tool([string]$Programa, [string[]]$Argumentos) {
    & $Programa @Argumentos
    if ($LASTEXITCODE -ne 0) { throw "Falha em: $Programa (codigo $LASTEXITCODE)" }
}

$jdk = Find-Jdk
Write-Host "JDK: $jdk"

foreach ($pasta in 'build', 'dist') {
    if (Test-Path $pasta) { Remove-Item $pasta -Recurse -Force }
}
New-Item -ItemType Directory -Force build\classes, build\testes, dist | Out-Null

$fontes = @(Get-ChildItem src -Recurse -Filter *.java | ForEach-Object { $_.FullName })
Invoke-Tool "$jdk\bin\javac.exe" (@('--release', '17', '-encoding', 'UTF-8', '-Xlint:deprecation,unchecked','-d', 'build\classes') + $fontes)

$testes = @(Get-ChildItem test -Recurse -Filter *.java | ForEach-Object { $_.FullName })
Invoke-Tool "$jdk\bin\javac.exe" (@('--release', '17', '-encoding', 'UTF-8', '-cp', 'build\classes', '-d', 'build\testes') + $testes)
Invoke-Tool "$jdk\bin\java.exe" @('-Dstdout.encoding=UTF-8', '-cp', 'build\classes;build\testes', 'farmacia.Testes')

Invoke-Tool "$jdk\bin\jar.exe" @('--create', '--file', 'dist\Farmacia.jar', '--main-class', 'farmacia.Main', '-C', 'build\classes', '.')
Write-Host 'Gerado: dist\Farmacia.jar'

if ($Executavel) {
    # Java que acompanha o programa, para rodar em computadores sem Java instalado
    if (Test-Path "$jdk\jmods") {
        Invoke-Tool "$jdk\bin\jlink.exe" @('--add-modules', 'java.desktop', '--strip-debug', '--no-header-files', '--no-man-pages', '--output', 'dist\runtime')
    } else {
        # JDKs sem a pasta jmods nao permitem usar o jlink: copia so os arquivos de execucao
        New-Item -ItemType Directory -Force dist\runtime\bin, dist\runtime\lib | Out-Null
        Get-ChildItem "$jdk\bin" | Where-Object { $_.Extension -ne '.exe' -or $_.Name -in 'java.exe', 'javaw.exe' } |
            Copy-Item -Destination dist\runtime\bin -Recurse
        Get-ChildItem "$jdk\lib" | Where-Object { $_.Name -notin 'ct.sym', 'jvm.lib', 'src.zip', 'fonts' } |
            Copy-Item -Destination dist\runtime\lib -Recurse
        Copy-Item "$jdk\conf", "$jdk\legal", "$jdk\release" -Destination dist\runtime -Recurse
    }

    $csc = "$env:WINDIR\Microsoft.NET\Framework64\v4.0.30319\csc.exe"
    if (-not (Test-Path $csc)) { throw 'Compilador do .NET Framework (csc.exe) nao encontrado.' }
    Invoke-Tool $csc @('/nologo', '/target:winexe', '/codepage:65001', '/reference:System.Windows.Forms.dll', '/out:dist\Farmacia.exe', 'launcher\Farmacia.cs')
    Write-Host 'Gerado: dist\Farmacia.exe (distribua a pasta dist inteira)'
}
