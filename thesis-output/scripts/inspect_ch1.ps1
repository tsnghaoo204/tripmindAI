$src = "d:\WT\tripmindAI\thesis-output\report\final-report.docx"
$dst = "d:\WT\tripmindAI\thesis-output\report\final-report-ch1.docx"
Copy-Item -Path $src -Destination $dst -Force
$word = New-Object -ComObject Word.Application
$word.Visible = $false
try {
    $doc = $word.Documents.Open($dst, $false, $true)
    $sec4 = $doc.Sections.Item(4)
    foreach ($p in $sec4.Range.Paragraphs) {
        $pg = $p.Range.Information(1)
        if ($pg -ge 3 -and $pg -le 6) {
            $t = $p.Range.Text.Trim()
            if ($t.Length -gt 0) {
                Write-Output "Pg $pg : $($t.Substring(0, [Math]::Min(50, $t.Length)))"
            }
        }
    }
    $doc.Close($false)
} finally {
    $word.Quit()
    [System.Runtime.InteropServices.Marshal]::ReleaseComObject($word) | Out-Null
    Remove-Item -Path $dst -Force -ErrorAction SilentlyContinue
}
