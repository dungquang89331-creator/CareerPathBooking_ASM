$ErrorActionPreference='Stop'
Set-Location (Join-Path $PSScriptRoot '..')
$root=(Get-Location).Path
function Get-Java {
    # Also support IntelliJ's downloaded JDK, without changing Windows PATH.
    $candidates=@()
    if($env:JAVA_HOME){$candidates+= (Join-Path $env:JAVA_HOME 'bin/java.exe')}
    $inPath=Get-Command java.exe -ErrorAction SilentlyContinue
    if($inPath){$candidates+= $inPath.Source}
    if($env:USERPROFILE){
        $ideaJdks=Join-Path $env:USERPROFILE '.jdks'
        if(Test-Path $ideaJdks){$candidates+= @(Get-ChildItem $ideaJdks -Directory | Sort-Object Name -Descending | ForEach-Object {Join-Path $_.FullName 'bin/java.exe'})}
    }
    foreach($candidate in $candidates){
        if(!(Test-Path $candidate)){continue}
        $jdk=Split-Path (Split-Path $candidate -Parent) -Parent
        if(!(Test-Path (Join-Path $jdk 'bin/javac.exe'))){continue}
        $version=(& $candidate --version | Select-Object -First 1)
        if($LASTEXITCODE -eq 0 -and $version -match '\b21(?:\.|\s|$)'){
            $env:JAVA_HOME=$jdk;Write-Host "Using JDK: $jdk";return $candidate
        }
    }
    throw 'JDK 21 not found. Install JDK 21 or set JAVA_HOME to the IntelliJ JDK directory.'
}
try {
    $java=Get-Java
    $dir=(Read-Host 'Paste the full test-runs directory path').Trim().Trim('"')
    if(!(Test-Path $dir -PathType Container)){throw 'Run directory not found.'}
    $dir=(Resolve-Path $dir).Path
    if(!(Test-Path (Join-Path $dir 'phase-status.tsv'))){throw 'Select a directory produced by RUN_ALL.bat.'}
    $params=@((Join-Path $root 'asm/tools/CollectResults.java'),$dir,(Join-Path $root 'asm/reporting/test-case-map.tsv'))
    $template=Join-Path $root '../../Test_Documentation/Test_Case.xlsx'
    if(Test-Path $template){$params+=((Resolve-Path $template).Path)}
    & $java @params
    if($LASTEXITCODE -ne 0){throw 'Report update failed.'}
    Write-Host "Updated results: $dir"
    exit 0
}catch{Write-Host $_.Exception.Message -ForegroundColor Red;exit 1}
