$src = "d:\WT\tripmindAI\thesis-output\report\final-report.docx"
$dst = "d:\WT\tripmindAI\thesis-output\report\final-report-inspect.docx"
Copy-Item -Path $src -Destination $dst -Force

$word = New-Object -ComObject Word.Application
$word.Visible = $false
$word.DisplayAlerts = 0
try {
    $doc = $word.Documents.Open($dst, $false, $true)
    foreach ($p in $doc.Paragraphs) {
        if ($p.OutlineLevel -le 2 -and $p.Range.Text.Trim().Length -gt 0) {
            $page = $p.Range.Information(1)
            $sec = $p.Range.Information(2)
            $txt = $p.Range.Text.Trim()
            Write-Output "Sec: $sec | Pg: $page | Lvl: $($p.OutlineLevel) | $txt"
        }
    }
    $doc.Close($false)
} finally {
    $word.Quit()
    [System.Runtime.InteropServices.Marshal]::ReleaseComObject($word) | Out-Null
    Remove-Item -Path $dst -Force -ErrorAction SilentlyContinue
}
