# OdontoCloud Mobile (`Proyecto_integrador`) — v2.1.0

Aplicación móvil Android nativa para la gestión odontológica **OdontoCloud**, sincronizada en tiempo real con **OdontoCloud Desktop/API y Portal Web**.

## Características de la app móvil

- **Branding e Icono Oficial**: Launcher adaptativo con la mascota **OdontoCloud** y logo en la pantalla de inicio de sesión (`LoginActivity`).
- **Inicio de sesión y registro**: Autenticación para pacientes y odontólogos (`LoginActivity`, `RegistroActivity`).
- **Dashboard Médico Moderno**: Tarjetas KPI en vivo, **Expedientes de Pacientes** con buscador y filtros (`VerHistorialClinicoActivity`), **Detalle del Paciente** rediseñado con búsqueda en expediente y actualización rápida de tratamiento en la nube (`DetallePacienteActivity`), **Control de Inventario** (`InventarioActivity`) y alta de doctores.
- **Portal de Paciente, Pagos Simulados y Precios**: Estado de cuenta, simulación de pago (`PUT /api/pagos/{id}/pagar`), **Catálogo de Precios Estimados** (`PreciosCatalogDialog`) y botón directo de WhatsApp (`PacienteActivity`).
- **Agenda y Recordatorios**: Programación de citas con badge de costo estimado en vivo, detección de colisiones y recordatorios locales (`AgendarCitaActivity`, `RecordatorioReceiver`).
- **Conexión Cloud REST + Fallback Local**: Comunicación mediante **Retrofit 2 + Gson** hacia Render/Neon PostgreSQL con respaldo local SQLite (`RetrofitClient`, `ApiService`, `DatabaseHelper`).

## Backend API

La aplicación se conecta al servidor en la nube de OdontoCloud:

- **URL base**: `https://odontocloud-api.onrender.com/`

> **Nota:** Si el servidor está en plan gratuito de Render, la primera petición tras un periodo de inactividad puede tardar unos segundos mientras el servicio despierta.

## Cuentas demo de paciente

Puedes probar la aplicación con cualquiera de las siguientes cuentas de paciente:

| Usuario | Contraseña | Rol |
| :--- | :--- | :--- |
| `william_p` | `12345` | Paciente |
| `andres_p` | `12345` | Paciente |
| `sofi_p` | `12345` | Paciente |

## Requisitos

- **Android 14 (API 34) o superior** (`minSdk = 34`, `targetSdk = 36`).
- Conexión a internet para sincronizar con el backend.

## Instrucciones para instalar el APK en Android 14+

1. Descarga el archivo **`OdontoCloud-v2.0.0.apk`** desde la sección de [Releases](https://github.com/willy131T/Proyecto_integrador/releases/tag/v2.0.0) en tu dispositivo Android.
2. Abre el archivo `.apk` desde la notificación de descarga o desde la app **Archivos / Files**.
3. Si Android bloquea la instalación por seguridad:
   - Toca **Configuración** en el aviso emergente (o ve a **Ajustes > Aplicaciones > Acceso especial de aplicaciones > Instalar aplicaciones desconocidas**).
   - Selecciona la aplicación desde la que estás abriendo el APK (por ejemplo, **Chrome** o **Archivos**) y activa **Permitir desde esta fuente**.
4. Vuelve atrás, toca **Instalar** y espera a que finalice el proceso.
5. Si aparece una verificación de **Google Play Protect** al ser un APK fuera de Play Store, selecciona **Más detalles > Instalar de todos modos**.
6. Abre la app **Proyecto_integrador** (OdontoCloud) e inicia sesión con una de las cuentas demo.

## Compilación desde código fuente

```bash
./gradlew assembleDebug
./gradlew testDebugUnitTest
```

El APK generado queda en `app/build/outputs/apk/debug/app-debug.apk`.