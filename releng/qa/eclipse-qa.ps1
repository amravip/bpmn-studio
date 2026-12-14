<#
.SYNOPSIS
  Visual QA helper for BPMN Studio (Windows): installs a local build into a throwaway Eclipse copy,
  launches it, and captures or drives its window. See releng/qa/README.md.

.DESCRIPTION
  shot, click and type work in the background: they never take focus, so you can keep working
  (even in a Remote Desktop window) while QA runs. Coordinates are pixels in the image that
  'shot' produces. Only 'keys' needs the window in the foreground.

.EXAMPLE
  $env:BPMN_QA_ECLIPSE = 'D:\eclipse-qa'
  .\releng\qa\eclipse-qa.ps1 -Action install -Eclipse D:\eclipse-qa
  .\releng\qa\eclipse-qa.ps1 -Action launch  -Eclipse D:\eclipse-qa -Workspace D:\qa-ws
  .\releng\qa\eclipse-qa.ps1 -Action launch  -Eclipse D:\eclipse-qa -Workspace D:\qa-ws -DebugPort 9333
                                             # canvas DevTools on http://127.0.0.1:9333/json
  .\releng\qa\eclipse-qa.ps1 -Action shot    -Out shots\properties.png
  .\releng\qa\eclipse-qa.ps1 -Action click   -X 703 -Y 512 [-Double]
  .\releng\qa\eclipse-qa.ps1 -Action type    -X 1470 -Y 280 -Text 'New name' -Enter
  .\releng\qa\eclipse-qa.ps1 -Action keys    -Keys '^s'     # SendKeys syntax; takes focus
  .\releng\qa\eclipse-qa.ps1 -Action close   [-Force]       # -Force discards unsaved edits
#>
param(
    [Parameter(Mandatory)][ValidateSet('install', 'launch', 'shot', 'click', 'type', 'savefile', 'keys', 'close')]
    [string]$Action,
    [string]$Eclipse,
    [string]$Repo,
    [string]$Workspace,
    [string[]]$Open = @(),
    [string]$Out,
    [int]$X,
    [int]$Y,
    [switch]$Double,
    [string]$Text,
    [switch]$Enter,
    [string]$Keys,
    [switch]$Force,
    [int]$DebugPort = 0
)
$ErrorActionPreference = 'Stop'

$features = 'com.bpmnstudio.feature.core.feature.group', 'com.bpmnstudio.feature.jbpm.feature.group',
            'com.bpmnstudio.feature.flowable.feature.group', 'com.bpmnstudio.feature.activiti.feature.group',
            'com.bpmnstudio.feature.sdk.feature.group'

Add-Type -AssemblyName System.Drawing, System.Windows.Forms
Add-Type @'
using System;
using System.Runtime.InteropServices;
public static class QaWin {
    [DllImport("user32.dll")] public static extern bool SetProcessDPIAware();
    [DllImport("user32.dll")] public static extern bool SetForegroundWindow(IntPtr h);
    [DllImport("user32.dll")] public static extern bool ShowWindow(IntPtr h, int cmd);
    [DllImport("user32.dll")] public static extern bool IsZoomed(IntPtr h);
    [DllImport("user32.dll")] public static extern void keybd_event(byte k, byte s, uint f, UIntPtr e);
    [DllImport("user32.dll")] public static extern IntPtr GetForegroundWindow();
    [DllImport("user32.dll")] public static extern bool PrintWindow(IntPtr h, IntPtr hdc, uint f);
    [StructLayout(LayoutKind.Sequential)] public struct RECT { public int L, T, R, B; }
    [StructLayout(LayoutKind.Sequential)] public struct POINT { public int X, Y; }
    [DllImport("user32.dll")] public static extern bool GetWindowRect(IntPtr h, out RECT r);
    [DllImport("user32.dll")] public static extern bool ScreenToClient(IntPtr h, ref POINT p);
    [DllImport("user32.dll")] public static extern IntPtr ChildWindowFromPointEx(IntPtr h, POINT p, uint f);
    [DllImport("user32.dll")] public static extern bool PostMessage(IntPtr h, uint m, IntPtr w, IntPtr l);
    [DllImport("user32.dll")] public static extern IntPtr SendMessage(IntPtr h, uint m, IntPtr w, IntPtr l);
    [DllImport("user32.dll", CharSet = CharSet.Unicode, EntryPoint = "SendMessageW")]
    public static extern IntPtr SendText(IntPtr h, uint m, IntPtr w, string l);
    [DllImport("user32.dll")] public static extern IntPtr GetDlgItem(IntPtr dlg, int id);
    [DllImport("user32.dll", CharSet = CharSet.Unicode, EntryPoint = "SendMessageW")]
    public static extern IntPtr GetText(IntPtr h, uint m, IntPtr w, System.Text.StringBuilder l);
    public delegate bool EnumProc(IntPtr h, IntPtr l);
    [DllImport("user32.dll")] public static extern bool EnumWindows(EnumProc f, IntPtr l);
    [DllImport("user32.dll")] public static extern uint GetWindowThreadProcessId(IntPtr h, out uint pid);
    [DllImport("user32.dll")] public static extern bool IsWindowVisible(IntPtr h);
    [DllImport("user32.dll", CharSet = CharSet.Unicode)] public static extern int GetClassName(IntPtr h, System.Text.StringBuilder s, int n);

