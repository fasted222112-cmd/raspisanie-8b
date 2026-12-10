[Setup]
AppId={{A4D9B6F1-8C3E-4C6D-9F1A-8B2026000001}
AppName=Расписание 8Б
AppVersion=1.0.0
AppPublisher=Расписание 8Б
DefaultDirName={autopf}\Расписание 8Б
DefaultGroupName=Расписание 8Б
OutputDir=installer
OutputBaseFilename=Raspisanie8B-Setup-x64
Compression=lzma
SolidCompression=yes
WizardStyle=modern
ArchitecturesInstallIn64BitMode=x64
PrivilegesRequired=lowest
SetupIconFile=Raspisanie8B.Windows\app.ico
UninstallDisplayIcon={app}\Raspisanie8B.exe

[Files]
Source: "publish\*"; DestDir: "{app}"; Flags: ignoreversion recursesubdirs createallsubdirs

[Icons]
Name: "{group}\Расписание 8Б"; Filename: "{app}\Raspisanie8B.exe"
Name: "{autodesktop}\Расписание 8Б"; Filename: "{app}\Raspisanie8B.exe"; Tasks: desktopicon

[Tasks]
Name: "desktopicon"; Description: "Создать ярлык на рабочем столе"; GroupDescription: "Дополнительные параметры:"

[Run]
Filename: "{app}\Raspisanie8B.exe"; Description: "Запустить Расписание 8Б"; Flags: nowait postinstall skipifsilent
