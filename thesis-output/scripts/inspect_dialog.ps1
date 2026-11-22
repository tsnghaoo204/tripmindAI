$word = New-Object -ComObject Word.Application
$word.Visible = $true
Start-Sleep -Seconds 1
Write-Host "Opening document in visible Word..."
try {
    $doc = $word.Documents.Open('D:\WT\tripmindAI\thesis-output\report\final-report.docx', $false, $true)
    Write-Host "Opened! Pages:" $doc.ComputeStatistics(2)
    $doc.Close([ref]$false)
} catch {
    Write-Host "Error: $_"
} finally {
    $word.Quit()
    Stop-Process -Name WINWORD -Force -ErrorAction SilentlyContinue
}
