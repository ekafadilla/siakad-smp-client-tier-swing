$ErrorActionPreference = "Stop"
$lib = Join-Path $PSScriptRoot "..\lib"
New-Item -ItemType Directory -Path $lib -Force | Out-Null

$artifacts = @(
    @{ Name = "flatlaf-3.6.2.jar"; Url = "https://repo.maven.apache.org/maven2/com/formdev/flatlaf/3.6.2/flatlaf-3.6.2.jar" },
    @{ Name = "miglayout-core-11.0.jar"; Url = "https://repo.maven.apache.org/maven2/com/miglayout/miglayout-core/11.0/miglayout-core-11.0.jar" },
    @{ Name = "miglayout-swing-11.0.jar"; Url = "https://repo.maven.apache.org/maven2/com/miglayout/miglayout-swing/11.0/miglayout-swing-11.0.jar" },
    @{ Name = "gson-2.13.2.jar"; Url = "https://repo.maven.apache.org/maven2/com/google/code/gson/gson/2.13.2/gson-2.13.2.jar" }
)

foreach ($artifact in $artifacts) {
    $destination = Join-Path $lib $artifact.Name
    if (-not (Test-Path $destination)) {
        Write-Host "Mengunduh $($artifact.Name)..."
        Invoke-WebRequest -Uri $artifact.Url -OutFile $destination
    } else {
        Write-Host "$($artifact.Name) sudah tersedia."
    }
}
Write-Host "Selesai. Isi folder lib:"
Get-ChildItem $lib -Filter "*.jar" | Select-Object Name, Length
