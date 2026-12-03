@echo off
setlocal
cd /d "%~dp0"
echo Veterinaria Huellitas - ensayo con datos ficticios en memoria.
echo Cuando aparezca "Started VeterinariaHuellitasApplication", abre http://localhost:8080
echo Usuario: admin_demo    Clave de ensayo: EnsayoHuellitas
call "%~dp0mvnw.cmd" spring-boot:run "-Dspring-boot.run.profiles=ensayo"
if errorlevel 1 (
  echo Revisa el primer mensaje de error. Este proyecto necesita un JDK 17 o superior.
  pause
  exit /b 1
)
