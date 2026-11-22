$id = [Guid]::NewGuid().ToString().Substring(0,8)
$src = "d:\WT\tripmindAI\thesis-output\report\final-report.docx"
$dst = "d:\WT\tripmindAI\thesis-output\report\final-report-$id.docx"
Copy-Item -Path $src -Destination $dst -Force
$word = New-Object -ComObject Word.Application
$word.Visible = $false
try {
    $doc = $word.Documents.Open($dst, $false, $true)
    $sec4 = $doc.Sections.Item(4)
    $pgText = @{}
    foreach ($p in $sec4.Range.Paragraphs) {
        $pg = $p.Range.Information(1)
        $t = $p.Range.Text.Trim()
        if ($t.Length -gt 0) {
            if (-not $pgText.ContainsKey($pg)) {
                $pgText[$pg] = @()
            }
            $pgText[$pg] += $t.Substring(0, [Math]::Min(50, $t.Length))
        }
    }
    foreach ($pg in ($pgText.Keys | Sort-Object)) {
        $items = $pgText[$pg]
        $cnt = $items.Count
        $first = $items[0]
        $last = $items[-1]
        Write-Output "Page $pg : $cnt paras | First: $first | Last: $last"
    }
    $doc.Close($false)
} finally {
    $word.Quit()
    [System.Runtime.InteropServices.Marshal]::ReleaseComObject($word) | Out-Null
    Remove-Item -Path $dst -Force -ErrorAction SilentlyContinue
}
