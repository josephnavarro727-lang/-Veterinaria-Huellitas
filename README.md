# Veterinaria Huellitas — versión configurada para MySQL Workbench

**Proyecto recibido:** `VeterinariaHuellitas(8).zip` (versión con módulos de administración, agenda, propietarios, mascotas, catálogo y reportes). Se conservó el código Java, HTML, CSS y JavaScript de esa versión. Se ajustó la configuración de compilación y conexión, no la lógica del negocio.

## Diagnóstico corregido

- El `pom.xml` recibido ya indicaba MySQL, pero la consola de IntelliJ todavía cargaba `mssql-jdbc`, no `mysql-connector-j`: las dependencias de Maven no estaban sincronizadas en la ejecución mostrada.
- La versión recibida usa **HttpSession + SesionInterceptor + BCrypt**, no autenticación de Spring Security con filtros. Por eso se conserva únicamente `spring-security-crypto`; añadir `spring-boot-starter-security` activaría un segundo mecanismo de login y podría bloquear páginas.
- `target/` tenía código compilado anterior y `.idea/` tenía configuración local de IntelliJ. Se excluyeron del ZIP limpio para que el IDE vuelva a importar la configuración desde `pom.xml`.
- La aplicación habitual usa **MySQL en 127.0.0.1:3306**. El perfil opcional **ensayo** utiliza una base H2 en memoria y NO modifica MySQL. Por ese motivo H2 debe estar disponible en tiempo de ejecución (scope `runtime`).

## 1. Preparar MySQL Workbench

1. Haz respaldo de tu base actual mediante **Server > Data Export** antes de modificar el esquema.
2. Abre tu conexión MySQL en Workbench. La base existente se llama `veterinaria_huellitas_avance2_entrega_final`.
3. Ejecuta `database/mysql/00_diagnostico_conexion_mysql.sql` y comprueba nombre y puerto.
4. Ejecuta `database/mysql/01_esquema_mysql_workbench.sql` para incorporar la tabla `categorias` y la columna `servicios.categoria_id`. No incluye `DROP TABLE`; cualquier error de migración se debe revisar ANTES de continuar.
5. Opcionalmente ejecuta `database/mysql/02_datos_demo_mysql.sql` para añadir categorías y ejemplos sin reemplazar precios existentes. Estos precios son ficticios.
6. Ejecuta `database/mysql/03_verificar_relaciones_mysql.sql`. Comprueba que aparecen ocho tablas y la relación `servicios` → `categorias`.

**Nunca vuelvas a ejecutar un script anterior con `DROP TABLE` sobre la base que contiene datos importantes.** La aplicación tiene `spring.jpa.hibernate.ddl-auto=none`, por lo que no crea automáticamente la estructura.

## 2. Abrir CORRECTAMENTE el proyecto en IntelliJ IDEA

1. Extrae este ZIP **en una carpeta nueva**, sin copiar su contenido encima de un proyecto anterior. Haz una copia de seguridad de cualquier cambio local anterior.
2. En IntelliJ elige **File > Open** y selecciona la carpeta `VeterinariaHuellitas` que contiene `pom.xml`. No abras `target/classes` ni una copia vieja del escritorio.
3. Selecciona **JDK 17 o superior** y concede confianza al proyecto si IntelliJ lo solicita.
4. Abre el panel lateral **Maven**, desactiva el modo **Offline** y presiona **Reload All Maven Projects**. Espera a que descargue `com.mysql:mysql-connector-j`.
5. Comprueba que en **External Libraries** aparece `mysql-connector-j` y que en la consola de ejecución ya no aparece `mssql-jdbc`.
6. Desde **Run > Edit Configurations**, crea/revisa la configuración que ejecuta `com.huellitas.veterinaria.VeterinariaHuellitasApplication`. Establece la variable de entorno `DB_PASSWORD` con la contraseña de tu usuario local MySQL. No la incluyas en archivos, commits, capturas ni mensajes.
7. Si habías configurado `DB_URL` o `DB_USER`, comprueba que apunten a MySQL. Se pueden omitir si el servidor es `127.0.0.1:3306` y el usuario es `root`.
8. Ejecuta la clase y abre `http://localhost:8080` desde el navegador.

### Comprobación rápida de dependencia desde la terminal de IntelliJ

```powershell
.\mvnw.cmd -U dependency:tree "-Dincludes=com.mysql:mysql-connector-j"
```

Debería mostrar una dependencia `com.mysql:mysql-connector-j:jar:...:runtime`. Si el comando falla al descargar dependencias, revisa acceso a internet, Maven Offline o el error específico del panel Maven.

### Mensajes frecuentes

- **Cannot load driver class: com.mysql.cj.jdbc.Driver:** IntelliJ sigue sin incluir el conector MySQL. Vuelve a importar el `pom.xml` correcto y recarga Maven; revisa errores de descarga.
- **Communications link failure:** servicio MySQL apagado, puerto distinto o dirección incorrecta.
- **Access denied for user:** revisar usuario/contraseña de MySQL y las variables de entorno de ejecución.
- **Unknown database:** base ausente en esa instancia de MySQL; comprueba Workbench.
- **Table ... doesn't exist / Unknown column:** el esquema de tu instalación requiere revisar la migración SQL; no borres datos.
- **Port 8080 already in use:** cierra otra ejecución de Huellitas u otra aplicación en ese puerto.

## 3. Opcional: ensayo SIN MySQL

Para practicar sin modificar la base del curso, ejecuta la configuración compartida `Huellitas - Ensayo` (si IntelliJ la muestra) o ejecuta `ENSAYAR.cmd` en la carpeta del proyecto. Este perfil usa H2 en memoria, crea registros ficticios y se reinicia al cerrar el programa. Usuario `admin_demo` y contraseña de ensayo `EnsayoHuellitas`: **únicamente para el modo local `ensayo`, no para un servidor público.**

## 4. Crear tres cuentas demo en MySQL local

Después de importar los roles y el esquema en Workbench, abre PowerShell en la carpeta del proyecto y ejecuta:

```powershell
.\scripts\iniciar-demo.ps1
```

Este script ahora usa MySQL, solicita la contraseña local de la base cuando sea necesaria y tres contraseñas nuevas (no utiliza valores fijos en archivos). Inicializa únicamente `admin_demo`, `recepcion_demo` y `veterinaria_demo1` mediante BCrypt. Ejecuta el perfil `demo` solo para pruebas locales. Detén la aplicación después de inicializar y arranca de nuevo normalmente desde IntelliJ.

## 5. Verificaciones para el Avance 3

El proyecto incluye pruebas Java en `src/test/java`. Se pueden ejecutar con:

```powershell
.\mvnw.cmd clean test
```

Esas pruebas necesitan ejecutarse en tu equipo para incorporar evidencia reciente al informe final. **No afirmamos que la conexión a tu servidor MySQL ni las pruebas hayan sido verificadas en este entorno.**

## Archivos conservados

- Paquetes de entidades, repositorios, controladores, servicios, manejo de sesión y seguridad CSRF.
- Vistas Thymeleaf y recursos estáticos.
- Documentación `docs/` del proyecto recibido.
- Scripts de ensayo H2 y pruebas automáticas.

### Advertencia de seguridad

Esta versión usa validación propia de sesiones/roles y protección CSRF. No agregues Spring Security completo a `pom.xml` a menos que migres de forma controlada ese flujo. Las contraseñas de MySQL van en `DB_PASSWORD`, no en el repositorio.
