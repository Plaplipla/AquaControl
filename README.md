# 🧪 AquaControl - Medición de Cloro en Línea

**Asignatura:** DSY1105 - Desarrollo de Aplicaciones Móviles  
**Evaluación:** Parcial 2 (Encargo)  
**Integrantes:**
* Cristóbal Zúñiga
* Valeria Rodríguez

## 📝 Descripción del Proyecto
AquaControl es una aplicación móvil nativa para Android diseñada para digitalizar la medición y el monitoreo de la calidad del agua (cloro libre, pH, temperatura y turbidez) en granjas avícolas. La aplicación reemplaza el uso de planillas de papel o Excel, permitiendo a los operarios registrar mediciones en terreno (incluso sin conexión a internet) y a los supervisores/jefaturas gestionar desviaciones, alertas y reportes de manera centralizada.

## 🚀 Funcionalidades Principales

* **Sistema de Roles Diferenciados:**
    * **Operario:** Registra mediciones manuales, adjunta evidencia fotográfica y ve solo sus granjas asignadas.
    * **Supervisor:** Monitorea puntos, atiende alertas críticas y gestiona desviaciones (validando que los nuevos niveles de agua estén dentro del rango permitido).
    * **Jefatura:** Consulta reportes consolidados, gráficos comparativos, historial global (24h, 7d, 30d) y auditoría de acciones correctivas.
* **Persistencia y Modo Offline:** Utiliza la base de datos Room (SQLite) para almacenar la información localmente. Si no hay internet, los datos se guardan como "Pendientes" y se pueden sincronizar con un botón.
* **Recursos Nativos:** Integración con Cámara y Galería para adjuntar evidencia fotográfica a las mediciones y resoluciones.
* **Formularios Validados:** Validación estricta de rangos químicos (Cloro 3.0 - 5.0 ppm, pH 6.5 - 8.0) antes de permitir cerrar una desviación.
* **Diseño UI/UX:** Interfaz moderna con Jetpack Compose, animaciones de retroalimentación, tema personalizado y diseño adaptable.

## 🛠️ Tecnologías y Arquitectura

* **Lenguaje:** Kotlin
* **Interfaz Gráfica:** Jetpack Compose + Material 3
* **Arquitectura:** MVVM (Model-View-ViewModel)
* **Base de Datos Local:** Room (SQLite)
* **Navegación:** Navigation Compose
* **Gestión de Estado:** StateFlow y Corrutinas
* **Comunicación con backend:** Retrofit y Gson para autenticación, perfil, gestión de usuarios y sincronización de mediciones con JWT.
* **Preferencias locales:** DataStore Preferences para notificaciones; el JWT se mantiene solo en memoria.

## 💻 Requisitos e Instalación

Para ejecutar este proyecto localmente, necesitas:
* **Android Studio** (Versión Hedgehog 2023.1.1 o superior recomendada).
* **JDK 17** configurado en Android Studio.
* Un emulador de Android (API 24 o superior) o un dispositivo físico.

### Pasos para ejecutar:
1. Clona este repositorio con el comando de git clone.
2. Abre el proyecto en Android Studio.
3. Espera a que Gradle sincronice todas las dependencias.
4. Ejecuta la aplicación presionando el botón **Run (▶️)**.

## 🔑 Conexión con los microservicios

La pantalla de inicio de sesión usa `POST /api/v1/auth/login` del microservicio Usuarios y Acceso. Inicia XAMPP y ejecuta `.\run-local.ps1` en `usuarios-acceso` y `mediciones` (cada servicio en su propia terminal). Ambos deben compartir `JWT_SECRET`.

La base de datos correspondiente debe existir antes de arrancar cada servicio. Flyway aplica automáticamente las migraciones versionadas al iniciar: en una base existente sin historial, la registra como versión 1 y aplica las migraciones posteriores sin borrar datos. No ejecutes manualmente los scripts de migración ni borres `flyway_schema_history`. En el primer inicio de Usuarios y Acceso puedes crear la cuenta Jefatura `jefatura@empresa.cl` con contraseña `12345678`.

La app conserva el JWT en memoria y lo envía como `Authorization: Bearer <token>` tanto a Usuarios y Acceso como a Mediciones. Al registrar una medición, primero se guarda en Room y luego se intenta enviar al backend. Si no hay conexión, queda pendiente para reintento; las claves idempotentes evitan duplicados. Al iniciar sesión, descarga las mediciones permitidas y el catálogo de granjas/puntos. Jefatura administra las asignaciones de granjas y puntos desde la pantalla de usuarios; los cambios de asignación requieren iniciar sesión de nuevo para renovar los claims del token. No se generan mediciones de demostración al iniciar; las alertas, acciones correctivas y auditoría se consultan desde el servicio central. En esta versión, Room limpia una vez el historial ficticio local (mediciones, alertas y desviaciones); los registros nuevos se conservan offline hasta sincronizarse.

Las alertas se leen del servidor. Operarios y Supervisores pueden registrar acciones correctivas; solo Supervisores pueden cerrar una alerta, indicando una medición normal posterior del mismo punto. Jefatura consulta los reportes en vivo con filtros por granja, punto y período y puede guardar su exportación PDF o Excel (XLSX) en el teléfono.

El emulador Android accede a ambos microservicios a través del Gateway en `http://10.0.2.2:8080/`. Para cambiar las direcciones base, configura las propiedades Gradle `aquacontrolApiBaseUrl` y `aquacontrolMedicionesApiBaseUrl`, por ejemplo:

```powershell
.\gradlew.bat installDebug `
  -PaquacontrolApiBaseUrl="http://192.168.1.20:8080/" `
  -PaquacontrolMedicionesApiBaseUrl="http://192.168.1.20:8080/"
```

En un teléfono físico reemplaza la IP de ejemplo por la IP local del computador. La configuración HTTP es solo para desarrollo local; usa HTTPS al desplegar los servicios. El token de acceso no se persiste; después de cerrar la app hay que iniciar sesión nuevamente. Las fotografías elegidas desde cámara o galería se envían al endpoint de evidencia de Mediciones al sincronizar la medición.

---
*Proyecto desarrollado para la asignatura DSY1105 de la Escuela de Informática y Telecomunicaciones.*

---