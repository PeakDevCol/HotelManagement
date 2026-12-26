# CLAUDE.md

Guía para trabajar en este repositorio. **Qué** construir está en `docs/PRD.md`; aquí está **cómo**.

## Proyecto
App interna de gestión hotelera del Hotel Juan Majestic: pedidos, balance, asistencia, reservas, limpieza y mantenimiento.

- Kotlin Multiplatform + Compose Multiplatform: Android, escritorio (JVM) e iOS.
- Backend: Firebase Authentication y Cloud Firestore, a través de GitLive `firebase-kotlin-sdk`.
- Inyección de dependencias: Koin.
- Plan de Firebase: **Spark (gratuito)**. No usar Cloud Functions, Cloud Storage ni nada que exija el plan Blaze (PRD, sección 7).
- Dos proyectos de Firebase (RNF-19): producción, `hotelmanagementpdc`, el del hotel; y desarrollo, `hotelmanagementpdc-dev`, donde se hacen las pruebas. Cada plataforma elige el proyecto al compilar, y si no se dice otra cosa, es desarrollo.

## El PRD es la fuente de verdad
- Cada requisito tiene un ID: `RF-ORD-04`, `RNF-10`, `S7`, `V2`, etc.
- Antes de un hito, lee en `docs/PRD.md` la fila del hito (sección 10), sus requisitos (sección 6), el modelo de datos (sección 8) y sus validaciones (sección 12). No hace falta leer el PRD completo.
- Si un requisito es ambiguo o falta una decisión de negocio, **no la tomes**: pregunta. La respuesta se anota en el PRD (secciones 12 y 13).

## Estructura
| Módulo | Contenido |
|---|---|
| `shared` | Todo el código común: dominio, datos y UI |
| `androidApp` | Punto de entrada Android |
| `desktopApp` | Punto de entrada de escritorio (JVM) |
| `iosApp` | Proyecto de Xcode |

## Arquitectura: Clean Architecture + MVI
Capas dentro de `shared`, con las dependencias apuntando hacia el dominio: `presentation` → `domain` ← `data`. El dominio no depende de nadie.

- **domain:** entidades, casos de uso e interfaces de repositorio. Las reglas de negocio (totales, transiciones de estado, día operativo) viven aquí. Kotlin puro: sin Firebase, sin Compose y sin APIs de plataforma.
- **Casos de uso:** uno por acción de negocio (`CloseOrderUseCase`, `RegisterPaymentUseCase`), con un solo método público (`operator fun invoke`). La presentación llama a casos de uso, nunca a repositorios.
- **data:** implementaciones de los repositorios con GitLive, DTOs de Firestore y mappers a entidades del dominio. Todo el acceso a Firebase vive aquí, para poder cambiar de librería sin tocar el resto (PRD, R7).
- **presentation (MVI), en el paquete `ui`:** cada pantalla tiene cuatro piezas, con el nombre de la pantalla como prefijo (`OrdersState`, `OrdersIntent`, `OrdersEffect`, `OrdersViewModel`):
    - `State`: data class inmutable con todo lo que la pantalla muestra.
    - `Intent`: sealed interface con todo lo que el usuario puede hacer.
    - `Effect`: sealed interface para eventos de una sola vez, como navegar o mostrar un mensaje.
    - `ViewModel`: recibe los intents por un único punto de entrada (`onIntent`), expone el estado como `StateFlow<State>` y los efectos como un `Flow<Effect>`. El estado solo cambia dentro del ViewModel.
- **Pantallas:** en Compose, solo dibujan el `State` y envían `Intent`. No tienen lógica ni llaman a casos de uso.
- **Koin:** las dependencias se reciben por constructor y se enlazan en módulos de Koin; no se instancian a mano dentro de las clases.
- **Plataforma:** lo que depende de cada plataforma (ubicación, archivos locales) va con `expect`/`actual`, detrás de una interfaz del dominio.
- Si una pantalla existente no sigue este patrón, se adapta cuando se modifique, no en un cambio aparte.

## Diseño (sistema Majestic, RNF-18)
- La referencia es el sistema de diseño Majestic (enlace en el PRD, sección 13), y la implementación vive en `shared/.../ui/designsystem`.
- Las pantallas usan solo sus componentes y valores: `MajesticTheme.colors`, `MajesticTheme.typography`, `MajesticSpacing`, `MajesticRadius` y `MajesticSizes`. Nada de colores, tamaños de letra ni radios sueltos. Si falta algo, primero se agrega al sistema.
- Nada se sale de su contenedor ni queda encima de otro elemento:
  - Los textos llevan `maxLines` y `TextOverflow.Ellipsis`, y el texto que se acorta lleva `weight`.
  - El dinero va con `AmountText`, que se reduce sin cortarse.
  - Las grillas usan `GridCells.Adaptive` y los grupos de chips o botones, `FlowRow`.
  - Una fila que se desplaza de lado nunca se encoge en alto.
