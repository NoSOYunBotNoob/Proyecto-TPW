$ErrorActionPreference='Stop'
$taskDocx='C:\Consultas Postman\Guia_general_EventoITCH.docx'
$taskOut=Join-Path $PSScriptRoot 'render'
New-Item -ItemType Directory -Path $taskOut -Force | Out-Null
$taskWord=$null;$taskDoc=$null;$taskOwn=$false
try{
 $taskWord=New-Object -ComObject Word.Application
 if($taskWord.Documents.Count -ne 0){throw 'La instancia automatizada no esta vacia; se preservan los documentos existentes'}
 $taskOwn=$true
 $taskWord.Visible=$false
 $taskWord.DisplayAlerts=0
 $taskWord.AutomationSecurity=3
 $taskWord.Options.SaveNormalPrompt=$false
 $taskDoc=$taskWord.Documents.Open($taskDocx,$false,$false)
 foreach($taskStyleId in @(-20,-21,-22,-23,-24,-25,-26,-27,-28)){
  try{$taskStyle=$taskDoc.Styles.Item($taskStyleId);$taskStyle.Font.Name='Arial';$taskStyle.Font.Size=10;$taskStyle.Font.Color=0;$taskStyle.Font.Bold=0;$taskStyle.ParagraphFormat.SpaceAfter=3}catch{}
 }
 $null=$taskDoc.Fields.Update()
 $taskDoc.Repaginate()
 foreach($taskToc in $taskDoc.TablesOfContents){$taskToc.Update()}
 $taskDoc.Repaginate()
 $taskDoc.Save()
 $taskPdf=Join-Path $taskOut 'Guia_general_EventoITCH.pdf'
 $taskDoc.ExportAsFixedFormat($taskPdf,17)
 'Paginas Word: '+$taskDoc.ComputeStatistics(2)
 'PDF de revision: '+$taskPdf
}finally{
 if($taskDoc){$taskDoc.Close(0);[void][Runtime.InteropServices.Marshal]::FinalReleaseComObject($taskDoc)}
 if($taskWord -and $taskOwn){$taskWord.Quit();[void][Runtime.InteropServices.Marshal]::FinalReleaseComObject($taskWord)}
 [GC]::Collect();[GC]::WaitForPendingFinalizers()
}
