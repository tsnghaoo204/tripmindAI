$src = "d:\WT\tripmindAI\thesis-output\report\final-report.docx"
$dst = "d:\WT\tripmindAI\thesis-output\report\final-report-s3.docx"
Copy-Item -Path $src -Destination $dst -Force
$word = New-Object -ComObject Word.Application
$word.Visible = $false
try {
    $doc = $word.Documents.Open($dst, $false, $true)
    $sec3 = $doc.Sections.Item(3)
    foreach ($p in $sec3.Range.Paragraphs) {
        $pg = $p.Range.Information(1)
        if ($pg -ge 9) {
            $t = $p.Range.Text.Trim()
            if ($t.Length -gt 0) {
                Write-Output "Pg $pg : $($t.Substring(0, [Math]::Min(60, $t.Length)))"
            }
        }
    }
    $doc.Close($false)
} finally {
    $word.Quit()
    [System.Runtime.InteropServices.Marshal]::ReleaseComObject($word) | Out-Null
    Remove-Item -Path $dst -Force -ErrorAction SilentlyContinue
}
