# AquaControl — Medición de Cloro en Línea

**Tablero Trello del equipo:** https://trello.com/b/AxA7wSXy/aquacontrol-microservicios

**Asignatura:** Desarrollo de Aplicaciones Móviles

**Integrantes:**
- Cristóbal Zúñiga
- Valeria Rodríguez
- William Zamorano

## Descripción

AquaControl es una aplicación nativa para Android que digitaliza el monitoreo de la calidad del agua en granjas avícolas. Permite registrar cloro libre, pH, temperatura y turbidez, adjuntar evidencia, consultar alertas y revisar reportes. La aplicación trabaja con un backend de microservicios y conserva las mediciones localmente para permitir su sincronización cuando no hay conexión.

## Funcionalidades

- **Operario:** consulta las granjas asignadas, registra mediciones y adjunta evidencia fotográfica.
- **Supervisor:** consulta puntos y alertas de su ámbito, corrige los valores de mediciones, descarga su evidencia fotográfica, registra acciones correctivas y cierra alertas tras una medición NORMAL posterior del mismo punto.
- **Seguimiento de desviaciones:** las alertas pasan de No corregido a En revisión y luego a Corregido; cada estado se muestra en su bandeja correspondiente. Las correcciones de cloro deben quedar dentro del rango normal de 3.00–5.00 ppm.
- **Jefatura:** administra usuarios y asignaciones, puede restablecer sus contraseñas, consulta reportes con filtros y descarga exportaciones PDF y Excel (XLSX).
- **Perfil:** cada usuario puede cambiar su contraseña confirmando la actual y definiendo una nueva.
- **Trabajo sin conexión:** Room almacena mediciones pendientes de sincronización; la app intenta enviarlas al backend y usa identificadores idempotentes para evitar duplicados al reintentar.
- **Parámetros opcionales:** temperatura y turbidez pueden quedar vacías; al corregir una medición, el supervisor puede dejarlas nulas.
- **Catálogo y clima:** consulta granjas y puntos desde el backend y presenta información meteorológica asociada a las coordenadas de las granjas mediante la API externa integrada.

## Tecnologías y arquitectura

- Kotlin, Jetpack Compose y Material 3.
- MVVM, con estado reactivo usando StateFlow y corrutinas.
- Room/SQLite para datos locales y DataStore Preferences para preferencias.
- Retrofit y Gson para las API REST.
- Navigation Compose para navegación.
- Autenticación con JWT: el token se conserva en memoria y se envía en el encabezado `Authorization: Bearer <token>`.

## Requisitos

- Android Studio.
- JDK 17.
- Android SDK 35 para compilar; la aplicación admite Android API 24 o superior.
- Emulador Android o dispositivo físico.
- Backend AquaControl levantado para probar inicio de sesión y funciones remotas.

## Abrir y ejecutar

1. Clona el repositorio y ábrelo en Android Studio.
2. Espera a que termine la sincronización de Gradle.
3. Inicia un emulador o conecta un dispositivo con depuración USB.
4. Ejecuta la configuración `app` con **Run**.

También puedes compilar e instalar la variante de desarrollo desde PowerShell, en la raíz del proyecto:

```powershell
.\gradlew.bat assembleDebug
.\gradlew.bat installDebug
```

El APK de desarrollo se genera en `app/build/outputs/apk/debug/`.

## Conexión con el backend

La app consume los servicios de negocio a través del API Gateway; no se conecta directamente a las bases de datos. Para trabajar localmente, inicia MariaDB/MySQL y los microservicios siguiendo el README general del repositorio backend. Espera a que Eureka registre los servicios y luego inicia el Gateway en el puerto `8080`.

La pantalla de inicio de sesión usa `POST /api/v1/auth/login`. Tras autenticarse, la aplicación envía el JWT a Usuarios y Acceso, Mediciones y Alertas. También consume las rutas de catálogo, usuarios y reportes configuradas en el Gateway. Las alertas, acciones correctivas y reportes se consultan desde los servicios backend; las exportaciones se descargan en el dispositivo.

Para el primer inicio local, el script de `usuarios-acceso` permite crear la cuenta Jefatura de desarrollo:

| Rol | Correo | Contraseña |
|---|---|---|
| Jefatura inicial | `jefatura@empresa.cl` | `12345678` |

Estas son credenciales públicas de desarrollo local.

Valores base predeterminados:

| Propiedad Gradle | Valor predeterminado | Servicio |
|---|---|---|
| `aquacontrolApiBaseUrl` | `http://10.0.2.2:8080/` | Usuarios y Acceso |
| `aquacontrolMedicionesApiBaseUrl` | `http://10.0.2.2:8080/` | Mediciones y rutas de catálogo/alertas |
| `aquacontrolClimaApiBaseUrl` | `https://api.open-meteo.com/` | API de clima (Open-Meteo) |

`10.0.2.2` apunta al computador anfitrión desde el emulador Android Studio. Para un teléfono físico, reemplázalo por la IP local del computador, manteniendo la barra `/` al final. Puedes pasar las URLs al compilar o instalar:

```powershell
.\gradlew.bat installDebug `
  -PaquacontrolApiBaseUrl="http://192.168.1.20:8080/" `
  -PaquacontrolMedicionesApiBaseUrl="http://192.168.1.20:8080/" `
  -PaquacontrolClimaApiBaseUrl="https://api.open-meteo.com/"
```

El tráfico HTTP sin cifrar está habilitado únicamente en la variante `debug`; la variante `release` lo deshabilita. Usa HTTPS para cualquier despliegue. No incluyas secretos del backend ni credenciales de administración en la aplicación.

## Pruebas

Ejecuta las pruebas unitarias locales con:

```powershell
.\gradlew.bat test
```

Las pruebas instrumentadas requieren un emulador o dispositivo conectado:

```powershell
.\gradlew.bat connectedAndroidTest
```

## Estructura principal

- `app/src/main/java/com/example/medicioncloro/`: código Kotlin de la aplicación.
- `app/src/main/java/com/example/medicioncloro/data/remote/`: clientes Retrofit y modelos de API.
- `app/src/main/java/com/example/medicioncloro/data/`: persistencia local y repositorios.
- `app/src/main/AndroidManifest.xml`: configuración y permisos de Android.
- `gradle/libs.versions.toml`: versiones de plugins y dependencias.

---
Proyecto desarrollado para la asignatura Desarrollo de Aplicaciones Móviles de la Escuela de Informática y Telecomunicaciones.
