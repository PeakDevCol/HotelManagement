# Hotel Management

App interna del Hotel Juan Majestic: pedidos, balance, asistencia, reservas, limpieza y mantenimiento.
Kotlin Multiplatform + Compose Multiplatform para **Android, iOS y escritorio**, con Firebase como backend.

El alcance, los requisitos y la hoja de ruta están en el [PRD](docs/PRD.md).

## Módulos

| Módulo | Qué contiene |
|---|---|
| `shared` | Código común: dominio, datos (Firebase vía [GitLive](https://github.com/GitLiveApp/firebase-kotlin-sdk)), Koin y la UI en Compose. |
| `androidApp` | Punto de entrada Android (`MainActivity`). |
| `desktopApp` | Punto de entrada de escritorio (JVM): macOS, Windows y Linux. |
| `iosApp` | Proyecto de Xcode (no es un módulo de Gradle). Firebase iOS se añade con Swift Package Manager. |

Dentro de `shared/src/commonMain`:

```
domain/   modelos, interfaces de repositorio y casos de uso (sin dependencias de plataforma)
data/     implementaciones con Firebase y DTOs de Firestore
di/       módulos de Koin
ui/       tema, navegación y pantallas
```

## Requisitos

- Android Studio reciente (JDK 17 o superior). Gradle 9.6.1 y AGP 9.4.
- Xcode 26 o superior para iOS.

## Configuración de Firebase

Hay dos proyectos de Firebase (PRD, RNF-19): **producción**, `hotelmanagementpdc`, el del hotel, y **desarrollo**, `hotelmanagementpdc-dev`, donde se hacen las pruebas.
La app de desarrollo se instala junto a la del hotel (bundle id con `.dev` y nombre "Hotel Pruebas") y dice "pruebas" junto a la versión.

Los archivos de configuración de Firebase **no se suben al repo** (están en `.gitignore`).
Descárgalos desde la consola de Firebase de cada proyecto:

| Plataforma | Desarrollo | Producción |
|---|---|---|
| Android | `androidApp/src/dev/google-services.json` (app `com.peakdevcol.project.hotelmanagement.dev`) | `androidApp/src/prod/google-services.json` (app `com.peakdevcol.project.hotelmanagement`) |
| Escritorio | `desktopApp/firebase.dev.properties`, con los datos de la app Web "Escritorio" (copia `desktopApp/firebase.properties.example`) | `desktopApp/firebase.properties`, igual |
| iOS | `iosApp/iosApp/GoogleService-Info-Dev.plist` (bundle id `com.peakdevcol.project.hotelmanagement.dev`), para Debug | `iosApp/iosApp/GoogleService-Info.plist` (bundle id `com.peakdevcol.project.hotelmanagement`), para Release |

El escritorio lee su archivo al compilar y genera las opciones en `desktopApp/build/`.

Cada plataforma tiene su propia API key, restringida a esa plataforma (PRD, S2).
Sin el archivo, las apps compilan y arrancan igual, pero con Firebase desactivado. Así compila el CI.

## Ejecutar

```bash
# Android: desarrollo (installProdDebug para producción)
./gradlew :androidApp:installDevDebug

# Escritorio: desarrollo (con -Pfirebase.env=prod, producción)
./gradlew :desktopApp:run

# Tests del código compartido
./gradlew :shared:allTests :shared:testAndroidHostTest :desktopApp:test
```

iOS: abre `iosApp/iosApp.xcodeproj` en Xcode y ejecuta el esquema `iosApp`. En Debug usa desarrollo, y en Release, producción.
Para un dispositivo físico, pon tu `TEAM_ID` en `iosApp/Configuration/Config.xcconfig`.

## Flujo de trabajo (Gitflow)

- `main`: producción. Solo recibe merges de `release/*` y `hotfix/*`.
- `develop`: integración.
- `feature/<nombre>`: sale de `develop` y vuelve a `develop` mediante un Pull Request.
- `release/x.y.z`: sale de `develop` y se fusiona en `main` y `develop`, con el tag `vX.Y.Z`.
- `hotfix/<nombre>`: sale de `main` y se fusiona en `main` y `develop`.
- `task/<nombre>`: trabajo que no es código, como la documentación. Sale de `develop` y vuelve a `develop` mediante un Pull Request.

### Nombres de ramas

`tipo/modulo-cambio`: el tipo es uno de los de arriba, y después van el módulo y lo que cambia.

- En inglés, en minúsculas y con guiones, de dos a cuatro palabras. Si el cambio es de toda la app, va solo lo que cambia.
- Sin nombres generados, de personas ni fechas, y sin el ID del requisito: el ID va en los commits y en el PR.
- Si un cambio sale en varios PR, termina en número: `feature/reservations-1`, `feature/reservations-2`.
- Una subida de versión va en `task/version-x.y.z`.

| Bien | Mal |
|---|---|
| `feature/home-pending-list` | `claude/dreamy-fermi-yqr7n2` |
| `feature/reservations-day-panel` | `home` |
| `task/version-0.9.11` | `feature/RF-EST-07` |

El título del PR sigue la forma de los commits, en inglés y con el ID: `RF-EST-07: a late check-out asks which day the guest left`.
