param([string]$BaseUrl = 'http://localhost:8080')

$ErrorActionPreference = 'Stop'
$BaseUrl = $BaseUrl.TrimEnd('/')

function Check-Request($Method, $Path, $Expected, $Body = $null, $Token = $null) {
    $request = @{
        Method = $Method
        Uri = "$BaseUrl$Path"
        SkipHttpErrorCheck = $true
        TimeoutSec = 10
    }
    if ($null -ne $Body) {
        $request.ContentType = 'application/json'
        $request.Body = $Body | ConvertTo-Json -Compress
    }
    if ($Token) { $request.Headers = @{ Authorization = "Bearer $Token" } }

    $response = Invoke-WebRequest @request
    if ([int]$response.StatusCode -ne $Expected) {
        throw "$Method $Path expected $Expected but received $($response.StatusCode)."
    }
    Write-Host "PASS $Method $Path $Expected"
    if ($response.Content -and $response.Headers['Content-Type'] -match 'application/json') {
        return (ConvertFrom-Json -InputObject $response.Content -NoEnumerate)
    }
}

$run = [Guid]::NewGuid().ToString('N')
$first = @{ name = 'Smoke Test A'; email = "a-$run@example.com"; password = "Test-$run" }
$second = @{ name = 'Smoke Test B'; email = "b-$run@example.com"; password = "Test-$run" }
$profile = '/api/user/allergies'

$invalid = Check-Request POST '/api/auth/register' 400 @{ name = ''; email = 'invalid'; password = 'short' }
if (@($invalid.fields.PSObject.Properties).Count -lt 3) { throw 'Expected validation messages for all three fields.' }

$createdA = Check-Request POST '/api/auth/register' 201 $first
$null = Check-Request POST '/api/auth/register' 409 @{
    name = $first.name; email = $first.email.ToUpperInvariant(); password = $first.password
}
$null = Check-Request POST '/api/auth/register' 201 $second
$null = Check-Request POST '/api/auth/login' 401 @{ email = $first.email; password = 'wrong-password' }
$sessionA = Check-Request POST '/api/auth/login' 200 @{ email = $first.email; password = $first.password }
$sessionB = Check-Request POST '/api/auth/login' 200 @{ email = $second.email; password = $second.password }
if (!$sessionA.token -or !$sessionB.token -or $createdA.id -ne $sessionA.user.id) { throw 'Invalid account or session response.' }
if ($createdA.PSObject.Properties.Name -contains 'password' -or $sessionA.user.PSObject.Properties.Name -contains 'password') {
    throw 'The API exposed a password field.'
}

$catalog = Check-Request GET '/api/allergies' 200
$expectedNames = 'Eggs', 'Fish', 'Milk', 'Peanuts', 'Shellfish', 'Soy', 'Tree Nuts', 'Wheat'
if (($catalog.name -join ',') -ne ($expectedNames -join ',')) { throw 'Unexpected allergen catalog.' }
$milk = ($catalog | Where-Object name -eq 'Milk').id
$selection = "$profile/$milk"
$null = Check-Request GET $profile 401
$null = Check-Request POST $selection 401
$null = Check-Request DELETE $selection 401
$null = Check-Request GET $profile 401 $null 'invalid-token'
$null = Check-Request POST "$profile/0" 400 $null $sessionA.token
$null = Check-Request POST "$profile/999999" 404 $null $sessionA.token
$null = Check-Request POST $selection 201 $null $sessionA.token
$null = Check-Request POST $selection 409 $null $sessionA.token
$null = Check-Request DELETE "${selection}?userId=$($createdA.id)" 404 $null $sessionB.token
$ownA = Check-Request GET $profile 200 $null $sessionA.token
$ownB = Check-Request GET $profile 200 $null $sessionB.token
if ($ownA.Count -ne 1 -or $ownA[0].id -ne $milk -or $ownB.Count -ne 0) { throw 'Profiles were not isolated.' }
$null = Check-Request DELETE $selection 204 $null $sessionA.token
$remaining = Check-Request GET $profile 200 $null $sessionA.token
if ($remaining.Count -ne 0) { throw 'The selected allergen was not removed.' }

Write-Host 'FoodMed API smoke test passed.'
