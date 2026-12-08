# Guía del piloto (M16)

Cómo se prepara, se hace y se cierra el piloto de la versión 1.0.0 del Hotel Juan Majestic. Las decisiones están en el PRD (sección 13, decisiones 1A a 8A de M16).

| | |
|---|---|
| **Qué entra** | Todo el hotel a la vez: recepción, restaurante y bar, caja, limpieza, mantenimiento y asistencia (1A). |
| **Cuánto dura** | Dos semanas (2A). |
| **Fechas** | Pendientes (P38). |
| **Papel** | Las comandas y los registros en papel siguen en paralelo, y en varios turnos se comparan con la app (3A, O1). |
| **Datos** | El proyecto de Firebase de producción. Antes de empezar se borran los datos de prueba y se cargan los reales; lo que se registre en el piloto queda (4A). |
| **Versiones** | 0.9.1, 0.9.2 y así, cada una instalada encima de la anterior. Al final, 1.0.0 (5A). |
| **Instalador de Windows** | Lo genera GitHub Actions (6A). |
| **Fallas** | En la hoja "Fallas del piloto" (7A). |
| **Salida** | Con las tres condiciones de la sección 9 (8A). |

## 1. Antes de empezar

Todo esto lo hace una persona; ninguno de estos pasos se hace desde una sesión de Claude.

### 1.1 La llave del APK (decisión del 2026-11-17)
1. Crear la llave una sola vez, en un computador con Java, fuera de la carpeta del repositorio:
   ```bash
   keytool -genkeypair -v -keystore hotel-juan-majestic.jks -alias hotel-juan-majestic -keyalg RSA -keysize 4096 -validity 10000
   ```
   `keytool` pide la contraseña y los datos del certificado. La contraseña no se escribe en ningún chat ni archivo del repositorio.
2. Guardar una copia de `hotel-juan-majestic.jks` y de su contraseña fuera del computador, por ejemplo en un gestor de contraseñas. **Sin esa llave no se puede actualizar la app instalada sin desinstalarla.**
3. Copiar `androidApp/keystore.properties.example` a `androidApp/keystore.properties` (no se sube al repositorio) y llenarlo.
4. Ver la huella SHA-1 de la llave:
   ```bash
   keytool -list -v -keystore hotel-juan-majestic.jks -alias hotel-juan-majestic
   ```
5. Agregar esa SHA-1:
   - En Firebase: Configuración del proyecto → Tus apps → la app Android → "Agregar huella digital".
   - En Google Cloud: APIs y servicios → Credenciales → la key de Android → Restricciones de aplicaciones → agregar el paquete `com.peakdevcol.project.hotelmanagement` con la SHA-1 nueva.

   Sin esto, el APK firmado no puede iniciar sesión.

### 1.2 Los secretos del instalador de Windows (decisión 6A)
En GitHub: el repositorio → Settings → Secrets and variables → Actions → "New repository secret". Se agregan cuatro, con los valores de `desktopApp/firebase.properties`:

| Secreto | Valor de `firebase.properties` |
|---|---|
| `FIREBASE_DESKTOP_APP_ID` | `applicationId` |
| `FIREBASE_DESKTOP_API_KEY` | `apiKey` |
| `FIREBASE_DESKTOP_PROJECT_ID` | `projectId` |
| `FIREBASE_DESKTOP_STORAGE_BUCKET` | `storageBucket` |

### 1.3 Seguridad
- **S4:** cerrar la alerta #1 de secret scanning (la key antigua de Android en el historial) como "Won't fix", citando S2.
- Cambiar la contraseña del primer administrador.
- Revisar que las reglas e índices publicados en la consola son los de `firestore.rules` y `firestore.indexes.json` de la rama del piloto.

### 1.4 Borrar los datos de prueba (decisión 4A)
Hasta hoy no hay datos reales (P9): todo lo que hay en Firestore es de prueba. En la consola de Firebase, Firestore → Datos, con "Eliminar colección", que también borra las subcolecciones:

- **Se borran completas:** `Orders`, `Payments`, `CashClosings`, `Shifts`, `Attendance`, `Guests`, `Reservations`, `RoomNights`, `RoomTasks`, `RoomBlocks`, `Photos`, `MaintenancePlans`, `CleaningDays`, `LostItems` y `Devices`.
- **Se borran y se cargan de nuevo con los datos reales:** `RoomTypes`, `Rooms`, `Taxes`, `Categories` y `Products`. Si alguno ya está bien, se deja y solo se borran los de prueba: los que dicen "PRUEBA" o `rules-test`, y las habitaciones 9978 a 9999.
- **`Users`:** se borran los perfiles "PRUEBA … (borrar)" y cualquier otro que no sea de una persona del hotel. En Authentication se borran sus cuentas, las de `@example.com`.
- **Se revisan:** `Settings/hotel` (cada valor en Configuración, en la app) y `ChecklistTemplates` (las listas de chequeo, en Configuración → "Limpieza").

