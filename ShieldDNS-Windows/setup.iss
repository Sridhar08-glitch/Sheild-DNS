; ShieldDNS Inno Setup installer script
; Compile with Inno Setup 6: https://jrsoftware.org/isinfo.php
; Run build-installer.ps1 to build the publish and compile this automatically.

#define AppName      "ShieldDNS"
#define AppVersion   "1.0.0"
#define AppPublisher "ShieldDNS"
#define AppExe       "ShieldDNS.exe"
#define SourceDir    "ShieldDNS\publish-sc"

[Setup]
AppId={{A3F7B2C1-4E8D-4F2A-9B3C-1D2E5F6A7B8C}
AppName={#AppName}
AppVersion={#AppVersion}
AppPublisher={#AppPublisher}
AppPublisherURL=https://github.com/Sridhar08-glitch/adblocker
DefaultDirName={autopf}\{#AppName}
DefaultGroupName={#AppName}
AllowNoIcons=yes
OutputDir=.
OutputBaseFilename=ShieldDNS-Setup
Compression=lzma2/ultra64
SolidCompression=yes
WizardStyle=modern
PrivilegesRequired=admin
; Require Windows 10 or later
MinVersion=10.0
UninstallDisplayIcon={app}\{#AppExe}

[Languages]
Name: "english"; MessagesFile: "compiler:Default.isl"

[Tasks]
Name: "desktopicon"; Description: "Create a &desktop shortcut"; \
    GroupDescription: "Additional shortcuts:"; Flags: checkedonce

[Files]
; All self-contained publish output
Source: "{#SourceDir}\*"; DestDir: "{app}"; \
    Flags: ignoreversion recursesubdirs createallsubdirs

[Icons]
; Start Menu
Name: "{group}\{#AppName}";               Filename: "{app}\{#AppExe}"
Name: "{group}\Uninstall {#AppName}";     Filename: "{uninstallexe}"
; Desktop (optional, ticked by default)
Name: "{autodesktop}\{#AppName}";         Filename: "{app}\{#AppExe}"; \
    Tasks: desktopicon

[Run]
; Offer to launch after install
Filename: "{app}\{#AppExe}"; \
    Description: "Launch {#AppName}"; \
    Flags: nowait postinstall skipifsilent

[UninstallRun]
; Stop the DNS service before uninstalling
Filename: "{app}\{#AppExe}"; Parameters: "--stop"; \
    Flags: skipifdoesntexist runhidden
