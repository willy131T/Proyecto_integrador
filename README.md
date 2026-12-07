# OdontoCloud Mobile (`Proyecto_integrador`) — v2.0.0

Aplicación móvil Android nativa para la gestión odontológica **OdontoCloud**, alineada con **OdontoCloud Desktop/API v2.0.0**.

## Características de la app móvil

- **Inicio de sesión y registro de usuarios**: autenticación para pacientes y personal de la clínica (`LoginActivity`, `RegistroActivity`).
- **Panel de paciente**: acceso rápido a citas, historial clínico y datos personales (`PacienteActivity`, `DetallePacienteActivity`).
- **Agendamiento de citas y recordatorios**: programación de citas odontológicas con notificaciones locales de recordatorio (`AgendarCitaActivity`, `RecordatorioReceiver`).
- **Historial clínico y diagnósticos**: consulta del historial médico/odontológico y registro de diagnósticos (`HistorialActivity`, `HistorialClinicoActivity`, `VerHistorialClinicoActivity`, `RegistrarDiagnosticoActivity`).
- **Gestión de inventario**: visualización y control de insumos de la clínica (`InventarioActivity`).
- **Conexión con backend REST**: comunicación mediante **Retrofit + Gson** con soporte local SQLite (`RetrofitClient`, `ApiService`, `DatabaseHelper`).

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