Después se abre "Más" en la app como administrador y se revisa que cada sección esté vacía.

### 1.5 Cargar los datos reales
En la app, como administrador y en este orden:
1. **Configuración:** inicio del día operativo; "Asistencia" (tolerancia y entrada abierta); "Marcación" (la zona del hotel: ubicación, radio y precisión) y el computador autorizado de recepción; "Tiempos de mantenimiento"; "Fotos"; "Limpieza" (repaso diario, sábanas, profunda, "no molestar", objetos olvidados) y sus listas de chequeo.
2. **Habitaciones:** los tipos, con su tarifa por noche, y las habitaciones.
3. **Inventario:** impuestos, categorías y productos, con sus precios.
4. **Empleados:** una cuenta por persona, con su rol y su área. Cada uno recibe el correo para poner su contraseña.
5. **Horarios:** los turnos de la primera semana.
6. **Mantenimiento:** los planes preventivos que ya existan en el hotel.
7. **Reservas:** las reservas que ya estén confirmadas para las fechas del piloto, y el check-in de los huéspedes que estén en casa el primer día.

### 1.6 La hoja de fallas (decisión 7A)
Una hoja compartida "Fallas del piloto", con estas columnas:

| Fecha y hora | Quién | Rol | Dispositivo y versión | Qué hacía | Qué pasó | Gravedad | Foto | Estado |
|---|---|---|---|---|---|---|---|---|

- **Gravedad:** "Impide trabajar", "Molesta" o "Sugerencia".
- **Dispositivo y versión:** la versión sale al final de "Más", o al pie de la navegación lateral en el computador.

## 2. Instalar y actualizar

### Android
1. En el computador con la llave: `./gradlew :androidApp:assembleRelease`. El APK queda en `androidApp/build/outputs/apk/release/androidApp-release.apk`.
2. Pasarlo a cada celular, permitir "Instalar apps desconocidas" para el explorador de archivos y abrirlo.
3. **La primera vez**, desinstalar antes cualquier versión de desarrollo: está firmada con otra llave y Android no la reemplaza.
4. Las versiones siguientes se instalan encima, sin desinstalar: no se pierde nada de lo guardado.

### Windows
1. En GitHub: Actions → "Windows installer". Cada push a `release/1.0.0` genera el instalador; también se puede lanzar con "Run workflow".
2. Abrir la ejecución terminada y descargar el artefacto `HotelManagement-msi` (un `.zip` con el `.msi`).
3. Instalar el `.msi`. Queda en el menú Inicio, en "Hotel Juan Majestic", y con un acceso directo en el escritorio.
4. Las versiones siguientes se instalan encima.

### iOS
No entra al piloto (P22). Si hay un iPhone a mano, se prueba una vez desde Xcode con sesión iniciada y el resultado se anota en el PRD.

## 3. Versiones durante el piloto (decisión 5A)
- Al empezar, se crea la rama `release/1.0.0` desde `develop`, con la versión 0.9.1.
- Cada corrección va en un PR hacia `release/1.0.0` y sube la versión en `gradle.properties`: `app.versionName` (0.9.2, 0.9.3…) y `app.versionCode` (2, 3…). Después se lleva también a `develop`.
- Cada push a `release/1.0.0` genera el `.msi`. El APK lo genera la persona que tiene la llave.
- Se anota en la hoja qué versión tiene cada dispositivo.

## 4. Cada día
La persona a cargo:
1. Revisa la hoja de fallas, marca el estado de cada una y avisa las nuevas.
2. **Lecturas de Firestore (V4):** en la consola, Firestore → Uso, las lecturas del día anterior. La cuota gratuita es de 50.000 al día. Si pasan de **35.000** (el 70 %), se avisa el mismo día: hay que reducirlas antes de salir (decisión 8A).
3. **Comandas (O1):** en los turnos acordados, cuenta las comandas en papel y busca cada una en "Pedidos" o en el balance del día. Anota en la hoja: turno, comandas en papel, comandas en la app y las que falten.
4. Revisa que ningún dispositivo tenga cambios "Pendientes de enviar" de días anteriores.

## 5. Qué probar por rol
Cada flujo se usa en el trabajo normal. Lo que no salga en el día a día se prueba a propósito al menos una vez y se anota en la hoja como "Probado".

- **Meseros y bar:**
  - Crear un pedido de cada destino: habitación, mesa, piscina y bar.
  - Agregar y quitar productos, cerrar la cuenta y cobrar con cada medio de pago y con propina.
  - Reabrir un pedido y cancelarlo con un motivo.
  - Crear un pedido sin conexión y ver que se envíe al volver la conexión.
- **Recepción:**
  - Reservas: crear, modificar, cancelar y "no llegó".
  - Estadías: check-in con y sin reserva, una habitación que no está lista, pagos de la estadía, extender, acortar y cambiar de habitación.
  - Check-out, también con salida anticipada y devolución.
  - Calendario de ocupación y huéspedes en casa.
  - Marcar una limpieza como urgente, asignar tareas y registrar un objeto olvidado, entregarlo y descartarlo.
  - Marcar entrada y salida desde el computador autorizado.
