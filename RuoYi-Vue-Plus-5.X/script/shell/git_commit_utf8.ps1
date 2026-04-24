param(
    [Parameter(Mandatory = $true)]
    [string]$Title,
    [Parameter(Mandatory = $false)]
    [string]$Body = "",
    [Parameter(Mandatory = $false)]
    [string]$Branch = "master",
    [Parameter(Mandatory = $false)]
    [switch]$NoPush
)

$ErrorActionPreference = "Stop"

function Assert-GitRepo {
    $inside = git rev-parse --is-inside-work-tree 2>$null
    if (-not $inside -or $inside.Trim() -ne "true") {
        throw "Not a git repository. Please cd to repo root first."
    }
}

function Ensure-Utf8Console {
    chcp 65001 > $null
    [Console]::InputEncoding = New-Object System.Text.UTF8Encoding($false)
    [Console]::OutputEncoding = New-Object System.Text.UTF8Encoding($false)
}

function Build-CommitMessageFile([string]$commitTitle, [string]$commitBody) {
    $tmp = [System.IO.Path]::GetTempFileName()
    Remove-Item $tmp -ErrorAction SilentlyContinue
    $tmpMsg = "$($tmp).msg.txt"

    $text = $commitTitle
    if (-not [string]::IsNullOrWhiteSpace($commitBody)) {
        $text = "$commitTitle`n`n$commitBody"
    }

    [System.IO.File]::WriteAllText(
        $tmpMsg,
        $text,
        (New-Object System.Text.UTF8Encoding($false))
    )
    return $tmpMsg
}

Ensure-Utf8Console
Assert-GitRepo

$status = git status --short
if ([string]::IsNullOrWhiteSpace($status)) {
    throw "No changes to commit."
}

$msgFile = Build-CommitMessageFile -commitTitle $Title -commitBody $Body

try {
    git add -A
    git commit -F $msgFile
    if (-not $NoPush) {
        git push origin $Branch
    }
    git log -1 --oneline
}
finally {
    Remove-Item $msgFile -ErrorAction SilentlyContinue
}