- Todo componente nuevo del sistema se agrega a `DesignSystemLayoutTest` (`shared/src/jvmTest`), que lo revisa a 320, 360 y 720 dp y con la letra al 130 %.
- Toda pantalla nueva se agrega a `ScreensLayoutTest`, con datos largos a propósito, a 320, 360, 720 y 1.024 dp. Para eso cada pantalla tiene su `…Content(state, onIntent)` sin ViewModel.
- La navegación es por área (RF-AUTH-05): una sección nueva entra en `AppSection` y en la barra de su área (`navigationFor`), no en un menú.
- Para revisarlos a ojo: `MAJESTIC_SNAPSHOTS=/tmp/majestic ./gradlew :shared:jvmTest --tests '*LayoutTest*'` guarda una imagen de cada componente y de cada pantalla, en tema claro y oscuro.

## Principios SOLID
- **Responsabilidad única:** una clase, una razón para cambiar. Un caso de uso por acción, un ViewModel por pantalla y un repositorio por agregado (pedidos, pagos, habitaciones, etc.).
- **Abierto/cerrado:** el comportamiento nuevo se agrega con implementaciones nuevas, no con más `if` por tipo. Por ejemplo, la marcación desde el celular y desde el computador autorizado son dos implementaciones de una misma interfaz.
- **Sustitución de Liskov:** cualquier implementación de una interfaz, la de Firebase o un fake de test, cumple el mismo contrato ante el dominio.
- **Segregación de interfaces:** interfaces pequeñas y específicas. Nada de un repositorio que lo hace todo.
- **Inversión de dependencias:** el dominio define las interfaces y las capas externas las implementan.

## Código legible
- El código se explica solo: nombres claros y completos, sin abreviaturas, y funciones cortas con una sola tarea.
- Los comentarios solo explican un porqué que no se ve en el código, como una regla de negocio poco obvia o una limitación de Firebase, citando el ID del PRD si aplica. Nunca repiten lo que el código ya dice.
- No dejes código comentado ni `TODO` sin un ID del PRD.
- Prefiere la inmutabilidad (`val`, data classes, colecciones de solo lectura) y las funciones puras en el dominio.
- Si una clase o un archivo crece mucho, probablemente tiene más de una responsabilidad: divídelo.

## Comandos
```bash
# Tests: obligatorio antes de dar por terminada cualquier tarea
./gradlew :shared:allTests :shared:testAndroidHostTest :desktopApp:test

# Compilar (RNF-19: Android tiene los flavors dev y prod)
./gradlew :androidApp:assembleDevDebug                  # desarrollo; assembleProdRelease es el APK del hotel
./gradlew :desktopApp:assemble                          # desarrollo; con -Pfirebase.env=prod, producción
./gradlew :shared:linkDebugFrameworkIosSimulatorArm64   # código común para iOS, solo en macOS

# Ejecutar la app de escritorio (desarrollo; con -Pfirebase.env=prod, producción)
./gradlew :desktopApp:run
```
La app iOS completa se compila desde Xcode (`iosApp/`) en macOS: Debug usa desarrollo y Release, producción. Si no estás en macOS, dilo en vez de asumir que compila.
El CI (`.github/workflows/ci.yml`) corre los tests y compila Android y escritorio en cada PR hacia `develop`, sin `google-services.json`.

## Sesiones en la nube (claude.ai/code y la app móvil)
Una sesión en la nube parte de un clon limpio del repo: no tiene los archivos ignorados por git ni lo que haya en el computador de quien desarrolla.

- **Entorno:** el script `scripts/cloud-setup.sh` instala el SDK de Android. El entorno debe permitir el dominio `dl.google.com` y definir `ANDROID_HOME=/opt/android-sdk`.
- **Qué se puede hacer:** código, tests (`./gradlew :shared:allTests :shared:testAndroidHostTest :desktopApp:test`), compilar Android y escritorio, y abrir PR. iOS no compila ahí: dilo en el PR.
- **Firebase:** sin los archivos de configuración, las apps arrancan con Firebase desactivado. Una sesión en la nube solo trabaja con el proyecto de desarrollo: si el entorno define `FIREBASE_DEV_DESKTOP_APP_ID`, `FIREBASE_DEV_DESKTOP_API_KEY`, `FIREBASE_DEV_DESKTOP_PROJECT_ID` y `FIREBASE_DEV_DESKTOP_STORAGE_BUCKET`, crea `desktopApp/firebase.dev.properties` con ellas (ver `desktopApp/firebase.properties.example`) y nunca lo subas.
- **Lo que queda para una sesión en el computador:** publicar reglas, comprobarlas con peticiones reales, probar los casos de uso contra Firestore y revisar las pantallas. Un PR hecho en la nube lo dice en "No verificado" y no se fusiona hasta esa comprobación.
- **Contexto:** el estado del proyecto está en la sección 10 del PRD y las decisiones en la 13. No hay más memoria que la del repo.

