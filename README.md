# Crocanti Chicken · App REPARTIDOR

Aplicación Android para repartidores: turno, pedidos asignados, ruta, ETA,
ubicación, evidencia fotográfica y cobro con QR.

Forma parte del sistema **Crocanti Chicken** junto con CLIENTE, ADMIN, el
backend REST con Neon PostgreSQL y el CRM web.

## Arquitectura

Patrón **MVVM + Offline-First** con Kotlin y Jetpack Compose:

```text
Compose Screen
     │
     ▼
ViewModel (StateFlow / mutableStateOf)
     │
     ▼
Repository ──────────────► Retrofit + JWT ──────► API REST
     │                                              │
     ▼                                              ▼
Room (pedidos, ubicación, cola)                Neon PostgreSQL
     │
     ▼
Sync / ubicación / evidencia / QR
```

Capas:

- `ui/screens` → login, registro, turno, pedidos, detalle, ruta y evidencia.
- `viewmodel` → estado de UI y acciones.
- `data/repository` → pedidos, autenticación y sincronización.
- `data/local` → Room: pedidos asignados y operaciones pendientes.
- `data/remote` → Retrofit, DTOs, ETA y TokenStore.
- `data/session` → sesión local.
- `util` → reglas de repartidor, registro, imágenes y ubicación.
- `ui/components` → estado, QR real y mapa de ruta.

## Funcionalidades

- Login y registro de repartidor con código de invitación.
- Activación de turno y disponibilidad.
- Pedidos asignados y detalle de cada entrega.
- Ruta en Google Maps con tienda, entrega y posición actual.
- ETA y rango estimado de llegada.
- Registro de ubicación mientras el turno está activo.
- Evidencia con cámara o galería y `FileProvider`.
- Cobro con QR real generado con ZXing.
- Confirmación de entrega y estados del pedido.
- Cola local para operaciones sin conexión.

## Requisitos

- Android Studio reciente.
- JDK 17 o 21.
- Android SDK 37.
- Backend Crocanti por HTTPS (Render) o local.
- Google Maps API key para el mapa (opcional; sin ella se muestra un aviso).

## Cómo ejecutar

```powershell
git clone https://github.com/46855344-ux/REPARTIDOR_APP.git
cd REPARTIDOR_APP
```

Crea `local.properties` con tu SDK y la clave de Maps
(**no lo subas al repositorio**):

```properties
sdk.dir=C:\\Users\\TU_USUARIO\\AppData\\Local\\Android\\Sdk
MAPS_API_KEY=TU_CLAVE_AQUI
```

Compila contra Render:

```powershell
.\gradlew.bat :app:assembleDebug
```

O contra el backend local:

```powershell
.\gradlew.bat :app:assembleDebug -PbaseUrl=http://127.0.0.1:3000/
adb reverse tcp:3000 tcp:3000
```

Instala el APK:

```powershell
adb install -r app\build\outputs\apk\debug\app-debug.apk
```

### Pruebas

```powershell
.\gradlew.bat :app:testDebugUnitTest
```

Cubren etiquetas y estados, clasificación de errores offline y validación del
registro de repartidor.

## Capturas

Icono de la app:

<img src="docs/capturas/icono.png" alt="Icono REPARTIDOR" width="120">

Splash de la aplicación en Android:

![Splash REPARTIDOR](docs/capturas/splash.png)

## Estructura del proyecto

```text
app/src/main/java/com/example/crocanti_chiken_s5/
├── data/
│   ├── local/          # Room, DAOs, entidades
│   ├── remote/         # RetrofitRepartidor, DTOs, TokenStore
│   ├── repository/
│   └── session/
├── di/
├── ui/                 # screens, components, navigation, theme
├── util/
├── viewmodel/
└── worker/             # si aplica
```

## Seguridad

- No se versionan `.env`, `local.properties`, keystores ni claves.
- La `MAPS_API_KEY` se inyecta desde `local.properties`.
- El JWT se envía como `Authorization: Bearer <token>`.
- El registro exige código de invitación controlado por el backend.

## Repositorios relacionados

- [CLIENTE](https://github.com/46855344-ux/WallpaCrocante_Cliente)
- [ADMIN](https://github.com/46855344-ux/S8_ADMIN)
- [Backend + CRM](https://github.com/46855344-ux/crocanti_ML_ETA_PBI)
