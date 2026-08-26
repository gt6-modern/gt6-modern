# SPDX-License-Identifier: AGPL-3.0-or-later
# Canonical JSON serializer shared by PowerShell 5.1 and PowerShell 7+.
# Supported values are deliberately narrow: null, Boolean, integral numeric
# primitives, String, IDictionary/PSCustomObject objects and IEnumerable arrays.

function Add-Gt6CanonicalJsonIndent {
  param(
    [System.Text.StringBuilder]$Builder,
    [int]$Depth
  )
  [void]$Builder.Append(('  ' * $Depth))
}

function Add-Gt6CanonicalJsonString {
  param(
    [System.Text.StringBuilder]$Builder,
    [string]$Value
  )
  [void]$Builder.Append('"')
  foreach ($character in $Value.ToCharArray()) {
    $code = [int]$character
    $escape = $null
    switch ($code) {
      8  { $escape = '\b' }
      9  { $escape = '\t' }
      10 { $escape = '\n' }
      12 { $escape = '\f' }
      13 { $escape = '\r' }
      34 { $escape = '\"' }
      92 { $escape = '\\' }
    }
    if ($null -ne $escape) {
      [void]$Builder.Append($escape)
      continue
    }
    if ($code -lt 0x20 -or $code -gt 0x7e) {
      [void]$Builder.Append(('\u{0:x4}' -f $code))
    } else {
      [void]$Builder.Append($character)
    }
  }
  [void]$Builder.Append('"')
}

function Add-Gt6CanonicalJsonObject {
  param(
    [System.Text.StringBuilder]$Builder,
    $Value,
    [int]$Depth
  )
  $values = [System.Collections.Generic.Dictionary[string, object]]::new(
    [StringComparer]::Ordinal
  )
  if ($Value -is [System.Collections.IDictionary]) {
    foreach ($key in $Value.Keys) {
      if ($key -isnot [string]) {
        throw ('Canonical JSON object key must be String, found ' + $key.GetType().FullName)
      }
      $values.Add($key, $Value[$key])
    }
  } elseif ($Value -is [pscustomobject]) {
    foreach ($property in $Value.PSObject.Properties) {
      if ($property.MemberType -notin @('NoteProperty', 'Property')) { continue }
      $values.Add($property.Name, $property.Value)
    }
  } else {
    throw ('Canonical JSON object type is unsupported: ' + $Value.GetType().FullName)
  }

  [string[]]$keys = @($values.Keys | ForEach-Object { [string]$_ })
  [Array]::Sort($keys, [StringComparer]::Ordinal)
  [void]$Builder.Append('{')
  if ($keys.Count -gt 0) {
    [void]$Builder.Append("`n")
    for ($index = 0; $index -lt $keys.Count; $index++) {
      Add-Gt6CanonicalJsonIndent $Builder ($Depth + 1)
      Add-Gt6CanonicalJsonString $Builder $keys[$index]
      [void]$Builder.Append(': ')
      Add-Gt6CanonicalJsonValue $Builder $values[$keys[$index]] ($Depth + 1)
      if ($index -lt $keys.Count - 1) { [void]$Builder.Append(',') }
      [void]$Builder.Append("`n")
    }
    Add-Gt6CanonicalJsonIndent $Builder $Depth
  }
  [void]$Builder.Append('}')
}

function Add-Gt6CanonicalJsonArray {
  param(
    [System.Text.StringBuilder]$Builder,
    [System.Collections.IEnumerable]$Value,
    [int]$Depth
  )
  $items = @($Value)
  [void]$Builder.Append('[')
  if ($items.Count -gt 0) {
    [void]$Builder.Append("`n")
    for ($index = 0; $index -lt $items.Count; $index++) {
      Add-Gt6CanonicalJsonIndent $Builder ($Depth + 1)
      Add-Gt6CanonicalJsonValue $Builder $items[$index] ($Depth + 1)
      if ($index -lt $items.Count - 1) { [void]$Builder.Append(',') }
      [void]$Builder.Append("`n")
    }
    Add-Gt6CanonicalJsonIndent $Builder $Depth
  }
  [void]$Builder.Append(']')
}

function Add-Gt6CanonicalJsonValue {
  param(
    [System.Text.StringBuilder]$Builder,
    $Value,
    [int]$Depth
  )
  if ($null -eq $Value) {
    [void]$Builder.Append('null')
    return
  }
  if ($Value -is [bool]) {
    [void]$Builder.Append($(if ($Value) { 'true' } else { 'false' }))
    return
  }
  if ($Value -is [string]) {
    Add-Gt6CanonicalJsonString $Builder $Value
    return
  }
  if ($Value -is [byte] -or $Value -is [sbyte] -or
      $Value -is [int16] -or $Value -is [uint16] -or
      $Value -is [int32] -or $Value -is [uint32] -or
      $Value -is [int64] -or $Value -is [uint64]) {
    [void]$Builder.Append($Value.ToString([Globalization.CultureInfo]::InvariantCulture))
    return
  }
  if ($Value -is [single] -or $Value -is [double] -or $Value -is [decimal]) {
    throw ('Canonical JSON forbids floating-point values: ' + $Value.GetType().FullName)
  }
  if ($Value -is [System.Collections.IDictionary] -or $Value -is [pscustomobject]) {
    Add-Gt6CanonicalJsonObject $Builder $Value $Depth
    return
  }
  if ($Value -is [System.Collections.IEnumerable]) {
    Add-Gt6CanonicalJsonArray $Builder $Value $Depth
    return
  }
  throw ('Canonical JSON type is unsupported: ' + $Value.GetType().FullName)
}

function ConvertTo-Gt6CanonicalJson {
  param($Value)
  $builder = [System.Text.StringBuilder]::new()
  Add-Gt6CanonicalJsonValue $builder $Value 0
  return $builder.ToString()
}

function Write-Gt6CanonicalJsonFile {
  param(
    $Value,
    [string]$Path
  )
  $json = ConvertTo-Gt6CanonicalJson $Value
  [System.IO.File]::WriteAllText(
    $Path,
    $json + "`n",
    [System.Text.UTF8Encoding]::new($false)
  )
}
