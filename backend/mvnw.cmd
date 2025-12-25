@REM ----------------------------------------------------------------------------
@REM Licensed to the Apache Software Foundation (ASF) under one
@REM or more contributor license agreements.  See the NOTICE file
@REM distributed with this work for additional information
@REM regarding copyright ownership.  The ASF licenses this file
@REM to you under the Apache License, Version 2.0 (the
@REM "License"); you may not use this file except in compliance
@REM with the License.  You may obtain a copy of the License at
@REM
@REM    https://www.apache.org/licenses/LICENSE-2.0
@REM
@REM Unless required by applicable law or agreed to in writing,
@REM software distributed under the License is distributed on an
@REM "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
@REM KIND, either express or implied.  See the License for the
@REM specific language governing permissions and limitations
@REM under the License.
@REM ----------------------------------------------------------------------------

@REM ----------------------------------------------------------------------------
@REM Apache Maven Wrapper startup batch script, version 3.3.2
@REM ----------------------------------------------------------------------------

@IF "%__MVNW_ARG0_NAME__%"=="" (SET __MVNW_ARG0_NAME__=%~nx0)
@SET __MVNW_CMD__=
@SET __MVNW_ERROR__=
@SET __MVNW_PSMODULEP_SAVE__=%PSModulePath%
@SET PSModulePath=
@FOR /F "usebackq tokens=1* delims==" %%A IN (`powershell -noprofile "& {$scriptDir='%~dp0telecom'; $, $currentDir=([Environment]::CurrentDirectory,($scriptDir -replace '[\\]+$')); if($currentDir -ne $scriptDir){[Environment]::CurrentDirectory=$scriptDir}; try { (Get-Content -Raw -Encoding UTF8 '%~f0') -replace '(?s)^.*''getme:go:getme.*', '' ^| Invoke-Expression } catch { exit 1 }; [Environment]::CurrentDirectory=$currentDir }"`) DO @(
  IF "%%A"=="MVN_CMD" (SET __MVNW_CMD__=%%B) ELSE IF "%%B"=="" (SET __MVNW_ERROR__=%%A)
)
@SET PSModulePath=%__MVNW_PSMODULEP_SAVE__%
@IF "%__MVNW_ERROR__%"=="yes" (GOTO :die)
@IF EXIST "%__MVNW_CMD__%~dp0mvnw.cmd" (SET __MVNW_CMD__=%~dp0mvnw.cmd)
@GOTO :execute

:die
@ECHO %__MVNW_ARG0_NAME__% requires PowerShell to run. Consider installing Maven directly.
@ECHO Download: https://maven.apache.org/download.cgi
@ECHO Install instructions: https://maven.apache.org/install.html
@EXIT /B 1

:execute
@IF "%__MVNW_CMD__%"=="" (
  @FOR %%i IN (mvn.cmd mvn.bat mvn) DO @(
    @IF NOT "%%~$PATH:i"=="" (
      SET __MVNW_CMD__=%%~$PATH:i
      @GOTO :launch
    )
  )
  @ECHO Cannot find Maven installation. Install Maven or check your PATH.
  @ECHO Download: https://maven.apache.org/download.cgi
  @EXIT /B 1
)

:launch
@ECHO Running: %__MVNW_CMD__% %*
%__MVNW_CMD__% %*
