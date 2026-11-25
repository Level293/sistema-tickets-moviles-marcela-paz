# MPAZ Ticket

Aplicación Android para registrar y hacer seguimiento a solicitudes de mantención de la Escuela Escritora Marcela Paz.

## Qué resuelve

La app reúne los reportes de infraestructura, tecnología y mobiliario. Cada reporte tiene código, ubicación, descripción, foto opcional, prioridad, responsable, estado y un historial con fechas y comentarios. Usa datos ficticios para la demostración y no solicita ubicación GPS.

Para preparar la presentación individual, revisa [el guion de defensa](docs/DEFENSA.md).

## Perfiles de demostración

- **Solicitante:** crea tickets, consulta el avance y puede cancelar un ticket pendiente.
- **Encargado/a de TI:** revisa la bandeja, define prioridad, asigna, comenta, cambia estados y elimina reportes.
- **Mantenimiento:** consulta los tickets asignados a su nombre, registra comentarios, adjunta evidencia de la reparación y marca los tickets como solucionados.

El selector de perfil durante el registro sirve para probar los flujos académicos. No es un sistema de autenticación para uso institucional.

## Tecnologías y estructura

- Android: Kotlin, Jetpack Compose, Material 3, Room, Retrofit y corrutinas.
- Arquitectura móvil: pantallas Compose, `TicketViewModel`, `TicketRepository`, servicios Retrofit y almacenamiento local Room.
- Microservicio: Spring Boot, Spring Data JPA y base H2 persistente en archivo.
- API externa: JSONPlaceholder (`GET https://jsonplaceholder.typicode.com/posts/1`), visible en la tarjeta de inicio.
- Pruebas: JUnit y MockK en la app; JUnit y Mockito en el microservicio; Compose UI Test para el formulario.

## Ejecutar el microservicio

Usa el JDK de Android Studio para el proyecto. El microservicio usa Java 17 como mínimo. Desde PowerShell, selecciona el JDK de Android Studio si tu entorno todavía no tiene `JAVA_HOME`.

```powershell
$env:JAVA_HOME = 'C:\Program Files\Android\Android Studio\jbr'
.\gradlew.bat -p backend bootRun
```

El servicio escucha en `http://127.0.0.1:8080`. Con `bootRun` la base H2 queda en `backend/data/mpaz-tickets.mv.db`. El endpoint `/api/health` confirma que está activo.

### Endpoints

| Método | Ruta | Uso |
| --- | --- | --- |
| `GET` | `/api/health` | Comprueba que el servicio está activo. |
| `GET` | `/api/tickets` | Lista todo; admite `solicitanteCorreo` o `asignadoA` para filtrar. |
| `GET` | `/api/tickets/{codigo}` | Consulta un ticket y su historial. |
| `GET` | `/api/tickets/{codigo}/historial` | Consulta los cambios y comentarios. |
| `POST` | `/api/tickets` | Crea o sincroniza un ticket. |
| `PUT` | `/api/tickets/{codigo}` | Actualiza estado, prioridad, responsable o comentario. |
| `DELETE` | `/api/tickets/{codigo}` | Elimina un ticket. |

## Ejecutar la app Android

Abre esta carpeta en Android Studio con Android SDK 37 instalado y ejecuta el módulo `app` en un emulador o dispositivo Android 13 o posterior. Android 17 (API 37) está en el canal de preview: en **Tools > SDK Manager**, instala **Android Cinnamon Bun Preview** y **Android SDK Build-Tools 37** siguiendo la [guía oficial](https://developer.android.com/about/versions/17/setup-sdk). La app mantiene el `minSdk` del proyecto inicial (33).

El APK de entrega apunta al emulador (`http://10.0.2.2:8080/`). Para probar la sincronización desde un teléfono físico en la misma red de demostración, inicia el servidor con `MPAZ_BIND_ADDRESS=0.0.0.0` y genera el APK con la dirección local de ese computador en `mpazApiUrl`.

```powershell
# Terminal del servidor
$env:MPAZ_BIND_ADDRESS = '0.0.0.0'
.\gradlew.bat -p backend bootRun

# Otra terminal. Sustituye la IP del ejemplo por la de tu computador.
.\gradlew.bat :app:assembleRelease "-PmpazApiUrl=http://192.168.1.20:8080/"
```

Si el microservicio no está disponible, la app guarda y muestra los tickets en Room. Los cambios pendientes se reintentan al volver a cargar la bandeja. La API externa necesita acceso a internet; si no hay conexión, la app informa que el dato externo no está disponible.

## Pruebas

```powershell
.\gradlew.bat :app:createDebugUnitTestCoverageReport
.\gradlew.bat -p backend test
```

El informe JaCoCo queda en `app/build/reports/coverage/test/debug/index.html`. El informe separa la cobertura por paquete. Las pruebas de Compose requieren un emulador o dispositivo conectado.

La compilación de entrega pasó 17 pruebas locales de Android y 5 del microservicio. JaCoCo midió 91% de instrucciones cubiertas en las reglas de dominio, 95% en el repositorio y 94% en los ViewModels.

En un emulador Android 15 pasaron ambas pruebas instrumentadas, incluida la validación del formulario en Compose. En el APK release se comprobó el registro, el inicio de sesión y el dato de JSONPlaceholder. Con los tres perfiles se creó, asignó, atendió, solucionó y cerró un reporte. Cada cambio se confirmó consultando Spring Boot. El servicio empaquetado también recuperó un ticket y su historial desde H2 después de reiniciarse.

```powershell
.\gradlew.bat connectedDebugAndroidTest
```

## APK release firmado

[Descargar MPAZ Ticket v2.0](entrega/MPAZ-Ticket.apk) · [Verificación de la firma y SHA-256](entrega/verificacion.txt).

La optimización del release está desactivada. La configuración parcial original de R8 provocaba un error de acceso al iniciar Room en el emulador.

La configuración del release lee `keystore/key.properties`. Conserva la configuración local y la llave `.jks` para firmar futuras versiones con la misma identidad. La llave y sus contraseñas se guardan fuera del historial de Git.

El archivo local tiene estas propiedades:

```properties
storeFile=keystore/mpaz-ticket-release.jks
storePassword=...
keyAlias=mpaz-ticket
keyPassword=...
```

Genera el paquete y verifica su firma con Android SDK Build Tools:

```powershell
.\gradlew.bat assembleRelease
apksigner verify --verbose app\build\outputs\apk\release\app-release.apk
```

La app necesita una URL accesible desde el dispositivo para sincronizarse. Para el caso académico se usan identidades y fotos ficticias. El servicio local deja las operaciones sin autenticación remota y los permisos del perfil se aplican en el cliente. El uso institucional requeriría HTTPS y cuentas validadas en el servidor.

## Trabajo colaborativo

Usa mensajes de commit cortos, por ejemplo `Agrega tickets` o `Agrega pruebas`. El archivo [docs/PLANIFICACION.md](docs/PLANIFICACION.md) deja tareas listas para pasarlas al tablero Trello del equipo. Falta completar los nombres de integrantes y adjuntar la evidencia de ese tablero.
