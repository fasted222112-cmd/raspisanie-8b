# Расписание 8Б — Windows

Native WPF desktop client for Windows 10/11. Uses the same Supabase project as the Android app.

## Build

Open `Raspisanie8B.Windows/Raspisanie8B.Windows.csproj` in Visual Studio 2022 with the .NET desktop development workload, or run:

```powershell
dotnet publish .\Raspisanie8B.Windows\Raspisanie8B.Windows.csproj -c Release -r win-x64 --self-contained true -p:PublishSingleFile=true -p:IncludeNativeLibrariesForSelfExtract=true -o .\publish
```

The GitHub Actions workflow builds a self-contained Windows x64 package automatically. On each relevant push to `main`, it publishes two artifacts: the setup installer (`Raspisanie8B-Setup-x64.exe`) and a portable ZIP. The installer creates Start Menu and optional desktop shortcuts.

## Features

- Schedule for today and the whole week
- PIN-protected admin area
- Edit lesson subject and times through Supabase RPC
- View schedule change history after admin authorization
- Device registration and server-side ban check
- Admin PIN stays in process memory only
