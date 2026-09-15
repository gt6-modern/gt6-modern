param([string]$Command)
$client = New-Object System.Net.Sockets.TcpClient("127.0.0.1", 25596)
$stream = $client.GetStream()
function Send-Packet($id, $type, $payload) {
  $body = [System.Text.Encoding]::ASCII.GetBytes($payload)
  $len = 4 + 4 + $body.Length + 2
  $buf = [byte[]]::new(4 + $len)
  [BitConverter]::GetBytes([int]$len).CopyTo($buf, 0)
  [BitConverter]::GetBytes([int]$id).CopyTo($buf, 4)
  [BitConverter]::GetBytes([int]$type).CopyTo($buf, 8)
  $body.CopyTo($buf, 12)
  $buf[$buf.Length-2] = 0; $buf[$buf.Length-1] = 0
  $stream.Write($buf, 0, $buf.Length); $stream.Flush()
}
function Read-Packet {
  $lb = [byte[]]::new(4); $stream.Read($lb, 0, 4) | Out-Null
  $len = [BitConverter]::ToInt32($lb, 0)
  $data = [byte[]]::new($len); $read = 0
  while ($read -lt $len) { $read += $stream.Read($data, $read, $len - $read) }
  [System.Text.Encoding]::UTF8.GetString($data, 8, [Math]::Max(0, $len - 10))
}
Send-Packet 1 3 "gt6-visual-qa-local-only"
$auth = Read-Packet
if ($auth -notmatch '^-' -and $false) { }
if ([BitConverter]::ToInt32((,$auth[0] + $auth[1] + $auth[2] + $auth[3]), 0) -eq -1) { Write-Output "AUTH_FAILED"; $client.Close(); exit 1 }
Send-Packet 2 2 $Command
Start-Sleep -Milliseconds 600
$r1 = Read-Packet
while ($stream.DataAvailable) { $r1 = Read-Packet }
Write-Output $r1
$client.Close()
