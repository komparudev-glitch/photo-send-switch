# Shows one received photo and replaces it when a new one arrives. Runs only while the window is open.
# 受け取った写真を1枚表示し，新しい写真が届いたら入れ替える．起動している間だけ動く．
param([string]$Folder)

Add-Type -AssemblyName System.Windows.Forms, System.Drawing

$ja = (Get-UICulture).TwoLetterISOLanguageName -eq 'ja'
$title = if ($ja) { '届いた写真' } else { 'Received photos' }
$prompt = if ($ja) { '写真を受け取るフォルダを選んでください' } else { 'Choose the folder that receives the photos' }

# 初回にフォルダを選び，次回からは同じフォルダを使う
$setting = Join-Path $PSScriptRoot 'folder.txt'
if (-not $Folder -and (Test-Path -LiteralPath $setting)) {
    $Folder = (Get-Content -LiteralPath $setting -Encoding UTF8 -TotalCount 1)
}
if (-not $Folder -or -not (Test-Path -LiteralPath $Folder)) {
    $dialog = New-Object System.Windows.Forms.FolderBrowserDialog
    $dialog.Description = $prompt
    if ($dialog.ShowDialog() -ne 'OK') { return }
    $Folder = $dialog.SelectedPath
    Set-Content -LiteralPath $setting -Value $Folder -Encoding UTF8
}

# 同期後も更新日時は撮影時のままなので，更新日時順が撮影順になる
function Get-PhotoFiles {
    Get-ChildItem -LiteralPath $Folder -File |
        Where-Object { $_.Extension -match '^\.(jpe?g|png)$' -and $_.Name -notmatch '^(\.|~)' } |
        Sort-Object LastWriteTime, Name
}

$form = New-Object System.Windows.Forms.Form
$form.Text = $title
$form.Size = New-Object System.Drawing.Size(900, 700)
$form.StartPosition = 'CenterScreen'
$form.BackColor = [System.Drawing.Color]::Black
$form.TopMost = $true

$box = New-Object System.Windows.Forms.PictureBox
$box.Dock = 'Fill'
$box.SizeMode = 'Zoom'
$form.Controls.Add($box)

function Show-Photo($file) {
    try {
        # ファイルをつかんだままにしないよう，メモリに読み込む
        $stream = New-Object System.IO.MemoryStream(, [System.IO.File]::ReadAllBytes($file.FullName))
        $image = [System.Drawing.Image]::FromStream($stream)
    } catch {
        return $false
    }

    # 縦向きの写真を正しい向きにする(EXIF の Orientation)
    if ($image.PropertyIdList -contains 274) {
        $rotate = switch ($image.GetPropertyItem(274).Value[0]) {
            3 { 'Rotate180FlipNone' }
            6 { 'Rotate90FlipNone' }
            8 { 'Rotate270FlipNone' }
        }
        if ($rotate) { $image.RotateFlip($rotate) }
    }

    $old = $box.Image
    $box.Image = $image
    if ($old) { $old.Dispose() }
    $form.Text = "$title - $($file.Name)"
    return $true
}

$seen = @{}

# 起動時は，いちばん新しい1枚を表示する
$existing = @(Get-PhotoFiles)
foreach ($file in $existing) { $seen[$file.Name] = $true }
if ($existing.Count -gt 0) { Show-Photo $existing[-1] | Out-Null }

$timer = New-Object System.Windows.Forms.Timer
$timer.Interval = 1000
$timer.Add_Tick({
    $new = @(Get-PhotoFiles | Where-Object { -not $seen.ContainsKey($_.Name) })
    # 読めなかったファイルは記録せず，次の回にもう一度試す
    if ($new.Count -gt 0 -and (Show-Photo $new[-1])) {
        foreach ($file in $new) { $seen[$file.Name] = $true }
    }
})
$timer.Start()

[System.Windows.Forms.Application]::Run($form)
$timer.Stop()
