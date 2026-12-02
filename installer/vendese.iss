; Inno Setup script for the vendese Windows installer.
; Generated payload: build/installerpos/stage (Ant target: installer.windows)

#define MyAppName "vendese"
#define MyAppVersion "3.83.4"
#define MyAppPublisher "uniCenta / @marcelompz"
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
Name: "english"; MessagesFile: "compiler:Default.isl"

[Tasks]
Name: "desktopicon"; Description: "Create a desktop icon"; GroupDescription: "Additional icons:"

[Files]
Source: "{#StageDir}\*"; DestDir: "{app}"; Flags: recursesubdirs createallsubdirs ignoreversion

[Icons]
Name: "{group}\vendese"; Filename: "{app}\start.bat"; WorkingDir: "{app}"; IconFilename: "{app}\vendese.ico"
Name: "{group}\vendese Configuration"; Filename: "{app}\configure.bat"; WorkingDir: "{app}"
Name: "{autodesktop}\vendese"; Filename: "{app}\start.bat"; WorkingDir: "{app}"; IconFilename: "{app}\vendese.ico"; Tasks: desktopicon

[Run]
Filename: "{app}\configure.bat"; Description: "Run configuration before first use"; Flags: postinstall skipifsilent
