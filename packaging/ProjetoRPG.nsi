Unicode True
!include "MUI2.nsh"
!include "x64.nsh"

!ifndef STAGE
  !error "Defina STAGE para a pasta que contém ProjetoRPG.jar e runtime."
!endif
!ifndef OUTPUT
  !define OUTPUT "ProjetoRPG-Setup-x64.exe"
!endif

Name "Projeto RPG - Rotas do Reino"
OutFile "${OUTPUT}"
InstallDir "$LOCALAPPDATA\Programs\ProjetoRPG"
RequestExecutionLevel user
SetCompressor /SOLID lzma
ShowInstDetails show
ShowUninstDetails show

!define APP_KEY "Software\Microsoft\Windows\CurrentVersion\Uninstall\ProjetoRPG-RotasDoReino"
!insertmacro MUI_PAGE_WELCOME
!insertmacro MUI_PAGE_INSTFILES
!insertmacro MUI_PAGE_FINISH
!insertmacro MUI_UNPAGE_CONFIRM
!insertmacro MUI_UNPAGE_INSTFILES
!insertmacro MUI_LANGUAGE "PortugueseBR"

Function .onInit
  ${IfNot} ${RunningX64}
    MessageBox MB_OK|MB_ICONEXCLAMATION "Este instalador requer Windows de 64 bits."
    Abort
  ${EndIf}
FunctionEnd

Section "Projeto RPG"
  SetShellVarContext current
  SetOutPath "$INSTDIR"
  File "${STAGE}/ProjetoRPG.jar"
  SetOutPath "$INSTDIR\runtime"
  File /r "${STAGE}/runtime/*.*"
  SetOutPath "$INSTDIR"
  WriteUninstaller "$INSTDIR\Desinstalar.exe"
  CreateDirectory "$SMPROGRAMS\Projeto RPG"
  CreateShortCut "$SMPROGRAMS\Projeto RPG\Rotas do Reino.lnk" "$INSTDIR\runtime\bin\javaw.exe" '-jar "$INSTDIR\ProjetoRPG.jar"'
  CreateShortCut "$SMPROGRAMS\Projeto RPG\Desinstalar.lnk" "$INSTDIR\Desinstalar.exe"
  WriteRegStr HKCU "${APP_KEY}" "DisplayName" "Projeto RPG - Rotas do Reino"
  WriteRegStr HKCU "${APP_KEY}" "DisplayVersion" "0.1.0"
  WriteRegStr HKCU "${APP_KEY}" "Publisher" "Joao Victor Fortes do Nascimento"
  WriteRegStr HKCU "${APP_KEY}" "UninstallString" '"$INSTDIR\Desinstalar.exe"'
  WriteRegStr HKCU "${APP_KEY}" "InstallLocation" "$INSTDIR"
  WriteRegDWORD HKCU "${APP_KEY}" "NoModify" 1
  WriteRegDWORD HKCU "${APP_KEY}" "NoRepair" 1
SectionEnd

Section "Uninstall"
  SetShellVarContext current
  Delete "$SMPROGRAMS\Projeto RPG\Rotas do Reino.lnk"
  Delete "$SMPROGRAMS\Projeto RPG\Desinstalar.lnk"
  RMDir "$SMPROGRAMS\Projeto RPG"
  Delete "$INSTDIR\ProjetoRPG.jar"
  RMDir /r "$INSTDIR\runtime"
  Delete "$INSTDIR\Desinstalar.exe"
  RMDir "$INSTDIR"
  DeleteRegKey HKCU "${APP_KEY}"
SectionEnd
