$src = "d:\WT\tripmindAI\thesis-output\report\final-report.docx"
$dst = "d:\WT\tripmindAI\thesis-output\report\final-report-ch3.docx"
Copy-Item -Path $src -Destination $dst -Force
$word = New-Object -ComObject Word.Application
$word.Visible = $false
try {
    $doc = $word.Documents.Open($dst, $false, $true)
    $sec4 = $doc.Sections.Item(4)
    foreach ($p in $sec4.Range.Paragraphs) {
        $txt = $p.Range.Text.Trim()
        $pg = $p.Range.Information(1)
        if ($pg -ge 21 -and $pg -le 54) {
            if ($p.OutlineLevel -le 4 -and $txt.Length -gt 0) {
                Write-Output "Pg $pg | Lvl $($p.OutlineLevel) | $txt"
            } elseif ($txt.StartsWith("Hình 3.") -or $txt.StartsWith("Bảng 3.")) {
                Write-Output "Pg $pg | Item | $($txt.Substring(0, [Math]::Min(50, $txt.Length)))"
            }
        }
    }
    $doc.Close($false)
} finally {
    $word.Quit()
    [System.Runtime.InteropServices.Marshal]::ReleaseComObject($word) | Out-Null
    Remove-Item -Path $dst -Force -ErrorAction SilentlyContinue
}
