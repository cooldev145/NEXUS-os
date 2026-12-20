$ErrorActionPreference='Stop'
function Read-PhoneProperty($name) {
    $value = & adb -d shell getprop $name
    if ($LASTEXITCODE -ne 0) { throw 'Connect exactly one USB device with authorized ADB.' }
    return "$value".Trim()
}
$model=Read-PhoneProperty 'ro.product.model'
$device=Read-PhoneProperty 'ro.product.device'
$loader=Read-PhoneProperty 'ro.bootloader'
$os=Read-PhoneProperty 'ro.build.version.release'
Write-Output "Model $model | Device $device | Android $os | Bootloader $loader"
if ($model -notin @('SM-A536B','SM-A536B/DS') -or $device -ne 'a53x' -or $loader -ne 'A536BXXSHFYI1' -or $os -ne '15') {
    throw 'Mismatch with the reference stock configuration. Stop and review the exact model and current LineageOS instructions.'
}
Write-Output 'Reference values match. This does not verify stock firmware, unlock eligibility or installation safety.'