    [DllImport("user32.dll")] public static extern bool EnumChildWindows(IntPtr p, EnumProc f, IntPtr l);
    [DllImport("user32.dll")] public static extern int GetDlgCtrlID(IntPtr h);

    /** First descendant with the given control id, or zero (modern file dialogs nest their controls). */
    public static IntPtr FindDescendant(IntPtr root, int id, string cls) {
        IntPtr found = IntPtr.Zero;
        EnumChildWindows(root, (h, l) => {
            var c = new System.Text.StringBuilder(64); GetClassName(h, c, 64);
            if (GetDlgCtrlID(h) == id && (cls == null || c.ToString() == cls)) { found = h; return false; }
            return true;
        }, IntPtr.Zero);
        return found;
    }

    /** First visible standard dialog (#32770) owned by the given process, or zero. */
    public static IntPtr FindDialog(uint pid) {
        IntPtr found = IntPtr.Zero;
        EnumWindows((h, l) => {
            uint p; GetWindowThreadProcessId(h, out p);
            if (p != pid || !IsWindowVisible(h)) return true;
            var c = new System.Text.StringBuilder(64); GetClassName(h, c, 64);
            if (c.ToString() == "#32770") { found = h; return false; }
            return true;
        }, IntPtr.Zero);
        return found;
    }

    /**
     * The workbench window of the process: the visible top-level window whose title ends with "Eclipse IDE" (or,
     * failing that, the largest titled one). Process.MainWindowHandle can name a tooltip or popup shell instead.
     */
    public static IntPtr FindWorkbench(uint pid) {
        IntPtr best = IntPtr.Zero; long bestArea = -1;
        EnumWindows((h, l) => {
            uint p; GetWindowThreadProcessId(h, out p);
            if (p != pid || !IsWindowVisible(h)) return true;
            var t = new System.Text.StringBuilder(512);
            GetText(h, 0x000D, (IntPtr)512, t); // WM_GETTEXT
            string title = t.ToString();
            if (title.Length == 0) return true;
            if (title.EndsWith("Eclipse IDE")) { best = h; return false; }
            RECT r; GetWindowRect(h, out r);
            long area = (long)(r.R - r.L) * (r.B - r.T);
            if (area > bestArea) { bestArea = area; best = h; }
            return true;
        }, IntPtr.Zero);
        return best;
    }

    /** Deepest visible child window under a screen point. */
    public static IntPtr Deepest(IntPtr top, int sx, int sy) {
        IntPtr cur = top;
        while (true) {
            POINT p; p.X = sx; p.Y = sy; ScreenToClient(cur, ref p);
            IntPtr c = ChildWindowFromPointEx(cur, p, 1 | 4); // CWP_SKIPINVISIBLE | CWP_SKIPTRANSPARENT
            if (c == IntPtr.Zero || c == cur) return cur;
            cur = c;
        }
    }
}
'@
[void][QaWin]::SetProcessDPIAware()

function Get-QaProcess {
    $p = Get-Process eclipse, javaw -ErrorAction SilentlyContinue |
        Where-Object { $_.MainWindowHandle -ne 0 -and $_.Path -like "$env:BPMN_QA_ECLIPSE*" } |
        Select-Object -First 1
    if (-not $env:BPMN_QA_ECLIPSE -or -not $p) {
        throw "No QA Eclipse window found. Set BPMN_QA_ECLIPSE to the QA install folder (and launch it first)."
    }
    return $p
}

function Get-QaWindow {
    $p = Get-QaProcess
    $h = [QaWin]::FindWorkbench([uint32]$p.Id)
    if ($h -eq [IntPtr]::Zero) { $h = $p.MainWindowHandle }
    # Maximize without activating (SW_SHOWMAXIMIZED would activate; 3 is fine when not foreground-locked,
    # so only change the state when needed).
    if (-not [QaWin]::IsZoomed($h)) { [void][QaWin]::ShowWindow($h, 3) ; Start-Sleep -Milliseconds 500 }
    return $h
}

