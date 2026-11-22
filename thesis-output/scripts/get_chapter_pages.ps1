$word = New-Object -ComObject Word.Application
$word.Visible = $false
try {
    $doc = $word.Documents.Open('D:\WT\tripmindAI\thesis-output\report\final-report.docx')
    Write-Host ("Total pages: " + $doc.ComputeStatistics(2))
    foreach ($p in $doc.Paragraphs) {
        $styleName = $p.Style.NameLocal
        if ($styleName -like "*Heading 1*" -or $styleName -like "*Tiêu đề 1*") {
            $page = $p.Range.Information(1)
            $text = $p.Range.Text.Trim()
            Write-Host ("$text -> Page $page")
        }
    }
    $doc.Close([ref]$false)
} finally {
    $word.Quit()
    [System.Runtime.InteropServices.Marshal]::ReleaseComObject($word) | Out-Null
    [System.GC]::Collect()
    [System.GC]::WaitForPendingFinalizers()
    Get-Process WINWORD -ErrorAction SilentlyContinue | Stop-Process -Force
}
