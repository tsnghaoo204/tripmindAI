Copy-Item 'D:\WT\tripmindAI\thesis-output\report\final-report.docx' 'D:\WT\tripmindAI\thesis-output\report\final-report-test.docx' -Force
$word = New-Object -ComObject Word.Application
$word.Visible = $false
try {
    $doc = $word.Documents.Open('D:\WT\tripmindAI\thesis-output\report\final-report-test.docx')
    $pages = $doc.ComputeStatistics(2)
    Write-Host "EXACT_PAGE_COUNT: $pages"
    $doc.Close([ref]$false)
} catch {
    Write-Host "Error: $_"
} finally {
    $word.Quit()
    [System.Runtime.InteropServices.Marshal]::ReleaseComObject($word) | Out-Null
    Stop-Process -Name WINWORD -Force -ErrorAction SilentlyContinue
    Remove-Item 'D:\WT\tripmindAI\thesis-output\report\final-report-test.docx' -Force -ErrorAction SilentlyContinue
}
