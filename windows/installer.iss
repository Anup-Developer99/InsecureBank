#define AppName "InsecureBankv2 Local Training Server"
#define AppVersion "2.0.0"
#define AppPublisher "Anup-Developer99"
#define AppExeName "InsecureBankv2-Windows.exe"

[Setup]
AppId={{B27E3A5C-4E39-4F87-9D35-1E7F6E8A2042}
AppName={#AppName}
AppVersion={#AppVersion}
AppPublisher={#AppPublisher}
DefaultDirName={localappdata}\Programs\InsecureBankv2
DefaultGroupName=InsecureBankv2
DisableProgramGroupPage=yes
PrivilegesRequired=lowest
ArchitecturesAllowed=x64
ArchitecturesInstallIn64BitMode=x64
OutputDir=..\dist
OutputBaseFilename=InsecureBankv2-Windows11-Setup
Compression=lzma2
SolidCompression=yes
WizardStyle=modern
UninstallDisplayName={#AppName}

[Languages]
Name: "english"; MessagesFile: "compiler:Default.isl"

[Files]
Source: "..\dist\{#AppExeName}"; DestDir: "{app}"; Flags: ignoreversion

[Icons]
Name: "{autoprograms}\InsecureBankv2 Local Training Server"; Filename: "{app}\{#AppExeName}"
Name: "{autodesktop}\InsecureBankv2 Local Training Server"; Filename: "{app}\{#AppExeName}"; Tasks: desktopicon

[Tasks]
Name: "desktopicon"; Description: "Create a desktop shortcut"; GroupDescription: "Additional shortcuts:"

[Run]
Filename: "{app}\{#AppExeName}"; Description: "Launch InsecureBankv2 Local Training Server"; Flags: postinstall nowait skipifsilent