## Convenciones
- Código e identificadores en inglés. Textos que ve el usuario en español de Colombia.
- Dinero en pesos como `Long`, nunca `Double`. Se muestra con `formatPesos` (`$24.500`).
- Fechas: se guardan con la hora del servidor, y se muestran y agrupan en `America/Bogota` por día operativo (configurable, 6:00 a. m. por defecto).
- Colecciones, campos y valores de estado de Firestore: exactamente los de la sección 8 del PRD (`in_progress`, `closedBy`, `RoomNights`, etc.).
- Pedidos, pagos, reservas, marcaciones y tareas no se borran: se cancelan con un motivo y quedan en el historial.
- Los cambios de estado, y todo lo que toca dinero o disponibilidad de habitaciones, van en transacciones de Firestore.
- Consultas acotadas: listeners solo sobre lo abierto y reportes solo del rango elegido. La cuota gratuita es de 50.000 lecturas al día.
- Sin conexión: respeta qué se permite y qué no según RNF-04 del PRD.

## Firestore
- Las reglas van en `firestore.rules` y los índices en `firestore.indexes.json`, en la raíz del repo. Se crean en el hito M2 (S3). Si un cambio necesita un permiso o un índice nuevo, actualízalos en el mismo PR.
- No hay tests automáticos de las reglas (S7, descartados). Cuando cambien, deja en el PR la lista de casos por rol y por cambio de estado que una persona debe revisar en el simulador de reglas de la consola antes de publicarlas.
- Las reglas y los índices nuevos van primero al proyecto de desarrollo, donde Claude puede publicarlos y comprobarlos con peticiones reales (RNF-19). Después, una persona los publica en producción.
- Los permisos se aplican en las reglas, no solo en la UI.

## Tests
- Todo caso de uso y todo ViewModel nuevo lleva tests en `shared/src/commonTest`.
- En un ViewModel se prueba que, dado un estado y un intent, salen el estado y los efectos esperados.
- En los tests, los repositorios se reemplazan por fakes. No uses Firebase real.
- Un bug corregido lleva un test que lo reproduce.

## Flujo de trabajo (Gitflow)
- Ramas: `main`, `develop`, `feature/*`, `release/*`, `hotfix/*` y `task/*` para trabajo que no es código.
- Un hito, una rama desde `develop`, con el nombre que da la sección 10 del PRD (por ejemplo, `feature/current-orders`).
- Nombres de ramas: `tipo/modulo-cambio`, en inglés, en minúsculas y con guiones, de dos a cuatro palabras (`feature/home-pending-list`, `task/version-0.9.11`). Las reglas y los ejemplos están en el README, "Nombres de ramas".
- Nunca subas una rama con un nombre generado, como `claude/dreamy-fermi-yqr7n2`. Si la sesión empezó en una, renómbrala antes del primer push: `git branch -m feature/<modulo-cambio>`. Si el entorno no deja subir otro nombre, avisa antes de subirla.
- Antes de escribir código, propón un plan y espera la aprobación.
- Al empezar un hito, resuelve primero sus validaciones (V1 a V9) y reporta el resultado.
- Commits pequeños, en inglés, que citen el ID: `RF-CUR-04: close the bill of an order`.
- El PR va hacia `develop` y lista los IDs que cubre.
- Al terminar, cumple la definición de terminado (PRD, sección 11) y actualiza en el PRD el estado de los requisitos.

## Nunca
- Subir secretos: `google-services.json`, `GoogleService-Info.plist` y `GoogleService-Info-Dev.plist`, `firebase.properties` y `firebase.dev.properties`, keystores, tokens o claves.
- Desplegar reglas o índices, borrar datos o cambiar la configuración del proyecto de Firebase de producción. Eso lo hace una persona. En el de desarrollo, Claude puede publicar reglas e índices, cambiar la configuración y borrar los datos que dejen sus comprobaciones (decisión del 2026-12-17).
- Hacer push directo a `main` o `develop`, forzar un push o reescribir el historial.
- Agregar una dependencia sin preguntar. Si se aprueba, tiene que soportar Android, iOS y JVM.
- Usar Cloud Functions, Cloud Storage u otro servicio que exija el plan Blaze.
- Guardar contraseñas en Firestore, o coordenadas de la ubicación de los empleados.
