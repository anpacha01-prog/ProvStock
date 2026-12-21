; ProvStock v0.7.10 - Instalador para Windows (Inno Setup 6)
; @author Andrés Pachacama, ByteWorks, @ESPE
; Se instala en la carpeta del usuario (sin permisos de administrador),
; porque el programa guarda ahí data\, backups\ y reports\.

#define MyAppName "ProvStock"
#define MyAppVersion "0.7.10"
#define MyAppExe "ProvStock.exe"

[Setup]
AppId={{8C1F6E2A-5B7D-4E3A-9C21-4A6B0.7.10F31}
AppName={#MyAppName}
AppVersion={#MyAppVersion}
AppVerName={#MyAppName} {#MyAppVersion}
AppPublisher=ByteWorks - ESPE
VersionInfoVersion={#MyAppVersion}
DefaultDirName={localappdata}\{#MyAppName}
DisableProgramGroupPage=yes
PrivilegesRequired=lowest
OutputDir=..\dist
OutputBaseFilename=setup
SetupIconFile=ProvStock.ico
UninstallDisplayIcon={app}\{#MyAppExe}
Compression=lzma2
SolidCompression=yes
WizardStyle=modern

[Languages]
Name: "spanish"; MessagesFile: "compiler:Languages\Spanish.isl"

[Tasks]
Name: "desktopicon"; Description: "{cm:CreateDesktopIcon}"; GroupDescription: "{cm:AdditionalIcons}"

[Files]
Source: "..\dist\ProvStock\*"; DestDir: "{app}"; Flags: ignoreversion recursesubdirs createallsubdirs
; config.properties NO va en el instalador: tiene la contraseña de la base
Source: "..\config.example.properties"; DestDir: "{app}"; Flags: ignoreversion
Source: "LEEME.txt"; DestDir: "{app}"; Flags: ignoreversion

[Icons]
Name: "{autoprograms}\{#MyAppName}"; Filename: "{app}\{#MyAppExe}"; WorkingDir: "{app}"
Name: "{autodesktop}\{#MyAppName}"; Filename: "{app}\{#MyAppExe}"; WorkingDir: "{app}"; Tasks: desktopicon

[Run]
Filename: "{app}\{#MyAppExe}"; WorkingDir: "{app}"; Description: "{cm:LaunchProgram,{#MyAppName}}"; Flags: nowait postinstall skipifsilent
