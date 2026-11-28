@echo off
setlocal
pushd "%~dp0" || exit /b 1
if /I "%~1"=="sqlserver" set "MATRICULA_MODO=sqlserver"
if /I "%~1"=="local" set "MATRICULA_MODO=local"
if not exist "target\Matricula_MVC-1.0-SNAPSHOT.jar" (
    echo Primero construye el proyecto en NetBeans con Clean and Build.
    pause
    popd
    exit /b 1
)
java "-Djava.library.path=%CD%\target\native" -jar "target\Matricula_MVC-1.0-SNAPSHOT.jar"
set "MATRICULA_RESULTADO=%ERRORLEVEL%"
if not "%MATRICULA_RESULTADO%"=="0" pause
popd
exit /b %MATRICULA_RESULTADO%
