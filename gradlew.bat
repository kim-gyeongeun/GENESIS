@echo off
setlocal
cd /d "%~dp0"
if not exist gradle\wrapper\gradle-wrapper.jar (
 powershell -NoProfile -Command "$ErrorActionPreference='Stop'; Invoke-WebRequest 'https://raw.githubusercontent.com/gradle/gradle/v8.2.1/gradle/wrapper/gradle-wrapper.jar' -OutFile 'gradle/wrapper/gradle-wrapper.jar.tmp'; Move-Item 'gradle/wrapper/gradle-wrapper.jar.tmp' 'gradle/wrapper/gradle-wrapper.jar'"
 if errorlevel 1 exit /b 1
)
set "JAVACMD=java.exe"
if defined JAVA_HOME set "JAVACMD=%JAVA_HOME%\bin\java.exe"
"%JAVACMD%" -classpath gradle\wrapper\gradle-wrapper.jar org.gradle.wrapper.GradleWrapperMain %*
