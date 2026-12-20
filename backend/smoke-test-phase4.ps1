param([string]$BaseUrl = 'http://localhost:8080')

$ErrorActionPreference = 'Stop'
if (!$env:FOODMED_TEST_ADMIN_EMAIL -or !$env:FOODMED_TEST_ADMIN_PASSWORD) {
    throw 'Set FOODMED_TEST_ADMIN_EMAIL and FOODMED_TEST_ADMIN_PASSWORD for a development admin account.'
}
. "$PSScriptRoot/smoke-test-phase3.ps1" -BaseUrl $BaseUrl

$scans = '/api/user/scans'
$admin = '/api/admin'
$ocrScanId = $result.scanId
if (!$ocrScanId) { throw 'The reviewed OCR analysis did not return a scan ID.' }
$null = Check-Request GET $scans 401
$null = Check-Request GET "$scans`?page=-1" 400 $null $sessionA.token
$ocrDetail = Check-Request GET "$scans/$ocrScanId" 200 $null $sessionA.token
if ($ocrDetail.source -ne 'OCR' -or !$ocrDetail.scannedAt -or $ocrDetail.ingredients -ne $corrected -or
        ($ocrDetail.matches.allergy -join ',') -ne 'Milk,Wheat') {
    throw 'OCR history must retain its reviewed text, matches, date, and source.'
}

$listing = Check-Request GET "$scans`?page=0&size=1" 200 $null $sessionA.token
if ($listing.items.Count -ne 1 -or $listing.items[0].id -ne $ocrScanId -or $listing.totalPages -lt 2) {
    throw 'The first history page must show the newest scan.'
}
$other = Check-Request GET $scans 200 $null $sessionB.token
if ($other.items.id -contains $ocrScanId) { throw 'History leaked a scan owned by a different user.' }
$null = Check-Request GET "$scans/$ocrScanId" 404 $null $sessionB.token
$null = Check-Request DELETE "$scans/$ocrScanId" 404 $null $sessionB.token

$unable = Check-Analysis '' 'UNABLE_TO_DETERMINE' $sessionA.token
if ($unable.scanId) { throw 'An invalid analysis was saved.' }
$null = Check-Request POST $analysis 400 @{ ingredients = 'Sugar'; source = 'BAD' } $sessionA.token

$null = Check-Request GET "$admin/overview" 401
$null = Check-Request GET "$admin/overview" 403 $null $sessionA.token
$null = Check-Request GET "$admin/users" 403 $null $sessionA.token
$null = Check-Request GET "$admin/terms" 403 $null $sessionA.token
$payload = @{ term = 'test sample'; allergyId = $catalogByName['Milk'] }
$null = Check-Request POST "$admin/terms" 403 $payload $sessionA.token
$null = Check-Request PUT "$admin/terms/1" 403 $payload $sessionA.token
$null = Check-Request DELETE "$admin/terms/1" 403 $null $sessionA.token

$sessionAdmin = Check-Request POST '/api/auth/login' 200 @{
    email = $env:FOODMED_TEST_ADMIN_EMAIL
    password = $env:FOODMED_TEST_ADMIN_PASSWORD
}
if ($sessionAdmin.user.role -ne 'ADMIN') { throw 'The test account does not have the ADMIN role.' }
$overview = Check-Request GET "$admin/overview" 200 $null $sessionAdmin.token
if ($overview.totalUsers -lt 3 -or $overview.totalScans -lt 1) { throw 'Missing admin counts.' }
$users = Check-Request GET "$admin/users`?size=3&page=0" 200 $null $sessionAdmin.token
if ($users.items.Count -ne 3 -or $users.items[0].PSObject.Properties.Name -contains 'password' -or
        $users.items[0].PSObject.Properties.Name -contains 'email') {
    throw 'Unexpected registered user response.'
}
$termsList = Check-Request GET "$admin/terms`?size=2" 200 $null $sessionAdmin.token
if ($termsList.items.Count -ne 2 -or !$termsList.items[0].allergy) { throw 'Missing admin term mappings.' }

$term = $null
try {
    $unique = 'Aardvark demo ' + [Guid]::NewGuid().ToString('N')
    $term = Check-Request POST "$admin/terms" 201 @{
        term = $unique; allergyId = $catalogByName['Milk']
    } $sessionAdmin.token
    $null = Check-Request POST "$admin/terms" 409 @{
        term = $unique.ToUpperInvariant().Replace(' DEMO ', '   DEMO  '); allergyId = $catalogByName['Wheat']
    } $sessionAdmin.token
    $null = Check-Request POST "$admin/terms" 400 @{
        term = 'one,two'; allergyId = $catalogByName['Milk']
    } $sessionAdmin.token
    $null = Check-Request POST "$admin/terms" 404 @{
        term = $unique; allergyId = 999999999
    } $sessionAdmin.token
    $updated = Check-Request PUT "$admin/terms/$($term.id)" 200 @{
        term = "$unique edited"; allergyId = $catalogByName['Wheat']
    } $sessionAdmin.token
    if ($updated.allergy -ne 'Wheat' -or $updated.term -ne "$unique edited") { throw 'Ingredient term update failed.' }

    $null = Check-Request POST "$profile/$($catalogByName['Wheat'])" 201 $null $sessionA.token
    $manual = Check-Analysis "$unique edited, Salt" 'POTENTIAL_MATCH' $sessionA.token
    if (!$manual.scanId) { throw 'Manual analysis was not saved.' }
    $null = Check-Request DELETE "$admin/terms/$($term.id)" 204 $null $sessionAdmin.token
    $term = $null
    $null = Check-Analysis "$unique edited, Salt" 'NO_MATCH_DETECTED' $sessionA.token
    $detail = Check-Request GET "$scans/$($manual.scanId)" 200 $null $sessionA.token
    if ($detail.source -ne 'MANUAL' -or $detail.matches[0].matchedTerms[0] -ne "$unique edited") {
        throw 'Deleting a dictionary term changed a stored scan result.'
    }
    $null = Check-Request DELETE "$scans/$($manual.scanId)" 204 $null $sessionA.token
    $null = Check-Request GET "$scans/$($manual.scanId)" 404 $null $sessionA.token
    $null = Check-Request DELETE "$scans/$($manual.scanId)" 404 $null $sessionA.token
    $null = Check-Request DELETE "$profile/$($catalogByName['Wheat'])" 204 $null $sessionA.token
} finally {
    if ($term) { $null = Check-Request DELETE "$admin/terms/$($term.id)" 204 $null $sessionAdmin.token }
}
$null = Check-Request DELETE "$scans/$ocrScanId" 204 $null $sessionA.token
$null = Check-Request GET "$scans/$ocrScanId" 404 $null $sessionA.token
Write-Host 'FoodMed Phase 4 API smoke test passed.'
