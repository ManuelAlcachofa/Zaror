# Zaror — Gestión de arriendos y transparencia financiera

Aplicación Android para la **Junta de Vecinos Población Zaror**: permite solicitar y administrar el
arriendo de la sede comunitaria y publicar las finanzas de la Junta de forma transparente.

Proyecto de la asignatura **DSY1105 – Desarrollo de Aplicaciones Móviles** (DUOC UC).
Todos los datos son **ficticios** y la app **no incluye pasarelas de pago**.

## Funcionalidades

| Módulo | Qué permite |
|---|---|
| **Perfiles** | Tres roles: Vecino, Tesorería y Directiva. Inicio de sesión y registro público (crea solo vecinos). |
| **Reservas** | El vecino solicita arriendos con selectores de fecha y hora, y edita o elimina los suyos mientras estén pendientes. La directiva los confirma o rechaza. No se confirman dos arriendos que se solapen. |
| **Finanzas** | Ingresos, gastos y saldo visibles para todos (transparencia). Solo tesorería registra, edita y elimina movimientos. |
| **Comprobantes** | Tesorería adjunta una foto con la cámara a cada movimiento; cualquier perfil puede verla. |
| **Informe mensual** | Resumen de ingresos, gastos y saldo por mes, con opción de compartirlo como texto. |
| **Indicadores económicos** | El Inicio muestra la UF y el dólar del día desde la API pública `mindicador.cl` (Retrofit). Sin conexión muestra el último valor guardado. |
| **Microservicio** | Directiva y Tesorería sincronizan usuarios, reservas y movimientos con un servicio Spring Boot (repositorio `backend_zaror`). Si el servidor no responde, la app sigue funcionando con su base local. |
| **Usuarios** | La directiva crea, edita y elimina cuentas. Siempre queda al menos una directiva. |
| **Notificaciones** | Aviso al confirmar o rechazar una reserva, al registrar un pago y recordatorio el día anterior a un arriendo confirmado (09:00). |

### Permisos por perfil

| Acción | Vecino | Tesorería | Directiva |
|---|:-:|:-:|:-:|
| Ver finanzas e informe mensual | ✔ | ✔ | ✔ |
| Solicitar reservas | ✔ | | ✔ |
| Editar/eliminar las propias mientras están pendientes | ✔ | | ✔ |
| Confirmar / rechazar reservas, editar o eliminar cualquiera | | | ✔ |
| Registrar, editar y eliminar movimientos | | ✔ | |
| Compartir el informe mensual | | ✔ | ✔ |
| Administrar usuarios | | | ✔ |

## Usuarios de prueba

Se cargan automáticamente la primera vez que se abre la app. Clave de todos: `1234`.

| Usuario | Perfil |
|---|---|
| `vecina1`, `vecino2` | Vecino |
| `tesorero` | Tesorería |
| `secretaria` | Directiva |

## Arquitectura

Patrón **MVVM** con capa de repositorio, sin dependencias entre la interfaz y la base de datos:

```
ui/ (Compose)  →  viewmodel/  →  data/Repositorio  →  Room (DAOs)
                                      ↑
                          model/ (entidades) y util/ (lógica pura)
```

- **`model/`**: una clase por archivo (entidades Room y enums).
- **`data/`**: `AppDatabase`, un DAO por entidad y `Repositorio`, que concentra las reglas de negocio.
- **`viewmodel/`**: estado con `StateFlow`, validación de formularios y llamadas al repositorio.
- **`ui/`**: pantallas con Jetpack Compose y Material 3, navegación con Navigation Compose.
- **`util/`**: lógica sin dependencias de Android (formato de montos, validaciones, informe, textos de avisos), por eso se prueba con JUnit.

## Tecnologías

Kotlin 2.2 · Jetpack Compose · Material 3 · Navigation Compose · Room (con KSP) · ViewModel + StateFlow · Retrofit + Gson · FileProvider (cámara) · AlarmManager y notificaciones locales.

Requisitos: Android 8.0 (API 26) o superior.

## Cómo ejecutarla

1. Abrir la carpeta del proyecto en **Android Studio** y esperar la sincronización de Gradle.
2. Elegir un emulador o un celular con depuración USB y presionar **Run**.
3. Ingresar con alguno de los usuarios de prueba.

## Pruebas unitarias

Las pruebas están en `app/src/test` y cubren la lógica pura: formato de montos, validaciones,
resumen financiero, informe mensual, comprobantes, textos y recordatorios, y las reglas del
repositorio (reservas sin solapes, permisos, usuarios, movimientos).
Se ejecutan con *Run* sobre la carpeta `test` o con `./gradlew test`.
No cubren la interfaz ni el SQL de Room.

## Microservicio (Spring Boot): usuarios, reservas y finanzas

Vive en un repositorio aparte: **`backend_zaror`** (ver su README para ejecutarlo y la lista de endpoints).

1. Levantar el servicio en el PC (`http://localhost:8080`).
2. En la app, entrar como `secretaria` o `tesorero` → *Inicio* → tarjeta **Servidor** → **Sincronizar**.
3. Con el emulador, la dirección por defecto (`10.0.2.2:8080`) funciona. En un celular, botón **Dirección** e ingresar la IP del PC.

## Generar el APK firmado (release)

1. Crear un keystore (por ejemplo con Android Studio: *Build → Generate Signed App Bundle / APK*).
2. Crear en la raíz del proyecto un archivo `keystore.properties` (no se sube a GitHub):

   ```properties
   storeFile=keystore/zaror-release.jks
   storePassword=...
   keyAlias=zaror
   keyPassword=...
   ```
3. En *Build Variants* elegir `release` y usar *Build → Build APK(s)*.
   El archivo queda en `app/build/outputs/apk/release/app-release.apk`.

## Limitaciones conocidas

- Las claves se guardan en texto plano: es una demo académica. En producción irían cifradas con hash y sal.
- Los datos viven solo en el teléfono (Room). Las notificaciones se muestran en el mismo dispositivo donde ocurre la acción.
- Los recordatorios programados se pierden si el teléfono se reinicia.
- La sincronización con el microservicio solo envía y recibe elementos nuevos (usuarios, reservas y movimientos); editar o eliminar en la app no se refleja en el servidor, y las fotos no se envían.
- El servicio no tiene autenticación y la app usa `http` sin cifrar (`usesCleartextTraffic`): es una demo local, no para producción.
