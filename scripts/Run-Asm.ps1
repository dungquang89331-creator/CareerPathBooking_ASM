param(
    [ValidateSet('full','smoke','web')][string]$Suite='full',
    [switch]$IncludeJUnit,
    [switch]$Headless,
    [switch]$ExistingOnly,
    [switch]$Standalone
)
$ErrorActionPreference='Stop'
Set-Location (Join-Path $PSScriptRoot '..')
$root=(Get-Location).Path
$database='CareerPathBooking_ASM_TEST'
$run=Join-Path $root ('test-runs/'+(Get-Date -Format 'yyyyMMdd-HHmmss-fff'))
New-Item -ItemType Directory -Force $run | Out-Null
$server=$null
$failed=$false
$java=$null
$phaseFile=Join-Path $run 'phase-status.tsv'
[IO.File]::WriteAllText($phaseFile,"Phase`tStatus`tDetail`n",(New-Object System.Text.UTF8Encoding($false)))
$map=Join-Path $root 'asm/reporting/test-case-map.tsv'
$preferredPort=if($env:ASM_PORT){$env:ASM_PORT}else{'8081'}
if($preferredPort -notmatch '^\d{1,5}$' -or [int]$preferredPort -lt 1 -or [int]$preferredPort -gt 65535){throw 'Invalid ASM_PORT (1-65535).'}
$base="http://127.0.0.1:$preferredPort"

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
function Maven([string[]]$Arguments) {
    $installed=Get-Command mvn.cmd -ErrorAction SilentlyContinue
    $command=if($installed){$installed.Source}else{Join-Path $root 'mvnw.cmd'}
    & $command @Arguments
    if($LASTEXITCODE -ne 0){throw "Maven exited $LASTEXITCODE. Check the error above and reports."}
}
function Test-CareerPath([string]$url) {
    try {
        $health=Invoke-WebRequest -UseBasicParsing -TimeoutSec 5 "$url/system/status"
        if($health.StatusCode -ne 200 -or !$health.Content.Contains('CareerPath Booking Portal') -or $health.Content -notmatch '"uiTestDatabase"\s*:\s*true'){return $false}
        $home=Invoke-WebRequest -UseBasicParsing -TimeoutSec 10 "$url/home/index"
        return ($home.StatusCode -eq 200 -and $home.Content.Contains('cp-context'))
    }catch{return $false}
}
function Test-Port([int]$port) {
    $client=New-Object System.Net.Sockets.TcpClient
    try{$pending=$client.BeginConnect('127.0.0.1',$port,$null,$null);if(!$pending.AsyncWaitHandle.WaitOne(500)){return $false};$client.EndConnect($pending);return $true}catch{return $false}finally{$client.Dispose()}
}
function Initialize-TestDatabase([string]$port) {
    $dbHost=if($env:ASM_DB_HOST){$env:ASM_DB_HOST}else{'127.0.0.1'}
    $dbPort=if($env:ASM_DB_PORT){$env:ASM_DB_PORT}else{'1433'}
    $dbUser=if($env:DB_USER){$env:DB_USER}else{'sa'}
    if($dbHost -notmatch '^[A-Za-z0-9.-]+$' -or $dbPort -notmatch '^\d{1,5}$' -or [int]$dbPort -lt 1 -or [int]$dbPort -gt 65535){throw 'Use ASM_DB_HOST and ASM_DB_PORT for a SQL Server TCP address.'}
    $dbPassword=$env:DB_PASSWORD
    if(!$dbPassword){
        Write-Host "SQL Server: $dbHost,$dbPort / user: $dbUser. Enter SQL password (not website password)."
        $secure=Read-Host 'SQL password (Enter = demo default 1234)' -AsSecureString
        if($secure.Length -eq 0){$dbPassword='1234'}else{
            $ptr=[Runtime.InteropServices.Marshal]::SecureStringToBSTR($secure)
            try{$dbPassword=[Runtime.InteropServices.Marshal]::PtrToStringBSTR($ptr)}finally{[Runtime.InteropServices.Marshal]::ZeroFreeBSTR($ptr)}
        }
        $secure.Dispose()
    }
    Write-Host "Initializing only $database. Existing CareerPathBooking data is not changed."
    $builder=New-Object System.Data.SqlClient.SqlConnectionStringBuilder
    $builder.DataSource="$dbHost,$dbPort"; $builder.InitialCatalog='master'; $builder.UserID=$dbUser; $builder.Password=$dbPassword
    $builder.Encrypt=$true; $builder.TrustServerCertificate=$true; $builder.ConnectTimeout=10
    $cn=New-Object System.Data.SqlClient.SqlConnection($builder.ConnectionString)
    try {
        $cn.Open()
        $sql=[IO.File]::ReadAllText((Join-Path $root 'CareerPathBooking_ASM_TEST.sql'),[Text.Encoding]::UTF8)
        $batchNo=0
        foreach($batch in [regex]::Split($sql,'(?im)^\s*GO\s*(?:--[^\r\n]*)?\r?$')){
            if([string]::IsNullOrWhiteSpace($batch)){continue}
            $batchNo++
            $cmd=$cn.CreateCommand(); $cmd.CommandTimeout=180; $cmd.CommandText=$batch
            try{[void]$cmd.ExecuteNonQuery()}catch{throw "SQL batch $batchNo failed: $($_.Exception.Message)"}finally{$cmd.Dispose()}
        }
        $check=$cn.CreateCommand()
        try{$check.CommandText="SELECT CASE WHEN DB_NAME() = N'CareerPathBooking_ASM_TEST' AND OBJECT_ID(N'dbo.Accounts',N'U') IS NOT NULL AND COL_LENGTH(N'dbo.Accounts',N'SessionVersion') IS NOT NULL AND OBJECT_ID(N'dbo.ConsultantAccountActions',N'U') IS NOT NULL THEN 1 ELSE 0 END";if([int]$check.ExecuteScalar() -ne 1){throw 'Test database schema validation failed.'}}finally{$check.Dispose()}
    }finally{$cn.Dispose()}
    $env:DB_URL="jdbc:sqlserver://${dbHost}:${dbPort};databaseName=$database;encrypt=true;trustServerCertificate=true"
    $env:DB_USER=$dbUser; $env:DB_PASSWORD=$dbPassword; $env:PORT=$port; $env:SPRING_PROFILES_ACTIVE='local-demo'; $env:DEMO_PLAINTEXT_ENABLED='true'
    $env:MAIL_ENABLED='false'; $env:ZALO_ENABLED='false'; $env:REMINDER_ENABLED='false'; $env:GEMINI_API_KEY=''; $env:RUN_SQL_INTEGRATION_TEST='true'
}
function Phase([string]$Name,[string]$Status,[string]$Detail) {
    $safe=$Detail -replace '[\r\n\t]+',' '
    [IO.File]::AppendAllText($phaseFile,"$Name`t$Status`t$safe`n",(New-Object System.Text.UTF8Encoding($false)))
    Write-Host "[$Name] $Status - $safe"
}
function Run-Phase([string]$Name,[scriptblock]$Action) {
    try { & $Action | Out-Host; Phase $Name 'PASS' 'Command completed'; return $true }
    catch { $script:failed=$true; Phase $Name 'FAIL' $_.Exception.Message; return $false }
}
function Copy-JUnit {
    if(Test-Path 'target/surefire-reports'){Copy-Item 'target/surefire-reports' (Join-Path $run 'junit') -Recurse -Force}
}
function Copy-UI([string]$Name) {
    $dir=Join-Path $run $Name
    New-Item -ItemType Directory -Force $dir | Out-Null
    if(Test-Path 'automation-ui/target/surefire-reports'){Copy-Item 'automation-ui/target/surefire-reports' (Join-Path $dir 'reports') -Recurse -Force}
    if(Test-Path 'automation-ui/target/ui-results.tsv'){Copy-Item 'automation-ui/target/ui-results.tsv' $dir -Force}
    if(Test-Path 'automation-ui/target/screenshots'){Copy-Item 'automation-ui/target/screenshots' (Join-Path $dir 'screenshots') -Recurse -Force}
}
function Invoke-UI([string]$Name,[string]$Xml,[bool]$Writes) {
    $headlessText=if($Headless){'true'}else{'false'}
    $writesText=$Writes.ToString().ToLowerInvariant()
    # Remove earlier reports before each phase, so a failed launch never reuses old PASS results.
    if(Test-Path 'automation-ui/target'){Remove-Item 'automation-ui/target' -Recurse -Force}
    try { return (Run-Phase $Name {
        Maven @('-B','-ntp','-f','automation-ui/pom.xml',"-Dui.suite=$Xml","-Dui.baseUrl=$base","-Dui.headless=$headlessText","-Dui.allowWrites=$writesText",'test')
        $mode=if($Name -eq 'smoke'){'smoke'}else{'full'}
        & $java (Join-Path $root 'asm/tools/CollectResults.java') --verify-ui (Join-Path $root 'automation-ui/target/ui-results.tsv') $map $mode
        if($LASTEXITCODE -ne 0){throw 'UI suite did not execute and pass every required ID.'}
    }) }
    finally { Copy-UI $Name }
}
function Collect-Run {
    if(!$java -or !(Test-Path $java)){return}
    $template=Join-Path $root '../../Test_Documentation/Test_Case.xlsx'
    $argsReport=@((Join-Path $root 'asm/tools/CollectResults.java'),$run,$map)
    if(Test-Path $template){$argsReport+=((Resolve-Path $template).Path)}
    & $java @argsReport
    if($LASTEXITCODE -ne 0){throw 'Result collection failed; raw reports are still saved.'}
    if(!(Test-Path (Join-Path $run 'manual-results.tsv'))){Copy-Item (Join-Path $root 'asm/reporting/manual-results-template.tsv') (Join-Path $run 'manual-results.tsv')}
}
try {
    Write-Host '[1/5] Checking JDK 21 and Maven' -ForegroundColor Cyan
    $java=Get-Java
    Maven @('-v')
    Phase 'preflight' 'PASS' 'JDK 21 and Maven available'
    # Reuse an existing local site for UI only. Never silently write to its database.
    $reuse=(!$Standalone -and !$IncludeJUnit -and (Test-CareerPath $base))
    if($reuse -and $Suite -eq 'web'){
        Write-Host "Website already running: $base/home/index"
        Start-Process "$base/home/index"
        return
    }
    if($ExistingOnly -and !$reuse){throw "Website is not ready at $base. Start RUN_WEB.bat or CareerPathApplication first."}
    if($reuse){
        Write-Host "Using running website: $base. The server will not be stopped."
        Phase 'website' 'PASS' 'Existing isolated website verified'
        if($Suite -eq 'full'){
            $confirmation=Read-Host 'Full UI suite creates users and categories. Confirm this is a DEMO/TEST database by typing YES (otherwise cancel)'
            if($confirmation -cne 'YES'){throw 'Cancelled: run the full suite only on a dedicated test database.'}
        }
    }else{
        # Use one shared port for web, Selenium, and CI unless explicitly overridden.
        $port=$preferredPort
        $base="http://127.0.0.1:$port"
        if(Test-Port ([int]$port)){throw "Port $port is busy. Stop the other app or set ASM_PORT to a free port."}
        Write-Host '[2/5] Prepare SQL Server test database' -ForegroundColor Cyan
        Initialize-TestDatabase $port
        Phase 'sql' 'PASS' 'Isolated ASM test database prepared'
        Write-Host '[3/5] Build application' -ForegroundColor Cyan
        if($IncludeJUnit){
            # The standalone checks are a distinct execution, never labeled JUnit.
            $ruleDir=Join-Path $run 'rulechecks';New-Item -ItemType Directory -Force $ruleDir | Out-Null
            $ruleOk=Run-Phase 'rulechecks' {
                $classes=Join-Path $ruleDir 'classes';New-Item -ItemType Directory -Force $classes | Out-Null
                & (Join-Path $env:JAVA_HOME 'bin/javac.exe') -encoding UTF-8 -d $classes src/main/java/poly/edu/careerpath/util/InputRules.java src/main/java/poly/edu/careerpath/util/SlotConflict.java src/main/java/poly/edu/careerpath/service/Combo.java src/test/java/poly/edu/careerpath/asm/RuleChecks.java
                if($LASTEXITCODE -ne 0){throw 'RuleChecks compilation failed'}
                & $java -cp $classes poly.edu.careerpath.asm.RuleChecks src/test/resources/asm/rules.tsv (Join-Path $ruleDir 'results.tsv')
                if($LASTEXITCODE -ne 0){throw 'RuleChecks failed; see results.tsv'}
            }
            if(Test-Path 'target/surefire-reports'){Remove-Item 'target/surefire-reports' -Recurse -Force}
            $junitOk=Run-Phase 'junit' {
                Maven @('-B','-ntp','clean','test')
                & $java (Join-Path $root 'asm/tools/CollectResults.java') --verify-junit (Join-Path $root 'target/surefire-reports') $map
                if($LASTEXITCODE -ne 0){throw 'JUnit report incomplete; see XML.'}
            }
            Copy-JUnit
            # Keep collecting independent UI evidence even if a JUnit assertion failed.
        }
        Maven @('-B','-ntp','-Dmaven.test.skip=true','package')
        Phase 'build' 'PASS' 'Application jar built'
        $jar=Join-Path $root 'target/CareerPathBooking-1.0.0.jar'
        if(!(Test-Path $jar)){throw "Built JAR not found: $jar"}
        Write-Host "Starting website: $base"
        $server=Start-Process -FilePath $java -ArgumentList @('-jar',('"'+$jar+'"')) -WorkingDirectory $root -RedirectStandardOutput (Join-Path $run 'server.log') -RedirectStandardError (Join-Path $run 'server-error.log') -PassThru
        $ready=$false
        for($i=0;$i -lt 90;$i++){
            $server.Refresh();if($server.HasExited){throw "Website exited. See $run/server.log and server-error.log"}
            if(Test-CareerPath $base){$ready=$true;break}
            Start-Sleep -Seconds 2
        }
        if(!$ready){throw "Website did not become ready. See $run/server.log and server-error.log"}
        Write-Host "Website ready: $base/home/index" -ForegroundColor Green
        Phase 'website' 'PASS' 'Homepage and isolated test marker verified'
    }
    if($Suite -eq 'web'){
        Start-Process "$base/home/index"
        Write-Host 'Keep this window open while using website. Press Enter to stop server.'
        [void](Read-Host 'Press Enter only when finished')
    }else{
        Write-Host "[4/5] Selenium / TestNG: $Suite ($base)" -ForegroundColor Cyan
        # The guide defines smoke as a readiness gate, not a replacement for the full suite.
        $smokeOk=Invoke-UI 'smoke' 'testng-smoke.xml' $false
        if($Suite -eq 'full'){
            if($smokeOk){$fullOk=Invoke-UI 'testng' 'testng.xml' $true}
            else{Phase 'testng' 'BLOCKED' 'Smoke did not pass; fix and rerun before full UI.'}
        }
        Write-Host '[5/5] Collecting real test outcomes and reports.' -ForegroundColor Cyan
    }
}catch{
    $failed=$true
    Phase 'execution' 'FAIL' $_.Exception.Message
    Write-Host $_.Exception.Message -ForegroundColor Red
    foreach($log in @('server-error.log','server.log')){if(Test-Path (Join-Path $run $log)){Write-Host "--- $log (last 30 lines) ---";Get-Content (Join-Path $run $log) -Tail 30}}
}finally{
    if($Suite -ne 'web'){
        $expected=@('smoke');if($IncludeJUnit){$expected=@('rulechecks','junit','website','smoke')};if($Suite -eq 'full'){$expected+= 'testng'}
        $recorded=@(Import-Csv $phaseFile -Delimiter "`t" | ForEach-Object {$_.Phase})
        foreach($name in $expected){if($recorded -notcontains $name){Phase $name 'BLOCKED' 'Prerequisite did not complete'}}
        try{Collect-Run}catch{$failed=$true;Write-Warning $_.Exception.Message}
    }
    if($null -ne $server){$server.Refresh();if(!$server.HasExited){Stop-Process -Id $server.Id -Force -ErrorAction SilentlyContinue}}
    Write-Host "Results: $run"
}
if($failed){exit 1}else{exit 0}
