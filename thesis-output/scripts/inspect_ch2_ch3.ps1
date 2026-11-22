$src = "d:\WT\tripmindAI\thesis-output\report\final-report.docx"
$dst = "d:\WT\tripmindAI\thesis-output\report\final-report-ch2.docx"
Copy-Item -Path $src -Destination $dst -Force
$word = New-Object -ComObject Word.Application
$word.Visible = $false
try {
    $doc = $word.Documents.Open($dst, $false, $true)
    $sec4 = $doc.Sections.Item(4)
    foreach ($p in $sec4.Range.Paragraphs) {
        if ($p.OutlineLevel -le 3 -and $p.Range.Text.Trim().Length -gt 0) {
            $pg = $p.Range.Information(1)
            $txt = $p.Range.Text.Trim()
            if ($pg -ge 7 -and $pg -le 25) {
                Write-Output "Pg $pg | Lvl $($p.OutlineLevel) | $txt"
            }
        }
    }
    $doc.Close($false)
} finally {
    $word.Quit()
    [System.Runtime.InteropServices.Marshal]::ReleaseComObject($word) | Out-Null
    Remove-Item -Path $dst -Force -ErrorAction SilentlyContinue
}