# Returns the child window under image pixel (X, Y) and that point in its client coordinates.
function Resolve-Target([IntPtr]$h, [int]$x, [int]$y) {
    $r = New-Object QaWin+RECT; [void][QaWin]::GetWindowRect($h, [ref]$r)
    $sx = $r.L + $x; $sy = $r.T + $y
    $c = [QaWin]::Deepest($h, $sx, $sy)
    $pt = New-Object QaWin+POINT; $pt.X = $sx; $pt.Y = $sy; [void][QaWin]::ScreenToClient($c, [ref]$pt)
    return @{ Hwnd = $c; LParam = [IntPtr](($pt.Y -shl 16) -bor ($pt.X -band 0xFFFF)) }
}

function Send-Click($t, [bool]$double) {
    [void][QaWin]::PostMessage($t.Hwnd, 0x0200, [IntPtr]0, $t.LParam)                 # WM_MOUSEMOVE
    [void][QaWin]::PostMessage($t.Hwnd, 0x0201, [IntPtr]1, $t.LParam)                 # WM_LBUTTONDOWN
    [void][QaWin]::PostMessage($t.Hwnd, 0x0202, [IntPtr]0, $t.LParam)                 # WM_LBUTTONUP
    if ($double) {
        [void][QaWin]::PostMessage($t.Hwnd, 0x0203, [IntPtr]1, $t.LParam)             # WM_LBUTTONDBLCLK
        [void][QaWin]::PostMessage($t.Hwnd, 0x0202, [IntPtr]0, $t.LParam)
    }
}

