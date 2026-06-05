# Baby Monitor - Audio en tiempo real

App Android + servidor Python para monitoreo de audio con **consentimiento explícito**.

---

## Arquitectura

```
[Emisor Android] --WebSocket--> [Servidor FastAPI] --WebSocket--> [Receptor Android]
```

---

## Servidor (Python)

### Instalación
```bash
cd server
pip install -r requirements.txt
```

### Ejecución
```bash
uvicorn main:app --host 0.0.0.0 --port 8000
```

El servidor expone:
- `GET /` — estado de conexiones
- `WS /ws/emitter` — conexión del dispositivo emisor
- `WS /ws/receiver` — conexión del dispositivo receptor

---

## App Android

### Estructura
```
android/
├── app/
│   ├── build.gradle
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/com/babymonitor/app/
│       │   ├── ui/
│       │   │   ├── ConsentActivity.kt   ← pantalla de consentimiento
│       │   │   ├── MainActivity.kt      ← selección de modo + URL
│       │   │   ├── EmitterActivity.kt   ← captura y transmite audio
│       │   │   └── ReceiverActivity.kt  ← recibe y reproduce audio
│       │   └── service/
│       │       └── AudioStreamService.kt ← servicio en primer plano
│       └── res/layout/
│           ├── activity_consent.xml
│           ├── activity_main.xml
│           ├── activity_emitter.xml
│           └── activity_receiver.xml
└── build.gradle
```

### Ejecutar sin Android Studio (Windows)

Requisitos:
- JDK 17 (o superior)
- Android SDK Command-line Tools
- Platform Tools (ADB)
- Build-Tools 34

1. Instalar JDK 17:
```powershell
winget install EclipseAdoptium.Temurin.17.JDK
```

2. Instalar Android SDK CLI (sin Android Studio):
- Descarga "Command line tools only" desde la web oficial de Android.
- Extrae en, por ejemplo:
  `C:\Android\cmdline-tools\latest\`

3. Configurar variables de entorno (PowerShell):
```powershell
setx ANDROID_SDK_ROOT "C:\Android"
setx Path "$env:Path;C:\Android\platform-tools;C:\Android\cmdline-tools\latest\bin"
```

4. Cerrar y abrir PowerShell, luego instalar paquetes SDK:
```powershell
sdkmanager --licenses
sdkmanager "platform-tools" "platforms;android-34" "build-tools;34.0.0"
```

5. Crear `android/local.properties`:
```properties
sdk.dir=C:\\Android
```

6. Compilar APK debug (desde la carpeta `android/`):
```powershell
gradle :app:assembleDebug
```

7. Instalar en el celular/emulador conectado:
```powershell
adb install -r .\app\build\outputs\apk\debug\app-debug.apk
```

8. Abrir la app:
```powershell
adb shell monkey -p com.babymonitor.app -c android.intent.category.LAUNCHER 1
```

Si quieres usar Gradle Wrapper (`gradlew`) en lugar de Gradle global:
```powershell
gradle wrapper
.\gradlew.bat :app:assembleDebug
```

### Instalacion en celular sin configurar servidor

Objetivo: que cualquier celular descargue la APK y funcione sin escribir URL.

1. Despliega el servidor una sola vez en internet (Render, Railway, VPS, etc.).
2. En [android/app/build.gradle](android/app/build.gradle) cambia `DEFAULT_SERVER_URL` por tu URL real.
3. Compila una APK nueva:
```powershell
cd android
gradle :app:assembleRelease
```
4. Publica la APK para descarga directa (GitHub Releases, Drive con enlace directo, sitio web).
5. Comparte el enlace o QR. El usuario instala y solo elige modo Emisor/Receptor.

Con esto no hay configuracion manual del servidor en el celular.

### Uso
1. Instala la app en **ambos** dispositivos.
2. Inicia el servidor y anota su IP local (ej: `http://192.168.1.10:8000`).
3. En el **dispositivo emisor** (habitación): abre la app → acepta el aviso de consentimiento → selecciona "Emisor" → ingresa la URL → Conectar → Iniciar transmisión.
4. En el **dispositivo receptor** (cuidador): abre la app → acepta → selecciona "Receptor" → ingresa la URL → Conectar → Iniciar escucha.

---

## Permisos Android requeridos
| Permiso | Motivo |
|---|---|
| `RECORD_AUDIO` | Captura de micrófono (solo en modo Emisor) |
| `INTERNET` | Conexión WebSocket al servidor |
| `FOREGROUND_SERVICE` | Mantener el servicio activo en segundo plano |
| `WAKE_LOCK` | Evitar que el dispositivo se duerma durante la transmisión |

---

## Para producción / uso fuera de red local
- Despliega el servidor en un VPS o usa **ngrok** para exponer el puerto:
  ```bash
  ngrok http 8000
  ```
- Usa la URL HTTPS/WSS que ngrok proporciona en la app.
