# Installs the .msi that was just built and checks that the app opens with its startup cache.
# With AOTMode=on, Java refuses to start when the cache does not match the installed files, so an
# installer that would silently open slowly fails here. It also opens the app without the cache and
# leaves both times in the summary of the run.
$ErrorActionPreference = 'Stop'
$runs = 5
$timeoutSeconds = 60
$logFolder = New-Item -ItemType Directory -Force (Join-Path ([IO.Path]::GetTempPath()) 'startup-check')
$logFile = Join-Path $logFolder 'startup.log'

function Get-AppProcesses { Get-Process -Name HotelManagement -ErrorAction SilentlyContinue }

function Measure-Startup([string] $executable, [string] $aotMode) {
    $env:JAVA_TOOL_OPTIONS = "-XX:AOTMode=$aotMode -Xlog:aot*=info,class+path=info:file=startup.log"
    $watch = [Diagnostics.Stopwatch]::StartNew()
    Start-Process -FilePath $executable -WorkingDirectory $logFolder
    try {
        while ($watch.Elapsed.TotalSeconds -lt $timeoutSeconds) {
            if (Get-AppProcesses | Where-Object { $_.MainWindowHandle -ne 0 -and $_.MainWindowTitle -like 'Hotel Management*' }) {
                return $watch.ElapsedMilliseconds
            }
            Start-Sleep -Milliseconds 20
        }
        if (Test-Path $logFile) { Get-Content $logFile -Tail 60 | Write-Host }
        throw "The app did not open its window in $timeoutSeconds s with AOTMode=$aotMode."
    } finally {
        $env:JAVA_TOOL_OPTIONS = $null
        Get-AppProcesses | Stop-Process -Force
        Start-Sleep -Seconds 1
    }
}

# The hotel is in Colombia and this computer is not: installing can shift the dates of the files with
# the time zone, and Java compares them with the cache.
Set-TimeZone -Id 'SA Pacific Standard Time'

$installer = Get-ChildItem desktopApp/build/compose/binaries/main-release/msi/*.msi | Select-Object -First 1
$install = Start-Process msiexec -ArgumentList '/i', "`"$($installer.FullName)`"", '/qn', '/norestart' -Wait -PassThru
if ($install.ExitCode -ne 0) { throw "The installer failed with code $($install.ExitCode)." }
$executable = Join-Path $env:ProgramFiles 'HotelManagement/HotelManagement.exe'

Get-ChildItem desktopApp/build/compose/binaries/main-release/app/HotelManagement/app/shared-jvm*.jar, "$env:ProgramFiles/HotelManagement/app/shared-jvm*.jar" |
    ForEach-Object { Write-Host $_.FullName $_.LastWriteTimeUtc.ToString('o') $_.Length }

$withCache = 1..$runs | ForEach-Object { Measure-Startup $executable 'on' }
$withoutCache = 1..$runs | ForEach-Object { Measure-Startup $executable 'off' }
$summary = @(
    "Installer: $([math]::Round($installer.Length / 1MB)) MB",
    "With the startup cache (ms): $($withCache -join ', ')",
    "Without it (ms): $($withoutCache -join ', ')"
)
$summary | Write-Output
if ($env:GITHUB_STEP_SUMMARY) { ($summary | ForEach-Object { "- $_" }) | Add-Content $env:GITHUB_STEP_SUMMARY }
