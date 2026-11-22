Copy-Item 'D:\WT\tripmindAI\thesis-output\report\final-report.docx' 'D:\WT\tripmindAI\thesis-output\report\final-report-test.docx' -Force
$word = New-Object -ComObject Word.Application
$word.Visible = $false
try {
    $doc = $word.Documents.Open('D:\WT\tripmindAI\thesis-output\report\final-report-test.docx')
    Write-Host "Total pages: " + $doc.ComputeStatistics(2)
    foreach ($p in $doc.Paragraphs) {
        $styleName = $p.Style.NameLocal
        if ($styleName -like "*Heading 1*" -or $styleName -like "*Tiêu đề 1*") {
            $page = $p.Range.Information(1)
            $text = $p.Range.Text.Trim()
            Write-Host "$text -> Page $page"
        }
    }
    $doc.Close([ref]$false)
} finally {
    $word.Quit()
    [System.Runtime.InteropServices.Marshal]::ReleaseComObject($word) | Out-Null
    Stop-Process -Name WINWORD -Force -ErrorAction SilentlyContinue
    Remove-Item 'D:\WT\tripmindAI\thesis-output\report\final-report-test.docx' -Force -ErrorAction SilentlyContinue
}
