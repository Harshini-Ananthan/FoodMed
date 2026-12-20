param([string]$BaseUrl = 'http://localhost:8080')

$ErrorActionPreference = 'Stop'
. "$PSScriptRoot/smoke-test-phase2.ps1" -BaseUrl $BaseUrl
Add-Type -AssemblyName System.Drawing.Common
$temp = [IO.Path]::GetTempPath()
$fixtures = New-Item -ItemType Directory -Path (Join-Path $temp ('foodmed-test-labels-' + [Guid]::NewGuid()))
$files = 'label.png', 'label.jpg', 'blank.png', 'bad.png', 'wrong.png', 'label.txt', 'large.png', 'empty.png'
$scanUrl = "$BaseUrl/api/ingredients/scan"
$scanHeaders = @{ Authorization = "Bearer $($sessionA.token)" }

function New-LabelImages {
    $image = [Drawing.Bitmap]::new(1350, 220)
    $graphics = [Drawing.Graphics]::FromImage($image)
    $font = [Drawing.Font]::new('Arial', 36)
    try {
        $graphics.Clear([Drawing.Color]::White)
        $image.Save((Join-Path $fixtures 'blank.png'), [Drawing.Imaging.ImageFormat]::Png)
        $graphics.DrawString('Ingredients: Wheat flour, Sugar, Milk powder, Salt', $font, [Drawing.Brushes]::Black, 24, 55)
        $image.Save((Join-Path $fixtures 'label.png'), [Drawing.Imaging.ImageFormat]::Png)
        $image.Save((Join-Path $fixtures 'label.jpg'), [Drawing.Imaging.ImageFormat]::Jpeg)
    } finally {
        $font.Dispose()
        $graphics.Dispose()
        $image.Dispose()
    }
}

function Check-Scan($Filename, $ExpectedCode, $Headers = $scanHeaders) {
    $form = if ($Filename) { @{ file = Get-Item -LiteralPath (Join-Path $fixtures $Filename) } }
        else { @{ other = 'no file' } }
    $response = Invoke-WebRequest -Uri $scanUrl -Method Post -Form $form -Headers $Headers -SkipHttpErrorCheck -TimeoutSec 30
    if ([int]$response.StatusCode -ne $ExpectedCode) {
        throw "Scan $Filename expected $ExpectedCode but returned $($response.StatusCode)."
    }
    Write-Host "PASS scan $Filename HTTP $ExpectedCode"
    $result = $response.Content | ConvertFrom-Json
    if ($ExpectedCode -eq 200) {
        if ($result.status -ne 'OCR_SUCCESS' -or $result.extractedText -notmatch 'Milk powder' -or
                $result.extractedText -notmatch 'Wheat flour' -or $result.PSObject.Properties.Name -contains 'matches') {
            throw 'Expected extracted Milk and Wheat text with no automatic analysis.'
        }
    } elseif ($ExpectedCode -ne 401) {
        if ($result.status -ne 'OCR_FAILED' -or $result.extractedText -ne '' -or !$result.message) {
            throw 'Expected a structured OCR failure.'
        }
    }
    return $result
}

try {
    New-LabelImages
    Copy-Item -LiteralPath (Join-Path $fixtures 'label.jpg') -Destination (Join-Path $fixtures 'wrong.png')
    Set-Content -LiteralPath (Join-Path $fixtures 'bad.png') -Value 'corrupted image'
    Set-Content -LiteralPath (Join-Path $fixtures 'label.txt') -Value 'Milk powder'
    $large = [IO.File]::Create((Join-Path $fixtures 'large.png'))
    try { $large.SetLength(5MB + 1) } finally { $large.Dispose() }
    [IO.File]::WriteAllBytes((Join-Path $fixtures 'empty.png'), [byte[]]::new(0))

    $tempBefore = (Get-ChildItem -LiteralPath $temp -Filter 'foodmed-ocr-*' -Directory | Sort-Object Name).Name -join '|'
    $null = Check-Scan 'label.png' 401 @{}
    $null = Check-Scan $null 400
    $null = Check-Scan 'empty.png' 400
    $null = Check-Scan 'label.txt' 415
    $null = Check-Scan 'wrong.png' 415
    $null = Check-Scan 'large.png' 413
    $null = Check-Scan 'bad.png' 400
    $null = Check-Scan 'blank.png' 422
    $png = Check-Scan 'label.png' 200
    $null = Check-Scan 'label.jpg' 200
    $tempAfter = (Get-ChildItem -LiteralPath $temp -Filter 'foodmed-ocr-*' -Directory | Sort-Object Name).Name -join '|'
    if ($tempBefore -ne $tempAfter) { throw 'OCR left temporary directories behind.' }
    Write-Host 'PASS temporary OCR cleanup'

    $corrected = ($png.extractedText -replace 'Sugar', 'Cane sugar') -replace ',', ''
    if ($corrected -eq $png.extractedText) { throw 'Expected the OCR text to contain Sugar.' }
    $null = Check-Analysis $corrected 'NO_MATCH_DETECTED' $sessionB.token
    foreach ($name in 'Milk', 'Wheat') {
        $null = Check-Request POST "$profile/$($catalogByName[$name])" 201 $null $sessionA.token
    }
    $result = Check-Analysis $corrected 'POTENTIAL_MATCH' $sessionA.token @{ source = 'OCR' }
    if (($result.matches.allergy -join ',') -ne 'Milk,Wheat') { throw 'Expected Milk and Wheat for the reviewed text.' }
    foreach ($name in 'Milk', 'Wheat') {
        $null = Check-Request DELETE "$profile/$($catalogByName[$name])" 204 $null $sessionA.token
    }
    Write-Host 'FoodMed Phase 3 API smoke test passed.'
} finally {
    foreach ($name in $files) {
        $path = Join-Path $fixtures $name
        if (Test-Path -LiteralPath $path) { Remove-Item -LiteralPath $path }
    }
    Remove-Item -LiteralPath $fixtures.FullName
}