- **Limpieza:**
  - Ver las limpiezas del día: se crean al abrir "Tareas" la primera vez en el día.
  - Tomar, iniciar, marcar la lista de chequeo y terminar.
  - "No molestar", que vuelve a aparecer pasadas sus horas, y "el huésped no quiso servicio".
  - Reportar un daño y registrar un objeto olvidado con foto.
  - Usar la app sin conexión en los pisos donde no llegue la señal.
- **Mantenimiento:**
  - Tomar, iniciar, devolver con una nota y terminar con lo que se hizo, los materiales y el costo.
  - Bloquear la habitación entre dos fechas y levantar el bloqueo al terminar.
  - Fotos.
  - Las preventivas del día.
- **Administración:**
  - Inventario y empleados, horarios, revisión de marcaciones y correcciones.
  - Balance, con el cierre de caja de cada día.
  - "Mantenimiento" (planes, historial y reportes) y "Reportes de limpieza".
  - El respaldo manual, desde el computador, al final de cada semana.
- **Todos:**
  - Marcar entrada y salida desde el celular en la zona del hotel.
  - Cerrar sesión y volver a entrar.
  - Revisar la app en modo claro y oscuro.

## 6. Medir el GPS (V5)
En los primeros días, cada persona marca desde su lugar de trabajo: recepción, restaurante, bar, piscina, cocina, cada piso y el cuarto de mantenimiento. Cada vez que la app no deja marcar, se anota en la hoja el lugar y el mensaje:

- **"Estás a N m del hotel…":** se está fuera del radio.
- **Que la ubicación no es precisa:** el GPS no alcanzó la precisión pedida.

Al menos una vez se intenta marcar desde la calle, fuera del hotel, para confirmar que la app lo rechaza. Con lo anotado, el administrador ajusta el radio y la precisión en Configuración → "Marcación", y el resultado se anota en el PRD (V5). El computador de recepción siempre queda para marcar.

## 7. Estimación de lecturas (V4)
Lo que cuenta es lo que diga la consola cada día (sección 4); esta estimación dice dónde mirar si se pasa. Supone 25 habitaciones, 20 empleados, 8 dispositivos con la app abierta y 120 pedidos al día.

| De dónde salen | Cómo | Lecturas al día |
|---|---|---|
| Abrir la app o volver a ella después de 30 minutos | Cada pantalla vuelve a leer lo que escucha: habitaciones, empleados, configuración, pedidos y tareas abiertos, productos, huéspedes en casa. Unas 250 lecturas, unas 10 veces al día por dispositivo | 20.000 |
| Pedidos | Cada cambio de un pedido abierto lo lee cada dispositivo con "Pedidos" abierto: 120 pedidos × 5 cambios × 4 dispositivos | 2.400 |
| Tareas y habitaciones | Cada cambio lo leen los dispositivos con el tablero o "Tareas" abiertos | 2.000 |
| Asistencia y el resto | Marcaciones, reservas y objetos olvidados | 500 |
| Reportes del administrador | El balance, los reportes de limpieza y mantenimiento y el reporte de horas leen el rango elegido. Un mes de balance son unos 7.000; un día, unos 300 | 1.000 a 15.000 |
| **Total** | | **26.000 a 40.000** |

Con un día normal cabe en la cuota. **El riesgo está en los reportes de un mes completo**, sobre todo el balance, y en volver a abrir la app muchas veces. Si la consola pasa de 35.000:
1. Primero se revisa si ese día se abrieron reportes de meses completos. Basta con abrirlos menos, o por día.
2. Si no, se reduce en el código: las pantallas compartirían una sola escucha de habitaciones, empleados y configuración, en vez de una cada una.

Pasar al plan Blaze solo se hace con una decisión nueva.

## 8. Al cerrar cada semana
- Respaldo manual desde el computador (Configuración → "Respaldo manual"), guardado fuera del computador.
- Revisión de la hoja: qué se corrigió, qué falta y en qué versión quedó cada dispositivo.

## 9. Salida a producción (decisión 8A)
Se sale cuando se cumplen las tres condiciones:
1. No hay fallas abiertas que impidan trabajar.
2. En los turnos comparados, el 100 % de las comandas en papel están en la app (O1).
3. Las lecturas diarias de Firestore quedaron por debajo de 35.000, el 70 % de la cuota (V4).

Entonces:
1. Se sube la versión a 1.0.0 en `gradle.properties`, con el `app.versionCode` siguiente.
2. Se genera el `.msi` y el APK de la 1.0.0 y se instalan encima en todos los dispositivos.
3. Se fusiona `release/1.0.0` en `main` y en `develop`, y se crea la etiqueta `v1.0.0`.
4. Se deja de usar el papel.
5. Se anota en el PRD la fecha de salida y el resultado de V4 y V5.
