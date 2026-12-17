; Inno Setup script for the vendese Windows installer.
; Generated payload: build/installerpos/stage (Ant target: installer.windows)

#define MyAppName "vendese"
#define MyAppVersion "3.83.10"
#define MyAppPublisher "@vendese"
#define MyAppURL "https://github.com/marcelompz/vendese"
#define StageDir "..\build\installerpos\stage"

[Setup]
AppId={{4B1E4F0C-9F2A-4E7B-9D31-6C6A0E9B3A11}
AppName={#MyAppName}
AppVersion={#MyAppVersion}
AppVerName={#MyAppName} {#MyAppVersion}
AppPublisher={#MyAppPublisher}
AppPublisherURL={#MyAppURL}
AppSupportURL={#MyAppURL}
AppUpdatesURL={#MyAppURL}/releases
DefaultDirName={localappdata}\vendese
DefaultGroupName={#MyAppName}
; No admin rights needed: the POS stores its configuration in user.home.
PrivilegesRequired=lowest
UninstallDisplayIcon={app}\vendese.ico
SetupIconFile=..\vendese.ico
OutputDir=..\build\dist
OutputBaseFilename=vendese_{#MyAppVersion}_windows_setup
Compression=lzma2
SolidCompression=yes
LicenseFile=..\LICENSE.md
; x64compatible requires Inno Setup 6.3+; x86 x64 works with 6.0.5 too.
ArchitecturesAllowed=x86 x64
DisableProgramGroupPage=yes

[Languages]
Name: "spanish"; MessagesFile: "compiler:Languages\Spanish.isl"
Name: "english"; MessagesFile: "compiler:Default.isl"

[CustomMessages]
spanish.CreateDesktopIcon=Crear un icono en el escritorio
english.CreateDesktopIcon=Create a desktop icon
spanish.AdditionalIcons=Iconos adicionales:
english.AdditionalIcons=Additional icons:
spanish.RunConfig=Ejecutar la configuración antes del primer uso
english.RunConfig=Run configuration before first use

[Tasks]
Name: "desktopicon"; Description: "{cm:CreateDesktopIcon}"; GroupDescription: "{cm:AdditionalIcons}"

[Files]
Source: "{#StageDir}\*"; DestDir: "{app}"; Flags: recursesubdirs createallsubdirs ignoreversion

[Icons]
Name: "{group}\vendese"; Filename: "{app}\start.bat"; WorkingDir: "{app}"; IconFilename: "{app}\vendese.ico"
Name: "{group}\vendese Configuration"; Filename: "{app}\configure.bat"; WorkingDir: "{app}"
Name: "{autodesktop}\vendese"; Filename: "{app}\start.bat"; WorkingDir: "{app}"; IconFilename: "{app}\vendese.ico"; Tasks: desktopicon

[Run]
Filename: "{app}\configure.bat"; Description: "{cm:RunConfig}"; Flags: postinstall skipifsilent