switch ($Action) {
    'install' {
        if (-not $Repo) {
            $Repo = Join-Path $PSScriptRoot '..\..\repository\target\repository' | Resolve-Path
        }
        $repoUrl = ([Uri](Resolve-Path $Repo).Path).AbsoluteUri
        if ($Repo -like '*.zip') { $repoUrl = "jar:$repoUrl!/" }
        $roots = $features -join ','
        # p2 logs to stderr; in Windows PowerShell 5.1 that must not abort the script.
        $ErrorActionPreference = 'Continue'
        # Uninstall + install in one transaction so a lower local version (x.y.z.qualifier) can replace a release.
        & (Join-Path $Eclipse 'eclipsec.exe') -nosplash -application org.eclipse.equinox.p2.director `
            -repository $repoUrl -uninstallIU $roots -installIU $roots -destination $Eclipse
        if ($LASTEXITCODE -ne 0) {
            # Nothing installed yet: plain install.
            & (Join-Path $Eclipse 'eclipsec.exe') -nosplash -application org.eclipse.equinox.p2.director `
                -repository $repoUrl -installIU $roots -destination $Eclipse
        }
        if ($LASTEXITCODE -ne 0) { throw "p2 director failed ($LASTEXITCODE)" }
    }
    'launch' {
        $launchArgs = @('-data', $Workspace, '-nosplash', '-clean') + $Open
        if ($DebugPort -gt 0) {
            # WebView2 (the canvas) listens for the Chrome DevTools protocol on 127.0.0.1 only. List the pages at
            # http://127.0.0.1:<port>/json; uncaught script errors show up there that the IDE never reports.
            $env:WEBVIEW2_ADDITIONAL_BROWSER_ARGUMENTS = "--remote-debugging-port=$DebugPort " +
                "--remote-allow-origins=http://127.0.0.1:$DebugPort"
        }
        Start-Process -FilePath (Join-Path $Eclipse 'eclipse.exe') -ArgumentList $launchArgs
    }
    'shot' {
        # PrintWindow with PW_RENDERFULLCONTENT also captures the WebView2 canvas, even when covered.
        $h = Get-QaWindow
        $r = New-Object QaWin+RECT; [void][QaWin]::GetWindowRect($h, [ref]$r)
        $bmp = New-Object System.Drawing.Bitmap ($r.R - $r.L), ($r.B - $r.T)
        $g = [System.Drawing.Graphics]::FromImage($bmp)
        $hdc = $g.GetHdc(); [void][QaWin]::PrintWindow($h, $hdc, 2); $g.ReleaseHdc($hdc)
        $full = [IO.Path]::GetFullPath($Out)
        New-Item -ItemType Directory -Force (Split-Path -Parent $full) | Out-Null
        $bmp.Save($full, [System.Drawing.Imaging.ImageFormat]::Png)
        $g.Dispose(); $bmp.Dispose()
        "Saved $Out ($($r.R - $r.L)x$($r.B - $r.T))"
    }
    'click' {
        $t = Resolve-Target (Get-QaWindow) $X $Y
        Send-Click $t $Double.IsPresent
    }
    'type' {
        # Replaces the text of the native field at (X, Y); -Enter then commits it.
        $t = Resolve-Target (Get-QaWindow) $X $Y
        Send-Click $t $false
        Start-Sleep -Milliseconds 400
        [void][QaWin]::SendMessage($t.Hwnd, 0x00B1, [IntPtr]0, [IntPtr](-1))            # EM_SETSEL all
        foreach ($ch in $Text.ToCharArray()) {
            [void][QaWin]::SendMessage($t.Hwnd, 0x0102, [IntPtr][int]$ch, [IntPtr]1)    # WM_CHAR
        }
        if ($Enter) {
            [void][QaWin]::PostMessage($t.Hwnd, 0x0100, [IntPtr]0x0D, [IntPtr]1)          # WM_KEYDOWN
            [void][QaWin]::PostMessage($t.Hwnd, 0x0102, [IntPtr]0x0D, [IntPtr]1)
            [void][QaWin]::PostMessage($t.Hwnd, 0x0101, [IntPtr]0x0D, [IntPtr]0xC0000001) # WM_KEYUP
        }
    }
    'savefile' {
        # Completes an open Windows Save/Open dialog of the QA Eclipse with the path in -Out, in the
        # background. The file-name box is the Edit with id 1001 (Vista-style dialog) or 1148 (classic);
        # button 1 is OK/Save.
        $p = Get-QaProcess
        $dlg = [IntPtr]::Zero
        for ($i = 0; $i -lt 20 -and $dlg -eq [IntPtr]::Zero; $i++) {
            $dlg = [QaWin]::FindDialog([uint32]$p.Id); if ($dlg -eq [IntPtr]::Zero) { Start-Sleep -Milliseconds 250 }
        }
        if ($dlg -eq [IntPtr]::Zero) { throw 'No file dialog is open in the QA Eclipse.' }
        $name = [QaWin]::FindDescendant($dlg, 1001, 'Edit')
        if ($name -eq [IntPtr]::Zero) { $name = [QaWin]::FindDescendant($dlg, 1148, $null) }
        if ($name -eq [IntPtr]::Zero) { throw 'The open dialog has no file-name box.' }
        $full = [IO.Path]::GetFullPath($Out)
        # Type the path: the Vista-style dialog ignores WM_SETTEXT on its file-name box and would save to
        # its default folder instead.
        [void][QaWin]::SendMessage($name, 0x00B1, [IntPtr]0, [IntPtr](-1))            # EM_SETSEL all
        foreach ($ch in $full.ToCharArray()) {
            [void][QaWin]::SendMessage($name, 0x0102, [IntPtr][int]$ch, [IntPtr]1)    # WM_CHAR
        }
        Start-Sleep -Milliseconds 300
        $typed = New-Object System.Text.StringBuilder 1024
        [void][QaWin]::GetText($name, 0x000D, [IntPtr]1024, $typed)                   # WM_GETTEXT
        if ($typed.ToString() -ne $full) {
            # Never let the dialog fall back to its default folder: cancel instead.
            [void][QaWin]::PostMessage([QaWin]::FindDescendant($dlg, 2, 'Button'), 0x00F5, [IntPtr]0, [IntPtr]0)
            throw "File name box holds '$typed', not '$full'; dialog cancelled."
        }
        [void][QaWin]::PostMessage([QaWin]::FindDescendant($dlg, 1, 'Button'), 0x00F5, [IntPtr]0, [IntPtr]0)  # BM_CLICK
        "Requested save to $full"
    }
    'keys' {
        $h = Get-QaWindow
        for ($i = 0; $i -lt 5 -and [QaWin]::GetForegroundWindow() -ne $h; $i++) {
            # Windows lets only the process that received the last input change the foreground
            # window; a synthetic Alt tap satisfies that rule.
            [QaWin]::keybd_event(0x12, 0, 0, [UIntPtr]::Zero)
            [QaWin]::keybd_event(0x12, 0, 2, [UIntPtr]::Zero)
            [void][QaWin]::SetForegroundWindow($h)
            Start-Sleep -Milliseconds 300
        }
        if ([QaWin]::GetForegroundWindow() -ne $h) { throw 'Could not bring the QA Eclipse window to the front.' }
        [System.Windows.Forms.SendKeys]::SendWait($Keys)
    }
    'close' {
        $p = Get-QaProcess
        if ($Force) { Stop-Process -Id $p.Id } else { [void]$p.CloseMainWindow() }
    }
}
