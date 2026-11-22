$word = New-Object -ComObject Word.Application
$word.Visible = $false
try {
    $doc = $word.Documents.Open('D:\WT\tripmindAI\thesis-output\report\final-report.docx')
    $pages = $doc.ComputeStatistics(2)
    Write-Host "EXACT_PAGE_COUNT: $pages"
    $doc.Close([ref]$false)
} finally {
    $word.Quit()
    [System.Runtime.InteropServices.Marshal]::ReleaseComObject($word) | Out-Null
    [System.GC]::Collect()
    [System.GC]::WaitForPendingFinalizers()
    Get-Process WINWORD -ErrorAction SilentlyContinue | Stop-Process -Force
}
