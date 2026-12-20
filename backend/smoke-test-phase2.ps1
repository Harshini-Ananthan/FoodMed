param([string]$BaseUrl = 'http://localhost:8080')

$ErrorActionPreference = 'Stop'

# Reuse the Phase 1 checks and their two new test sessions.
. "$PSScriptRoot/smoke-test.ps1" -BaseUrl $BaseUrl

$analysis = '/api/ingredients/analyze'
$catalogByName = @{}
foreach ($item in $catalog) { $catalogByName[$item.name] = $item.id }
foreach ($name in 'Milk', 'Peanuts', 'Wheat') {
    $null = Check-Request POST "$profile/$($catalogByName[$name])" 201 $null $sessionA.token
}
$null = Check-Request POST "$profile/$($catalogByName['Soy'])" 201 $null $sessionB.token

function Check-Analysis($Ingredients, $Status, $Token, $ExtraFields = @{}) {
    $payload = @{ ingredients = $Ingredients } + $ExtraFields
    $result = Check-Request POST $analysis 200 $payload $Token
    if ($result.status -ne $Status -or !$result.warning) {
        throw "Expected analysis status $Status with a warning, received $($result.status)."
    }
    if ($Status -ne 'POTENTIAL_MATCH' -and $result.matches.Count -ne 0) {
        throw "Status $Status must have an empty matches list."
    }
    return $result
}

$null = Check-Request POST $analysis 401 @{ ingredients = 'Milk powder' }
$null = Check-Request POST $analysis 401 @{ ingredients = 'Milk powder' } 'invalid-token'
$inputText = "WHEAT   FLOUR; Groundnut,`n(milk powder), milk powder., Sugar"
$combined = Check-Analysis $inputText 'POTENTIAL_MATCH' $sessionA.token
if ($combined.ingredients -cne $inputText -or ($combined.matches.allergy -join ',') -ne 'Milk,Peanuts,Wheat') {
    throw 'Expected the original input and exactly three grouped allergens.'
}
$expected = @{ Milk = 'Milk powder'; Peanuts = 'Groundnut'; Wheat = 'Wheat flour' }
foreach ($match in $combined.matches) {
    if ($match.matchedTerms.Count -ne 1 -or $match.matchedTerms[0] -cne $expected[$match.allergy]) {
        throw "Unexpected or duplicate terms for $($match.allergy)."
    }
}

$milk = Check-Analysis 'Ingredients: Milk powder' 'POTENTIAL_MATCH' $sessionA.token
if ($milk.matches[0].allergy -ne 'Milk') { throw 'Milk powder must match Milk.' }
$formats = @{
    Commas = 'Sugar, Milk powder, Wheat flour, Peanut butter, Salt'
    Spaces = 'Sugar MILK   powder Wheat flour Peanut  butter Salt'
    Newlines = "Sugar`nMilk powder`r`nWheat flour`nPeanut butter`nSalt"
    Mixed = "Sugar; (Milk`tpowder). Wheat flour,`n'Peanut butter'  Salt"
}
foreach ($format in $formats.Keys) {
    $parsed = Check-Analysis $formats[$format] 'POTENTIAL_MATCH' $sessionA.token
    $matched = @($parsed.matches | ForEach-Object { $_.matchedTerms })
    if (($matched -join ',') -cne 'Milk powder,Peanut butter,Wheat flour') {
        throw "Incorrect ingredient matches for $format input."
    }
    Write-Host "PASS ingredient format $format"
}
$null = Check-Analysis 'Coconut milk cocoa butter buckwheat peanut brittle milk-free' 'NO_MATCH_DETECTED' $sessionA.token
$null = Check-Request DELETE "$profile/$($catalogByName['Peanuts'])" 204 $null $sessionA.token
$null = Check-Analysis 'Sugar peanut butter salt' 'NO_MATCH_DETECTED' $sessionA.token
$null = Check-Request POST "$profile/$($catalogByName['Peanuts'])" 201 $null $sessionA.token
$null = Check-Analysis 'Sugar, Salt, Vegetable oil, Soy' 'NO_MATCH_DETECTED' $sessionA.token
$null = Check-Analysis 'Coconut milk; cocoa butter; buckwheat; peanut brittle; milk-free' 'NO_MATCH_DETECTED' $sessionA.token
$null = Check-Analysis 'Milk powder, Groundnut, Wheat flour' 'NO_MATCH_DETECTED' $sessionB.token @{ userId = $createdA.id }
$soy = Check-Analysis 'Compound ingredient (soy protein, salt)' 'POTENTIAL_MATCH' $sessionB.token
if ($soy.matches.Count -ne 1 -or $soy.matches[0].matchedTerms[0] -ne 'Soy protein') { throw 'Expected only Soy protein.' }
$null = Check-Analysis '' 'UNABLE_TO_DETERMINE' $sessionA.token
$null = Check-Analysis ' ; , !! 123' 'UNABLE_TO_DETERMINE' $sessionA.token
$null = Check-Analysis 123 'UNABLE_TO_DETERMINE' $sessionA.token
$null = Check-Analysis ('x' * 5001) 'UNABLE_TO_DETERMINE' $sessionA.token

foreach ($name in 'Milk', 'Peanuts', 'Wheat') {
    $null = Check-Request DELETE "$profile/$($catalogByName[$name])" 204 $null $sessionA.token
}
$null = Check-Request DELETE "$profile/$($catalogByName['Soy'])" 204 $null $sessionB.token
Write-Host 'FoodMed Phase 2 API smoke test passed.'
