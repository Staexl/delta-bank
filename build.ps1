# Delta Bank - build, test and run.
#
# No Maven, no Gradle, no downloaded jars: this project compiles with nothing but a JDK.
#
#   .\build.ps1            compile the application
#   .\build.ps1 test       compile and run the test suite
#   .\build.ps1 run        compile and launch the application
#   .\build.ps1 demo       launch against data-demo\, seeded with a sample branch
#   .\build.ps1 jar        compile and package build\DeltaBank.jar
#   .\build.ps1 clean      delete build output

param([string]$Task = "build")

$ErrorActionPreference = "Stop"
$root      = $PSScriptRoot
$mainSrc   = Join-Path $root "src\main\java"
$testSrc   = Join-Path $root "src\test\java"
$classes   = Join-Path $root "build\classes"
$testOut   = Join-Path $root "build\test-classes"
$jarPath   = Join-Path $root "build\DeltaBank.jar"

# Swing's own generated classes trip -Xlint:serial and -Xlint:this-escape; everything else is on.
$lint = "-Xlint:all,-serial,-this-escape"

# Oracle's installer puts a shim directory on PATH that exposes java and javac but not jar,
# so tools are resolved from PATH first and from JAVA_HOME second.
function Resolve-JdkTool([string]$name) {
    $onPath = Get-Command $name -ErrorAction SilentlyContinue
    if ($onPath) { return $onPath.Source }
    if ($env:JAVA_HOME) {
        $candidate = Join-Path $env:JAVA_HOME "bin\$name.exe"
        if (Test-Path $candidate) { return $candidate }
    }
    throw "'$name' was not found on PATH or under JAVA_HOME. Install a JDK (21 or newer)."
}

function Assert-Jdk {
    $script:javac = Resolve-JdkTool "javac"
    $script:javaExe = Resolve-JdkTool "java"
}

function Invoke-Compile {
    Assert-Jdk
    New-Item -ItemType Directory -Force $classes | Out-Null
    $sources = Get-ChildItem -Recurse -Filter *.java $mainSrc | ForEach-Object { $_.FullName }
    Write-Host "Compiling $($sources.Count) source files..." -ForegroundColor Cyan
    & javac $lint -d $classes $sources
    if ($LASTEXITCODE -ne 0) { throw "Compilation failed." }
    Write-Host "Built to $classes" -ForegroundColor Green
}

function Invoke-Tests {
    Invoke-Compile
    New-Item -ItemType Directory -Force $testOut | Out-Null
    $sources = Get-ChildItem -Recurse -Filter *.java $testSrc | ForEach-Object { $_.FullName }
    & javac $lint -cp $classes -d $testOut $sources
    if ($LASTEXITCODE -ne 0) { throw "Test compilation failed." }
    # Windows consoles default to a legacy code page; ask the JVM for UTF-8 output.
    & java "-Dstdout.encoding=UTF-8" -cp "$classes;$testOut" com.delta.bank.TestMain
    if ($LASTEXITCODE -ne 0) { throw "Tests failed." }
}

function Invoke-Jar {
    Invoke-Compile
    $jarTool = Resolve-JdkTool "jar"
    $manifest = Join-Path $env:TEMP "delta-manifest.txt"
    "Main-Class: com.delta.bank.App`n" | Set-Content -Path $manifest -Encoding ascii
    & $jarTool --create --file $jarPath --manifest $manifest -C $classes .
    if ($LASTEXITCODE -ne 0) { throw "Packaging failed." }
    Write-Host "Packaged $jarPath" -ForegroundColor Green
    Write-Host "Run it with:  java -jar `"$jarPath`"" -ForegroundColor Gray
}

function Invoke-Shots {
    Invoke-Compile
    $toolsSrc = Join-Path $root "src\tools\java"
    $toolsOut = Join-Path $root "build\tool-classes"
    New-Item -ItemType Directory -Force $toolsOut | Out-Null
    $sources = Get-ChildItem -Recurse -Filter *.java $toolsSrc | ForEach-Object { $_.FullName }
    & javac $lint -cp $classes -d $toolsOut $sources
    if ($LASTEXITCODE -ne 0) { throw "Tool compilation failed." }
    & java -cp "$classes;$toolsOut" com.delta.bank.ui.Screenshots (Join-Path $root "docs\screenshots")
}

switch ($Task.ToLower()) {
    "build" { Invoke-Compile }
    "test"  { Invoke-Tests }
    "shots" { Invoke-Shots }
    "run"   { Invoke-Compile; & java -cp $classes com.delta.bank.App }
    "demo"  {
        Invoke-Compile
        $demoData = Join-Path $root "data-demo"
        Write-Host "Launching with a sample branch in $demoData" -ForegroundColor Cyan
        & java "-Ddelta.demo=true" "-Ddelta.data.dir=$demoData" -cp $classes com.delta.bank.App
    }
    "jar"   { Invoke-Jar }
    "clean" {
        if (Test-Path (Join-Path $root "build")) {
            Remove-Item -Recurse -Force (Join-Path $root "build")
        }
        Write-Host "Cleaned." -ForegroundColor Green
    }
    default { throw "Unknown task '$Task'. Use build, test, run, demo, shots, jar or clean." }
}
