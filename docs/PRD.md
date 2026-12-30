# PRD: Hotel Management

| | |
|---|---|
| **Estado** | Alcance cerrado. Se construye en cuatro fases y se entrega completo en la versión 1.0.0. |
| **Fecha** | 2026-11-02, revisado el 2026-12-02 |
| **Repositorio** | `PeakDevCol/HotelManagement` |
| **Responsable de producto** | Por definir |

> **Cómo leer este documento.**
> El alcance de la app quedó cerrado el 2026-11-02 y se construye en cuatro fases ([sección 5](#5-alcance-por-fase)).
> El hotel recibe la app una sola vez, con las cuatro fases terminadas: la versión 1.0.0 (M16, [sección 10](#10-hoja-de-ruta)). Antes, un grupo pequeño la prueba para validar que las funciones sirven, mejorar flujos y corregir detalles: la fase de pruebas de M16 (decisiones del 2026-12-08).
> Lo que sale del código actual se escribe como hecho. Lo demás es el diseño acordado.
> Los valores marcados como **por defecto** los puede cambiar el administrador ([P33](#12-preguntas-abiertas), RF-EMP-06).
> Lo que todavía hay que comprobar técnicamente está en la [sección 12](#12-preguntas-abiertas) como validaciones (V1 a V9), cada una con el hito en que se resuelve.
> **Control de cambios:** una función nueva entra primero a la columna "Después" de la sección 5 y se anota en la [sección 13](#13-registro-de-decisiones). Solo pasa a una fase con una decisión explícita.
> Los riesgos están en la [sección 14](#14-riesgos), el glosario en la [15](#15-glosario) y los diagramas en la [16](#16-diagramas).

---

## 1. Resumen

Hotel Management es la app interna del **Hotel Juan Majestic** (desde 2014), un hotel de unas 30 habitaciones ([P30](#12-preguntas-abiertas)).
Con ella los empleados toman pedidos a habitaciones, mesas, piscina y bar, siguen su estado hasta el pago, administran el catálogo de productos y consultan el balance de ventas (fase 1).
El alcance sigue en tres fases más:

- **Fase 2, turnos y asistencia:** horarios y registro de la hora de llegada y de salida de cada empleado.
- **Fase 3, reservas y estadías:** habitaciones, reservas, check-in y check-out.
- **Fase 4, limpieza y mantenimiento:** tareas sobre cada habitación que se asignan o que el empleado toma, bloqueo de habitaciones, mantenimiento preventivo y objetos olvidados.

Las fases ordenan la construcción. El hotel empieza a usar la app cuando las cuatro están terminadas y validadas, como la versión 1.0.0. Cómo se valida se define en un plan al terminar la fase 4.

Es una sola base de código en Kotlin Multiplatform y Compose Multiplatform, que corre en **Android, iOS y escritorio** (macOS, Windows y Linux), con **Firebase** (Authentication y Firestore) como backend.
Al inicio se distribuye solo en Android y escritorio ([P22](#12-preguntas-abiertas)), y todo funciona en el plan gratuito de Firebase, Spark ([P34](#12-preguntas-abiertas)).

## 2. Problema y objetivos

### Problema
Hoy los pedidos del hotel se anotan en papel ([P12](#12-preguntas-abiertas)).
Así es difícil saber qué está pendiente de entregar o cobrar, cuánto se vendió en el día y qué empleado atendió cada pedido.
Las reservas, la asistencia, la limpieza y el mantenimiento tienen el mismo problema: sin un registro compartido, una habitación se puede reservar dos veces o entregarse sin limpiar, un daño reportado se olvida y no hay forma confiable de saber a qué hora llegó y salió cada empleado.

### Objetivos
| # | Objetivo | Métrica de éxito | Cómo se mide | Fase |
|---|---|---|---|---|
| O1 | Registrar todos los pedidos en la app | El 100 % de los pedidos del turno quedan en Firestore | En las primeras semanas de producción (M16), comparar en varios turnos las comandas en papel con los pedidos de la app | 1 |
| O2 | Saber en todo momento qué está pendiente | Cualquier empleado ve los pedidos en curso en tiempo real | Prueba con dos dispositivos: un cambio en uno se ve en el otro en menos de 5 s (RNF-05) | 1 |
| O3 | Cuadrar la caja | El balance coincide con el dinero recibido | La diferencia de cada cierre de caja (RF-BAL-06) es $0 o queda justificada en la nota | 1 |
| O4 | Tomar un pedido rápido | Crear un pedido de 3 productos toma menos de 1 minuto | Cronometrar a 3 empleados en la fase de pruebas (M16) | 1 |
| O5 | Registrar la asistencia | El 100 % de los turnos tienen entrada y salida | Reporte de horas (RF-ASI-08): turnos sin marcación o corregidos por el administrador | 2 |
| O6 | No reservar dos veces la misma habitación | Cero noches con dos reservas | Imposible por diseño (RF-RES-03), y revisado en el calendario en la fase de pruebas y en producción | 3 |
| O7 | Saber la ocupación en todo momento | Recepción ve el estado de cada habitación | Tablero en tiempo real (RF-HAB-04) | 3 |
| O8 | Entregar siempre habitaciones limpias | Cero check-ins en habitaciones sin limpiar | La app lo impide (RF-EST-03), y cada excepción queda con motivo | 4 |
| O9 | Atender los daños a tiempo | Las tareas de mantenimiento empiezan dentro del tiempo objetivo de su prioridad | Reporte de tareas (RF-TAR-09) | 4 |

Antes de la salida a producción conviene medir cuánto tarda hoy tomar un pedido en papel y cuántas diferencias de caja hay, para tener con qué comparar.

### Fuera de alcance
- Facturación electrónica ante la DIAN.
- Pagos en línea dentro de la app. La app registra cómo se pagó, pero no cobra.
- Integración con datáfonos.
- Integración con agencias en línea (Booking, Airbnb, Expedia) o con un channel manager, y motor de reservas en la web del hotel.
- Nómina, horas extra y recargos. La app reporta las horas trabajadas, pero no las liquida.
- Inventario de lencería, amenities y repuestos, y compras a proveedores. Mantenimiento solo anota materiales y costo.
- Cerraduras electrónicas, sensores o domótica.
- Impresión de comandas o tiquetes, y pantallas de cocina.
- Pedidos o reservas hechos directamente por los huéspedes.
- Varias sedes: la app atiende un solo hotel.

Lo que se dejó para más adelante está en la columna "Después" de la [sección 5](#5-alcance-por-fase).

## 3. Usuarios y roles

El modelo tiene dos roles, `UserType.BASIC` y `UserType.ADMIN` (en `shared/.../domain/model/User.kt`). Hasta el 2026-12-09 hubo un tercero, `reception` ([P23](#12-preguntas-abiertas)); desde entonces, lo que hace recepción lo da el área Recepción (decisión 1A de la primera ronda de hallazgos). Desde M2 la app y las reglas exigen un perfil activo (RF-AUTH-07), y desde M6 el menú muestra las secciones según el rol (RF-AUTH-05).
El **rol** define los permisos. Además, cada empleado tiene un **área** (servicio, recepción, limpieza, mantenimiento o administración), que define qué tareas ve y qué aparece primero en su menú (RF-EMP-05). Un empleado del área Recepción tiene además los permisos de recepción de la tabla. No hay un rol de supervisión ([P31](#12-preguntas-abiertas)).
Las cuentas las crea solo un administrador, y el primer administrador se crea a mano en la consola de Firebase ([P1](#12-preguntas-abiertas)).

| Acción | Empleado (`basic`) | Empleado de recepción (`basic`, área `reception`) | Administrador (`admin`) |
|---|:---:|:---:|:---:|
| Iniciar y cerrar sesión | ✅ | ✅ | ✅ |
| Crear y editar pedidos | ✅ | ✅ | ✅ |
| Cerrar la cuenta, reabrirla y registrar el pago | ✅ | ✅ | ✅ |
| Cancelar un pedido, con motivo | ❌ | ❌ | ✅ |
| Marcar entrada y salida, y ver su horario | ✅ | ✅ | ✅ |
| Ver quién tiene la entrada marcada (RF-ASI-09) | ❌ | ✅ | ✅ |
| Reportar un daño o un objeto olvidado | ✅ | ✅ | ✅ |
| Tomar y hacer tareas de limpieza o mantenimiento | ✅ (según su área) | ❌ | ✅ |
| Asignar tareas a un empleado | ❌ | ✅ | ✅ |
| Bloquear una habitación por mantenimiento | ✅ (área de mantenimiento) | ✅ | ✅ |
| Cancelar una tarea, con motivo | ❌ | ❌ | ✅ |
| Entregar un objeto olvidado a su dueño | ❌ | ✅ | ✅ |
| Ver el tablero de habitaciones | ✅ (sin datos de huéspedes) | ✅ | ✅ |
| Marcar limpia una habitación libre, hasta las tareas de la fase 4 (RF-HAB-03) | ✅ | ✅ | ✅ |
| Crear y modificar reservas, y hacer check-in y check-out | ❌ | ✅ | ✅ |
| Ver datos personales de huéspedes | ❌ | ✅ | ✅ |
| Hacer el cierre de caja | ❌ | ❌ | ✅ |
| Ver el balance | ❌ | ❌ | ✅ |
| Ver el reporte de horas, los reportes de limpieza y mantenimiento y el historial por habitación ([P37](#12-preguntas-abiertas)) | ❌ | ❌ | ✅ |
| Administrar productos, impuestos, habitaciones, tarifas, parámetros y planes preventivos | ❌ | ❌ | ✅ |
| Crear empleados, asignar rol, área y horario, y autorizar computadores | ❌ | ❌ | ✅ |
| Ver el panel Inicio con el día del hotel (RF-EMP-08) | ❌ | ❌ | ✅ |
| Corregir marcaciones de asistencia y exportar respaldos | ❌ | ❌ | ✅ |

> Desde M2 la app no tiene registro (RF-AUTH-02), y una cuenta sin perfil activo no lee ni escribe nada, aunque se cree por la API REST (RF-AUTH-07). Se comprobó contra las reglas publicadas el 2026-11-14.

### Escenarios de uso
Sirven para revisar que los requisitos cubren el trabajo diario y para guiar la fase de pruebas.

1. **Pedido en la piscina.** Un mesero se acerca a una mesa de la piscina, agrega productos y confirma: el pedido queda En curso. Más tarde agrega otra ronda al mismo pedido. Si no hay señal, los productos quedan "pendientes de enviar" y se envían solos al volver la conexión.
2. **Servicio a la habitación.** Recepción recibe la llamada de la habitación 204 y crea el pedido con ese destino.
3. **Cobro en la mesa.** El huésped pide la cuenta. El mesero la cierra, cobra y registra el pago en efectivo o por transferencia, con la propina si la hay. Si el huésped pide algo más después de cerrar, el mesero reabre el pedido.
4. **Cierre de caja.** Al cambiar de turno o al final del día, el administrador revisa lo cobrado, cuenta el efectivo y registra el cierre.
5. **Empleado nuevo.** El administrador crea la cuenta con nombre, correo, rol y área. El empleado recibe un correo para crear su contraseña.
6. **Empleado que se retira.** El administrador desactiva la cuenta y el empleado pierde el acceso de inmediato, aunque conserve la app en su celular.
7. **Llegada al turno.** Una empleada llega al hotel y marca su entrada desde su celular, que confirma que está dentro del hotel. Si no tiene ubicación, marca en el computador de recepción. Al irse marca la salida.
8. **Reserva por teléfono.** Recepción busca una habitación doble libre del 20 al 23 y la reserva a nombre del huésped. Si el mismo huésped necesita otra habitación, recepción hace otra reserva ([P35](#12-preguntas-abiertas)).
9. **Check-in.** El huésped llega. Recepción confirma su documento, registra a los acompañantes y la autorización de datos, y le entrega la habitación, que pasa a Ocupada.
10. **Check-out.** Recepción registra el pago del saldo y la habitación pasa a Por limpiar. Si quedan pedidos sin pagar con destino a esa habitación, la app avisa.
11. **Mañana de limpieza.** Al abrir la app en la mañana ya están las tareas del día: salidas, repasos de habitaciones ocupadas y la limpieza profunda que toca. Recepción asigna algunas, y las camareras toman las demás desde su lista, empezando por las que tienen llegada hoy.
12. **Camarera que encuentra un daño.** Mientras limpia la 305, una camarera ve que el aire acondicionado gotea. Desde su tarea reporta el daño con una foto, y la tarea de mantenimiento aparece al instante en la lista de mantenimiento.
13. **Habitación en mantenimiento.** El técnico toma la tarea y bloquea la 305 por tres días, así nadie puede reservarla. Le falta un repuesto, así que devuelve la tarea a pendiente con esa nota. Al terminar, se levanta el bloqueo y se crea un retoque de limpieza.
14. **Mantenimiento preventivo.** Cada 30 días la app crea la tarea de limpiar los filtros del aire de cada habitación, y sugiere hacerlo en un día en que esté libre.

## 4. Estado actual

### Módulos
| Módulo | Contenido | Estado |
|---|---|---|
| `shared` | Dominio, datos (Firebase vía GitLive), Koin y UI en Compose | En uso |
| `androidApp` | Punto de entrada Android | En uso |
| `desktopApp` | Punto de entrada de escritorio (JVM) | En uso |
| `iosApp` | Proyecto de Xcode | En uso. La app iOS está registrada en Firebase desde el 2026-11-14; su distribución sigue pendiente ([P22](#12-preguntas-abiertas)). |

### Funciones
| Función | Estado | Notas |
|---|---|---|
| Inicio de sesión y cerrar sesión | ✅ Hecho en M17 | Sin sesión la app abre en el inicio de sesión: la introducción desapareció. La sesión de Firebase decide qué navegación se muestra. |
| Registro abierto | — Eliminado en M2 | Las cuentas las crea el administrador (P1), desde RF-EMP-04 en M6. Hasta entonces se crean a mano en la consola (S6). |
| Navegación por área | ✅ Hecho en M17 | Reemplazó el menú principal: barra inferior en celular y navegación lateral en tablet y escritorio, con las secciones del rol, y la app abre en la primera del área. Las de las fases 2 a 4 se agregan a medida que se construyen. |
| Crear pedido | ✅ Migrado | El catálogo sale del inventario en Firestore (M4). Desde M3 guarda `in_progress`, tiene destinos piscina y bar, y funciona sin conexión. |
| Pedidos en curso | ✅ Hecho en M3 | Lista en tiempo real, filtros, detalle, cerrar, reabrir, pagar, cancelar, y agregar y quitar productos, también sin conexión. |
| Inventario | ✅ Hecho en M4 | Productos, categorías e impuestos. Solo lo ve el administrador. |
| Balance | ✅ Hecho en M5 | Balance del periodo con filtros y desgloses, lo pendiente por cobrar y el cierre de caja. Solo lo ve el administrador. |
| Recuperar contraseña | ✅ Hecho en M6 | "¿Olvidaste la contraseña?" en el inicio de sesión |
| Roles y permisos | ✅ Hecho en M6 | El menú muestra las secciones según el rol y las ordena según el área. El administrador crea y gestiona empleados desde la app. |
| Configuración y respaldo | ✅ Hecho en M6 | Inicio del día operativo, y respaldo manual en JSON desde escritorio |
| Sistema de diseño Majestic | ✅ Hecho en M17 | Colores, letra Manrope, componentes y pruebas de diseño (primer PR), y todas las pantallas de la fase 1 con el diseño nuevo y su prueba de desbordes (segundo PR). |
| Turnos y asistencia | ✅ Hecho en M8 | Horarios del equipo y "Mi horario"; marcación desde el celular en la zona del hotel, también sin conexión, y desde el computador autorizado de recepción; quién está en turno, para recepción y administración; y "Marcaciones" para el administrador: salidas pendientes, horas por confirmar, correcciones con historial y el reporte de horas. |
| Habitaciones | ✅ Hecho en M10 | Tablero en tiempo real para todos, por piso y con filtros por estado, donde cualquier empleado marca limpia una habitación libre hasta la fase 4. El administrador configura ahí mismo los tipos, con su tarifa por noche, y las habitaciones. Recepción, limpieza y mantenimiento abren en él. |
| Reservas, check-in y check-out | ✅ Hecho en M11 y M12 | Sección "Reservas" para recepción y administración, con "Hoy", "Próximas", "Calendario" y "En casa": huéspedes, reservas sin cruces de noches, modificar, cancelar y "no llegó". Check-in con o sin reserva, pagos de la estadía con el alojamiento en el balance, check-out con salida anticipada y devoluciones, cambiar la salida y cambiar de habitación. El tablero muestra el huésped de cada habitación ocupada a recepción y administración. |
| Limpieza y mantenimiento | ✅ Hecho en M14 y M15 | Fase 4. Cualquier empleado reporta un daño desde "Tareas" o desde una habitación, con foto; mantenimiento lo toma, lo inicia, lo devuelve y lo termina, también sin conexión, y recepción y administración asignan, avisan urgencias y bloquean la habitación. El administrador tiene "Mantenimiento" (planes preventivos, historial por habitación y reportes). Las limpiezas del día se crean solas, se ordenan por prioridad, llevan su lista de chequeo y cambian el estado de la habitación; "no molestar" vuelve a aparecer pasadas sus horas. Los objetos olvidados se registran desde una limpieza o una habitación, y recepción los entrega o descarta. El administrador ve los "Reportes de limpieza". |

Hay 994 tests en `commonTest` (dominio, datos y ViewModels), que pasan en JVM y en Android; 143 pruebas de diseño en JVM (`DesignSystemLayoutTest` y `ScreensLayoutTest`), dos de guarda en JVM (`BackupCollectionsTest`, que el respaldo lleve todas las colecciones, y `NavigationRoutesTest`, que escritorio pueda abrir cada ruta), tres del compresor de fotos de escritorio (`JvmPhotoCompressorTest`, V7) y 4 tests de la app de escritorio.

## 5. Alcance por fase

Alcance cerrado el 2026-11-02. Las fases ordenan la construcción, y el hotel las recibe todas juntas en la versión 1.0.0 (decisión del 2026-11-17). Lo que está en "Después" no forma parte de la versión 1.0.0.

| Función | Fase 1 | Fase 2 | Fase 3 | Fase 4 | Después |
|---|:---:|:---:|:---:|:---:|:---:|
| Autenticación, roles, áreas y cuentas creadas por el administrador | ✅ | | | | |
| Recuperar contraseña | ✅ | | | | |
| Crear pedido, con destinos piscina y bar | ✅ | | | | |
| Pedidos sin conexión | ✅ | | | | |
| Pedidos en curso: En curso, Cerrado y Pagado | ✅ | | | | |
| Inventario: catálogo en Firestore e impuestos opcionales | ✅ | | | | |
| Inventario: control de existencias (entra en la fase de pruebas, decisión del 2026-12-11) | ✅ | | | | |
| Balance mensual con filtros | ✅ | | | | |
| Cierre de caja diario y manual | ✅ | | | | |
| Propinas | ✅ | | | | |
| Administración de empleados, parámetros y respaldo manual | ✅ | | | | |
| Horarios y reporte de horas | | ✅ | | | |
| Marcación desde el celular dentro del hotel o desde un computador autorizado | | ✅ | | | |
| Habitaciones y tablero de estado | | | ✅ | | |
| Huéspedes y reservas (una habitación por reserva) | | | ✅ | | |
| Check-in, check-out y pagos de la estadía | | | ✅ | | |
| Tareas de habitación: asignar o tomar, con estado de la habitación | | | | ✅ | |
| Limpieza: tareas automáticas del día y listas de chequeo | | | | ✅ | |
| Mantenimiento: reportes, bloqueo de habitaciones y preventivo | | | | ✅ | |
| Objetos olvidados | | | | ✅ | |
| Fotos en daños y objetos olvidados (guardadas en Firestore) | | | | ✅ | |
| Distribución en iOS | | | | | ✅ (P22) |
| Temporadas de tarifas | | | | | ✅ (P27) |
| Anticipos de reservas | | | | | ✅ (P25) |
| Datos y reporte para la TRA y el SIRE | | | | | ✅ (P28) |
| Inspección de habitaciones | | | | | ✅ (P31) |
| Mantenimiento de áreas comunes | | | | | ✅ (P32) |
| Notificaciones push y respaldos automáticos (exigen el plan Blaze) | | | | | ✅ (P34) |
| Exportar el balance y los reportes (CSV o PDF) | | | | | ✅ |
| Descuentos y cortesías | | | | | ✅ (P18) |
| Cargo de consumos a la habitación | | | | | ✅ (P16) |
| Notas en el pedido (por ejemplo, "sin hielo") | | | | | ✅ |

La distribución en Android y escritorio, las pruebas en dispositivos reales y la salida a producción se hacen una sola vez, en M16, con las cuatro fases terminadas: primero una fase de pruebas con un grupo pequeño y después la versión 1.0.0 (decisiones del 2026-12-08).

## 6. Requisitos funcionales

Cada requisito tiene un ID para citarlo en ramas, PRs y tests.
Estados: ✅ hecho, 🔄 hecho pero cambia por una decisión nueva, ⬜ pendiente, — descartado o aplazado. Un requisito descartado conserva su ID para no reutilizarlo.

### 6.1 Autenticación (`AUTH`)
| ID | Requisito | Criterios de aceptación | Estado |
|---|---|---|---|
| RF-AUTH-01 | Iniciar sesión con correo y contraseña | Un error de credenciales o de red muestra un mensaje claro. Al entrar se abre la primera sección del área (RF-AUTH-05). | ✅ |
| RF-AUTH-02 | Quitar el registro abierto ([P1](#12-preguntas-abiertas)) | La pantalla de registro desaparece. Las cuentas se crean desde RF-EMP-04. | ✅ |
| RF-AUTH-03 | Cerrar sesión | Pide confirmación y vuelve al inicio de sesión. Si hay pedidos pendientes de enviar, avisa y no deja cerrar la sesión (RF-ORD-09). | ✅ |
| RF-AUTH-04 | Recuperar contraseña | "¿Olvidaste la contraseña?" envía el correo de restablecimiento de Firebase Usa el correo escrito en el inicio de sesión y responde siempre lo mismo, exista o no la cuenta. En escritorio el correo se pide por la API REST de Firebase Auth (V1). | ✅ |
| RF-AUTH-05 | Roles y áreas | La app muestra u oculta las secciones según `type` (`basic` o `admin`) y el área, que da los permisos de recepción y abre en la primera sección del área, sin menú intermedio. En celular, la barra inferior lleva las secciones del área y "Más" con el resto y con cerrar sesión; en tablet y escritorio, la navegación lateral lleva todas, agrupadas en Operación y Administración. Las reglas de Firestore aplican los mismos permisos. | ✅ |
| RF-AUTH-06 | ~~Cuentas nuevas pendientes de aprobación~~ | Descartado por P1: ya no hay registro abierto | — |
| RF-AUTH-07 | Sin documento, sin acceso | Una cuenta de Firebase Auth sin documento activo en `Users` no lee ni escribe nada, aunque se haya creado por fuera de la app. La app muestra "Tu cuenta no está activa" y solo deja cerrar sesión. | ✅ |

### 6.2 Crear pedido (`ORD`)
| ID | Requisito | Criterios de aceptación | Estado |
|---|---|---|---|
| RF-ORD-01 | Agregar productos desde el catálogo | Búsqueda por nombre y cantidad de 1 a 99. Agregar un producto que ya está en el pedido suma la cantidad. | ✅ |
| RF-ORD-02 | Quitar productos | Quitar un producto actualiza el total | ✅ |
| RF-ORD-03 | Elegir el destino | Habitación o mesa con número, u "Otro" | ✅ La habitación se elige entre las ocupadas, con búsqueda por número y, para recepción y administradores, por huésped (2026-12-12). |
| RF-ORD-04 | Confirmar el pedido | Solo se puede con al menos un producto y un destino. Guarda con estado `in_progress` (En curso) y la fecha del servidor. | ✅ |
| RF-ORD-05 | Reintentar sin duplicar | El borrador conserva su id hasta que se guarda, así que un reintento sobrescribe el mismo documento | ✅ |
| RF-ORD-06 | No quedarse esperando | Al confirmar, la app espera 3 s la respuesta del servidor. Si llega, muestra "Pedido confirmado". Si no llega, por estar sin conexión o con conexión lenta, muestra "Pedido guardado en el dispositivo" (RF-ORD-09) y el empleado sigue trabajando. No hay botón de reintentar: el pedido se envía solo. | ✅ |
| RF-ORD-07 | Catálogo desde el inventario | Los productos salen de Firestore, y los productos inactivos no aparecen. Si el inventario está vacío, la app lo dice en vez de mostrar una lista sin productos. | ✅ |
| RF-ORD-08 | Destinos piscina y bar ([P19](#12-preguntas-abiertas)) | Se agregan Piscina y Bar, con número opcional (silla o puesto) | ✅ |
| RF-ORD-09 | Pedidos sin conexión ([P8](#12-preguntas-abiertas)) | Sin conexión, el pedido queda guardado en el dispositivo con la marca "pendiente de enviar" y se envía solo al volver la conexión, sin duplicarse (V2). El menú muestra cuántos pedidos están pendientes de enviar. | ✅ |

### 6.3 Pedidos en curso (`CUR`)
Estados del pedido según [P2](#12-preguntas-abiertas) y [P21](#12-preguntas-abiertas): un pedido está En curso desde que se crea, mientras se le agregan productos.
Como no hay datos productivos ([P9](#12-preguntas-abiertas)), los códigos nuevos reemplazan a los actuales sin migración.

| Estado | Código | Significado |
|---|---|---|
| En curso | `in_progress` | El pedido está abierto y se le pueden agregar o quitar productos |
| Cerrado | `closed` | Se culminó y está en proceso de cobro. Para editarlo hay que reabrirlo. |
| Pagado | `paid` | El cliente pagó. Ya no se modifica. |
| Cancelado | `cancelled` | Un administrador lo anuló con un motivo |

```
in_progress ──cerrar cuenta──▶ closed ──registrar pago──▶ paid
     ▲                            │
     └────reabrir para editar─────┘

in_progress o closed ──cancelar (solo administradores, con motivo)──▶ cancelled
```

| Desde | Hacia | Acción | Quién |
|---|---|---|---|
| — | `in_progress` | Confirmar el pedido (RF-ORD-04) | Cualquier empleado |
| `in_progress` | `closed` | Cerrar la cuenta (RF-CUR-04) | Cualquier empleado |
| `closed` | `in_progress` | Reabrir para editar (RF-CUR-10) | Cualquier empleado |
| `closed` | `paid` | Registrar el pago (RF-CUR-05) | Cualquier empleado |
| `in_progress` o `closed` | `cancelled` | Cancelar con motivo (RF-CUR-07) | Solo administradores |

| ID | Requisito | Criterios de aceptación | Estado |
|---|---|---|---|
| RF-CUR-01 | Lista en tiempo real | Muestra los pedidos `in_progress` y `closed`, ordenados por fecha, el más antiguo primero. Un pedido creado en otro dispositivo aparece sin recargar. | ✅ |
| RF-CUR-02 | Filtros | Mis pedidos o todos, y filtro por estado. Cada filtro dice cuántos pedidos muestra. Se busca por el número del destino o por el nombre de quien tomó el pedido, sobre lo ya leído. Al abrir la lista se muestran todos. | ✅ Una línea separa "Todos · Míos" de "En curso · Cerrados", que se combinan (2026-12-13). |
| RF-CUR-03 | Detalle | Productos, cantidades, total, destino, empleado, hora e historial de cambios (RF-CUR-11) | ✅ Desde la 0.9.10, la hora del pedido dice también el día: "Hoy", "Ayer" o la fecha. |
| RF-CUR-04 | Cerrar la cuenta | `in_progress` → `closed`, guardando `closedAt` y `closedBy` | ✅ |
| RF-CUR-05 | Registrar el pago | `closed` → `paid`, con el método de pago (efectivo o transferencia, [P4](#12-preguntas-abiertas)) y la propina opcional ([P15](#12-preguntas-abiertas)), guardando `paidAt` y `paidBy`. Crea el registro en `Payments` en la misma transacción. El pedido sale de la lista. Un pedido En curso también se cobra: se cierra y se cobra en un paso. El cobro ofrece "Sin propina" (marcada de entrada), una propina sugerida del 10 % y "Otro valor". | ✅ |
| RF-CUR-06 | Editar un pedido | Agregar o quitar productos en `in_progress` ([P3](#12-preguntas-abiertas)). El total se recalcula. Cada producto agregado es una línea nueva, con su propio id. No se puede quitar el último producto: si el pedido ya no va, lo cancela un administrador. | ✅ |
| RF-CUR-07 | Cancelar un pedido ([P20](#12-preguntas-abiertas)) | Solo administradores, con un motivo. Guarda `cancelReason`, `cancelledAt` y `cancelledBy`. | ✅ |
| RF-CUR-08 | Cambios simultáneos | Si dos dispositivos cambian el estado del mismo pedido a la vez, el cambio se hace en una transacción de Firestore. El segundo ve el estado actualizado y un aviso, y nunca se registra un pago dos veces. | ✅ |
| RF-CUR-09 | ~~Atender~~ | Descartado por P21: Abierto y En curso son el mismo estado | — |
| RF-CUR-10 | Reabrir | `closed` → `in_progress` para poder editar ([P3](#12-preguntas-abiertas)). Queda en el historial. | ✅ |
| RF-CUR-11 | Historial | Cada cambio (crear, agregar o quitar productos, cerrar, reabrir, pagar o cancelar) guarda quién, cuándo y qué cambió. La creación sale del propio pedido (`idEmployee` y `dateOrder`); los demás cambios se guardan en `events`. | ✅ |
| RF-CUR-12 | Cambios de estado con conexión | Cerrar, reabrir, pagar y cancelar necesitan conexión, porque usan transacciones. Sin conexión, esos botones se desactivan con un aviso. | ✅ |
| RF-CUR-13 | Agregar productos sin conexión | Sin conexión se pueden agregar productos a un pedido En curso. Al sincronizar se suman a lo que haya agregado otro dispositivo, sin pisarlo (V6). Si al sincronizar el pedido ya no está En curso, las reglas rechazan esos productos y la app avisa cuáles no se agregaron. Quitar productos necesita conexión. El aviso aparece al abrir la app, sobre cualquier pantalla, aunque se haya cerrado y abierto la app, y nombra el pedido y los productos. | ✅ |

### 6.4 Inventario (`INV`)
| ID | Requisito | Criterios de aceptación | Estado |
|---|---|---|---|
| RF-INV-01 | Listar productos | Nombre, precio, categoría, impuesto y si está activo | ✅ |
| RF-INV-02 | Crear y editar productos | Nombre obligatorio y precio mayor que 0. Cambiar un precio no altera los pedidos ya guardados. | ✅ |
| RF-INV-03 | Desactivar productos | Un producto inactivo no aparece al crear pedidos. Se desactiva, no se borra, para conservar el historial. | ✅ |
| RF-INV-04 | Categorías | El administrador las crea, las renombra, las ordena y borra las que no tienen productos, en su propia pantalla. No hay categorías por defecto. Agrupan el selector de productos, en el orden que les da el administrador. | ✅ |
| RF-INV-05 | Producto inventariable ([P5](#12-preguntas-abiertas)) | Cada producto es inventariable, como la cerveza, o no, como un plato preparado. El formulario tiene el interruptor "Controlar existencias", apagado por defecto: los productos que ya existían quedan no inventariables. Al encenderlo pide las existencias actuales (entero, 0 o más), que quedan como un movimiento "Conteo inicial", y un mínimo opcional. Encenderlo necesita conexión y sin ella se desactiva con un aviso; el resto del formulario se guarda sin conexión y nunca toca las existencias (decisión 2A del 2026-12-11). Al apagarlo deja de descontar y su historial se conserva; si se vuelve a encender, pide un conteo nuevo. La lista del inventario muestra las existencias de cada inventariable, en rojo con 0 o menos. Desactivar el producto no cambia sus existencias. | ✅ |
| RF-INV-06 | Migrar el catálogo inicial | ~~Los 9 productos de `StaticProductCatalog` se cargan en Firestore una sola vez~~. Descartado el 2026-11-16: esos productos eran de ejemplo y el inventario empieza vacío. | — |
| RF-INV-07 | Impuestos opcionales ([P14](#12-preguntas-abiertas)) | El administrador define impuestos con nombre y porcentaje (por ejemplo, IVA o impuesto al consumo). Cada producto puede tener uno o ninguno. El precio de venta incluye el impuesto, y el pedido guarda cuánto impuesto tiene cada línea. El porcentaje admite hasta dos decimales. El impuesto se calcula hacia adentro del precio y se redondea al peso más cercano. Un impuesto inactivo deja de aplicarse a los pedidos nuevos. | ✅ |
| RF-INV-08 | Descuento al pagar | Las existencias bajan en la misma transacción que registra el pago del pedido (RF-CUR-05), también al cobrar un pedido En curso. Tomar el pedido, agregarle o quitarle productos, cerrarlo, reabrirlo o cancelarlo sin pagar no las tocan. La transacción lee cada producto del pedido: si es inventariable en ese momento, suma sus líneas, guarda las existencias nuevas como valor exacto y crea un movimiento "Venta" ligado al pedido, con un id fijo del pedido y el producto. Un pago nunca descuenta dos veces. Las existencias pueden quedar negativas: el cobro nunca se bloquea por existencias. El selector de productos muestra "Quedan N" con las existencias registradas, sin restar lo que está en pedidos sin pagar (decisión 9), y "Sin existencias" en rojo con 0 o menos (decisión 5A). | ✅ |
| RF-INV-09 | Entradas y ajustes | Solo el administrador. "Registrar entrada": una cantidad entera mayor que 0 y una nota opcional. "Ajustar por conteo": la cantidad contada y un motivo obligatorio; guarda la diferencia como movimiento, también cuando es 0 (decisión 4A). Las dos van en una transacción y necesitan conexión; sin ella, los botones se desactivan con un aviso. Viven en un bloque "Existencias" arriba del detalle del producto, al lado de la lista en tablet y escritorio, con los últimos 20 movimientos y "Ver más": fecha, tipo, cantidad con signo, quién y el pedido o la nota (decisión 3A). Una venta abre su pedido. Los movimientos nunca se editan ni se borran (RNF-11). | ✅ |
| RF-INV-10 | Aviso de stock bajo | Un producto inventariable está en stock bajo con sus existencias iguales o menores que su mínimo; sin mínimo nunca lo está, pero se ve en rojo con 0 o menos. Un producto inactivo no cuenta en el aviso, el filtro ni el contador (decisión 6A). Solo los administradores ven el filtro "Stock bajo" del inventario, con su contador; el aviso "N productos con stock bajo" del panel Inicio, que abre el inventario con ese filtro; y el contador de la entrada "Inventario" de la navegación, que en el celular también va en su fila de "Más", como los de Pedidos y Tareas (decisión 7A). Todo sale de un listener de los productos inventariables, solo para administradores (decisión 8A). No hay notificaciones push (sección 7). | ✅ |

### 6.5 Balance (`BAL`)
Todo el balance sale de `Payments` (sección 8), que reúne en un solo lugar los pagos de pedidos y, desde la fase 3, los de reservas.
Las fechas se agrupan por **día operativo**, de 6:00 a. m. a 5:59 a. m. en hora de Colombia por defecto ([P17](#12-preguntas-abiertas)), para no partir un turno nocturno.

| ID | Requisito | Criterios de aceptación | Estado |
|---|---|---|---|
| RF-BAL-01 | Total del periodo ([P6](#12-preguntas-abiertas)) | Por defecto muestra el mes actual: total cobrado y número de pagos (V8). El periodo es de máximo 31 días y se lee una vez del servidor; sin conexión, la app lo dice en vez de mostrar cifras incompletas. | ✅ |
| RF-BAL-02 | Filtros | Rango de fechas, método de pago, empleado que cobró, destino (por tipo), producto y, desde la fase 3, origen (consumos o alojamiento). Los filtros no vuelven a leer los pagos. Con un producto elegido se muestra lo que vendió ese producto, sin propinas. | ✅ |
| RF-BAL-03 | Desglose | Por día operativo, del más reciente al más antiguo, por método de pago, por empleado y por producto | ✅ |
| RF-BAL-04 | Pendientes | Total de lo que está en `in_progress` y `closed`, es decir, lo que falta por cobrar. Es lo pendiente en este momento, sin importar el periodo elegido. | ✅ |
| RF-BAL-05 | Exportar | Queda para después: CSV o PDF del rango elegido | — |
| RF-BAL-06 | Cierre de caja ([P17](#12-preguntas-abiertas)) | Cada cierre cubre desde el cierre anterior hasta ese momento. Lo normal es uno por día operativo, y el administrador puede hacer otros, por ejemplo al cambiar de turno (cierre manual). Ingresa el efectivo contado; la app muestra el esperado según los pagos en efectivo, con sus propinas, y guarda la diferencia con una nota. Un cierre guardado no se edita. Si un día operativo termina sin cierre, el balance lo marca. Al guardar, el administrador elige "Cierre del día" o "Cierre de turno"; un día con pagos que termina sin "Cierre del día" queda marcado hasta que un "Cierre del día" posterior cubra esos pagos (2026-12-29). La nota es obligatoria si la diferencia no es $0. | ✅ |
| RF-BAL-07 | Conceptos aparte | Las propinas ([P15](#12-preguntas-abiertas)) y los impuestos ([P14](#12-preguntas-abiertas)) se muestran separados de las ventas: ventas sin impuestos, impuestos, propinas y total recibido | ✅ |
| RF-BAL-08 | Alojamiento (fase 3) | Los pagos de reservas aparecen con origen "alojamiento" y entran al cierre de caja como cualquier otro pago | ✅ Filtro "Origen" y concepto "Alojamiento" en "Por producto" (decisión 8A de M12). El efectivo de la estadía entra al cierre de caja. |

### 6.6 Administración (`EMP`)
| ID | Requisito | Criterios de aceptación | Estado |
|---|---|---|---|
| RF-EMP-01 | Listar empleados | Nombre, correo, rol, área y si está activo | ✅ |
| RF-EMP-02 | Activar o desactivar | Un empleado inactivo no puede usar la app, y las reglas de Firestore lo impiden también | ✅ |
| RF-EMP-03 | Cambiar el rol | Entre `basic` y `admin`; los permisos de recepción los da el área (decisión 1A del 2026-12-09). Siempre tiene que quedar al menos un administrador. Se garantiza porque nadie puede cambiar su propio rol ni desactivarse, ni en la app ni en las reglas. | ✅ |
| RF-EMP-04 | Crear empleados ([P1](#12-preguntas-abiertas)) | El administrador ingresa nombre, correo, rol y área. La cuenta se crea sin cerrar la sesión del administrador (V1), y el empleado recibe el correo de Firebase para crear su contraseña, así nadie más la conoce. Si el perfil no se puede guardar, la cuenta recién creada se elimina. Desde el empleado se puede reenviar el correo. | ✅ |
| RF-EMP-05 | Área | Cada empleado tiene un área: servicio, recepción, limpieza, mantenimiento o administración. Define qué tareas de habitación ve, en qué sección abre la app y qué secciones van en su barra inferior (RF-AUTH-05). | ✅ La navegación, y las tareas de habitación de cada área: mantenimiento desde M14 y limpieza desde M15, que abre en sus tareas (decisión 2A de M15). |
| RF-EMP-06 | Parámetros ([P33](#12-preguntas-abiertas)) | El administrador cambia los parámetros de la tabla siguiente desde la app. Cada cambio queda con quién y cuándo, desde Menú → Configuración. | ✅ El parámetro de la fase 1. Los demás llegan con su fase. |
| RF-EMP-07 | Respaldo manual ([P34](#12-preguntas-abiertas)) | Desde la app de escritorio, el administrador exporta un respaldo en JSON de las colecciones, completo o desde una fecha. Se recomienda hacerlo cada mes. El archivo queda en `Documentos/HotelManagement/Respaldos`, con cada documento tal como está en Firestore y el historial de cada pedido. "Desde una fecha" aplica a pedidos, pagos, cierres de caja, turnos y marcaciones, por el día en que empiezan; lo demás se exporta completo. | ✅ |
| RF-EMP-08 | Panel del administrador (Inicio) | Un administrador del área Administración abre la app en "Inicio", con la barra Inicio, Caja, Habitaciones y Reservas; el de otra área lo tiene en "Más" (decisiones 1A, 3A y 4A del 2026-12-10). Muestra el día del hotel y cada cifra abre su sección: lo cobrado hoy, con propinas, y lo que falta por cobrar (Caja); las habitaciones por estado; las llegadas y salidas pendientes (Reservas); las tareas urgentes, atrasadas y sin asignar; quién está trabajando (Asistencia); y, desde el rediseño del 2026-12-26, "Por atender": una lista con las tareas urgentes sin iniciar (Asignar), la caja sin cerrar de días anteriores (Cerrar caja), las salidas sin marcar (Revisar) y los productos con stock bajo (Ver productos), que se oculta si no hay nada (2A, sin los accesos rápidos desde el mismo día). El título es la fecha, el dinero va en una sola tarjeta que abre Caja, y en ventanas anchas la pantalla tiene dos columnas. | ✅ Lo cobrado hoy y la caja se leen al mostrarse el panel, con `count()` y `sum()` en el servidor (V8), que necesitan dos índices de `Payments`; lo demás se escucha en vivo con las mismas consultas de cada sección. |

| Parámetro | Por defecto | Desde |
|---|---|---|
| Inicio del día operativo | 6:00 a. m. | Fase 1 |
| Tolerancia de llegada tarde | 10 min | Fase 2 |
| Horas máximas de una entrada abierta | 16 h | Fase 2 |
| Ubicación del hotel, radio y precisión mínima del GPS | Sin ubicación, 150 m y 100 m | Fase 2 |
| Horas de check-in y check-out | 3:00 p. m. y 12:00 m. | Fase 3 |
| Repaso diario de habitaciones ocupadas | Sí El administrador lo cambia en Configuración, "Limpieza" (decisión 10A de M15). | Fase 4 |
| Cambio de sábanas en una estadía | Cada 3 noches El administrador lo cambia en Configuración, "Limpieza" (decisión 10A de M15). | Fase 4 |
| Limpieza profunda de cada habitación | Cada 30 días El administrador lo cambia en Configuración, "Limpieza" (decisión 10A de M15). | Fase 4 |
| Volver a mostrar una habitación con "no molestar" | A las 2 h El administrador lo cambia en Configuración, "Limpieza" (decisión 10A de M15). | Fase 4 |
| Listas de chequeo por tipo de limpieza | Una lista básica por tipo, que el administrador cambia en Configuración, "Limpieza", "Listas de chequeo" (decisiones 1A y 2A del segundo PR de M15). | Fase 4 |
| Tiempo objetivo para empezar una tarea de mantenimiento | Urgente 1 h, alta el mismo día operativo, normal 3 días, baja sin plazo. El administrador cambia las horas de urgente (1 a 24) y los días de normal (1 a 30), en Configuración, "Tiempos de mantenimiento" (decisión 6A del segundo PR de M14). | Fase 4 |
| Tamaño máximo de una foto y días que se conserva | 200 KB y 180 días. El administrador los cambia de 100 a 500 KB y de 30 a 365 días, en Configuración, "Fotos" (decisión 3A del cuarto PR de M14). | Fase 4 |
| Días que se guarda un objeto olvidado | 90 El administrador lo cambia en Configuración, "Limpieza" (decisión 10A de M15). | Fase 4 |

> **Nota técnica sobre RF-EMP-04.** Crear una cuenta desde el SDK de cliente inicia sesión con ella.
> Hay dos opciones que funcionan en el plan Spark (V1): una segunda instancia de Firebase solo para crear cuentas, si GitLive lo permite, o la API REST de Firebase Auth, que crea la cuenta sin tocar la sesión de la app.
> La misma técnica sirve para marcar asistencia en el computador de recepción sin cerrar la sesión de quien lo está usando (RF-ASI-11).

### 6.7 Turnos y asistencia (`ASI`, fase 2)
| ID | Requisito | Criterios de aceptación | Estado |
|---|---|---|---|
| RF-ASI-01 | Horarios | El administrador asigna turnos a cada empleado (inicio, fin y área opcional). Un turno puede cruzar la medianoche. Se puede copiar la semana anterior. Avisa si dos turnos del mismo empleado se cruzan. | ✅ En "Horarios" Desde la 0.9.10, un turno nuevo se crea en varios días de la semana a la vez, toma el área del empleado (se cambia solo si cubre otra) y sus horas se eligen en un reloj. |
| RF-ASI-02 | Mi horario | Cada empleado ve sus turnos de las próximas dos semanas | ✅ En "Asistencia" |
| RF-ASI-03 | Marcar entrada ([P29](#12-preguntas-abiertas)) | Desde el celular, solo dentro de la zona del hotel (RF-ASI-10). Desde un computador autorizado de recepción, sin ubicación (RF-ASI-11). Si el celular no da ubicación, la app indica que marque en recepción. Usa la hora del servidor y no deja marcar otra entrada si hay una abierta. | ✅ En "Asistencia", desde el celular o el computador autorizado |
| RF-ASI-04 | Marcar salida | Con las mismas condiciones de RF-ASI-03. Cierra la entrada abierta y muestra las horas trabajadas. | ✅ En "Asistencia" |
| RF-ASI-05 | Marcación sin conexión | En el celular, la ubicación funciona sin internet, así que la marcación se valida igual. Se guarda con la hora del dispositivo y queda "por revisar", porque la hora del servidor solo se conoce al sincronizar. | ✅ Con el aviso "Sin conexión" |
| RF-ASI-06 | Salida olvidada | Una entrada abierta por más horas de las del parámetro queda como "salida pendiente" para el administrador | ✅ En "Marcaciones", "Por revisar" |
| RF-ASI-07 | Correcciones | El administrador corrige una marcación con un motivo. Se conservan los valores originales. | ✅ En "Marcaciones", con el historial de cada marcación |
| RF-ASI-08 | Reporte de horas | Por empleado y rango de fechas: horas programadas y trabajadas, llegadas tarde (según la tolerancia) y turnos sin marcación. No calcula nómina ni recargos. Solo lo ve el administrador ([P37](#12-preguntas-abiertas)). | ✅ En "Marcaciones", "Horas" |
| RF-ASI-09 | Quién está trabajando | Recepción y administración ven qué empleados tienen una entrada abierta | ✅ En "Asistencia", "En turno ahora" |
| RF-ASI-10 | Zona del hotel | El administrador fija la ubicación del hotel, el radio y la precisión mínima. Se acepta la marcación si el celular está dentro del radio con esa precisión; si no, pide intentar de nuevo o marcar en recepción. Rechaza ubicaciones simuladas, que Android permite detectar (V5). Solo se guardan la distancia y la precisión, no las coordenadas, y no hay rastreo fuera del momento de marcar. | ✅ En Configuración, "Zona del hotel" |
| RF-ASI-11 | Computadores autorizados | El administrador autoriza el computador de recepción desde la app de escritorio, y puede revocarlo. Solo un computador autorizado muestra la opción de marcar asistencia. El empleado se identifica con su cuenta y marca, sin cerrar la sesión del computador (V1). | ✅ En Configuración, "Computadores autorizados" |

### 6.8 Habitaciones (`HAB`, fase 3)
El estado de una habitación se guarda en tres partes independientes, para que la fase 4 no cambie el modelo:

| Parte | Valores | Qué la cambia |
|---|---|---|
| Ocupación | `vacant` (libre) u `occupied` (ocupada) | El check-in y el check-out |
| Limpieza | `dirty` (por limpiar), `cleaning` (en limpieza) o `clean` (limpia) | El check-out, el repaso del día y las tareas de limpieza |
| Bloqueo | Sin bloqueo, o en mantenimiento entre dos fechas | Las tareas de mantenimiento (RF-MAN-03) |

En el tablero cada habitación muestra un solo estado ([P31](#12-preguntas-abiertas)):

| Se muestra como | Cuándo |
|---|---|
| En mantenimiento | Tiene un bloqueo vigente hoy |
| Ocupada | `occupied`. El tablero indica además si su repaso del día está pendiente, en curso o hecho. |
| En limpieza | `vacant` y `cleaning` |
| Por limpiar | `vacant` y `dirty` |
| Disponible | `vacant` y `clean` |

| ID | Requisito | Criterios de aceptación | Estado |
|---|---|---|---|
| RF-HAB-01 | Tipos de habitación | Nombre, capacidad, tarifa base por noche e impuesto opcional ([P27](#12-preguntas-abiertas)) | ✅ En "Habitaciones", en el menú de tres puntos, solo para administradores: "Tipos de habitación" (rediseño del 2026-12-26). La tarifa incluye el impuesto. |
| RF-HAB-02 | Habitaciones | Número, tipo, piso y si está activa. Solo administradores. | ✅ Desde el tablero: "Agregar habitación" en el menú de tres puntos, y el lápiz del detalle para editarla (rediseño del 2026-12-26). Una habitación nueva empieza disponible. |
| RF-HAB-03 | Estado de la habitación | Según las tablas de arriba. El check-in la pasa a `occupied`, y el check-out a `vacant` y `dirty`. En la fase 3, cualquier empleado la marca limpia, para poder probar el check-in; la fase 4 lo reemplaza por las tareas de limpieza. | ✅ Las tres partes. El check-in, el cambio de habitación y el check-out la cambian desde M12. Desde M15 el estado de limpieza lo cambian las tareas, y solo el administrador lo corrige a mano desde el tablero (decisión 9A de M15). Desde la 0.9.10, marcar por limpiar a mano crea una limpieza tipo salida con su lista, si la habitación no tiene una abierta, y marcar limpia con una limpieza pendiente pide confirmación y la cancela con el motivo "Marcada limpia a mano". |
| RF-HAB-04 | Tablero de habitaciones | Todas las habitaciones con su estado y lo que sigue en ella: la salida, la llegada de hoy, un daño urgente, quién la limpia o desde cuándo vuelve a estar libre. Solo recepción y administración ven el huésped y lo que debe. En tiempo real. | ✅ En "Habitaciones", por piso y con filtros por estado. Desde M12, recepción y administración ven el huésped de cada habitación ocupada y abren su estadía. Desde el rediseño del 2026-12-26, cada tarjeta dice qué sigue, y el detalle tiene un botón principal que lleva a eso: cobrar y hacer check-out, check-in, la estadía o la tarea. Con 760 dp o más de contenido, el detalle va al lado del tablero (sección 13). |
| RF-HAB-05 | Temporadas ([P27](#12-preguntas-abiertas)) | Después: el administrador define temporadas con fechas y tarifa por tipo de habitación, y cada noche toma la tarifa de su temporada | — |

### 6.9 Reservas (`RES`, fase 3)
Una reserva es una habitación para un huésped entre dos fechas. Si el mismo huésped necesita otra habitación, se hace otra reserva ([P35](#12-preguntas-abiertas)).

| Estado | Código | Significado |
|---|---|---|
| Confirmada | `confirmed` | La habitación está apartada para esas noches |
| Hospedado | `checked_in` | El huésped llegó y está en la habitación |
| Finalizada | `checked_out` | El huésped se fue y la cuenta quedó saldada |
| Cancelada | `cancelled` | Se anuló con un motivo y liberó las noches |
| No llegó | `no_show` | El huésped no se presentó y las noches se liberaron |

```
confirmed ──check-in──▶ checked_in ──check-out──▶ checked_out
    ├──cancelar──▶ cancelled
    └──no llegó──▶ no_show
```

| ID | Requisito | Criterios de aceptación | Estado |
|---|---|---|---|
| RF-RES-01 | Huéspedes | Crear y buscar huéspedes por nombre o documento. Un documento no se repite. Nombre, tipo y número de documento, nacionalidad, teléfono y correo. | ✅ Desde "Nueva reserva": se buscan por el comienzo de cualquier palabra del nombre o por el documento, y se crean con el nombre y el teléfono; el resto se completa después (decisión 5A). Desde la 0.9.10, también por teléfono, y con el buscador vacío aparecen los 10 últimos huéspedes creados. |
| RF-RES-02 | Crear reserva | Huésped, habitación, llegada y salida (la salida es posterior a la llegada), adultos y niños (sin pasar la capacidad), tarifa por noche (la base del tipo, que un administrador puede cambiar), total con impuestos, origen (directo, teléfono, WhatsApp o agencia) y notas | ✅ En la sección "Reservas" (decisión 2A), de 1 a 30 noches desde el día operativo de hoy. Las próximas se ven por día de llegada. |
| RF-RES-03 | Sin reservas cruzadas | Buscar habitaciones libres por fechas y número de personas. Una noche de una habitación solo puede estar en una reserva o en un bloqueo, aunque dos personas reserven al mismo tiempo (`RoomNights` en una transacción). Necesita conexión. | ✅ Si alguien tomó una noche mientras tanto, la app la nombra y vuelve a buscar. Desde M14, las noches bloqueadas tampoco se ofrecen. |
| RF-RES-04 | Calendario de ocupación | Habitaciones por días, con cada reserva y cada bloqueo como una barra. Vista de dos semanas y de un mes. | ✅ En "Reservas", pestaña "Calendario": abre en dos semanas desde hoy (decisión 2A); una barra abre la reserva y una noche libre empieza una (1A). Desde M14, cada bloqueo es una barra roja "Mantenimiento". Desde el 2026-12-26, con 760 dp o más va siempre a la vista junto al panel del día, por semanas o por mes, y su última fila, "Libres", cuenta las habitaciones libres de cada noche. |
| RF-RES-05 | Modificar | Cambiar fechas, ocupantes o habitación con la misma validación de RF-RES-03. El total se recalcula. | ✅ Desde el detalle, en la misma pantalla de "Nueva reserva". También notas y origen; el huésped no (decisión 2A). La tarifa sigue la decisión 3A, y cada cambio queda en el historial (1A). |
| RF-RES-06 | Cancelar | Con un motivo. Libera las noches. | ✅ Desde el detalle; el motivo queda en el historial. |
| RF-RES-07 | No llegó | Si termina el día de llegada sin check-in, la reserva aparece en la lista de recepción para marcarla como `no_show`, lo que libera las noches | ✅ En "Hoy", bajo "Sin llegar", desde que termina el día operativo de la llegada. |
| RF-RES-08 | ~~Anticipos~~ | Aplazado por P25: por ahora no se cobran anticipos al reservar | — |
| RF-RES-09 | Llegadas y salidas del día | Lista de check-ins y check-outs esperados hoy, con el estado de cada habitación | ✅ En "Hoy", la pestaña con la que abre "Reservas". Las salidas aparecen desde el check-in (M12). Una llegada de hoy se abre para hacer su check-in. Desde el 2026-12-26, cada llegada y cada salida tiene el botón de lo que sigue, y con 760 dp o más van en un panel junto al calendario. |

### 6.10 Estadías: check-in y check-out (`EST`, fase 3)
| ID | Requisito | Criterios de aceptación | Estado |
|---|---|---|---|
| RF-EST-01 | Check-in con reserva | Confirmar los datos y el documento del huésped, y registrar a los acompañantes (nombre y documento) y la autorización de tratamiento de datos. La reserva pasa a `checked_in` y la habitación a `occupied`, con la hora real de llegada. | ✅ Desde "Hoy" o el detalle, el día de la llegada (decisión 4A de M12), con los acompañantes de la decisión 5A y la autorización de la 6A. Cada llegada de "Hoy" con la habitación lista tiene su botón de check-in (sección 13, 2026-12-26), y al terminarlo, también desde "Llega ahora", se abre la estadía con el cobro de llegada listo (5A del 2026-12-12). |
| RF-EST-02 | Check-in sin reserva | Para quien llega sin reservar: crea la reserva y hace el check-in en un solo paso, con la validación de RF-RES-03 | ✅ Con "Llega ahora" en "Nueva reserva" o "Check-in sin reserva" en el tablero (decisión 3A de M12). |
| RF-EST-03 | Habitación no lista | Solo se entrega una habitación Disponible. Si no lo está, la app avisa y permite cambiarla. Un administrador puede entregarla igual, con un motivo. | ✅ El cambio a otra habitación Disponible se hace en el mismo check-in. Una ocupada nunca se entrega. |
| RF-EST-04 | Huéspedes en casa | Lista de estadías activas, con habitación y salida prevista | ✅ En "Reservas", pestaña "En casa", con las salidas de hoy y las vencidas marcadas. Desde el 2026-12-26, lo que debe cada uno suma los pedidos sin pagar a la habitación. |
| RF-EST-05 | Extender o acortar | Cambiar la fecha de salida con la validación de RF-RES-03. El total se recalcula. | ✅ Con "Cambiar salida" en "Estadía": desde mañana y hasta 30 noches, a la tarifa de la reserva. No se acorta a menos de lo pagado (decisión 2A del cuarto PR). Desde el 2026-12-26 está a la vista y se abre en una hoja o una ventana. |
| RF-EST-06 | Cambio de habitación | Mueve las noches que faltan a otra habitación. La anterior pasa a `vacant` y `dirty`. | ✅ Con "Cambiar habitación" en "Estadía": solo a una Disponible y libre las noches que faltan, también para un administrador (decisión del 2026-12-27), con la misma tarifa (11A). Las noches pasadas quedan en la anterior. Desde el 2026-12-26 está en el menú de tres puntos. |
| RF-EST-07 | Check-out | La reserva pasa a `checked_out`, y la habitación a `vacant` y `dirty`. Exige saldo en cero (RF-EST-09), salvo que un administrador lo autorice con un motivo. Los pedidos sin pagar con destino a esa habitación se cobran en el mismo paso, salvo los que se dejen aparte. | ✅ En la pantalla "Estadía". Antes de la fecha prevista acorta la estadía hasta hoy (9A); después, pregunta qué día salió el huésped, desde la mañana siguiente al check-in hasta hoy, y cobra hasta ese día: si es posterior a la salida prevista, extiende antes la estadía con las noches libres, y si es anterior, la acorta (decisión del 2026-12-25, que reemplaza la 3A del tercer PR). Lo pagado de más lo devuelve un administrador antes (10A). Con saldo, "Cobrar $X y hacer check-out" registra el pago y hace el check-out en un paso; un administrador aún puede hacerlo sin cobrar, con motivo (1A, 4A y 6A del 2026-12-12). Desde la 0.9.11, el mismo botón cobra también los pedidos sin pagar a la habitación, con el mismo método y sin propina; todos vienen marcados y uno se puede dejar aparte. Desde el rediseño del 2026-12-26, a quien sale hoy o ya debía salir la pantalla le muestra una sola cifra, el método y el botón que cobra y hace el check-out; si no sale hoy, el check-out se pide aparte y primero avisa qué cambia; y sin nada por cobrar, pide confirmar. Solo se cobra si la cifra del botón sigue siendo la real (sección 13). |
| RF-EST-08 | Datos para la TRA y el SIRE | Aplazado: primero se valida con el hotel cómo hace hoy ese reporte ([P28](#12-preguntas-abiertas)) | — |
| RF-EST-09 | Pagos de la estadía | Registrar pagos en efectivo o por transferencia en cualquier momento entre el check-in y el check-out; cada uno crea un registro en `Payments`. La app muestra noches, tarifa, impuestos, pagos y saldo. | ✅ Desde el detalle de la estadía, de $1 hasta el saldo y sin propina; el saldo también se ve en "En casa" y en las salidas de hoy (decisiones 1A y 2A del segundo PR de M12). También al hacer el check-out y como cobro de llegada (2026-12-12). Desde el 2026-12-26, la cuenta detalla el alojamiento, los pedidos a la habitación, los impuestos incluidos y cada pago con su día y su método. Desde el 2026-12-29, "Registrar pago" cobra también los pedidos a la habitación, sin hacer el check-out; uno se puede dejar aparte. |

### 6.11 Tareas de habitación (`TAR`, fase 4)
La limpieza y el mantenimiento se manejan como **tareas sobre una habitación** que cambian su estado ([P31](#12-preguntas-abiertas)).
Cada tarea se asigna a un empleado, o un empleado del área la toma de la lista. No hay rol de supervisión ni inspección.
Por ahora solo hay tareas de habitaciones; las áreas comunes quedan para después ([P32](#12-preguntas-abiertas)).

| Estado | Código | Significado |
|---|---|---|
| Pendiente | `pending` | Creada, asignada o no, y sin empezar |
| En curso | `in_progress` | Alguien la está haciendo |
| Terminada | `done` | Se hizo |
| No realizada | `not_done` | Solo limpieza: "no molestar" o el huésped no quiso servicio |
| Cancelada | `cancelled` | Un administrador la anuló con un motivo |

```
pending ──iniciar──▶ in_progress ──terminar──▶ done
   ▲                     │
   └─devolver con nota───┘

pending o in_progress ──no molestar o servicio rechazado (solo limpieza)──▶ not_done
pending o in_progress ──cancelar (solo administradores, con motivo)──▶ cancelled
```

| Desde | Hacia | Acción | Quién |
|---|---|---|---|
| — | `pending` | Crear: la app (tareas automáticas) o un reporte de daño | La app o cualquier empleado |
| `pending` | `in_progress` | Iniciar | El empleado asignado, o quien la toma (RF-TAR-03). Si la tiene un proveedor, recepción o administración (RF-MAN-04). |
| `in_progress` | `pending` | Devolver con una nota (por ejemplo, falta un repuesto) | El empleado que la tiene. Si la tiene un proveedor, recepción o administración. |
| `in_progress` | `done` | Terminar | El empleado que la tiene. Si la tiene un proveedor, recepción o administración. |
| `pending` o `in_progress` | `not_done` | No molestar o servicio rechazado (RF-LIM-05) | El empleado que la tiene |
| `pending` o `in_progress` | `cancelled` | Cancelar con motivo | Solo administradores |

| ID | Requisito | Criterios de aceptación | Estado |
|---|---|---|---|
| RF-TAR-01 | Lista de tareas | En tiempo real, por prioridad y antigüedad. Cada empleado ve las de su área: las sin asignar y las suyas. Recepción y administración ven todas. | ✅ En la sección "Tareas" (decisión 2A de M14): las del empleado, con las que están en curso primero; las sin asignar, y, para recepción y administración, las que tienen otros. Limpieza las recibe con M15. Desde el rediseño del 2026-12-26 son filas compactas de dos líneas: la habitación y qué es, y debajo el aviso, quién la tiene y hace cuánto. Con 760 dp o más de contenido, el detalle va al lado de la lista. |
| RF-TAR-02 | Asignar | Recepción o administración asigna o reasigna una tarea a un empleado del área, mostrando primero a quienes tienen la entrada marcada (RF-ASI-09) | ✅ Con "Asignar" en la fila o en el detalle, y "Reasignar" en el detalle: a un empleado activo del área, con un toque y sin confirmar. Primero va quien está en turno y sin tareas, después quien está en turno con menos tareas y al final quien no está en turno (rediseño del 2026-12-26). A un administrador le sale primero "Tomar tarea" si nadie la tiene. Una tarea en curso vuelve a pendiente en las manos nuevas (2A), y también se puede dejar sin asignar. Necesita conexión. |
| RF-TAR-03 | Tomar | Un empleado del área toma una tarea pendiente sin asignar. Se hace en una transacción, para que dos personas no tomen la misma. Necesita conexión. | ✅ Con "Tomar tarea" en la fila o en el detalle. Si otro la tomó antes, la app lo dice. En una limpieza, "Empezar" la toma y la inicia en un toque, y "Tomar para después" solo la toma (versión 0.9.11, decisión del 2026-12-23). "Empezar" está solo en el detalle: la fila de una limpieza dice "Tomar tarea" y solo la toma (rediseño del 2026-12-26). |
| RF-TAR-04 | Estado de la habitación | Iniciar, terminar o bloquear cambian el estado de la habitación (sección 6.8) | ✅ Un bloqueo vigente hoy pone la habitación "En mantenimiento" en el tablero, y terminar un mantenimiento la deja por limpiar (tercer PR de M14). Iniciar y terminar una limpieza la ponen en limpieza y limpia (RF-LIM-03, primer PR de M15). |
| RF-TAR-05 | Sin conexión | Iniciar, terminar, devolver, marcar la lista de chequeo, reportar daños y registrar objetos se puede sin conexión y se sincroniza después. Tomar, asignar y bloquear necesitan conexión. | ✅ Iniciar, devolver, terminar y reportar daños quedan en el dispositivo, marcados "Pendiente de enviar", hasta que vuelve la conexión. La lista de chequeo y los objetos olvidados llegan con M15. |
| RF-TAR-06 | Cancelar | Solo administradores, con un motivo | ✅ Desde el detalle de la tarea; el motivo queda en la tarea y en su historial. |
| RF-TAR-07 | Fotos ([P34](#12-preguntas-abiertas)) | Una foto opcional por tarea u objeto olvidado, comprimida al tamaño máximo del parámetro y guardada en Firestore, aparte de la tarea, para que solo se cargue al abrir el detalle (V7). Se borra pasados los días del parámetro después de cerrar la tarea. | ✅ Al reportar un daño y desde el detalle mientras la tarea está abierta, para quien la reportó, quien la tiene, recepción y administración (decisión 1A del cuarto PR de M14); también sin conexión (2A). Con la cámara o la galería en el celular y un archivo JPG o PNG en escritorio (9A de M14). El detalle la carga al abrirse y se toca para verla en grande (4A). Los objetos olvidados la usan con M15. |
| RF-TAR-08 | Historial por habitación | Todas las tareas de limpieza y mantenimiento de una habitación, para detectar problemas que se repiten. Solo lo ve el administrador ([P37](#12-preguntas-abiertas)). | ✅ En "Mantenimiento", pestaña "Historial", y desde la habitación en el tablero (decisión 1A del quinto PR de M14), de la más reciente a la más antigua, de 20 en 20 con "Ver más" (5A). |
| RF-TAR-09 | Reportes | Limpieza: tareas por persona y por tipo, tiempo promedio y pendientes al cierre del día. Mantenimiento: tareas abiertas por prioridad y antigüedad, porcentaje que empezó a tiempo, noches bloqueadas por habitación y costos por mes. Solo los ve el administrador ([P37](#12-preguntas-abiertas)). | ✅ Los de mantenimiento, en "Mantenimiento", pestaña "Reportes": por mes, con flechas, y los costos del mes y los cinco anteriores (decisión 4A del quinto PR de M14). Los de limpieza, en la sección "Reportes de limpieza" del administrador (decisión 1A del cuarto PR de M15), por mes con flechas (2A): por persona, las terminadas de cada tipo, las no realizadas y el tiempo promedio; por tipo, las terminadas, no realizadas y canceladas con su tiempo promedio (3A). El tiempo va de que se inicia a que se termina, y desde que se retomó si se dejó por "no molestar" ya iniciada (4A). Los pendientes al cierre, un día por fila, incluidas las que venían de antes, y al tocarlo, sus habitaciones (5A) y cómo terminó después cada limpieza (decisión del 2026-12-25). |

### 6.12 Limpieza (`LIM`, fase 4)
| Tipo | Código | Cuándo se crea |
|---|---|---|
| Salida | `departure` | Al hacer el check-out. Es la más completa. |
| Repaso | `stayover` | Cada día en las habitaciones ocupadas, si el parámetro está activo |
| Profunda | `deep` | Cuando se cumplen los días del parámetro desde la última |
| Retoque | `touch_up` | Al terminar un mantenimiento, o cuando recepción lo pide |

```
dirty ──iniciar──▶ cleaning ──terminar──▶ clean
```

El check-out, el repaso del día y el fin de un mantenimiento dejan la habitación en `dirty`.

| ID | Requisito | Criterios de aceptación | Estado |
|---|---|---|---|
| RF-LIM-01 | Tareas automáticas | Al empezar el día operativo se crean los repasos de las habitaciones ocupadas y las limpiezas profundas que tocan. Cada check-out crea su tarea de salida al instante. Nunca se duplica una tarea. | ✅ Los repasos y las limpiezas profundas los crea la primera persona que abre "Tareas" en el día operativo (decisión 3A de M15): repaso para cada habitación ocupada que no sale hoy (4A) y profunda para cada habitación libre, sin huésped esa noche, que cumplió los días del parámetro desde la última (5A). La salida la crean el check-out y el cambio de habitación en el mismo cambio (6A). Con ids fijos y sin duplicar: si la de ayer sigue abierta, sigue la misma (2A del primer PR de M15). |
| RF-LIM-02 | Prioridad | Primero las habitaciones con llegada hoy, después las salidas y al final los repasos. Recepción puede subir la prioridad de una tarea. | ✅ La lista se ordena sola: las urgentes, después las habitaciones con llegada hoy (etiqueta "Llega hoy"), luego salidas, profundas, retoques y repasos. Recepción y administración las marcan urgentes (decisión 7A de M15), también con "Priorizar" en la llegada que espera esa limpieza. Una limpieza urgente sin iniciar avisa como un daño urgente (RF-MAN-02, decisión del 2026-12-30). |
| RF-LIM-03 | Hacer la limpieza | Al iniciar, la habitación pasa a `cleaning`; al terminar, a `clean` | ✅ En el mismo cambio, también sin conexión. Terminar es un solo toque (decisión 3A del primer PR de M15); devolver, cancelar en curso o dejarla no realizada en curso la dejan por limpiar. "Empezar" toma la limpieza libre y la inicia en un toque (versión 0.9.11, decisión del 2026-12-23). |
| RF-LIM-04 | Lista de chequeo | Cada tipo de limpieza tiene una lista configurable (por ejemplo: toallas, baño, amenities). El cambio de sábanas aparece en el repaso cada tantas noches como diga el parámetro. Los puntos obligatorios se marcan para poder terminar. | ✅ El administrador edita en Configuración → "Limpieza" → "Listas de chequeo" la lista de cada tipo (salida, repaso, profunda y retoque): agrega, quita, ordena y marca puntos obligatorios (decisión 1A del segundo PR de M15). Hasta que guarde una, cada tipo usa la lista básica de la app (2A). Cada limpieza recibe la lista de su tipo al crearse (5A) y quien la tiene marca los puntos mientras está en curso, también sin conexión (4A); "Terminar" se habilita cuando están los obligatorios. El repaso trae "Cambiar sábanas", obligatorio, cuando pasaron las noches del parámetro desde el último cambio; las salidas y las profundas siempre las cambian (3A). "Todo hecho" marca toda la lista de una vez, y cada punto se puede desmarcar (versión 0.9.11, decisión del 2026-12-23). |
| RF-LIM-05 | No molestar o servicio rechazado | La tarea pasa a `not_done` con el motivo. Si fue "no molestar", la app la vuelve a mostrar pasadas las horas del parámetro. | ✅ Quien la tiene elige "No molestar" o "El huésped no quiso servicio". Con "no molestar" vuelve a aparecer pasadas las horas del parámetro en "Para volver a intentar", y quien la tenía la inicia de nuevo (decisión 8A de M15). El check-out cierra el repaso abierto de la habitación con el motivo "El huésped salió" (1A del primer PR de M15). |
| RF-LIM-06 | Reportar un daño desde la tarea | Crea una tarea de mantenimiento (RF-MAN-01) con la habitación ya puesta | ✅ "Reportar daño" en el detalle de una limpieza abre el reporte con la habitación ya puesta. |
| RF-LIM-07 | Objetos olvidados | Registrar qué se encontró, en qué habitación, cuándo, quién lo encontró, dónde se guarda y una foto opcional. Estados: guardado, entregado (a quién, cuándo y quién lo entregó) o descartado al pasar los días del parámetro. | ✅ Cualquier empleado lo registra desde una limpieza o una habitación del tablero, con foto y sin conexión (decisión 1A del tercer PR de M15); dónde se guarda es texto libre, con el último lugar sugerido (3A). Recepción y administración lo ven en "Objetos olvidados": "Guardados", al día, y "Entregados y descartados", por mes, con búsqueda (2A). Al entregarlo se pide quién lo recibe y un teléfono o documento opcional (4A); pasados los días del parámetro aparece "Para descartar" y se descarta con un toque, y antes, con un motivo (5A). |

> **Nota técnica sobre RF-LIM-01 y RF-MAN-05.** Sin un servidor, las tareas del día las crea el primer dispositivo que abre una pantalla de tareas ese día.
> Cada tarea automática tiene un id fijo, armado con la habitación, el día operativo y el tipo (sección 8), así que aunque dos dispositivos la creen a la vez queda una sola.

### 6.13 Mantenimiento (`MAN`, fase 4)
| Prioridad | Cuándo |
|---|---|
| Urgente | Riesgo para alguien, o la habitación no se puede usar: agua, electricidad, cerradura o gas |
| Alta | Afecta a un huésped: aire acondicionado, ducha o TV |
| Normal | Se nota pero no impide usar la habitación |
| Baja | Mejoras o detalles estéticos |

| ID | Requisito | Criterios de aceptación | Estado |
|---|---|---|---|
| RF-MAN-01 | Reportar un daño | Cualquier empleado crea una tarea de mantenimiento: habitación, categoría (electricidad, plomería, aire acondicionado, TV o internet, cerrajería, mobiliario u otro), descripción, prioridad y foto opcional. Recepción la crea cuando un huésped se queja. | ✅ Con "Reportar daño" en "Tareas" o en una habitación del tablero (decisión 3A de M14); la categoría sugiere la prioridad (4A). Con foto desde el cuarto PR de M14 (RF-TAR-07). La habitación se elige de la lista de las activas, no se escribe (2026-12-12). |
| RF-MAN-02 | Avisos de urgencia | Las tareas urgentes se resaltan y muestran un aviso dentro de la app a quienes la tienen abierta. Las notificaciones push quedan para después ([P34](#12-preguntas-abiertas)). | ✅ Las urgentes sin iniciar van en rojo en la lista, y una franja de una línea arriba de todas las pantallas menos "Inicio" y "Tareas" nombra la única que hay y abre su detalle, o dice cuántas son y abre "Tareas" solo con ellas (rediseño del 2026-12-26). Cuentan igual los daños y las limpiezas marcadas urgentes, y "Tareas" ofrece el filtro "Urgentes" siempre que haya una sin iniciar (decisión del 2026-12-30). "Tareas" lleva un contador (4A), en rojo mientras haya una urgente sin iniciar, y marca "Atrasada" la que no empezó a tiempo (5A). |
| RF-MAN-03 | Bloquear la habitación | Al reportar o al hacer la tarea, se puede poner la habitación en mantenimiento entre dos fechas, ampliables. El bloqueo usa `RoomNights`, así que nadie puede reservar esas noches. Si ya hay reservas en esas noches, la app las muestra y no bloquea hasta que recepción las mueva. Si la habitación está ocupada, avisa a recepción para ofrecer un cambio (RF-EST-06). | ✅ Desde el detalle de la tarea, de 1 a 30 noches desde hoy, como una reserva (decisiones 1A y 2A del tercer PR de M14). Si hay noches ocupadas, la app las muestra (con el huésped, para recepción y administración) y la tarea queda con "Bloqueo pendiente" para recepción (3A). Se amplía o se levanta antes de terminar (4A). Necesita conexión. Desde la 0.9.10, el fin se elige en un calendario o con 1 noche, 1 semana o 1 mes, y un bloqueo puede no tener fecha de fin: no escribe noches, la habitación guarda `blockedSince` y las reglas rechazan cualquier noche desde ese día hasta que se levante. |
| RF-MAN-04 | Proveedor externo | La tarea puede quedar a cargo de un proveedor (nombre y teléfono) en vez de un empleado. Recepción o administración registran el inicio, la devolución y el cierre de esa tarea ([P36](#12-preguntas-abiertas)). | ✅ En la misma hoja de "Asignar", con nombre y teléfono obligatorios (decisión 3A del segundo PR de M14). Mantenimiento no la ve ni la toma. |
| RF-MAN-05 | Terminar | Se registra qué se hizo, los materiales, el costo opcional y el tiempo. Se levanta el bloqueo, la habitación queda `dirty` y se crea un retoque de limpieza. | ✅ Con lo que se hizo, los materiales, el costo y los minutos. Terminar levanta el bloqueo en el mismo cambio, que entonces necesita conexión (decisión 6A del tercer PR de M14). Una habitación libre y limpia queda por limpiar con la casilla "La habitación necesita limpieza", marcada por defecto (5B); una ocupada se limpia con el huésped. Desde el primer PR de M15, esa casilla crea además el retoque de limpieza (decisión 7A). |
| RF-MAN-06 | Mantenimiento preventivo | El administrador define planes: qué hacer, en qué habitaciones (todas, un tipo o algunas) y cada cuántos días. La app crea la tarea cuando toca, con prioridad normal, y sugiere los días en que la habitación está libre. | ✅ En "Mantenimiento", pestaña "Planes" (decisión 1A del quinto PR de M14). Calendario fijo: desde el primer día del plan, cada tantos días; si la tarea anterior de la habitación sigue abierta, no se crea otra (2A). La crea el primer dispositivo que abre "Tareas" el día que toca, y su detalle muestra los días libres de la habitación en las próximas dos semanas (3A). |

## 7. Requisitos no funcionales

| ID | Tema | Requisito |
|---|---|---|
| RNF-01 | Plataformas | Android, iOS y escritorio con el mismo código ([P7](#12-preguntas-abiertas)). Al inicio se distribuye solo en Android y escritorio, por instalación directa y sin tiendas ([P10](#12-preguntas-abiertas)). iOS sigue compilando y se distribuye cuando se necesite ([P22](#12-preguntas-abiertas)). |
| RNF-02 | Idioma y moneda | Español de Colombia. Pesos sin decimales con punto de miles (`$24.500`), usando `formatPesos`. |
| RNF-03 | Seguridad | Los permisos se aplican en las **reglas de Firestore**, no solo en la UI. No se guardan contraseñas ni secretos en Firestore ni en el repo. |
| RNF-04 | Conectividad | La app nunca se queda cargando indefinidamente. Sin conexión se pueden crear pedidos y agregarles productos, marcar asistencia en el celular, hacer tareas de habitación y reportar daños u objetos. Los cambios de estado de pedidos, los pagos, las reservas, los check-in y check-out, y tomar, asignar o bloquear necesitan conexión, para no cobrar dos veces ni cruzar reservas. |
| RNF-05 | Tiempo real | Los cambios de un pedido, una habitación o una tarea se ven en los demás dispositivos en menos de 5 s con conexión. |
| RNF-06 | Calidad | El dominio y los ViewModels tienen tests en `commonTest`. Cada PR pasa `./gradlew :shared:allTests :shared:testAndroidHostTest :desktopApp:test`. |
| RNF-07 | CI | Una GitHub Action en cada PR hacia `develop` corre los tests y compila Android y escritorio. |
| RNF-08 | Accesibilidad | Los íconos tienen descripción, los botones miden al menos 48 dp y hay modo claro y oscuro. Las pantallas de tareas se usan con una mano y con botones grandes. |
| RNF-09 | Compatibilidad de datos | Ya no aplica al legacy: no hay datos productivos ([P9](#12-preguntas-abiertas)) y el legacy se eliminó en M1. Desde la salida a producción (M16), todo cambio de esquema incluye su migración; los datos de la fase de pruebas se borran antes. |
| RNF-10 | Fechas y zona horaria | Las fechas se guardan con la hora del servidor y se muestran y agrupan en hora de Colombia (`America/Bogota`, UTC−5) en cualquier dispositivo, por día operativo. |
| RNF-11 | Auditoría | Pedidos, pagos, reservas, marcaciones y tareas no se borran. Cada cambio guarda quién y cuándo, y una anulación o corrección conserva el motivo. |
| RNF-12 | Costos | Todo el alcance funciona en el plan gratuito Spark ([P34](#12-preguntas-abiertas)), según la tabla de abajo. Los listeners en tiempo real se limitan a lo abierto, y los reportes consultan solo el rango elegido. El uso real se mide en la fase de pruebas y en las primeras semanas de producción (V4). Desde la versión 0.9.8 (plan de lecturas, decisiones del 2026-12-17): cada pantalla escucha solo mientras se ve, el catálogo del selector sale de la caché hasta que cambia `Settings/catalog`, los nombres de los empleados salen de `Settings/employees`, "Próximas" escucha 14 días y los historiales leen las páginas anteriores una vez. Desde el 2026-12-24, lo que una pantalla lee una vez se pone al día cuando vuelve a mostrarse: los pagos y los cierres, solo lo nuevo, y los reportes del mes, solo si cambió lo abierto (sección 13). |
| RNF-13 | Índices | Los índices compuestos que necesiten las consultas (por ejemplo `state` + `dateOrder`) se versionan en `firestore.indexes.json`, junto a las reglas. |
| RNF-14 | Datos personales | Con la fase 2 se usa la ubicación de los empleados, solo al marcar y sin guardar coordenadas (RF-ASI-10). Con la fase 3 se guardan datos de huéspedes, incluido su documento de identidad, que solo leen recepción y administración, con la autorización de tratamiento de datos registrada. Todo se trata según la Ley 1581 de 2012, y el hotel define por cuánto tiempo conserva los datos de huéspedes. |
| RNF-15 | Respaldo | Respaldo manual en JSON desde la app de escritorio (RF-EMP-07). Los respaldos automáticos de Firestore exigen el plan Blaze y quedan para después. |
| RNF-16 | Reportes oficiales | La app no maneja la TRA ni el SIRE ([P28](#12-preguntas-abiertas)). El hotel sigue con su proceso actual, que se revisará para una versión futura. |
| RNF-17 | Fotos | Se comprimen antes de guardarlas, se guardan en Firestore y solo las ven los roles que ven la tarea o el objeto (RF-TAR-07). |
| RNF-18 | Sistema de diseño | Las pantallas usan solo los componentes y los valores del sistema de diseño Majestic (paquete `ui/designsystem`, sección 13). Nada se sale de su contenedor ni queda encima de otro elemento, desde 320 dp de ancho y con la letra del sistema al 130 %: los textos se acortan con puntos suspensivos, las cifras de dinero se reducen sin cortarse, las grillas se arman por ancho mínimo y todo lo que se toca mide al menos 48 dp. Unas pruebas de diseño en escritorio lo comprueban. Desde la 0.9.10, las horas y las fechas se eligen en un reloj o un calendario, nunca se escriben, y en escritorio los filtros de una lista pasan a otra línea en vez de desplazarse de lado. |
| RNF-19 | Ambientes | Hay dos proyectos de Firebase, los dos en el plan Spark: producción (`hotelmanagementpdc`), el del hotel, y desarrollo (`hotelmanagementpdc-dev`), donde se hacen las pruebas y se comprueban las reglas antes de publicarlas en producción. Cada plataforma elige el proyecto al compilar: Android con los flavors `dev` y `prod`, el escritorio con `-Pfirebase.env=prod` (sin él, desarrollo) e iOS con la configuración Debug (desarrollo) o Release (producción). La app de desarrollo se instala junto a la del hotel (`com.peakdevcol.project.hotelmanagement.dev`, "Hotel Pruebas"), guarda aparte su sesión y sus datos locales, y dice "pruebas" junto a la versión. Los archivos de configuración de los dos proyectos quedan fuera del repo. |

### Firebase en el plan gratuito ([P34](#12-preguntas-abiertas))
La cuota gratuita de Firestore es de 50.000 lecturas, 20.000 escrituras y 20.000 borrados por día, 1 GiB guardado y 10 GiB de salida al mes.
Con unas 30 habitaciones y unos 15 usuarios, el uso esperado está por debajo de esa cuota, pero hay que medirlo (V4).
En Spark, si un día se pasa la cuota, Firestore deja de responder hasta que se reinicia; por eso se vigila el consumo en la consola durante la fase de pruebas y las primeras semanas de producción.

| Necesidad | ¿Exige Blaze? | Cómo se resuelve en Spark | Qué se pierde |
|---|---|---|---|
| Crear cuentas sin sacar al administrador (RF-EMP-04) | Solo si se usa una Cloud Function | Segunda instancia de Firebase o API REST de Firebase Auth (V1) | Nada |
| Roles en las reglas | Solo para custom claims, que necesitan Cloud Functions | `get()` del documento del usuario en las reglas | Una lectura extra por operación |
| Tareas automáticas del día y preventivas (RF-LIM-01, RF-MAN-06) | Solo para crearlas a una hora fija | El primer dispositivo del día las crea, con ids fijos | Se crean al abrir la app, no a una hora exacta |
| Fotos (RF-TAR-07) | Sí, si se usa Cloud Storage | Foto comprimida guardada en Firestore, en su propia colección | Calidad de la foto. Con 200 KB por foto y 180 días de retención, ocupan una parte pequeña del 1 GiB. |
| Notificaciones push | Sí: enviarlas necesita un servidor | Avisos dentro de la app, en tiempo real, mientras está abierta (RF-MAN-02) | No llegan con la app cerrada. Quedan para después. |
| Respaldos automáticos | Sí | Respaldo manual desde escritorio (RF-EMP-07) | La automatización. Queda para después. |

## 8. Modelo de datos (Firestore)

### Actual
**`Orders/{id}`**, que escribe `shared`:

| Campo | Tipo | Notas |
|---|---|---|
| `id` | string | UUID, igual al id del documento |
| `idEmployee` | string | `uid` de Firebase Auth |
| `products` | array | `{lineId, productId, productName, quantity, unitAmount, totalAmount, taxRate, taxAmount}`. El precio y el impuesto quedan copiados en el pedido. |
| `typeOrder` | string | `room`, `table`, `pool`, `bar` u `other` |
| `typeOrderNumber` | int o null | Número de habitación o mesa |
| `dateOrder` | timestamp | Lo pone el servidor |
| `state` | string | `in_progress`, `closed`, `paid` o `cancelled`. Desde el tercer PR de M3 la app mueve el pedido por todos los estados, y guarda `closedAt/By`, `paidAt/By`, `paymentMethod`, `tipAmount`, `cancelReason` y `cancelledAt/By`. `Orders/{id}/events` y `Payments` ya existen como en el modelo objetivo. |
| `totalPayAmount` | long | Total en pesos |
| `taxAmount` | long | Parte del total que es impuesto (RF-INV-07) |

**`Users/{uid}`**, desde M2: `fullName`, `email`, `type` (`basic` o `admin`; `reception` hasta el 2026-12-09), `area`, `active`, `createdAt` y, desde M6, `createdBy`. Desde M6 el administrador crea y edita los perfiles desde la app (RF-EMP-04).
La ruta anterior, `Users/basic/Users/{uid}`, ya no se usa. Sus documentos, con contraseñas en texto plano, se borraron con los datos de prueba (S1).

Como no hay datos productivos ([P9](#12-preguntas-abiertas)), el modelo objetivo reemplaza al actual sin migración. Los datos de prueba se borraron en M0 (S1).

### Modelo objetivo

**Base y pedidos (fase 1)**

| Colección | Campos principales | Notas | Hito |
|---|---|---|---|
| `Users/{uid}` | `fullName`, `email`, `type` (`basic` o `admin`), `area` (`service`, `reception`, `housekeeping`, `maintenance` o `management`), `active`, `createdAt`, `createdBy` | Reemplaza a `Users/basic/Users/{uid}` (P9). Sin campos de contraseña. M1 crea la ruta con `fullName`, `email`, `type` y `createdAt`; M2 agrega `area`, `active` y el rol `reception`, y M6, `createdBy`. | M1, M2 y M6 |
| `Orders/{id}` | Los actuales, más `closedAt/By`, `paidAt/By`, `paymentMethod`, `tipAmount`, `taxAmount` y, al cancelar, `cancelReason` y `cancelledAt/By` | `state`: `in_progress`, `closed`, `paid` o `cancelled`. `typeOrder`: `room`, `table`, `pool`, `bar` u `other`. Cada línea tiene su propio id, `taxRate` y `taxAmount`. Cada línea tiene su `lineId` y se agrega con `arrayUnion`, para que dos dispositivos agreguen productos a la vez, incluso sin conexión, sin pisarse (RF-CUR-13, V6). El total no se incrementa al agregar: la app lo calcula de las líneas, y `totalPayAmount` se vuelve a guardar al cerrar la cuenta y al quitar un producto (sección 13). | M3 |
| `Orders/{id}/events/{id}` | `type`, `by`, `at` y el detalle del cambio | Historial (RF-CUR-11) | M3 |
| `Payments/{id}` | `amount`, `tipAmount`, `method` (`cash` o `transfer`), `source` (`order` o `reservation`), `sourceId`, `receivedBy`, `receivedAt` y, desde M5, `taxAmount`, `typeOrder`, `typeOrderNumber` y `products` | Un registro por cada pago recibido. El balance y el cierre de caja salen de aquí. El cierre toma los pagos por `receivedAt` entre su `from` y su `to`, así que un pago nunca se edita. Desde M5 el pago de un pedido copia su impuesto, su destino y sus líneas, tal como están en el pedido, y las reglas lo comprueban: así el balance lee un solo documento por venta. Los pagos anteriores no tienen esos campos. Un pago de una estadía (M12) tiene el id `reservation_{reserva}_{evento}`, `source` `reservation`, propina en cero, su parte del impuesto (decisión 8A) y nada de un pedido; se escribe en la misma transacción que suma `paidAmount` y `paidTaxAmount` en la reserva y su evento `payment` en el historial. Una devolución (decisión 10A) es un pago con `amount` y `taxAmount` negativos, que resta en el balance y en el cierre de caja. | M3, M5 y M12 |
| `CashClosings/{número}` | `from`, `to`, `type` (`daily` o `manual`), `expectedCash`, `countedCash`, `difference`, `note`, `closedBy`, `createdAt` | Cierre de caja (P17). El id es el número del cierre (1, 2, 3…), y las reglas solo dejan crear el siguiente, con `from` igual al `to` del anterior: dos cierres nunca cubren los mismos pagos. `from` es null en el primer cierre, que cubre todos los pagos anteriores. `to` es el `receivedAt` del último pago contado, o el `from` si no contó ninguno. | M5 |
| `Products/{id}` | `name`, `unitPrice`, `categoryId`, `taxId`, `active` y, desde el 2026-12-11, `tracksStock`, `stockQuantity`, `lowStockThreshold` y `lastMovementId` | Inventario. Se desactivan, no se borran. Un producto sin `tracksStock` no es inventariable. `stockQuantity` es un entero que puede ser negativo, y solo cambia con un movimiento nuevo en la misma escritura, al que apunta `lastMovementId` (RF-INV-05 y RF-INV-08). | M4 y M16 |
| `StockMovements/{id}` | `productId`, `type` (`initial_count`, `sale`, `entry` o `adjustment`), `quantity` (entero con signo; en `initial_count`, lo contado), `orderId` (o null), `note`, `createdBy`, `createdAt` | Historial de las existencias (RF-INV-08 y RF-INV-09). Una venta tiene el id `order_{orderId}_{productId}`. No se edita ni se borra. Índice `productId` + `createdAt` descendente para el historial de un producto. | M16 |
| `Categories/{id}` | `name`, `position` | Categorías del inventario, en el orden que define el administrador (RF-INV-04) | M4 |
| `Taxes/{id}` | `name`, `rate`, `active` | Impuestos opcionales (P14). `rate` es un entero en centésimas de punto: 19 % es `1900` y 8,5 % es `850`. Se desactivan, no se borran. | M4 |
| `Settings/hotel` | Los parámetros de RF-EMP-06, con `updatedBy` y `updatedAt`. En la fase 1: `operationalDayStartMinutes`, en minutos después de la medianoche (360 = 6:00 a. m.). En M8: `lateToleranceMinutes` y `maxOpenEntryHours`; y para RF-ASI-10, `hotelLatitude` y `hotelLongitude` (la ubicación del hotel, nulas hasta fijarla), `zoneRadiusMeters` (150 por defecto) y `minAccuracyMeters` (100 por defecto). En M14: `maintenanceUrgentHours` (1 por defecto) y `maintenanceNormalDays` (3 por defecto). | Cada fase agrega los suyos | M6 |
| `Settings/employees` | `employees` (un mapa por `uid` con `fullName`, `type`, `area` y `active`) y `updatedAt` | Directorio de empleados (RNF-12, decisión 3A del plan de lecturas): un solo documento que todos leen en vez de cada perfil, sin correos. El administrador lo escribe con cada perfil, en la misma transacción, y la pantalla Empleados lo reescribe completo si falta o no coincide con los perfiles. Mientras no exista, la app lee `Users`. | M16 |
| `Settings/catalog` | `updatedAt` | Versión del catálogo (RNF-12, decisiones 1A y 2A del plan de lecturas). Cada cambio de un producto (nombre, precio, categoría, impuesto o si está activo), una categoría o un impuesto la escribe en la misma petición. El selector de productos lee el catálogo del servidor solo cuando cambia, y si no, de la caché. Una venta no la toca. | M16 |

**Asistencia (fase 2)**

| Colección | Campos principales | Notas | Hito |
|---|---|---|---|
| `Shifts/{id}` | `employeeId`, `startAt`, `endAt`, `area`, `createdBy` | Horarios | M8 |
| `Attendance/{id}` | `employeeId`; de la entrada, `clockInAt` (hora del servidor), `clockInDeviceTime` (hora del dispositivo), `clockInSource` (`phone` o `kiosk`), `clockInDeviceId` (el computador, en recepción), `clockInDistanceMeters` y `clockInAccuracyMeters` (desde el celular); de la salida, los mismos campos con `clockOut`, nulos mientras la entrada está abierta. "Por revisar" no se guarda: se deduce de las dos horas (RF-ASI-05). Para RF-ASI-07, `corrections` es un mapa por id, con `kind` (`device`, `server`, `other` o `registration`), `mark` (`clockIn` o `clockOut`), `time` (la hora que cuenta desde entonces), `reason`, `by` y `at` (hora del servidor); `lastCorrectionId` dice cuál se acaba de agregar. Las marcaciones no cambian: cuenta la hora de la última corrección de cada una. La salida que faltaba (RF-ASI-06) y las dos marcaciones de un turno sin ellas las escribe el administrador, con `source` `admin` y la hora que dio como hora del servidor y del dispositivo. | Marcaciones. Sin coordenadas (RF-ASI-10). | M8 |
| `Devices/{id}` | `name`, `authorizedBy`, `authorizedAt`, `active`. El id lo crea la app en cada computador y lo guarda en él. | Computadores autorizados para marcar (RF-ASI-11). Cada computador lee solo el suyo; la lista la ve el administrador. | M8 |

**Habitaciones, reservas y estadías (fase 3)**

| Colección | Campos principales | Notas | Hito |
|---|---|---|---|
| `RoomTypes/{id}` | `name`, `capacity`, `baseRate`, `taxId`, `active` | `capacity` es de 1 a 20 personas. `baseRate` es en pesos e incluye el impuesto de `taxId`, como el precio de un producto. Se desactivan, no se borran. | M10 |
| `Rooms/{id}` | `number`, `roomTypeId`, `floor`, `occupancy`, `housekeeping`, `expectedCheckOutDate`, `stayReservationId`, `active`, `housekeepingChangedBy`, `housekeepingChangedAt`, `housekeepingTaskId`, `deepCleaningSince`, `sheetsChangedOn` | Estado en partes (sección 6.8): `occupancy` es `vacant` u `occupied`, y `housekeeping`, `dirty`, `cleaning` o `clean`. Se crea `vacant` y `clean`. Los bloqueos viven en `RoomBlocks`. `expectedCheckOutDate` (`yyyy-MM-dd`) solo tiene valor mientras la habitación está ocupada: la pone el check-in, la cambian RF-EST-05 y RF-EST-06 y la borra el check-out. Así todos ven la salida prevista sin leer `Reservations` (RF-HAB-04). `stayReservationId` es la reserva hospedada, con la misma vida que `expectedCheckOutDate`: el tablero abre la estadía con ella, y las reglas la usan para comprobar que la habitación solo se ocupa en el check-in de esa reserva (M12). `housekeepingChangedBy` y `housekeepingChangedAt` (hora del servidor) dicen quién cambió la limpieza por última vez. Se desactivan, no se borran. | M10 |
| `Guests/{id}` | `fullName`, `phone`, `documentType` (`cc`, `ce`, `passport`, `ti`, `ppt` u `other`), `documentNumber`, `nationality`, `email`, `dataConsentAt`, `searchKeys`, `createdBy/At` y `updatedBy/At` | Datos personales: solo recepción y administración (RNF-14). Al reservar bastan el nombre y el teléfono; el tipo y el número del documento van juntos o no van, y el check-in los exige (decisión 5A de M11). `dataConsentAt` lo pone cada check-in con la hora del servidor (decisión 6A de M12). `searchKeys` tiene el comienzo de cada palabra del nombre, en minúsculas y sin tildes, y el número del documento, para buscar con `array-contains` (RF-RES-01). Los ids no llevan datos personales (S9). | M11 |
| `Reservations/{id}` | `guestId`, `guestName`, `roomId`, `roomNumber`, `checkInDate`, `checkOutDate`, `adults`, `children`, `companions`, `nightlyRates`, `taxAmount`, `total`, `paidAmount`, `paidTaxAmount`, `source` (`direct`, `phone`, `whatsapp` o `agency`), `state`, `notes`, `createdBy/At`, y quién y cuándo de cada cambio | Una habitación por reserva (P35), de 1 a 30 noches (decisión 4A de M11). Las fechas son días de Colombia (`yyyy-MM-dd`): la llegada es la primera noche y la salida, la mañana después de la última. `nightlyRates` guarda la tarifa de cada noche, así las temporadas (RF-HAB-05) no cambian el modelo. `guestName` y `roomNumber` son copias, para que las listas y el calendario no lean más documentos. El check-in agrega `companions` (una lista con `fullName`, `adult`, `documentType` y `documentNumber` de cada acompañante, decisión 5A de M12), `checkedInAt` (la hora del servidor) y `checkedInBy`. Cada cambio guarda `updatedBy`, `updatedAt` y `lastEventId`, el último evento de su historial (`Reservations/{id}/events/{id}`: `type` `modified`, `cancelled`, `no_show`, `checked_in` o `payment`, `by`, `at`, `reason` al cancelar o al entregar una habitación sin estar lista, `before` y `after` al modificar, al cambiar de habitación en el check-in y al cambiar la salida o la habitación de una estadía (`modified`, con `reason` si, hasta el 2026-12-27, un administrador entregó una habitación que no estaba lista), y `amount` y `method` en un pago). `paidAmount` y `paidTaxAmount` son lo pagado y su parte de impuesto: se escriben completos, nunca con `increment` (sección 13). El check-out agrega `checkedOutAt` (la hora del servidor) y `checkedOutBy`, y sus eventos son `checked_out` (con `reason` si un administrador deja salir con saldo, y `before` y `after` si acortó la estadía) y `refund` (con `amount`, `method` y `reason`). Un check-in sin reserva crea la reserva ya en `checked_in`, con su evento. | M11 |
| `RoomNights/{roomId}_{date}` | `roomId`, `date`, `reservationId` o `blockId`, y `arrival` | Un documento por habitación y noche, con `date` en formato `yyyy-MM-dd`, creado en la misma transacción que la reserva o el bloqueo. Como las reglas solo permiten crearlo si no existe, no se puede reservar ni bloquear dos veces la misma noche. `arrival` es `true` en la primera noche de una reserva, así limpieza sabe qué habitaciones tienen llegada hoy sin leer `Reservations` (RF-LIM-02). | M11 |

**Limpieza y mantenimiento (fase 4)**

| Colección | Campos principales | Notas | Hito |
|---|---|---|---|
| `RoomTasks/{id}` | `roomId`, `kind` (`cleaning` o `maintenance`), `type` (`departure`, `stayover`, `deep`, `touch_up`, `corrective` o `preventive`), `priority`, `category`, `description`, `state`, `assignedTo` o `provider` (`name`, `phone`), `takenAt`, `startedAt`, `restartedAt` (cuándo se retomó una limpieza dejada por "no molestar", decisión 4A del cuarto PR de M15), `finishedAt`, `checklist`, `notes`, `notDoneReason`, `resolution` (`work`, `materials`, `cost`, `minutes`), `photoId`, `blockId`, `planId`, `createdBy/At`, `cancelReason`, y `updatedBy`, `updatedAt` y `lastEventId` de cada cambio | Las tareas automáticas usan el id fijo `{roomId}_{date}_{type}`, con `date` como día operativo en formato `yyyy-MM-dd` (RF-LIM-01). Un daño reportado (M14) lleva solo `roomId`, `kind`, `type` `corrective`, `priority`, `category`, `description`, `state` `pending`, `createdBy` y `createdAt`; tomarlo agrega `assignedTo` y `takenAt`. Asignarla (segundo PR) pone `assignedTo` o `provider` (`name` y `phone`, de 7 a 15 dígitos), nunca los dos, con `takenAt` como la hora de la asignación; sin nadie, los tres quedan en `null`. `startedAt` es el primer inicio, así una tarea devuelta y vuelta a iniciar conserva cuándo empezó el trabajo; `notes` es la nota de la última devolución (decisión 5A de M14). Cada cambio escribe su evento en el historial, `RoomTasks/{id}/events/{id}` (`type` `taken`, `started`, `returned`, `finished`, `cancelled` o `assigned`, `by`, `at`, `note` al devolver o cancelar, y `assignedTo` o `providerName` al asignar), y las reglas lo comprueban con `lastEventId`, como en las reservas. Una tarea preventiva (quinto PR de M14) lleva `type` `preventive`, `priority` `normal`, la `description` igual al título del plan, `planId` y `dueDate`, el día que tocaba, sin `category`, con el id fijo `{roomId}_{dueDate}_{planId}`. El historial por habitación (RF-TAR-08) y los reportes (RF-TAR-09) leen con índices compuestos de `roomId` y `createdAt`, y de `kind` con `createdAt` o `finishedAt`; los días libres de una habitación, con el de `roomId` y `date` de `RoomNights`. Las limpiezas (M15) llevan `kind` `cleaning`, `priority` `normal` y `description` vacía al crearse, sin `category`. Los repasos y las profundas usan el id fijo `{roomId}_{dueDate}_{type}` y llevan `dueDate`; la salida usa `{roomId}_{reservationId}_departure` y lleva `reservationId`; el retoque usa `{sourceTaskId}_touch_up` y lleva `sourceTaskId`, el mantenimiento del que viene. Una limpieza no realizada guarda `notDoneReason` (`do_not_disturb`, `refused` o `guest_left`) y `notDoneAt`, y su evento `not_done` lleva el motivo en `note`; reiniciarla después de "no molestar" los borra. Marcarla urgente escribe el evento `prioritized`. "Para volver a intentar" lee con el índice compuesto de `notDoneReason` y `notDoneAt`, solo las del día. | M14 |
| `RoomBlocks/{id}` | `roomId`, `from`, `until`, `reason`, `taskId`, `createdBy`, `createdAt`, `active`, y `updatedBy` y `updatedAt` al ampliarlo o levantarlo | Habitación en mantenimiento. Como una reserva, `from` es la primera noche y `until` la mañana en que vuelve a estar libre, de 1 a 30 noches (decisión 1A del tercer PR de M14). Sus noches se apartan en `RoomNights` (`roomId`, `date` y `blockId`, sin `arrival`), en la misma transacción que el bloqueo y su tarea, que guarda su `blockId`. Ampliarlo mueve `until`; levantarlo pone `active` en `false` y `until` en el día desde el que se liberan las noches, así las que ya pasaron siguen en el calendario. Nunca se borra. Si las noches están ocupadas, la tarea guarda `blockRequest` (`from` y `until`) para recepción (3A), y sus eventos `blocked`, `block_extended`, `unblocked` y `block_requested` llevan `from` y `until`. | M14 |
| `MaintenancePlans/{id}` | `title`, `scope` (`all`, `type` o `rooms`), `roomTypeId`, `roomIds`, `everyDays` (1 a 365), `startDate`, `active`, `createdThrough`, `updatedBy` y `updatedAt` | Mantenimiento preventivo (RF-MAN-06). Con la decisión 2A del quinto PR de M14 sigue un calendario fijo: `startDate` y luego cada `everyDays` días, así que no guarda una fecha por habitación. `createdThrough` es el último día cuyas tareas ya se crearon: el dispositivo que las crea lo marca en la misma transacción, y así ningún otro las crea otra vez. El administrador nunca lo cambia. Un plan se desactiva, nunca se borra. | M14 |
| `Photos/{id}` | `data`, `sizeBytes`, `ownerType`, `ownerId`, `createdBy`, `createdAt` y `ownerClosedAt` | Fotos comprimidas (RF-TAR-07). Separadas para no cargarlas con las listas. `data` es el JPEG en Base64, porque GitLive no guarda bytes, de hasta 500 KB (unos 683.000 caracteres). Se crea en la misma escritura que pone su id en `photoId` de la tarea, y la que reemplaza se borra en esa misma escritura. Al terminar o cancelar la tarea se le pone `ownerClosedAt` con la hora del servidor, y vence los días del parámetro después: la borra el dispositivo que abre "Tareas" (decisión 10A de M14). `ownerType` es `task`; los objetos olvidados la usan con M15. | M14 |
| `ChecklistTemplates/{type}` | `items` (`text`, `required`), `updatedBy`, `updatedAt` | Una lista por tipo de limpieza (`departure`, `stayover`, `deep` o `touch_up`), de hasta 30 puntos (RF-LIM-04). Un tipo sin documento usa la lista básica de la app (decisión 2A del segundo PR de M15). Cada limpieza copia la lista de su tipo al crearse, en su campo `checklist` (`text`, `required`, `done`); marcar un punto solo cambia ese campo, sin evento en el historial (4A y 5A). | M15 |
| `CleaningDays/{date}` | `createdBy`, `createdAt` | El día operativo cuyas limpiezas ya se crearon (RF-LIM-01, decisión 3A de M15). Se crea una vez, en la misma transacción que sus tareas, y nunca cambia; con él, el resto del día lee un solo documento. | M15 |
| `LostItems/{id}` | `description`, `roomId`, `foundBy`, `foundAt`, `storedAt` (dónde se guarda, en texto), `photoId`, `state` (`stored`, `returned` o `discarded`), `closedBy`, `closedAt`, `returnedTo`, `returnedContact` y `discardReason` | Objetos olvidados (RF-LIM-07). Se crea guardado, a nombre de quien lo encontró y con la hora del servidor, con su foto en la misma escritura (`Photos` con `ownerType` `lost_item`). Entregarlo o descartarlo pone `closedBy` y `closedAt` (decisiones 4A y 5A del tercer PR de M15) y empieza los días de su foto. Los guardados los lee cualquier empleado activo, para sugerir dónde se guardan; los cerrados, solo recepción y administración, porque dicen quién lo recibió. | M15 |

### Reglas de seguridad (esquema)
- Solo usuarios autenticados **con documento activo en `Users`** leen o escriben (RF-AUTH-07).
- Un administrador activo lee todas las colecciones.
- `Users`: todos los empleados activos lo leen (nombre, rol, área y si está activo), para mostrar quién atendió un pedido (RF-CUR-03) y para asignar tareas (RF-TAR-02). Solo un administrador crea usuarios y cambia `type`, `area` o `active`. Nadie escribe campos de contraseña.
- `Orders`:
  - Cualquier empleado activo crea pedidos con `idEmployee` igual a su `uid` y estado `in_progress`.
  - Los cambios de estado siguen la tabla de la sección 6.3.
  - Los productos y el total solo cambian en `in_progress`.
  - Pasar a `paid` exige `paymentMethod`, y `paidBy` igual al `uid` de quien lo registra.
  - Solo un administrador cancela. Nadie modifica un pedido `paid` o `cancelled`.
- `Payments`, `CashClosings` y los historiales (`events`): se crean y no se editan ni se borran. Solo un administrador crea cierres. Un pago de una estadía lo crean recepción y administración, con la reserva hospedada, de $1 hasta el saldo y con el impuesto proporcional; una devolución, solo un administrador, de $1 hasta lo pagado y con motivo (M12).
- `Products` y `StockMovements` (RF-INV-05, RF-INV-08 y RF-INV-09): todo cambio de `stockQuantity` apunta con `lastMovementId` a un movimiento nuevo del mismo producto, escrito en la misma petición (su `createdAt` es la hora de la petición), con la misma diferencia o, en un conteo inicial, con lo contado. Un empleado activo solo cambia `stockQuantity` y `lastMovementId` de un producto inventariable, con una venta negativa ligada a un pedido que pasa de `closed` a `paid` en esa transacción; solo el administrador crea conteos iniciales, entradas mayores que 0 y ajustes con motivo. Cada movimiento exige que su producto apunte a él. Los movimientos los lee solo el administrador y nadie los edita ni los borra. Las reglas no pueden revisar las líneas del pedido, así que no comprueban que la venta sea la del pedido; es la misma confianza que el total del pedido.
- `Products`, `Categories`, `Taxes`, `RoomTypes`, `Settings`, `ChecklistTemplates`, `MaintenancePlans` y `Devices`: todos leen y solo un administrador escribe. Desde 0.9.8, crear, cambiar o borrar una categoría o un impuesto, y crear un producto o cambiar lo que muestra el selector (nombre, precio, categoría, impuesto o si está activo), exige escribir `Settings/catalog` con la hora de la petición en la misma escritura; una venta y el mínimo de existencias no lo exigen. `Settings/employees` solo lleva `employees` y `updatedAt`, con la hora del servidor. En `MaintenancePlans`, cualquier empleado activo además marca en `createdThrough` el día cuyas tareas preventivas crea, en la misma escritura que ellas (quinto PR de M14).
- `Rooms`: todos leen. Solo un administrador crea habitaciones, libres y limpias, y cambia sus datos (número, tipo, piso y si está activa), nunca su estado. `occupancy` cambia con el check-in y el check-out, y `housekeeping` con las tareas de limpieza. El check-in ocupa una habitación libre solo en la misma transacción que la reserva hospedada en ella, y solo si está limpia o si un administrador da un motivo; el cambio de habitación ocupa la nueva con las mismas condiciones y deja la anterior libre y por limpiar; cambiar la salida mueve `expectedCheckOutDate`; y el check-out la deja libre y por limpiar, todo en la misma transacción que la reserva (M12). Desde M15, cada paso de una limpieza cambia `housekeeping` en la misma escritura, firmado con `housekeepingTaskId`, su `uid` y la hora del servidor; las reglas comprueban que la tarea cambió en esa escritura y que el estado corresponde: en limpieza mientras está en curso, limpia al terminar y por limpiar en lo demás. Solo un administrador marca a mano una habitación libre limpia o por limpiar (decisión 9A de M15, RF-HAB-03). `deepCleaningSince` empieza a contar el primer día de las limpiezas, en la misma escritura que marca el día, y se reinicia al terminar una limpieza profunda. `sheetsChangedOn` empieza igual y se reinicia al terminar una salida, una profunda o un repaso con "Cambiar sábanas" (decisión 3A del segundo PR de M15).
- `Shifts`: cada empleado lee los suyos y solo un administrador escribe.
- `Attendance`: cada empleado crea y cierra sus propias marcaciones. Recepción lee solo las entradas abiertas, para ver quién está trabajando (RF-ASI-09, RF-TAR-02). Solo un administrador corrige: agrega una corrección a la vez, sin cambiar las anteriores ni las marcaciones, pone la salida que faltaba y registra las marcaciones de un turno que no las tuvo.
- `Guests` y `Reservations`: solo recepción y administración. Cada check-in escribe, en la misma transacción, el evento `checked_in`, un acompañante por cada persona además del huésped, la habitación ocupada y la autorización de datos del huésped con la hora del servidor (M12).
- `RoomBlocks`: todos los leen. Mantenimiento, recepción y administración los crean, amplían y levantan en la misma transacción que su tarea, y nunca se borran (tercer PR de M14).
- `RoomNights`: todos los leen, porque no tienen datos personales. Solo se crea si no existe. Recepción y administración los crean para reservas confirmadas u hospedadas; mantenimiento, recepción y administración, para bloqueos. Se borran para liberar noches (cancelar, no show, modificar, acortar, cambiar de habitación o levantar un bloqueo), en la misma transacción que ese cambio, y los borra quien puede crearlos.
- `RoomTasks`: todos los empleados activos las leen, porque no tienen datos personales; la app muestra a cada uno las de su área (RF-TAR-01). Cualquier empleado activo crea tareas. Un empleado del área toma una tarea sin asignar, poniendo su propio `uid`. Solo el empleado asignado la inicia, la devuelve o la termina; si la tarea está a cargo de un proveedor, lo hacen recepción y administración ([P36](#12-preguntas-abiertas)). Recepción y administración asignan. Solo un administrador cancela.
- `Photos` y `LostItems`: cualquier empleado activo crea. Solo recepción y administración entregan o descartan objetos, y descartar sin motivo solo pasa después de los días del parámetro. Una foto solo se crea con su tarea o su objeto, y solo se borra cuando otra la reemplaza (las de tareas) o cuando vence (cuarto PR de M14).

**Cómo saber el rol en las reglas:** leer `type`, `area` y `active` del documento del usuario con `get()`. Recepción es un `admin` o un empleado con `area` `reception`. Cada `get()` se cobra como una lectura de Firestore.

**Límite de las reglas con la ubicación:** la ubicación la reporta el celular, y las reglas no pueden comprobarla. El riesgo se reduce con la detección de ubicaciones simuladas y la revisión del administrador (R12).

## 9. Seguridad y deuda técnica

| # | Tema | Acción | Hito |
|---|---|---|---|
| S1 | El legacy guarda contraseñas en texto plano en `Users` | Como no hay datos productivos, una persona borra todos los datos de prueba de Firestore antes de publicar este PRD, porque el repo es público. Al eliminar el legacy (M1) se revisa que no queden. | M0 ✅ |
| S2 | La API key de `google-services.json` está en el historial público del repo | Se decidió mitigar sin reescribir el historial: reglas de Firestore estrictas y una key por plataforma. La de Android (la expuesta) se restringe al paquete y a la SHA-1, y la de iOS, al bundle id. Escritorio se registra como app Web con su propia key, limitada por API, que se lee de `desktopApp/firebase.properties` (fuera del repo). Como la key de escritorio se puede extraer del instalador y con ella se pueden crear cuentas de Auth por la API REST, RF-AUTH-07 es obligatorio. Las keys quedaron restringidas y las reglas publicadas el 2026-11-14. | M2 ✅ |
| S3 | Las reglas de Firestore no se sabe si están desplegadas | Versionar las reglas en el repo (`firestore.rules`) y desplegarlas. Versionadas y publicadas el 2026-11-14 para `Users` y `Orders`. | M2 ✅ |
| S4 | Protección adicional | Secret scanning y push protection en GitHub: activos, comprobado el 2026-11-17. La alerta #1, la key antigua de Android en el historial, quedó cerrada como "Won't fix" (S2), comprobado el 2026-12-08. App Check no se usa en la versión 1.0.0 (V3). | M16 ✅ |
| S5 | Módulo legacy `app` duplicado | Eliminarlo en M1: ya no quedan pantallas por migrar desde ahí ni usuarios que lo usen | M1 ✅ |
| S6 | Primer administrador | Crearlo a mano en Firebase Auth y en `Users/{uid}` (P1). Creado el 2026-11-14. | M2 ✅ |
| S7 | Las reglas nuevas pueden bloquear a todos o dejar huecos | ~~Tests de las reglas en el emulador de Firebase~~: descartados el 2026-11-14 (sección 13). En su lugar, antes de publicar las reglas se revisan a mano, por rol y por cada cambio de estado, con el simulador de reglas de la consola de Firebase, y se despliegan en un horario de poca operación. Las de M2 se comprobaron el 2026-11-14 con peticiones reales después de publicarlas: sin sesión, cuenta sin perfil y administrador. | M2 ✅ |
| S8 | Registro abierto | Quitar la pantalla (RF-AUTH-02) y exigir documento activo en las reglas (RF-AUTH-07) | M2 ✅ |
| S9 | Datos personales de huéspedes | Reglas por rol revisadas con el simulador de reglas de la consola (S7). Los documentos de identidad no aparecen en logs, mensajes de error ni respaldos sin control. Primer PR de M11: reglas de `Guests`, `Reservations` y `RoomNights` solo para recepción y administración; los ids no llevan datos personales, el texto de un huésped o una reserva en el código no muestra sus datos, y Configuración avisa que el respaldo los trae. Reglas publicadas y comprobadas con peticiones reales el 2026-11-22: 38 casos por rol, incluida una reserva de 30 noches con sus noches en un solo commit; y las de modificar, cancelar y "no llegó" del segundo PR, 24 casos, incluida la cancelación de esa reserva de 30 noches. En M12 se comprobaron igual las del check-in (42 casos, con los de M10 y M11 que comparten reglas), los pagos de la estadía (13), el check-out y las devoluciones (15) y los cambios de la estadía (23), según la sección 13. | M11 y M12 ✅ |
| S10 | Ubicación de los empleados | Pedir el permiso solo al marcar, explicar para qué se usa y no guardar coordenadas (RF-ASI-10). Hecho: antes del permiso del sistema, la app explica que solo guarda a cuántos metros del hotel se marcó; la ubicación se lee una vez al marcar o al fijar la zona, y el permiso es solo mientras se usa la app. | M8 ✅ |
| S11 | Palabras partidas en dos líneas | Las pruebas de diseño ya revisan que ninguna palabra se parta en dos líneas, pero solo en el calendario de fechas. Falta activarlo en todas las pantallas y corregir las que hoy la parten, casi todas a 320 dp o con la letra al 130 %: cierre de caja ("Efectivo esperado"), empleado (el correo y los chips del tipo y el área), cobro y la selección del método ("Transferencia"), la lista de pedidos ("Habitación 1204"), el aviso del inicio de sesión (el correo), el aviso sin conexión de Marcaciones › Horas y la grilla de productos. Puede haber más: cada prueba se detiene en el primer ancho que falla. | Sin asignar |

## 10. Hoja de ruta

Cada hito sale de `develop` en su propia rama y vuelve con un PR, y empieza resolviendo sus validaciones de la [sección 12](#12-preguntas-abiertas).
Las fases ordenan la construcción. El hotel no recibe la app hasta M16, que la entrega completa como la versión 1.0.0 (decisión del 2026-11-17). Con todos los requisitos terminados, M16 se planeó el 2026-12-07 con un piloto (decisiones 1A a 8A de M16) y se replanteó el 2026-12-08: en vez del piloto, una fase de pruebas con un grupo pequeño.

| Hito | Fase | Rama | Contenido | Depende de |
|---|---|---|---|---|
| M0 | — | `task/prd` | Este PRD (primer PR) y los diagramas de la [sección 16](#16-diagramas) (segundo PR). Borrar los datos de prueba (S1). | — |
| M1 | 1 ✅ | `feature/remove-legacy` | Eliminar `app` (S5), revisar que no queden datos de prueba (S1), ruta `Users/{uid}` (P9) y CI (RNF-07). Va primero porque, sin usuarios productivos, es el momento más barato. | M0 |
| M2 | 1 ✅ | `feature/security-baseline` | S2, S3, S6, S7 y S8. Roles, áreas y `active` en las reglas. RF-AUTH-02 y RF-AUTH-07. | M1 |
| M3 | 1 ✅ | `feature/current-orders-1` a `-4` | Estados nuevos (RF-ORD-04), RF-ORD-06, RF-ORD-08, RF-ORD-09, RF-AUTH-03, RF-CUR-01 a RF-CUR-08, RF-CUR-10 a RF-CUR-13 y `Payments`. Validaciones V2 y V6. | M2 |
| M4 | 1 ✅ | `feature/inventory-1` y `-2` | RF-INV-01 a RF-INV-04, RF-INV-07 y RF-ORD-07 | M2 |
| M5 | 1 ✅ | `feature/balance-1` y `-2` | RF-BAL-01 a RF-BAL-04, RF-BAL-06 y RF-BAL-07. Validación V8. | M3 y M4 |
| M6 | 1 ✅ | `feature/roles-admin-1` y `-2` | RF-AUTH-04, RF-AUTH-05 y RF-EMP-01 a RF-EMP-07. Validación V1. | M2 |
| M7 | — | — | Era la salida de la fase 1 con su piloto. Se unió a M16 (decisión del 2026-11-17). | — |
| M8 | 2 ✅ | `feature/attendance-1` a `-3` | RF-ASI-01 a RF-ASI-11 y S10, en tres PR: horarios y parámetros (RF-ASI-01 y 02); marcación desde el celular y desde recepción (RF-ASI-03, 04, 05, 10 y 11, y S10); y seguimiento (RF-ASI-06 a 09). Validación V5, en lo que se puede comprobar fuera del hotel: la detección de ubicaciones simuladas. | M6 |
| M9 | — | — | Era la salida de la fase 2. Las pruebas de ubicación dentro y alrededor del hotel pasaron a M16. | — |
| M10 | 3 ✅ | `feature/rooms` | RF-HAB-01 a RF-HAB-04, en un PR | M6 |
| M11 | 3 ✅ | `feature/reservations-1` a `-3` | RF-RES-01 a RF-RES-07, RF-RES-09 y S9, en tres PR: huéspedes, crear reserva y habitaciones libres sin cruces (RF-RES-01 a 03 y S9); modificar, cancelar, no llegó, y llegadas y salidas del día (RF-RES-05 a 07 y 09); y el calendario de ocupación (RF-RES-04) | M10 |
| M12 | 3 ✅ | `feature/stays-1` a `-4` | RF-EST-01 a RF-EST-07, RF-EST-09 y RF-BAL-08, y el huésped actual en el tablero de habitaciones (RF-HAB-04), en cuatro PR: check-in, habitación no lista, huéspedes en casa y el huésped en el tablero (RF-EST-01 a 04 y RF-HAB-04); pagos de la estadía y alojamiento en el balance (RF-EST-09 y RF-BAL-08); check-out, salida anticipada y devoluciones (RF-EST-07); y extender o acortar y cambio de habitación (RF-EST-05 y 06) | M11 |
| M13 | — | — | Era la salida de la fase 3 con un piloto en recepción. Se unió a M16. | — |
| M14 | 4 | `feature/maintenance-1` a `-5` | RF-TAR-01 a RF-TAR-09 y RF-MAN-01 a RF-MAN-06, en cinco PR (decisión 1A de M14): reportar un daño, la lista, tomar, iniciar, devolver, terminar sin bloqueo, sin conexión y cancelar (RF-MAN-01, RF-TAR-01, 03, 05 y 06); asignar, proveedor externo, avisos de urgencia y tiempos objetivo (RF-TAR-02, RF-MAN-02 y 04); bloqueos y el estado de la habitación (RF-MAN-03, RF-TAR-04 y RF-MAN-05); fotos (RF-TAR-07); y preventivo, historial por habitación y reportes (RF-MAN-06, RF-TAR-08 y RF-TAR-09). Validación V7, resuelta. | M11 |
| M15 | 4 | `feature/housekeeping-1` a `-4` | RF-LIM-01 a RF-LIM-07 y los reportes de limpieza de RF-TAR-09, en cuatro PR (decisión 1A de M15): tareas de limpieza y su ciclo (RF-LIM-01, 02, 03, 05 y 06); listas de chequeo y parámetros (RF-LIM-04); objetos olvidados (RF-LIM-07); y reportes de limpieza (RF-TAR-09). | M12 y M14 |
| M16 | Todas | `feature/release-prep`, `task/testing-phase` y `release/1.0.0` | Pruebas y salida a producción de la versión 1.0.0, con las cuatro fases (decisiones del 2026-12-08). Primero, la preparación, fusionada el 2026-12-08: la versión visible en "Más" y en la navegación lateral, el APK firmado con la llave de producción cuando exista, el instalador `.msi` con los módulos de Java que necesita Firebase y su flujo de GitHub Actions, y la estimación de lecturas (V4). Después, la fase de pruebas: un grupo pequeño usa la app, sin duración fija, en el proyecto de Firebase de desarrollo desde la versión 0.9.9 (RNF-19; hasta la 0.9.8, en el de producción), para validar que las funciones sirven, mejorar flujos y corregir detalles. Los hallazgos se anotan en la hoja "Hallazgos HotelManagement" y cada mejora es un PR hacia `develop`, con versiones 0.9.N. Al final, se borra de producción lo que dejaron las pruebas hasta la 0.9.8, se cargan los datos reales y se sale a producción con la rama `release/1.0.0`, la etiqueta `v1.0.0` y el merge a `main`. Validaciones V4 (consumo de Firestore) y V5 (precisión del GPS en el hotel). El control de existencias (RF-INV-05, RF-INV-08, RF-INV-09 y RF-INV-10) entra en la fase de pruebas en dos PR, `feature/stock-1` y `-2`, con la validación V9 (decisiones del 2026-12-11). | M5, M8 y M15 |
| M17 | 1 | `feature/design-system-1` y `-2` | Sistema de diseño Majestic (RNF-18). Primer PR: colores claro y oscuro, letra Manrope, íconos, componentes y pruebas de diseño. Segundo PR: navegación por rol y área, y las pantallas de la fase 1 con el diseño nuevo, con cobro desde En curso y propina sugerida (RF-CUR-05, RF-AUTH-05 y RF-EMP-05). | M6 |

**Estado al 2026-12-08:** las fases 1 a 3 están terminadas y fusionadas en `develop`, y M17, el diseño nuevo, también: son 77 de los 99 requisitos vigentes de la sección 6. La fase 1 (M1 a M6) se cerró el 2026-11-17 y M17 el 2026-11-20; la fase 2, con M8 (asistencia, tres PR), el 2026-11-21; y la fase 3, con M10 (habitaciones), M11 (reservas, tres PR) y M12 (estadías, cuatro PR, el último fusionado el 2026-12-01). Faltan los 22 requisitos de la fase 4: M14 (RF-TAR-01 a 09 y RF-MAN-01 a 06) y M15 (RF-LIM-01 a 07). M14 empezó el 2026-12-02, en cinco PR; el primero (RF-MAN-01, RF-TAR-01, 03, 05 y 06) lleva el total a 82; el segundo (RF-TAR-02, RF-MAN-02 y RF-MAN-04), a 85; el tercero (RF-MAN-03, RF-TAR-04 y RF-MAN-05), a 88; el cuarto (RF-TAR-07), a 89, y el quinto (RF-MAN-06, RF-TAR-08 y los reportes de mantenimiento de RF-TAR-09), a 91. Con él, M14 queda completo; RF-TAR-09 se cierra con los reportes de limpieza de M15 (decisión 8A de M14). M15 empezó el 2026-12-05, en cuatro PR; el primero (RF-LIM-01, 02, 03, 05 y 06) lleva el total a 96, el segundo (RF-LIM-04), a 97, el tercero (RF-LIM-07), a 98, y el cuarto (los reportes de limpieza de RF-TAR-09), a 99. Con él, M15 queda completo y están hechos los 99 requisitos. La fase de pruebas sumó RF-EMP-08, el panel Inicio del administrador (2026-12-10), con lo que son 100 de 100, y el 2026-12-11 el control de existencias (RF-INV-05, 08, 09 y 10): con su primer PR (RF-INV-05 y RF-INV-08) son 102 de 104, y con el segundo (RF-INV-09 y RF-INV-10, versión 0.9.3), 104 de 104. M16 empezó el 2026-12-07. Su preparación se fusionó el 2026-12-08 (la versión en la app, el APK firmado y el instalador `.msi`), y ese día el piloto se cambió por una fase de pruebas con un grupo pequeño (decisiones del 2026-12-08). Firestore quedó limpio, con los usuarios admin y edwin para las pruebas. El 2026-12-17 las pruebas pasaron al proyecto de desarrollo, `hotelmanagementpdc-dev` (RNF-19, versión 0.9.9). Ese proyecto quedó con las reglas y los índices del repo, las keys restringidas como en producción y un administrador para crear las cuentas del grupo de prueba. El 2026-12-21, una revisión de la app en desarrollo trajo ocho ajustes (versión 0.9.10, decisión del 2026-12-21). El 2026-12-23, una revisión de usabilidad por rol trajo dos mejoras: una limpieza libre se empieza y se termina en unos cuatro toques, y el check-out cobra también los pedidos sin pagar a la habitación (versión 0.9.11, decisiones del 2026-12-23). Del 2026-12-24 al 2026-12-26 se sumaron el check-out con la salida prevista vencida, las lecturas de solo lo que cambió al volver a una pantalla y el rediseño de Inicio, Habitaciones, Reservas, Tareas y Estadía (versión 0.9.12, decisiones de esas fechas).

Pendientes que no son código. Para la fase de pruebas:
- Probar el inicio de sesión con los APK firmados con la llave de release (decisión del 2026-12-18): `./gradlew :androidApp:assembleDevRelease` genera el de las pruebas (RNF-19), y cada celular de prueba desinstala una vez la app de debug antes de instalarlo.
- Pasar a cada persona del grupo de prueba a la app de desarrollo ("Hotel Pruebas" en el celular y el `.msi` de `develop` en el computador), con su cuenta creada por un administrador en ese proyecto (RNF-19).
- En las sesiones en la nube, cambiar las variables del entorno a las del proyecto de desarrollo, con los nombres `FIREBASE_DEV_DESKTOP_*` (CLAUDE.md).
- Probar en iOS con sesión iniciada: hasta ahora solo se comprobó que compila y arranca.
- Revisar las pantallas en modo claro y oscuro en dispositivos reales (definición de terminado, sección 11).
- Cambiar la contraseña del primer administrador.

Antes de la salida a producción:
- Publicar en producción las reglas de la versión 0.9.12 (check-out con la salida prevista vencida, RF-EST-07) antes de instalarla allí. En desarrollo ya están publicadas.
- Borrar de Firestore y de Authentication lo que dejen las pruebas, y cargar los datos reales. Los pagos de prueba entrarían en el primer cierre de caja (RF-BAL-06).

M8 y M10 son independientes y pueden avanzar en paralelo, si hay más de una persona en el equipo.
M14 trae la base de tareas que usa la limpieza, por eso va antes que M15.

## 11. Definición de terminado

Un hito está terminado cuando:
- [ ] Los requisitos del hito cumplen sus criterios de aceptación.
- [ ] Las validaciones del hito (sección 12) están resueltas y su resultado quedó en la sección 13.
- [ ] Hay tests para la lógica nueva en `commonTest`, y `./gradlew :shared:allTests :shared:testAndroidHostTest :desktopApp:test` pasa.
- [ ] Android, escritorio e iOS compilan.
- [ ] Las pantallas nuevas se revisaron en modo claro y oscuro.
- [ ] Las pantallas nuevas usan los componentes del sistema de diseño, y los componentes nuevos tienen su prueba de diseño (RNF-18).
- [ ] No se subieron secretos (`google-services.json`, `GoogleService-Info.plist`, keystores).
- [ ] Si el hito cambia reglas o índices, `firestore.rules` y `firestore.indexes.json` se actualizaron y las reglas se revisaron con el simulador de reglas de la consola (S7).
- [ ] Si el hito guarda datos personales o usa la ubicación, solo los roles autorizados pueden leerlos, y se comprobó con el simulador de reglas (S7).
- [ ] El PR hacia `develop` cita los IDs de los requisitos que cubre.
- [ ] Este PRD se actualizó: estado de cada requisito y decisiones nuevas.

## 12. Preguntas abiertas

No quedan preguntas de negocio abiertas. Las validaciones técnicas se resuelven al empezar el hito indicado.

### Validaciones técnicas
| # | Qué hay que comprobar | Si no se cumple | Afecta | Hito |
|---|---|---|---|---|
| V1 | Crear cuentas sin cerrar la sesión actual: con una segunda instancia de Firebase en GitLive, o con la API REST de Firebase Auth **Resuelta el 2026-11-17:** se cumple con una segunda instancia de Firebase, probada en escritorio: la cuenta se crea ahí y la sesión del administrador no cambia, ni tras reiniciar. En escritorio la librería no envía el correo de contraseña, así que se pide por la API REST. | Usar la otra opción; las dos funcionan en Spark | RF-EMP-04, RF-ASI-11 | M6 |
| V2 | Que los pedidos guardados sin conexión se conserven al cerrar y abrir la app, en Android y en escritorio. **Resuelta en escritorio el 2026-11-14:** se cumple, una vez que la base local sale de la carpeta temporal (sección 13). En Android se probó a mano el 2026-11-15 en modo avión, cerrando y abriendo la app: se cumple. | En escritorio, guardar los pendientes en un archivo local propio | RF-ORD-09 | M3 |
| V3 | Que App Check no tiene proveedor para la app de escritorio (JVM). **Resuelta el 2026-11-17:** no lo tiene. Firebase trae proveedores para Android (Play Integrity), Apple (DeviceCheck y App Attest) y web (reCAPTCHA); uno propio necesita un servidor, es decir, Blaze. GitLive tampoco tiene un módulo de App Check. App Check no se usa en la versión 1.0.0 (sección 13). | Si lo tuviera, exigirlo; si no, dejarlo en modo de monitoreo | S4, R12 | M16 |
| V4 | Uso real de Firestore contra la cuota diaria de Spark, en la fase de pruebas y en las primeras semanas de producción. Se mide según la decisión 7A del replanteo de M16: en las pruebas, cuántas lecturas cuesta cada acción, y en producción, el total de cada día | Reducir listeners y lecturas. Pasar a Blaze solo con una decisión nueva. | RNF-12 | M16 |
| V5 | Precisión del GPS dentro del hotel y detección de ubicaciones simuladas. **La detección, resuelta el 2026-11-20** (sección 13): Android e iOS la marcan y la app la rechaza. Falta medir la precisión dentro del hotel, en la fase de pruebas. | Ajustar el radio y la precisión; siempre queda el computador de recepción | RF-ASI-10 | M8 (detección de ubicaciones simuladas) y M16 (precisión en el hotel) |
| V6 | Que agregar productos sin conexión desde dos dispositivos no pise líneas ni el total (`arrayUnion` e `increment`). Y que, si otro dispositivo cerró el pedido mientras tanto, la app detecte que el servidor rechazó esos productos y avise, aunque se haya cerrado y abierto la app. **Resuelta el 2026-11-16:** se cumple con `arrayUnion` y sin `increment` (sección 13). Dos dispositivos sin conexión agregaron líneas al mismo pedido y el servidor conservó las de ambos; con el pedido cerrado mientras tanto, el servidor rechazó las líneas y la app lo detectó después de reiniciar. | Permitir agregar productos solo con conexión | RF-CUR-13 | M3 |
| V7 | Tamaño de las fotos comprimidas, y que solo se lean al abrir el detalle. **Resuelta el 2026-12-02** (sección 13): reduciendo el lado mayor a 1.600 px y bajando la calidad JPEG hasta que quepa, todas las pruebas quedaron por debajo de 200 KB, incluida una foto de 12 MP llena de ruido (170 KB). En el cuarto PR de M14 la compresión quedó en cada plataforma; en escritorio, una prueba automática comprime una foto de 12 MP llena de ruido a 1.600 px y menos de 200 KB. Falta comprobarla con fotos de la cámara de Android e iOS, en un dispositivo. | Bajar la calidad o quitar las fotos | RF-TAR-07 | M14 |
| V8 | Si GitLive permite consultas de suma y conteo en Firestore para el balance. **Resuelta el 2026-11-17:** GitLive 2.7.0 tiene `count()` y `sum()` en Android, escritorio e iOS (revisado en el código de la librería, no con una petición real), solo contra el servidor y con la suma como decimal. No se usan: solo dan totales de una consulta y no sirven para el desglose por producto (sección 13). | Sumar en el cliente, consultando solo el rango elegido | RF-BAL-01 | M5 |
| V9 | Que cobrar descuente las existencias una sola vez aunque dos dispositivos cobren el mismo pedido; que dos pedidos con el mismo producto, cobrados a la vez, descuenten los dos; que un empleado no pueda cambiar existencias fuera de un pago; y cuántos productos inventariables distintos caben en un pago antes del límite de lecturas de las reglas. **Resuelta el 2026-12-11** (sección 13): las reglas pasaron 57 casos en el emulador. Con peticiones reales, el mismo pedido solo se cobró una vez y dos pedidos con el mismo producto descontaron los dos; un pago con 20 productos inventariables distintos pasó con la regla completa (no se probó más). El emulador no aplica el límite de lecturas. | Que la regla del producto compruebe solo el movimiento y la del movimiento, el pedido | RF-INV-08 | M16 |

### Preguntas resueltas
Las respuestas anteriores al 2026-11-17 llaman v1.0 a v1.3 a lo que hoy son las fases 1 a 4.

| # | Pregunta | Respuesta |
|---|---|---|
| P1 | ¿Quién puede crear cuentas? | Solo el administrador. El primer administrador se crea a mano. |
| P2 | ¿Qué significa cada estado del pedido? | Cerrado: ya se culminó y está en proceso de cobro. Pagado: el cliente pagó. Abierto y En curso resultaron ser el mismo estado (P21). |
| P3 | ¿Se puede editar o cancelar un pedido? | Se edita en todos los estados menos en Pagado. Un pedido Cerrado debe volver a En curso para modificarse. |
| P4 | ¿Qué métodos de pago hay? | Efectivo y transferencia |
| P5 | ¿El inventario controla existencias? | ~~Solo catálogo en la v1.0~~. El 2026-12-11: sí, los productos inventariables, en unidades enteras, descontadas al pagar cada pedido (RF-INV-05 y RF-INV-08 a 10). Entra en la fase de pruebas. |
| P6 | ¿Qué reportes necesita el balance? | Total mensual con filtros (fecha, método de pago, etc.) |
| P7 | ¿En qué plataformas se usará? | Se mantienen Android, iOS y escritorio, porque el esfuerzo es casi el mismo |
| P8 | ¿Hay que tomar pedidos sin conexión? | Sí |
| P9 | ¿Se puede cambiar la ruta de usuarios a `Users/{uid}`? | Sí. No hay usuarios productivos, así que no hace falta migrar datos. |
| P10 | ¿Cómo se distribuye la app? | Solo versiones locales, sin publicar en tiendas |
| P11 | ¿Hay una fecha objetivo para la v1.0? | No |
| P12 | ¿Qué se usa hoy para registrar pedidos? | Papel, así que no hay datos digitales que migrar |
| P13 | ¿Cuántos empleados y dispositivos la usarán? | 2 administradores y hasta 10 empleados, con no más de 5 a la vez |
| P14 | ¿Los precios incluyen impuestos? | Permitir agregar impuestos cuando se quiera |
| P15 | ¿Se manejan propinas? | Sí, como campo opcional |
| P16 | ¿Cómo funciona el cargo a la habitación? | Por ahora no se tendrá esa opción |
| P17 | ¿Hay turnos y cierre de caja? | Cierre diario, con el día de 6:00 a. m. a 5:59 a. m., y opción de un cierre de turno manual |
| P18 | ¿Hay cortesías o descuentos? | Quedan para otra versión |
| P19 | ¿Piscina y bar necesitan destinos propios? | Sí, se agregan los dos |
| P20 | ¿Quién puede cancelar un pedido? | Solo un administrador, con un motivo |
| P21 | ¿Qué diferencia a Abierto de En curso? | Son el mismo estado: el mesero se acerca a una mesa, agrega productos y el pedido queda En curso |
| P22 | ¿Cómo se distribuye en iOS sin tiendas? | Al inicio solo Android y escritorio. iOS queda listo en el código y se hace el procedimiento cuando se necesite. |
| P23 | ¿Se agrega un rol de recepción? | Sí. Desde el 2026-12-09 es un área y no un rol (decisión 1A de la primera ronda de hallazgos). |
| P24 | ¿Qué va primero después de la v1.0? | Asistencia (control de entrada y salida de empleados) en la v1.1, y reservas en la v1.2 |
| P25 | ¿Se cobran anticipos al reservar? | Por ahora no |
| P26 | ¿Una reserva puede incluir varias habitaciones? | Un mismo huésped puede tener varias habitaciones, cada una con su reserva (aclarado en P35) |
| P27 | ¿Las tarifas son fijas o por temporada? | Generalmente fijas, pero tener temporadas no estaría mal |
| P28 | ¿La app debe manejar la TRA y el SIRE? | Por ahora no. Se validará con el hotel cómo lleva ese proceso, para ayudarlo en próximas versiones. |
| P29 | ¿Desde dónde se marca la asistencia? | Desde el celular, solo dentro de la ubicación del hotel, o desde el computador de recepción. Sin ubicación, solo desde recepción. |
| P30 | ¿Cuántas habitaciones tiene el hotel? | Unas 30, aunque el número exacto no es decisivo para el diseño |
| P31 | ¿Quién inspecciona las habitaciones? | No hace falta un rol de supervisión. Limpieza y mantenimiento se manejan como estados de la habitación, con tareas que se asignan a un empleado o que el empleado toma. |
| P32 | ¿Mantenimiento cubre áreas comunes? | Por ahora solo habitaciones. Las áreas comunes se revisan después. |
| P33 | ¿Cada cuánto se hacen los repasos y el cambio de sábanas? | Todos esos valores los configura el administrador |
| P34 | ¿Se pasa Firebase al plan Blaze? | Lo ideal es no hacerlo. La validación de la sección 7 muestra que el alcance cerrado funciona en Spark. |
| P35 | ¿Cómo se paga una reserva de varias habitaciones? | No es una función: cada habitación es su propia reserva, aunque sea del mismo huésped y las mismas fechas |
| P36 | ¿Quién mueve el estado de una tarea a cargo de un proveedor externo? | Recepción o administración: inician, devuelven y terminan la tarea |
| P37 | ¿Quién ve el reporte de horas, los reportes de limpieza y mantenimiento y el historial por habitación? | Por ahora, solo el administrador |
| P38 | ¿En qué área del hotel y en qué fechas se hace el piloto? | Ya no hay piloto. El 2026-12-07 se respondió el área: todo el hotel a la vez, por dos semanas. El 2026-12-08 el piloto se cambió por una fase de pruebas con un grupo pequeño, sin fechas ni duración fijas (decisiones del 2026-12-08). |
| P39 | ¿Qué pasa con una entrada que lleva abierta más horas de las del parámetro? | Queda como salida pendiente para el administrador, y la siguiente marcación del empleado es una entrada nueva (2026-11-21) |

## 13. Registro de decisiones

Las decisiones anteriores al 2026-11-17 llaman v1.0 a v1.3 a lo que hoy son las fases 1 a 4, y M7, M9 y M13 a salidas que hoy forman parte de M16.

| Fecha | Decisión | Motivo |
|---|---|---|
| 2026-10-31 | Gitflow: `main`, `develop`, `feature/*`, `release/*` y `hotfix/*`. `task/*` para trabajo que no es código. | Base ordenada para las siguientes funciones |
| 2026-10-31 | Mitigar la API key expuesta con reglas y restricciones, sin reescribir el historial | Menor riesgo y menor costo |
| 2026-10-31 | Kotlin Multiplatform con Compose Multiplatform para Android, iOS y escritorio | Una sola base de código para las 3 plataformas |
| 2026-10-31 | Firebase vía GitLive `firebase-kotlin-sdk` y Koin para la inyección de dependencias | Mantener el backend actual. Hilt solo funciona en Android. |
| 2026-10-31 | Migración por fases, conservando el legacy `app` hasta el final | No romper la app Android actual |
| 2026-11-01 | El borrador del pedido conserva su id entre reintentos, y guardar tiene un tiempo límite de 15 s | Evitar pedidos duplicados y esperas indefinidas sin conexión |
| 2026-11-02 | Ampliar el alcance con turnos y asistencia, y con reservas, check-in y check-out | Cubrir las necesidades principales del hotel |
| 2026-11-02 | Solo el administrador crea cuentas y se quita el registro abierto | Respuesta a P1 |
| 2026-11-02 | Pagos en efectivo y transferencia, con propina opcional. Sin cargo a la habitación, descuentos ni cortesías por ahora. | Respuestas a P4, P15, P16 y P18 |
| 2026-11-02 | Inventario solo como catálogo, con impuestos opcionales | Respuestas a P5 y P14 |
| 2026-11-02 | Balance mensual con filtros, y cierre de caja diario (día de 6:00 a. m. a 5:59 a. m.) o manual | Respuestas a P6 y P17 |
| 2026-11-02 | Se pueden tomar pedidos sin conexión | Respuesta a P8 |
| 2026-11-02 | Ruta `Users/{uid}` sin migración de datos, porque no hay usuarios productivos | Respuesta a P9 |
| 2026-11-02 | Destinos piscina y bar | Respuesta a P19 |
| 2026-11-02 | Estados del pedido: En curso, Cerrado y Pagado, más Cancelado. Se edita en En curso; un pedido Cerrado se reabre para editarlo. Reemplaza la decisión de cuatro estados. | Respuestas a P2, P3 y P21 |
| 2026-11-02 | Solo un administrador cancela pedidos, con un motivo | Respuesta a P20 |
| 2026-11-02 | Al inicio se distribuye solo en Android y escritorio; iOS cuando se necesite | Respuestas a P7, P10 y P22 |
| 2026-11-02 | Rol de recepción | Respuesta a P23 |
| 2026-11-02 | Orden de fases: asistencia en la v1.1 y reservas en la v1.2 | Respuesta a P24 |
| 2026-11-02 | Reservas sin anticipos y tarifas fijas, con temporadas más adelante | Respuestas a P25 y P27 |
| 2026-11-02 | La TRA y el SIRE quedan fuera por ahora; se validará el proceso con el hotel | Respuesta a P28 |
| 2026-11-02 | Marcación desde el celular solo dentro del hotel, o desde el computador de recepción | Respuesta a P29 |
| 2026-11-02 | Agregar limpieza y mantenimiento como v1.3 | Pedido del negocio |
| 2026-11-02 | Una reserva es una habitación. Un mismo huésped puede tener varias reservas. Reemplaza el modelo de varias habitaciones por reserva. | Respuestas a P26 y P35 |
| 2026-11-02 | Limpieza y mantenimiento como tareas sobre la habitación, asignadas o tomadas por el empleado, sin rol de supervisión ni inspección. Los IDs de limpieza y mantenimiento se reorganizaron en `TAR`, `LIM` y `MAN`. | Respuesta a P31 |
| 2026-11-02 | Solo habitaciones; las áreas comunes se revisan después | Respuesta a P32 |
| 2026-11-02 | Los valores de operación los configura el administrador (RF-EMP-06) | Respuesta a P33 |
| 2026-11-02 | Quedarse en el plan Spark: fotos en Firestore, tareas creadas por el cliente y respaldo manual. Push y respaldos automáticos, después. | Respuesta a P34 |
| 2026-11-02 | Alcance cerrado de la v1.0 a la v1.3, según la sección 5. Lo nuevo entra por "Después". | Pedido del negocio |
| 2026-11-02 | Eliminar el legacy `app` en M1, antes de construir las pantallas que faltan. Reemplaza la decisión de conservarlo hasta el final. | No hay usuarios productivos (P9) ni pantallas por migrar desde ahí |
| 2026-11-02 | Borrar los datos de prueba de Firestore (S1) antes de publicar este PRD | El repo es público y este documento describe los riesgos que siguen abiertos hasta M2 |
| 2026-11-02 | Clean Architecture con MVI en `shared`. Las reglas de código están en `CLAUDE.md`. | Una base común y fácil de probar para todo el código que viene |
| 2026-11-02 | Las tareas a cargo de un proveedor externo las mueven recepción o administración | Respuesta a P36 |
| 2026-11-03 | Empezar M1 sin esperar los diagramas de M0, que avanzan en paralelo en su propia rama | Los diagramas son documentación y no bloquean el código |
| 2026-11-03 | En M1, `Users/{uid}` guarda solo `fullName`, `email`, `type` y `createdAt`. `area`, `active` y el rol `reception` llegan en M2 con las reglas, y `createdBy` en M6. | Mientras el registro siga abierto, no hay quién asigne el área ni quién figure como creador |
| 2026-11-03 | El CI no usa secretos: Android aplica el plugin de Google Services solo si existe `google-services.json` y, sin él, arranca sin Firebase, como escritorio | No hay que guardar la configuración de Firebase en GitHub |
| 2026-11-03 | El CI usa el caché básico de Gradle (`actions/cache`) y no el caché propietario que `setup-gradle` trae por defecto | Es abierto y sigue siendo gratis si el repo deja de ser público |
| 2026-11-03 | El código común de iOS se verifica con `./gradlew :shared:linkDebugFrameworkIosSimulatorArm64`, en macOS. El CI solo compila Android y escritorio (RNF-07). | La definición de terminado exige que iOS compile, y no había un comando para comprobarlo |
| 2026-11-03 | Por ahora, solo el administrador ve el reporte de horas (RF-ASI-08), los reportes de limpieza y mantenimiento (RF-TAR-09) y el historial por habitación (RF-TAR-08) | Respuesta a P37 |
| 2026-11-14 | Una API key por plataforma (S2). Escritorio deja de usar el `google-services.json` de Android: se registra como app Web en Firebase y lee su configuración de `desktopApp/firebase.properties`, que no se sube al repo. | Una key restringida al paquete y a la SHA-1 de Android no funciona desde un programa JVM, y así cada key se puede rotar sin afectar a las demás plataformas |
| 2026-11-14 | No se escriben tests automáticos de las reglas con el emulador de Firebase (S7). Las reglas se revisan a mano con el simulador de la consola antes de publicarlas. | Decisión del negocio: no instalar Node ni mantener otro conjunto de tests. Se acepta que un error en las reglas se detecte más tarde (R3). |
| 2026-11-14 | En M2 las reglas cubren solo `Users` y `Orders` con el modelo actual, y niegan todo lo demás. Cada hito agrega las reglas de sus colecciones. Hasta M3, quien creó un pedido puede volver a escribirlo mientras siga en `confirm`. | No escribir reglas para datos que aún no existen. Confirmar de nuevo tras un tiempo límite reescribe el mismo pedido con el mismo id. |
| 2026-11-14 | Una cuenta sin perfil activo ve una pantalla que lo explica y solo puede cerrar sesión. El perfil se observa en tiempo real, así que desactivar a un empleado le quita el acceso de inmediato. | RF-AUTH-07 y el escenario 6 de la sección 3 |
| 2026-11-14 | Registrar la app iOS en Firebase ahora, con su propia key restringida al bundle id | Poder probar iOS con Firebase desde M2. La distribución sigue para cuando se necesite (P22). |
| 2026-11-14 | M3 se entrega en tres PR hacia `develop`: base (estados nuevos, destinos y pedidos sin conexión), lista y detalle, y acciones (cerrar, reabrir, pagar, cancelar y editar). | Son unos 20 requisitos, y cada parte se puede revisar y probar por separado |
| 2026-11-14 | V2 en escritorio: la librería de Firebase para JVM guardaba su base local en la carpeta temporal del sistema, que el sistema operativo vacía. Ahora vive en la carpeta de datos de la aplicación del usuario. Con ese cambio, un pedido guardado sin conexión sobrevivió a matar el proceso y se envió al reabrir la app. | Sin el cambio, los pedidos pendientes de enviar se podían perder al reiniciar el computador. No hizo falta el archivo propio previsto como plan B. |
| 2026-11-14 | Al confirmar un pedido, la app espera 3 s al servidor. Sin respuesta, el pedido queda guardado en el dispositivo como pendiente de enviar, sin distinguir entre estar sin conexión y tener conexión lenta. Reemplaza la espera de 15 s con botón de reintentar (RF-ORD-06). | Firestore ya dejó el pedido en cola y lo envía solo, así que reintentar no aporta nada, y el mesero no se queda esperando con mala señal |
| 2026-11-14 | V6 se prueba en el tercer PR de M3, cuando las reglas permitan agregar productos a un pedido existente. Si el servidor rechaza productos después de reiniciar la app, Firestore no avisa: la app llevará su propia lista local de productos agregados sin confirmar. | Las reglas publicadas hoy no permiten esa escritura, así que no hay cómo probarla antes |
| 2026-11-16 | La lista de pedidos en curso se abre mostrando todos los pedidos, no solo los del empleado | Quien cobra en caja necesita ver los de cualquier mesero; "Mis pedidos" queda a un toque |
| 2026-11-16 | La lista de pedidos en curso se ordena y se filtra en la app, sin índice compuesto en Firestore | El listener solo trae pedidos abiertos, que son pocos, y así no hay que crear un índice a mano en la consola |
| 2026-11-16 | El evento "pedido creado" del historial se toma del propio pedido y no se guarda en `events` | El pedido ya guarda quién y cuándo. Un documento aparte se duplicaría o fallaría al reintentar un guardado (RF-ORD-05). |
| 2026-11-16 | La tercera parte de M3 se divide en dos PR: acciones de estado, pago, historial y reglas; y después edición de productos con V6. M3 queda en cuatro PR. | V6 solo se puede probar con las reglas nuevas publicadas, y el PR que toca dinero queda más fácil de revisar |
| 2026-11-16 | El pago de un pedido es siempre por su total, sin pagos parciales ni divididos. La propina se guarda aparte, en `tipAmount`. | El PRD no contempla pagos parciales, y el balance muestra las propinas separadas (RF-BAL-07) |
| 2026-11-16 | El pago de un pedido se guarda en `Payments/order_{id del pedido}` y las reglas solo permiten crearlo, en la misma transacción que pasa el pedido de `closed` a `paid` | Aunque dos dispositivos cobren a la vez, solo puede existir un pago por pedido (RF-CUR-08) |
| 2026-11-16 | Cualquier empleado activo cierra, reabre y cobra cualquier pedido, no solo los suyos. Solo un administrador cancela. | Tabla de la sección 6.3: quien cobra en caja no es siempre quien tomó el pedido |
| 2026-11-16 | No se puede quitar el último producto de un pedido. Si el pedido ya no va, lo cancela un administrador con un motivo. | Evitar pedidos vacíos por cobrar. Se implementa con RF-CUR-06. |
| 2026-11-16 | "Sin conexión" en el detalle de un pedido se deduce de que Firestore esté mostrando su copia local. Los botones de cerrar, reabrir, pagar y cancelar se desactivan con un aviso (RF-CUR-12). | No hace falta código de conectividad por plataforma, y una transacción sin servidor falla de todas formas |
| 2026-11-16 | Los impuestos por línea del pedido (`taxRate` y `taxAmount`) quedan para M4. Hechos el 2026-11-17. | Los impuestos se crean en M4 (RF-INV-07) |
| 2026-11-16 | V6: los productos se agregan a un pedido con `arrayUnion`, una línea con id propio por cada producto agregado, y **sin** `increment` para el total. El total que muestra la app sale siempre de las líneas, y `totalPayAmount` se guarda de nuevo al cerrar la cuenta y al quitar un producto. | En la prueba, la librería envió el `increment` como número decimal y las reglas, que exigen pesos enteros, rechazaron la escritura. Sin `increment` no hay total que dos dispositivos puedan pisar. |
| 2026-11-16 | Un producto agregado a un pedido que ya lo tiene queda como una línea aparte, sin sumar cantidades | `arrayUnion` solo fusiona bien líneas distintas, y el historial muestra cada ronda |
| 2026-11-16 | La app guarda en el dispositivo una lista pequeña de los productos agregados sin conexión que el servidor no ha confirmado. Al abrir el menú la compara con el pedido del servidor y avisa cuáles se rechazaron. En Android y escritorio es un archivo en la carpeta de datos de la app; en iOS, las preferencias del usuario. Sin dependencias nuevas. | Firestore descarta una escritura rechazada sin avisar, y más aún si la app se cerró (V6) |
| 2026-11-16 | Los productos pendientes de enviar también impiden cerrar sesión, igual que los pedidos pendientes | El servidor los rechazaría sin la sesión de quien los agregó (RF-AUTH-03, R5) |
| 2026-11-16 | M4 se entrega en dos PR: productos, categorías y catálogo desde Firestore; y después impuestos | El primero ya quita la lista fija de productos y se puede usar sin esperar los impuestos |
| 2026-11-16 | Las categorías son una colección propia, `Categories`, con su pantalla para crear, renombrar, ordenar y borrar. El producto guarda `categoryId`. Reemplaza el campo de texto `category`. | Decisión del negocio. Con el id, renombrar una categoría no obliga a tocar sus productos. |
| 2026-11-16 | El inventario empieza vacío: no se cargan los 9 productos de ejemplo ni categorías por defecto. Se descarta RF-INV-06 y se elimina `StaticProductCatalog`. | Decisión del negocio: esos productos solo servían de ejemplo |
| 2026-11-16 | Una categoría solo se borra si no tiene productos, activos o inactivos | Los productos no se borran, y quedarían sin grupo |
| 2026-11-16 | Solo el administrador ve "Inventario" en el menú. El resto de las secciones según el rol sigue en M6 (RF-AUTH-05). | Tabla de permisos de la sección 3 |
| 2026-11-17 | El porcentaje de un impuesto se guarda como entero en centésimas de punto (`rate`: 19 % es `1900`), con hasta dos decimales | Evitar números decimales en todo lo que termina en dinero |
| 2026-11-17 | El impuesto de una línea se calcula hacia adentro del precio de venta y se redondea al peso más cercano: con 19 %, $11.900 tienen $1.900 de impuesto. Cada línea guarda `taxRate` y `taxAmount`, y el pedido, la suma en `taxAmount`. | RF-INV-07: el precio de venta incluye el impuesto, y el balance lo muestra aparte (RF-BAL-07) |
| 2026-11-17 | El pedido copia el porcentaje del impuesto al agregar el producto. Cambiar o desactivar un impuesto solo afecta a lo que se pida desde entonces. | Igual que el precio: lo ya vendido no cambia |
| 2026-11-17 | El `taxAmount` del pedido, como el total, se vuelve a guardar al cerrar la cuenta y al quitar un producto | Agregar líneas con `arrayUnion` no actualiza las sumas del pedido (V6) |
| 2026-11-17 | M6 se entrega en dos PR: empleados, recuperar contraseña y menú por rol; y después parámetros y respaldo | El primero es lo que permite crear las cuentas del equipo |
| 2026-11-17 | V1: las cuentas de empleados se crean en una segunda instancia de Firebase. En escritorio, el correo de contraseña se pide por la API REST de Firebase Auth. | La segunda instancia guarda su propia sesión y no toca la del administrador. La librería de escritorio no implementa el envío del correo. |
| 2026-11-17 | El empleado nuevo recibe el correo de "restablecer contraseña" de Firebase, con la plantilla pasada a español en la consola, que sirve de bienvenida y de recuperación | Es la única plantilla que Firebase ofrece para elegir contraseña, y así el administrador nunca la conoce (RF-EMP-04) |
| 2026-11-17 | Nadie cambia su propio rol ni se desactiva a sí mismo, ni en la app ni en las reglas | Así siempre queda al menos un administrador (RF-EMP-03), sin tener que contarlos en las reglas |
| 2026-11-17 | El correo de un empleado no se cambia desde la app. Gestionar empleados necesita conexión. | El correo es el usuario de inicio de sesión. Un cambio que solo quede en el dispositivo podría dejar con acceso a un empleado desactivado. |
| 2026-11-17 | Orden del menú: para el área de administración, Pedidos en curso, Balance, Inventario, Empleados y Crear pedido; para las demás áreas, Crear pedido y Pedidos en curso primero | RF-EMP-05: el área define qué aparece primero |
| 2026-11-17 | El inicio del día operativo se guarda en minutos después de la medianoche (`operationalDayStartMinutes`) y se cambia con conexión | Un cambio que solo quede en un dispositivo haría que ese dispositivo agrupe las ventas distinto del resto |
| 2026-11-17 | El respaldo se escribe desde escritorio en `Documentos/HotelManagement/Respaldos`, como JSON, leyendo siempre del servidor y con cada documento tal como está en Firestore. El JSON se escribe con código propio, sin dependencia nueva. | Leer de la caché podría dejar documentos por fuera sin avisar. Guardar los documentos crudos hace que el respaldo no dependa de lo que esta versión de la app sabe leer. |
| 2026-11-17 | "Configuración" es una sección del menú solo para administradores, con los parámetros y el respaldo | RF-EMP-06 y RF-EMP-07 |
| 2026-11-17 | V8: el balance lee una vez del servidor los pagos del periodo y suma en la app los totales, los desgloses y los filtros. No usa las consultas de suma y conteo de Firestore. Cambiar un filtro no vuelve a leer; cambiar el periodo o "Actualizar", sí. | Las agregaciones solo dan totales, y el desglose por producto necesita las líneas de cada venta. Cuesta una lectura por pago. |
| 2026-11-17 | Desde M5, el pago de un pedido copia del pedido `taxAmount`, `typeOrder`, `typeOrderNumber` y `products`, y las reglas comprueban que sean iguales a los del pedido | El balance y el cierre leen solo `Payments`, una lectura por venta, como dice la sección 6.5. Leer también los pedidos costaría el doble. |
| 2026-11-17 | Con un producto elegido, el balance muestra lo que vendió ese producto (cantidad, valor e impuesto), no los pagos completos que lo incluyen, y no cuenta propinas | La propina es del pago completo, no de un producto |
| 2026-11-17 | El periodo del balance es de máximo 31 días | Una lectura por pago: un periodo largo podría gastar buena parte de la cuota diaria de Spark (RNF-12) |
| 2026-11-17 | El balance y el cierre de caja necesitan conexión. Sin ella, la app muestra un aviso en vez de cifras de la caché del dispositivo. | Una caché incompleta daría totales equivocados sin avisar |
| 2026-11-17 | El filtro por destino es por tipo (habitación, mesa, piscina, bar u otro), sin número. Los pagos anteriores a M5, que no tienen destino, solo quedan por fuera al elegir un destino. | Es lo que sirve para comparar las áreas del hotel |
| 2026-11-17 | Lo pendiente por cobrar (RF-BAL-04) usa la consulta en tiempo real de pedidos abiertos que ya existe, y no depende del periodo elegido | Son pocos pedidos y no hay lecturas nuevas |
| 2026-11-17 | Tipos de cierre de caja: al guardar, el administrador elige "Cierre del día" o "Cierre de turno". El balance marca los días operativos que tuvieron pagos y terminaron sin "Cierre del día". El primer cierre cubre todos los pagos anteriores a él. Se implementa en el segundo PR de M5. | RF-BAL-06. Por eso hay que borrar los pagos de prueba antes del piloto. |
| 2026-11-17 | M5 se entrega en dos PR: balance (RF-BAL-01 a 04 y 07) con el cambio de `Payments`; y después cierre de caja (RF-BAL-06) con las reglas de `CashClosings` | Igual que M3, M4 y M6: cada parte se revisa y se prueba por separado |
| 2026-11-17 | Los cierres de caja se numeran 1, 2, 3… y ese número es su id. Cada cierre cuenta los pagos recibidos después del `to` del anterior, y su propio `to` es el momento del último pago que contó. Se guarda en una transacción que falla si el número ya existe. | Si dos administradores cierran a la vez, el segundo recibe un aviso en vez de cubrir los mismos pagos. Un pago registrado mientras se cuenta el efectivo pasa al siguiente cierre, sin perderse ni contarse dos veces. |
| 2026-11-17 | Un "Cierre del día" pertenece al día operativo en que se guarda. Si el hotel suele cerrar después de la hora de inicio del día, se cambia esa hora en Configuración (RF-EMP-06). | El día operativo ya existe para no partir el turno de la noche (P17) |
| 2026-11-17 | El tipo de cierre no tiene valor por defecto: el administrador lo elige cada vez. Antes de guardar, la app pide confirmación, porque un cierre no se edita. | Evitar que un cierre de turno quede como cierre del día por descuido |
| 2026-11-17 | La pantalla de cierre muestra los 10 cierres más recientes, y el respaldo (RF-EMP-07) incluye `CashClosings` | Revisar los últimos cierres cuesta 10 lecturas, y el respaldo guarda todo lo que no se puede reconstruir |
| 2026-11-17 | Se construye todo el alcance, las fases 1 a 4, antes del primer piloto. Hay un solo piloto y una sola salida a producción (M16), con la versión 1.0.0. M7, M9 y M13 se unen a M16. | Decisión del negocio: el hotel prueba y empieza a usar el producto completo |
| 2026-11-17 | Las versiones v1.0 a v1.3 pasan a llamarse fases 1 a 4. La versión 1.0.0 es la que se instala en el hotel, con las cuatro fases. | Evitar confundir una parte de la construcción con una versión que se entrega |
| 2026-11-17 | V3: App Check no se usa en la versión 1.0.0. La protección siguen siendo las reglas y las restricciones de cada key (S2). | Escritorio no tiene proveedor y nunca enviaría el token, así que App Check no se podría exigir. En Android exigiría una librería que no funciona en las tres plataformas. |
| 2026-11-17 | La alerta #1 de secret scanning, la key antigua de Android en el historial, se cierra como "Won't fix" citando S2. La cierra una persona. | La key está restringida al paquete y a la SHA-1 de Android desde el 2026-11-14, y el historial no se reescribe (decisión del 2026-10-31) |
| 2026-11-17 | El APK de producción se firma con una llave que crea una persona, con su propia contraseña, y que no se sube al repo. Su SHA-1 se agrega en Firebase y en la restricción de la key de Android. Se hace en M16. | Sin la llave no se puede actualizar la app instalada sin desinstalarla, y sin la SHA-1 la key rechaza al APK firmado |
| 2026-11-17 | Los computadores del hotel usan Windows. El instalador `.msi` se genera a mano en un computador con Windows, sin GitHub Actions. | El CI no usa secretos, y el repo es público: un instalador hecho en GitHub quedaría a la vista de cualquiera |
| 2026-11-17 | El menú muestra la versión de la app, y hay una guía del piloto en `docs/`: instalación, qué revisar cada día (V4), qué probar por rol, cómo reportar fallas y qué limpiar antes de empezar. Se hacen en M16. | Saber qué versión tiene cada dispositivo durante el piloto, y que el piloto no dependa de lo que alguien recuerde |
| 2026-11-17 | Las optimizaciones de lecturas de Firestore se deciden con lo que se mida en el piloto (V4). Mientras tanto solo se mantiene el límite de 31 días del balance. | Optimizar sin datos de uso real sería adivinar, y el límite evita que una sola consulta agote la cuota del día |
| 2026-11-19 | El diseño de la app es el sistema de diseño Majestic. La referencia publicada está en https://claude.ai/artifact/UmbzWLRQJ49gvdKXwaV6yt, y la implementación, en `shared/.../ui/designsystem`. El azul del logo (`#000434`) va en las superficies de marca y un azul más vivo (`#1D2B8F`) en las acciones, sobre grises fríos. El latón es solo un adorno. | Decisión del negocio: un diseño sofisticado, intuitivo, con pocos pasos y igual en todas las pantallas y plataformas |
| 2026-11-19 | Una sola fuente, Manrope (licencia OFL), empaquetada con los pesos 500 a 800, e íconos Material Symbols Rounded copiados como vectores (Apache 2.0). Sus licencias están en `licenses/`. | Se ve igual en Android, escritorio e iOS, sin dependencias nuevas en la app |
| 2026-11-19 | Navegación por rol y área: barra inferior de 3 a 4 destinos en celular y navegación lateral en escritorio. La app abre en la primera sección del área, sin menú intermedio. Reemplaza el menú de botones. | Menos pasos para lo que más se hace |
| 2026-11-19 | Un pedido En curso también se puede cobrar: "Cobrar" cierra la cuenta y registra el pago en un paso, con dos transacciones seguidas. Si el cobro falla, el pedido queda Cerrado y se cobra después. Las reglas no cambian. "Cerrar cuenta" sigue para cuando el huésped pide la cuenta y paga después. | Ahorra un paso en cada pedido que se paga al momento |
| 2026-11-19 | Al cobrar se sugiere una propina del 10 % del pedido, junto a "Sin propina" y "Otro valor" | Decisión del negocio |
| 2026-11-19 | Nada se sale de su contenedor ni queda encima de otro elemento (RNF-18). Se comprueba con pruebas de diseño en escritorio que usan `compose.uiTest`, una dependencia solo de pruebas aprobada este día. Las pruebas fallan si algo se sale o se recorta, si un texto se corta sin puntos suspensivos o si algo que se toca mide menos de 48 dp, a 320, 360 y 720 dp y con la letra al 100 % y al 130 %. | Pedido del negocio, después de ver componentes encimados en la propuesta de diseño |
| 2026-11-19 | Los mosaicos de producto reservan siempre el espacio del selector de cantidad. El control segmentado mide 56 dp, con opciones de 48 dp, y sus textos ocupan hasta dos líneas. | Agregar un producto no mueve la grilla, y con letra grande "Cierre del día" y "Cierre de turno" no quedan iguales |
| 2026-11-19 | M17, diseño y navegación, va antes de M8 y se entrega en dos PR: primero los colores, la letra y los componentes, y después la navegación y las pantallas de la fase 1 | Las fases 2 a 4 se construyen ya con el diseño nuevo, en vez de rehacerlas al final |
| 2026-11-20 | El segundo PR de M17 trae juntas la navegación y las 15 pantallas de la fase 1 | Decisión del negocio |
| 2026-11-20 | Mientras no existan Asistencia, Habitaciones ni Tareas, la barra inferior lleva solo lo que existe: los empleados ven Pedidos · Más, y los administradores de Administración, Pedidos · Caja · Más. Cada sección nueva entra en la barra de su área cuando se construye. Un administrador de otra área tiene las secciones de administración en "Más". | Decisión del negocio |
| 2026-11-20 | Desaparece la pantalla de introducción: sin sesión la app abre en el inicio de sesión, y al cerrar sesión vuelve ahí (RF-AUTH-03) | Un paso menos, como en el diseño aprobado |
| 2026-11-20 | La propina sugerida es el 10 % del valor del pedido sin impuestos, redondeado hacia abajo a la centena. Por ejemplo, $4.200 en un pedido de $46.000 con $3.407 de impuestos. | La Ley 1935 de 2018 limita la propina sugerida al 10 % del valor del servicio, sin decir si con impuestos o sin ellos. Así nunca pasa del tope. |
| 2026-11-20 | Al cobrar viene marcada "Sin propina": el empleado toca "10 %" u "Otro valor" cuando el huésped la acepta. El método de pago se elige cada vez, como antes. | Que no se registren propinas que no se pagaron, que luego descuadran la caja |
| 2026-11-20 | En tablet y escritorio, con espacio para los dos, los pedidos, los productos del inventario y los empleados abren su detalle al lado de la lista. Con menos espacio, el detalle abre en su propia pantalla. | El diseño aprobado del sistema Majestic |
| 2026-11-20 | Agregar productos a un pedido En curso usa la misma grilla que un pedido nuevo: se eligen varios a la vez y se agregan con un toque | Menos pasos que agregar uno por uno |
| 2026-11-20 | Las confirmaciones cortas ("Pedido enviado", "Pago registrado") salen en un mensaje abajo, que sigue visible al volver a la pantalla anterior. Al confirmar un pedido nuevo, la app vuelve a la lista. | Sin diálogos que haya que cerrar |
| 2026-11-20 | Cada pantalla tiene su prueba de desbordes (`ScreensLayoutTest`), con datos largos, a 320, 360, 720 y 1.024 dp y con la letra al 100 % y al 130 % | RNF-18: también en las pantallas, no solo en los componentes |
| 2026-11-20 | M8 se entrega en tres PR: horarios y parámetros; marcación desde el celular y desde recepción; y seguimiento (salidas olvidadas, correcciones, reporte de horas y quién está trabajando) | Decisión del negocio, como en M17 |
| 2026-11-20 | La ubicación del celular se lee con el servicio del sistema (Android y Core Location en iOS), sin librerías nuevas | Las dependencias deben funcionar en las tres plataformas, y Google Play Services es solo de Android |
| 2026-11-20 | El administrador fija la ubicación del hotel con "Usar mi ubicación actual", estando en el hotel, o escribiendo la latitud y la longitud | Decisión del negocio |
| 2026-11-20 | Cada marcación guarda la hora del servidor y la del celular. Si difieren en más de 5 minutos, queda "por revisar", y el reporte usa la hora del celular hasta que el administrador la confirme (RF-ASI-05). | Cubre la falta de conexión y también un celular con la hora mal |
| 2026-11-20 | V5, la parte técnica: Android detecta una ubicación simulada (`isMock`, o `isFromMockProvider` antes de Android 12) e iOS también (`isSimulatedBySoftware`, desde iOS 15; la app pide 15.3), sin librerías nuevas. La precisión dentro del hotel se mide en M16. | Resultado de V5 fuera del hotel |
| 2026-11-20 | "Mi horario" va en la sección Asistencia, donde después se marca. En servicio, recepción, limpieza y mantenimiento, la barra inferior queda Pedidos · Asistencia · Más. Administración tiene Asistencia y Horarios en "Más". | Un toque desde la barra para ver el turno y, en el segundo PR, marcarlo |
| 2026-11-20 | Los horarios se ven por semana, de lunes a domingo. "Copiar semana anterior" agrega los turnos que falten, sin repetir los que ya están. Un turno se borra, porque es un plan; las marcaciones no se borran. | Lo más común es repetir la semana y ajustar lo que cambia |
| 2026-11-20 | Las horas de un turno se escriben en formato de 24 horas, con o sin dos puntos (06:00 o 0600), porque el teclado numérico del celular no tiene dos puntos. Si el fin es antes del inicio, el turno termina al día siguiente. | Menos toques que un selector de hora |
| 2026-11-20 | La marcación es un solo botón grande: "Marcar entrada" o "Marcar salida", según haya una entrada abierta. En recepción el empleado escribe su correo y su contraseña, y la app marca la entrada o la salida que le toque. Lo que pasó queda escrito debajo, con la salida si falló: acercarse e intentar de nuevo, o marcar en recepción. | Un paso, y claro para cualquier persona |
| 2026-11-20 | En recepción la marcación necesita conexión y se confirma en el servidor; sin conexión, se avisa y no se marca. En el celular sí se marca sin conexión (RF-ASI-05). | El computador es compartido: una marcación que quedara esperando a nombre de un empleado saldría después, cuando ya se le dijo que falló |
| 2026-11-20 | La zona del hotel tiene un radio de 150 m y una precisión mínima de 100 m mientras el administrador no los cambie (el radio, entre 20 y 2.000 m; la precisión, entre 10 y 500 m). Sin la ubicación del hotel, nadie marca desde el celular. | Valores de partida, que se ajustan en el piloto (V5) |
| 2026-11-21 | Una entrada abierta por más horas de las del parámetro (16 por defecto) ya no se cierra al marcar: la siguiente marcación del empleado es una entrada nueva, y la vieja queda como salida pendiente para el administrador (RF-ASI-06) | Respuesta a P39: que una salida olvidada no bloquee la entrada del turno siguiente ni deje horas falsas |
| 2026-11-21 | El seguimiento de la asistencia va en una sección nueva, "Marcaciones", en Administración, con "Por revisar" y "Horas". Recepción y los administradores ven quién está en turno en Asistencia (RF-ASI-09). | Decisión del negocio, para el tercer PR de M8 |
| 2026-11-21 | Una marcación por revisar se confirma con un toque: la hora del celular (o del computador) o la del servidor, sin motivo; queda quién escogió cuál. Otra hora, y la salida que faltó, siempre llevan motivo (RF-ASI-07). | Decisión del negocio: lo común se resuelve rápido y lo raro queda explicado |
| 2026-11-21 | Se guarda cada corrección, con quién, cuándo, por qué y qué cambió. Las marcaciones nunca cambian; cuenta la hora de la última corrección de cada una. | Decisión del negocio (RF-ASI-07) |
| 2026-11-21 | Para un turno que terminó sin marcaciones, el administrador puede registrar la entrada y la salida, con motivo. Quedan como puestas por el administrador. | Decisión del negocio: el reporte refleja lo que pasó, con su explicación |
| 2026-11-21 | Una entrada cuenta para el turno del empleado que empieza más cerca, si cae entre 2 horas antes del inicio y el fin del turno. Llega tarde si entra después del inicio más la tolerancia. Un turno que aún no termina no cuenta como sin marcación, y lo marcado fuera de turnos suma como "sin turno". Cada turno y cada marcación sin turno van en el periodo del día en que empiezan (RF-ASI-08). | Decisión del negocio |
| 2026-11-21 | Una salida pendiente no suma horas hasta que el administrador pone la salida, y el reporte la señala (RF-ASI-06 y RF-ASI-08) | Decisión del negocio: no inventar horas |
| 2026-11-21 | El reporte abre en la quincena actual (del 1 al 15, o del 16 a fin de mes), con atajos a la quincena anterior, la semana, el mes y otras fechas, hasta 31 días como el balance. Se lee del servidor; sin conexión avisa en vez de mostrar datos incompletos, y las correcciones también necesitan conexión (RNF-04). | Decisión del negocio; la quincena es como se paga en Colombia |
| 2026-11-21 | El reporte pide las marcaciones por la hora del servidor, que el empleado no puede cambiar, con 2 días de margen a cada lado, y las ubica por la hora que cuenta. Así una marcación hecha sin conexión entra en su día, y una con la hora del celular muy distinta aparece por revisar en el periodo en que llegó al servidor. No necesita índices nuevos. | Decisión técnica del tercer PR de M8 |
| 2026-11-21 | M10 va en un solo PR. Los tipos y las habitaciones se configuran desde el mismo tablero, solo por un administrador: "Tipos de habitación" y "Agregar habitación", como las categorías y los impuestos desde el inventario. | Decisiones 1A y 6A de M10: el hito es pequeño, y no hace falta otra sección |
| 2026-11-21 | Recepción, limpieza y mantenimiento abren en Habitaciones, con la barra Habitaciones · Pedidos · Asistencia · Más. Servicio y administración tienen Habitaciones en "Más". | Decisión 2A de M10 |
| 2026-11-21 | La tarifa base por noche incluye el impuesto del tipo, como el precio de los productos: es lo que paga el huésped (RF-HAB-01, P27) | Decisión 3A de M10 |
| 2026-11-21 | Una habitación nueva empieza Disponible: libre y limpia | Decisión 4A de M10 |
| 2026-11-21 | Hasta las tareas de limpieza de la fase 4, cualquier empleado marca limpia una habitación libre que está por limpiar, y también la devuelve a por limpiar para deshacer un error. Queda quién y cuándo (`housekeepingChangedBy` y `housekeepingChangedAt`). | Decisión 5A de M10 (RF-HAB-03) |
| 2026-11-21 | El tablero es una grilla por piso: cada habitación muestra su número, su estado con color, ícono y palabra, y su tipo. Los filtros por estado dicen cuántas hay en cada uno. Un toque abre la habitación, con marcar limpia y, para el administrador, editarla. | Decisión 6A de M10 (RF-HAB-04) |
| 2026-11-21 | El respaldo (RF-EMP-07) exporta también las colecciones de asistencia, que M8 no había agregado, y las de habitaciones. Turnos y marcaciones respetan "desde una fecha", por el día en que empiezan, porque crecen cada día; los computadores autorizados, los tipos y las habitaciones van completos. Una prueba falla si una colección nueva queda por fuera. | Decisión del negocio, en M10 |
| 2026-11-21 | Marcar limpia funciona sin conexión, como las tareas de limpieza que reemplaza (RNF-04). Las reglas solo lo aceptan si la habitación sigue libre, activa y en el estado de antes, así que una marca vieja no pisa un check-in ni a otro empleado. El administrador cambia solo número, tipo, piso y si está activa, nunca el estado. El número de habitación no se repite, ni siquiera con una inactiva, y lo comprueba la app; tampoco el nombre de un tipo. Tipos y habitaciones se desactivan, no se borran. | Decisión técnica de M10 |
| 2026-11-21 | El calendario para elegir un periodo (balance y reporte de horas) escribe el rango como el resto de la app, "1 – 30 nov 2026", con la letra de títulos y alineado con "Elige el primer y el último día". Material lo escribía en letra de encabezado y partía la última fecha en dos líneas en Android, iOS y escritorio. Las pruebas de diseño del calendario revisan que ninguna palabra se parta; en las demás pantallas queda pendiente (S11). | Ajuste visual pedido por el negocio, incluido en el PR de M10 |
| 2026-11-22 | M11 va en tres PR: huéspedes, crear reserva y habitaciones libres sin cruces; modificar, cancelar, no llegó, y llegadas y salidas del día; y el calendario de ocupación | Decisión 1A de M11 |
| 2026-11-22 | "Reservas" es una sección nueva, solo para recepción y administradores, con las pestañas Hoy, Próximas y Calendario, y "Nueva reserva". La barra de recepción queda Habitaciones · Reservas · Pedidos · Asistencia · Más, y recepción sigue abriendo en Habitaciones. Los administradores la tienen en "Más". | Decisión 2A de M11 |
| 2026-11-22 | Al modificar una reserva, las noches nuevas toman la tarifa de la reserva. Si cambia a una habitación de otro tipo, todas las noches toman la tarifa base del tipo nuevo, y un administrador puede ajustarla. | Decisión 3A de M11 (RF-RES-05) |
| 2026-11-22 | Una reserva tiene de 1 a 30 noches. Una estadía más larga se hace en dos reservas. | Decisión 4A de M11: acota la transacción de las noches y las consultas del calendario |
| 2026-11-22 | Al reservar bastan el nombre y el teléfono del huésped. El documento (CC, CE, pasaporte, TI, PPT u otro), la nacionalidad (texto, "Colombia" por defecto) y el correo se completan después, y el check-in exige el documento (M12). | Decisión 5A de M11: quien llama a reservar no siempre da el documento |
| 2026-11-22 | El respaldo incluye huéspedes, reservas y noches. Configuración avisa que el archivo trae datos personales y que se guarda con cuidado (Ley 1581). Reservas y noches respetan "desde una fecha": las reservas por su salida y las noches por su fecha; los huéspedes van completos. | Decisión 6A de M11 (RF-EMP-07, RNF-14) |
| 2026-11-22 | Una reserva aparta cada noche en `RoomNights/{habitación}_{fecha}`, en la misma transacción. Las reglas solo dejan crear una noche que no existe, de una reserva de esa habitación y de esas fechas, así que dos reservas no se cruzan aunque se hagan al mismo tiempo (RF-RES-03). Las habitaciones libres se buscan leyendo solo las noches apartadas del rango elegido, sin índices nuevos. | Decisión técnica de M11 |
| 2026-11-22 | Los huéspedes se buscan por el comienzo de cualquier palabra del nombre o por el documento completo, con 20 resultados como máximo. Que un documento no se repita lo comprueba la app, como el número de habitación. Recepción usa la tarifa base del tipo; las reglas solo dejan otra tarifa a un administrador. | Decisión técnica de M11 (RF-RES-01 y RF-RES-02) |
| 2026-11-22 | "No llegó" (RF-RES-07) cuenta desde que termina el día operativo de la llegada: a las 6:00 a. m. del día siguiente, mientras el administrador no cambie esa hora | Convención de fechas del proyecto (RNF-10, P17) |
| 2026-11-22 | Cada cambio de una reserva queda en su historial (`Reservations/{id}/events`), como el de los pedidos: modificó (qué cambió, antes y después), canceló (con su motivo) y no llegó. La creación la dicen `createdBy` y `createdAt`. El historial se lee al abrir el detalle. | Decisión 1A del segundo PR de M11 (RNF-11) |
| 2026-11-22 | De una reserva confirmada se modifican las fechas, las personas, la habitación, las notas y el origen. El huésped no cambia: si es otra persona, es otra reserva. | Decisión 2A del segundo PR de M11 (RF-RES-05) |
| 2026-11-22 | "Reservas" abre en "Hoy": llegadas de hoy con el estado de su habitación, salidas de hoy y reservas sin llegar, que se marcan como "No llegó". Modificar, cancelar (con motivo) y "No llegó" los hacen recepción y administradores, y liberan o mueven las noches en la misma transacción. | Plan del segundo PR de M11 (RF-RES-05 a 07 y RF-RES-09) |
| 2026-11-22 | El calendario de ocupación (RF-RES-04) es la pestaña "Calendario" de "Reservas": habitaciones por día, cada reserva como una barra, en vistas de dos semanas o del mes, con flechas y "Hoy". Lee solo las reservas que llegan desde 30 días antes del periodo hasta su final, que por la decisión 4A son todas las que lo tocan. | Plan del tercer PR de M11 |
| 2026-11-22 | Tocar una noche libre del calendario abre "Nueva reserva" con esa habitación y esa noche elegidas; tocar una barra abre el detalle de la reserva | Decisión 1A del tercer PR de M11 |
| 2026-11-22 | El calendario abre en dos semanas desde hoy | Decisión 2A del tercer PR de M11 |
| 2026-11-28 | M12 va en tres PR: check-in con y sin reserva, habitación no lista, huéspedes en casa y huésped actual en el tablero (RF-EST-01 a 04 y RF-HAB-04); pagos de la estadía y alojamiento en el balance y el cierre de caja (RF-EST-09 y RF-BAL-08); y extender o acortar, cambio de habitación y check-out (RF-EST-05 a 07) | Decisión 1A de M12 |
| 2026-11-28 | Las estadías viven en "Reservas", con una pestaña nueva: Hoy · En casa · Próximas · Calendario. El detalle de una reserva hospedada trae sus acciones (pagos, extender o acortar, cambiar habitación y check-out, cada una con su PR). El check-in se hace desde las llegadas de "Hoy" y desde el detalle. En el tablero, una habitación ocupada muestra el huésped, solo a recepción y administración, y abre su estadía. | Decisión 2A de M12 |
| 2026-11-28 | El check-in sin reserva (RF-EST-02) se hace con "Llega ahora" en "Nueva reserva", que fija la llegada en hoy, o con "Check-in" en una habitación Disponible del tablero. Las dos crean la reserva ya hospedada, con sus noches, en una sola transacción. | Decisión 3A de M12 |
| 2026-11-28 | El check-in se hace solo en el día operativo de la llegada. Si el huésped llega otro día, primero se modifica la reserva. | Decisión 4A de M12 |
| 2026-11-28 | El check-in registra un acompañante por cada persona además del titular (adultos + niños − 1): todos con nombre, y los adultos también con su documento. Se guardan en `companions` de la reserva, no como huéspedes. | Decisión 5A de M12 (RF-EST-01) |
| 2026-11-28 | Cada check-in exige marcar que el huésped autorizó el tratamiento de sus datos personales (Ley 1581 de 2012), y guarda `dataConsentAt` en el huésped con la hora del servidor | Decisión 6A de M12 (RNF-14) |
| 2026-11-28 | Los pagos de alojamiento no llevan propina | Decisión 7A de M12 (RF-EST-09) |
| 2026-11-28 | El balance suma un filtro "Origen": todos, consumos o alojamiento. En los desgloses por producto y por destino, el alojamiento es un solo concepto, "Alojamiento"; los filtros de destino y de producto aplican solo a los consumos. El impuesto de cada pago de alojamiento es la parte proporcional del impuesto de la estadía, y el pago que deja el saldo en cero se lleva el resto, para que la suma cuadre exacta. | Decisión 8A de M12 (RF-BAL-08) |
| 2026-11-28 | Un check-out antes de la fecha prevista acorta la estadía hasta hoy, con una noche como mínimo: libera las noches que faltan y recalcula el total | Decisión 9A de M12 (RF-EST-05 y RF-EST-07) |
| 2026-11-28 | Si el huésped pagó más de lo que queda al acortar o al salir antes, la devolución se registra en la app: solo la hace un administrador, en efectivo o por transferencia y con un motivo. Resta en el balance y en el efectivo esperado del cierre de caja, y deja el saldo en cero. | Decisión 10A de M12 |
| 2026-11-28 | Al cambiar de habitación (RF-EST-06), las noches que faltan conservan la tarifa de la reserva | Decisión 11A de M12 |
| 2026-11-28 | El check-in escribe en una transacción la reserva, su evento, el huésped (documento, nacionalidad y autorización de datos) y la habitación, que guarda `stayReservationId`. Si la habitación no está lista, la reserva pasa a otra Disponible en el mismo check-in, con la tarifa de la decisión 3A de M11 y el cambio en el historial. El huésped del tablero sale de un listener sobre las reservas hospedadas, el mismo de "Hoy" y "En casa", solo para recepción y administración; su nombre no se copia en `Rooms`, que leen todos. No necesita índices nuevos. | Decisión técnica del primer PR de M12 (RF-EST-01 a 04, RF-HAB-04, RNF-14) |
| 2026-11-28 | Las reglas del check-in se comprobaron con peticiones reales después de publicarlas: 42 de 42 casos, con los de M10 y M11 que comparten reglas. La primera versión superaba el límite de Firestore de 1.000 expresiones evaluadas por petición, y rechazaba todo check-in de una reserva existente. Ahora cada escritura de una reserva pasa solo por la regla del estado al que llega: hospedada, confirmada, o cancelada y no llegó. Con el emulador local también pasan las peticiones más pesadas: 30 noches al reservar, al hacer el check-in sin reserva y al cambiar de habitación en el check-in. | S9, decisión técnica del primer PR de M12 |
| 2026-11-29 | Un pago de la estadía puede ser de cualquier monto, desde $1 hasta el saldo. La hoja abre con el saldo completo. | Decisión 1A del segundo PR de M12 (RF-EST-09) |
| 2026-11-29 | El saldo pendiente, o "Al día", se ve también en "En casa" y en "Salidas de hoy", para cobrar antes del check-out | Decisión 2A del segundo PR de M12 (RF-EST-09) |
| 2026-11-29 | Un pago de la estadía no se edita ni se borra, como todo pago. Uno registrado por error se corrige con una devolución del administrador con motivo (decisión 10A), que llega con el tercer PR. | Decisión 3A del segundo PR de M12 |
| 2026-11-29 | Un pago de la estadía se escribe en una transacción con lo que suma la reserva (`paidAmount` y `paidTaxAmount`, completos) y su evento `payment`, que es como recepción ve los pagos, porque `Payments` solo lo lee el administrador. Las reglas comprueban que el pago y la reserva cuadren, el saldo y el impuesto proporcional redondeado hacia abajo; se probaron en el emulador local (15 casos). El balance lee el origen de cada pago, sin consultas nuevas, y el cierre de caja ya contaba todo pago en efectivo. | Decisión técnica del segundo PR de M12 (RF-EST-09 y RF-BAL-08) |
| 2026-11-30 | Las reglas de los pagos de la estadía se comprobaron con peticiones reales después de publicarlas: 13 de 13 casos (pago parcial con su impuesto, el resto por el administrador, y rechazos por rol, impuesto, monto, propina, evento, id, datos de pedido, saldo en cero y reserva sin check-in) | S9, segundo PR de M12 |
| 2026-12-01 | M12 queda en cuatro PR: el tercero trae el check-out, la salida anticipada y las devoluciones (RF-EST-07, 9A y 10A); el cuarto, extender o acortar y el cambio de habitación (RF-EST-05 y RF-EST-06) | Decisión 1A del tercer PR de M12: cada uno toca muchas reglas y se prueban por separado |
| 2026-12-01 | Al cambiar de habitación, la nueva debe estar Disponible, como en el check-in; un administrador puede entregar una que se está limpiando, con un motivo (RF-EST-03) | Decisión 2A del tercer PR de M12 (RF-EST-06) |
| 2026-12-01 | El check-out después de la fecha prevista se permite tal como está, sin cobrar noches extra. Si el huésped se queda más noches, recepción extiende primero. | Decisión 3A del tercer PR de M12 (RF-EST-07). Reemplazada el 2026-12-25 |
| 2026-12-01 | Una devolución va de $1 hasta lo pagado: sirve para el saldo a favor al acortar o salir antes, y para corregir un pago registrado por error | Decisión 4A del tercer PR de M12 (decisión 10A y 3A del segundo PR) |
| 2026-12-01 | Una estadía en el hotel tiene su propia pantalla, "Estadía", que se abre desde "En casa", "Hoy" o el tablero: muestra los pedidos sin pagar a su habitación, el total, lo pagado y el saldo, y trae registrar pago, check-out y, para el administrador, registrar devolución. Los pagos salen del detalle de la reserva hacia esta pantalla. | Ajuste de la decisión 2A de M12 en su tercer PR: el detalle de la reserva ya no cabía con todas las acciones de la estadía |
| 2026-12-01 | El check-out escribe en una transacción la reserva como termina, su evento, las noches que libera y la habitación libre y por limpiar. Al salir antes, la estadía queda con las noches hasta hoy y el impuesto en proporción, redondeado hacia abajo. Una devolución es un pago negativo con su impuesto redondeado hacia arriba y nunca mayor que el pagado, para que al quedar lo pagado igual a la estadía corta, quede también su impuesto. Las reglas evalúan cada cambio de una reserva hospedada (pago, devolución o check-out) por separado; se probaron en el emulador local (25 casos, y la salida anticipada de 30 noches). | Decisión técnica del tercer PR de M12 (RF-EST-07, 9A y 10A) |
| 2026-12-01 | Las reglas del check-out y las devoluciones se comprobaron con peticiones reales después de publicarlas: 15 de 15 casos (saldo, motivo, habitación sin liberar, liberar sin check-out, pago después de salir, salida anticipada con saldo a favor, devolución de recepción, sin motivo y con otro impuesto). La misma corrida hizo check-out de las siete estadías de prueba de los PR anteriores y canceló la reserva confirmada que quedaba. | S9, tercer PR de M12 |
| 2026-12-01 | "Cambiar salida" y "Cambiar habitación" están en la pantalla "Estadía", junto a registrar pago y check-out. Las hacen recepción y administración. | Decisión 1A del cuarto PR de M12 (RF-EST-05 y RF-EST-06) |
| 2026-12-01 | Una estadía no se acorta a menos de lo que el huésped ya pagó: primero el administrador registra la devolución (decisión 10A), como en el check-out | Decisión 2A del cuarto PR de M12 (RF-EST-05) |
| 2026-12-01 | El cambio de habitación pide un motivo solo cuando un administrador entrega una habitación que no está lista (decisión 2A del tercer PR) | Decisión 3A del cuarto PR de M12 (RF-EST-06) |
| 2026-12-01 | Después de un cambio de habitación, el calendario muestra la estadía completa en la habitación actual; el historial dice dónde estuvo antes, y las noches pasadas siguen ocupadas en la anterior | Decisión 4A del cuarto PR de M12 (RF-EST-06, RF-RES-04) |
| 2026-12-01 | Al cambiar de habitación, el formulario avisa de los pedidos sin pagar a la habitación anterior, pero deja seguir: esos pedidos conservan su habitación y se cobran aparte (P16) | Decisión 5A del cuarto PR de M12 (RF-EST-06) |
| 2026-12-01 | Cambiar la salida escribe en una transacción la reserva, su evento `modified`, las noches que agrega o libera y la salida prevista de la habitación. El impuesto de un total nuevo es su parte proporcional, redondeada hacia abajo, y nunca menor que el impuesto ya pagado, para que lo pagado siempre quepa en la estadía; la salida anticipada del check-out usa la misma cuenta. El cambio de habitación escribe la reserva, su evento, las noches desde hoy en la habitación nueva y las dos habitaciones. Las reglas evalúan un cambio de una reserva hospedada que no toca lo pagado como cambio de habitación o de fechas, por separado; se probaron en el emulador local (31 casos, con 30 noches movidas de habitación), junto con las de los PR anteriores de M12. | Decisión técnica del cuarto PR de M12 (RF-EST-05 y RF-EST-06) |
| 2026-12-01 | Las reglas de los cambios de una estadía se comprobaron con peticiones reales después de publicarlas: 23 de 23 casos (extender con otra tarifa, otro impuesto, otras personas, sin mover la salida de la habitación, a 31 noches o sobre una noche ajena; acortar a menos de lo pagado; cambiar sin liberar o sin ocupar, a una ocupada, con otro número, con otra salida o a una por limpiar sin el motivo de un administrador; y los cambios válidos, con un pago y el check-out en la habitación nueva). La misma corrida cerró sus estadías de prueba y canceló su reserva confirmada. | S9, cuarto PR de M12 |
| 2026-12-02 | El piloto y la salida a producción (M16) quedan fuera del trabajo actual. Primero se terminan todos los requisitos (M14 y M15); después se hace un plan de validación que define cómo y dónde se hace el piloto, qué flujos se prueban u optimizan y cómo se sale a producción. Lo anotado hasta hoy para M16, los pendientes que no son código de la sección 10, P38 y las validaciones V4 y V5 son insumos de ese plan. | Decisión del negocio: terminar el alcance antes de decidir cómo validarlo |
| 2026-12-02 | V7: las fotos caben. Se reduce el lado mayor a 1.600 px y se baja la calidad JPEG hasta que la foto pese menos del parámetro (200 KB por defecto). Probado en escritorio con dos imágenes de 36 MP (104 y 148 KB a calidad 0,85) y una de 12 MP llena de ruido, el peor caso (170 KB a calidad 0,55), cada una en menos de 1,1 s. GitLive 2.7.0 no guarda bytes (`Blob`), así que la foto va en Base64, un 33 % más: unos 270 KB en el peor caso, lejos del límite de 1 MiB por documento. Cada plataforma comprime con lo que trae (Android con `Bitmap` y `ExifInterface` para la rotación, iOS con `UIImage`, escritorio con `ImageIO`), sin dependencias nuevas. La foto vive en `Photos` y la tarea guarda su id, así las listas nunca la leen. Con 2 fotos al día y 180 días son unos 100 MB del 1 GiB de Spark; con 10 al día, unos 475 MB. Falta comprobar la compresión con fotos de la cámara de Android e iOS (cuarto PR de M14). | Validación técnica de M14 (RF-TAR-07) |
| 2026-12-02 | M14 va en cinco PR: reportar y hacer los daños; asignar, proveedor y urgencias; bloqueos; fotos; y preventivo, historial y reportes | Decisión 1A de M14 |
| 2026-12-02 | Las tareas tienen su sección, "Tareas". Mantenimiento abre en ella, con la barra Tareas · Habitaciones · Pedidos · Asistencia · Más. Recepción la tiene en su barra en lugar de Asistencia, que pasa a "Más"; administración, en "Más"; y limpieza la recibe con M15. La barra del celular lleva como máximo cuatro secciones, las primeras que el rol permite. | Decisión 2A de M14 (RF-TAR-01) |
| 2026-12-02 | Cualquier empleado reporta un daño desde la habitación en el tablero ("Reportar daño"); mantenimiento, recepción y administración también desde "Tareas", escribiendo el número de la habitación | Decisión 3A de M14 (RF-MAN-01) |
| 2026-12-02 | La categoría sugiere la prioridad y quien reporta la puede cambiar: electricidad, plomería y cerrajería, urgente; aire acondicionado y TV o internet, alta; mobiliario y otro, normal. Una prioridad elegida a mano ya no cambia con la categoría. | Decisión 4A de M14 (RF-MAN-01) |
| 2026-12-02 | Una tarea devuelta con su nota sigue asignada a quien la devolvió, para que la retome; recepción la puede reasignar (segundo PR) | Decisión 5A de M14 |
| 2026-12-02 | Mientras haya una tarea urgente sin iniciar, una franja arriba de cualquier pantalla la muestra a mantenimiento, recepción y administración, y "Tareas" lleva un contador como el de Pedidos (segundo PR) | Decisión 6A de M14 (RF-MAN-02) |
| 2026-12-02 | Al terminar un mantenimiento, en M14 la habitación queda por limpiar; el retoque de limpieza se crea desde M15, con las demás tareas de limpieza. Mientras tanto se sigue marcando limpia desde el tablero (RF-HAB-03). | Decisión 7A de M14 (RF-MAN-05) |
| 2026-12-02 | Los reportes de mantenimiento llegan con M14 y los de limpieza con M15; RF-TAR-09 queda pendiente hasta entonces | Decisión 8A de M14 |
| 2026-12-02 | En el celular, la foto se toma con la cámara o se elige de la galería; en escritorio, se elige un archivo JPG o PNG. Sin dependencias nuevas: la cámara pide su configuración en Android y en iOS. | Decisión 9A de M14 (RF-TAR-07) |
| 2026-12-02 | Al cerrarse una tarea, su foto queda con su fecha de vencimiento, el cierre más los días del parámetro. El primer dispositivo que abre "Tareas" cada día borra las vencidas, y las reglas solo dejan borrar esas. | Decisión 10A de M14 (RF-TAR-07) |
| 2026-12-02 | Primer PR de M14, decisiones técnicas: las tareas no tienen datos personales, así que todos los empleados activos las leen y la app filtra las de cada uno (una sola consulta, sobre las abiertas). Tomar va en una transacción; iniciar, devolver, terminar, cancelar y reportar se guardan en el dispositivo y se envían al volver la conexión (RF-TAR-05). Si mientras tanto la tarea cambió, por ejemplo porque un administrador la canceló, las reglas rechazan el cambio y la tarea vuelve a verse como está en el servidor. Cada cambio escribe su evento con `lastEventId`, como en las reservas. Al terminar, los minutos empiezan con el tiempo desde el primer inicio y se pueden corregir; un costo de $0 es sin costo. Las tareas tienen su propio módulo de Koin. | Primer PR de M14 |
| 2026-12-02 | Las reglas de las tareas se comprobaron con peticiones reales después de publicarlas: 41 de 41 casos (reportar en una habitación activa o inactiva, a nombre de otro, ya asignada, con prioridad o tipo inválidos, sin descripción, sin sesión o con un perfil inactivo; tomar una libre, una tomada o devuelta por otro, para otro, desde recepción o un mesero; iniciar, devolver con y sin nota, iniciar otra vez sin cambiar el primer inicio y terminar con datos inválidos o por otro; cancelar desde recepción, mantenimiento o sin motivo; eventos sueltos o firmados por otro; leer y borrar). Antes pasaron 43 de 43 en el emulador local. Quedan como datos de prueba las tareas `rules-test-m14-075e36-t1` a `t4`, terminadas o canceladas, y cuatro perfiles inactivos "PRUEBA reglas M14 (borrar)"; la habitación de prueba 9999 se activó solo durante la prueba. | Primer PR de M14 |
| 2026-12-03 | Una tarea se asigna solo a empleados activos de mantenimiento, con los que tienen la entrada marcada primero. Un administrador sigue tomando tareas por su cuenta. | Decisión 1A del segundo PR de M14 (RF-TAR-02) |
| 2026-12-03 | Reasignar una tarea en curso la devuelve a pendiente en las manos nuevas y conserva su primer inicio; también se puede dejar sin asignar, por ejemplo si el técnico se fue | Decisión 2A del segundo PR de M14 (RF-TAR-02) |
| 2026-12-03 | El proveedor externo se elige en la misma hoja de "Asignar", con nombre y teléfono obligatorios | Decisión 3A del segundo PR de M14 (RF-MAN-04) |
| 2026-12-03 | El contador de "Tareas" muestra, para mantenimiento, sus tareas pendientes más las libres; para recepción y administración, las que están sin asignar | Decisión 4A del segundo PR de M14 (RF-MAN-02) |
| 2026-12-03 | La lista marca "Atrasada" una tarea pendiente que nunca empezó y pasó su tiempo objetivo | Decisión 5A del segundo PR de M14 |
| 2026-12-03 | Tiempo objetivo: urgente en horas (1 por defecto, de 1 a 24), alta hasta el fin del día operativo del reporte, normal en días (3 por defecto, de 1 a 30) y baja sin plazo. El administrador los cambia en Configuración. | Decisión 6A del segundo PR de M14 (RF-EMP-06) |
| 2026-12-03 | Una sola franja dice cuántas tareas urgentes hay sin iniciar y abre "Tareas": a mantenimiento le cuenta las libres y las suyas; a recepción y administración, todas. No aparece dentro de "Tareas", que ya las resalta. | Decisión 7A del segundo PR de M14 (RF-MAN-02) |
| 2026-12-03 | Segundo PR de M14, decisiones técnicas: asignar va en una transacción, como tomar, y la escriben solo recepción y administración. Las reglas comprueban que el empleado sea de mantenimiento, básico y activo, y que el evento `assigned` nombre a quien recibió la tarea. Una tarea con proveedor la mueven recepción y administración (P36), y mantenimiento no la ve ni la toma. Los avisos de la navegación solo escuchan las tareas quien llega a "Tareas" (RNF-12), sobre la misma consulta de las abiertas. Las reglas pasaron 71 de 71 casos en el emulador local, incluidos los 43 del primer PR. | Segundo PR de M14 |
| 2026-12-03 | Las reglas del segundo PR de M14 se comprobaron con peticiones reales después de publicarlas: 29 de 29 casos (asignar a un técnico, a limpieza, a un administrador o a un técnico inactivo; asignar desde mantenimiento o un mesero, con un evento que nombra a otro, con nota o sin la hora; reasignar una en curso y dejarla sin asignar; proveedor válido, con teléfono corto o junto a un técnico; la tarea del proveedor movida por recepción, un administrador o un técnico; asignar una terminada; y los tiempos de mantenimiento, guardados con los valores que ya tenían). Quedan como datos de prueba las tareas `rules-test-m14b-9c4233-t1` a `t4`, terminadas o canceladas, y cinco perfiles inactivos "PRUEBA reglas M14 PR2 (borrar)". | Segundo PR de M14 |
| 2026-12-04 | Un bloqueo es como una reserva: desde su primera noche hasta la mañana en que la habitación vuelve a estar libre, de 1 a 30 noches, empezando hoy o después | Decisión 1A del tercer PR de M14 (RF-MAN-03) |
| 2026-12-04 | Se bloquea desde el detalle de una tarea abierta: quien la tiene en mantenimiento, recepción y administración. Reportar sigue funcionando sin conexión; bloquear no. | Decisión 2A del tercer PR de M14 (RF-MAN-03) |
| 2026-12-04 | Si hay reservas o un huésped en esas noches, la app las muestra y no bloquea, y la tarea queda con "Bloqueo pendiente" y las fechas pedidas, para que recepción mueva a los huéspedes y bloquee. Mantenimiento ve las noches ocupadas, sin los nombres de los huéspedes (RNF-14). | Decisión 3A del tercer PR de M14 (RF-MAN-03) |
| 2026-12-04 | Un bloqueo se amplía, con la misma revisión de noches ocupadas y hasta 30 en total, y se levanta antes de terminar la tarea, desde hoy | Decisión 4A del tercer PR de M14 (RF-MAN-03) |
| 2026-12-04 | Al terminar un mantenimiento, la casilla "La habitación necesita limpieza" viene marcada y se puede desmarcar. Solo aplica a una habitación libre y limpia: una ocupada se limpia con el huésped. | Decisión 5B del tercer PR de M14 (RF-MAN-05) |
| 2026-12-04 | Terminar o cancelar una tarea con bloqueo necesita conexión, porque libera noches que otros pueden estar reservando. Sin bloqueo, sigue funcionando sin conexión. | Decisión 6A del tercer PR de M14 (RF-TAR-05) |
| 2026-12-04 | Tercer PR de M14, decisiones técnicas: el bloqueo, sus noches y su tarea se escriben en una transacción, y las reglas comprueban que coincidan. Una noche ya tomada no se puede crear otra vez, así que un bloqueo y una reserva nunca comparten noche. Levantar libera las noches desde hoy o, si no había empezado, todas; las que ya pasaron quedan en el calendario. La habitación queda por limpiar con la regla de marcarla a mano (RF-HAB-03), en una escritura aparte, para que una habitación que cambió mientras tanto no deshaga la tarea terminada. El tablero escucha los bloqueos vigentes y el calendario los que empiezan desde 30 días antes del periodo, como las reservas (RNF-12). Las reglas pasaron 91 de 91 casos en el emulador local, con los 71 de los PR anteriores, e incluido un bloqueo de 30 noches creado y levantado en un solo cambio. | Tercer PR de M14 |
| 2026-12-04 | Las reglas del tercer PR de M14 se comprobaron con peticiones reales después de publicarlas: 17 de 17 casos (bloquear desde la tarea propia, desde recepción, desde otro técnico o un mesero; sobre una noche ya bloqueada, 31 noches o con una noche fuera del bloqueo; ampliar una noche y a más de 30; levantar sin soltarlo de la tarea, borrar una noche que el bloqueo cubre, terminar sin levantarlo, levantarlo desde hoy y terminar levantándolo; dejar el bloqueo pendiente; y 30 noches bloqueadas y levantadas en un solo cambio). Quedan como datos de prueba las tareas `rules-test-m14c-8462f2-t1` a `t3`, terminadas o canceladas, sus tres bloqueos levantados, sin noches, y cuatro perfiles inactivos "PRUEBA reglas M14 PR3 (borrar)". | Tercer PR de M14 |
| 2026-12-04 | La foto se agrega al reportar el daño y después, desde el detalle mientras la tarea está abierta, para agregarla o cambiarla: quien la reportó, quien la tiene, recepción y administración | Decisión 1A del cuarto PR de M14 (RF-TAR-07) |
| 2026-12-04 | La foto viaja con el reporte aunque no haya señal, y se envía al volver la conexión | Decisión 2A del cuarto PR de M14 (RF-TAR-05, RF-TAR-07) |
| 2026-12-04 | El administrador cambia el tamaño máximo de una foto, de 100 a 500 KB, y los días que se guarda, de 30 a 365; por defecto, 200 KB y 180 días | Decisión 3A del cuarto PR de M14 (RF-EMP-06) |
| 2026-12-04 | El detalle de la tarea carga su foto al abrirse, y se toca para verla en grande | Decisión 4A del cuarto PR de M14 (V7) |
| 2026-12-04 | Cuarto PR de M14, decisiones técnicas: cada sistema comprime con lo que trae (Android con `Bitmap` y `ExifInterface`, iOS con `UIImage` y `UIGraphicsImageRenderer`, escritorio con `ImageIO` promediando áreas), probando el lado mayor desde 1.600 px y la calidad desde 85 hasta que cabe. La cámara de Android escribe en un archivo del caché que comparte un `FileProvider` declarado en androidApp, y la galería usa el selector del sistema, sin permisos; iOS usa `UIImagePickerController` y pide el permiso de cámara con su texto. La foto que se reemplaza se borra en la misma escritura; la de una tarea que se cierra guarda `ownerClosedAt`, y vence los días del parámetro de ese momento después (la fecha no se guarda en la foto, así que cambiar el parámetro también mueve las que ya cerraron). La limpieza la hace cada vez que se abre "Tareas", con una consulta sobre `ownerClosedAt` que no lee nada si no hay fotos vencidas. Las fotos van en el respaldo por `createdAt`. Las reglas pasaron 106 de 106 casos en el emulador local, con los 91 de los PR anteriores. | Cuarto PR de M14 |
| 2026-12-05 | "Mantenimiento" es una sección del administrador, en "Más" y en la navegación lateral, con tres pestañas: "Planes", "Historial" y "Reportes". El historial también se abre desde una habitación del tablero | Decisión 1A del quinto PR de M14 (RF-MAN-06, RF-TAR-08, RF-TAR-09, P37) |
| 2026-12-05 | Un plan sigue un calendario fijo: desde su primer día, cada tantos días. Si la tarea anterior de la habitación sigue abierta cuando toca la siguiente, no se crea otra | Decisión 2A del quinto PR de M14 (RF-MAN-06) |
| 2026-12-05 | La tarea preventiva aparece el día que toca: la crea el primer dispositivo que abre "Tareas". Su detalle muestra los días libres de la habitación en las próximas dos semanas | Decisión 3A del quinto PR de M14 (RF-MAN-06) |
| 2026-12-05 | Los reportes de mantenimiento van por mes, con flechas para cambiarlo, como el balance; los costos se ven en ese mes y los cinco anteriores, y las tareas abiertas por prioridad y antigüedad muestran el momento actual | Decisión 4A del quinto PR de M14 (RF-TAR-09) |
| 2026-12-05 | El historial de una habitación muestra todas sus tareas, de la más reciente a la más antigua, de 20 en 20 con "Ver más", con estado, quién la reportó y quién la hizo, qué se hizo y el costo | Decisión 5A del quinto PR de M14 (RF-TAR-08) |
| 2026-12-05 | Quinto PR de M14, decisiones técnicas: el plan guarda `createdThrough`, el último día cuyas tareas se crearon, en vez de una fecha por habitación; el dispositivo que abre "Tareas" lee los planes activos y, para el día que toca y no está marcado, crea en una transacción las tareas de cada habitación (id fijo `{roomId}_{dueDate}_{planId}`) y marca el día, así dos dispositivos nunca las duplican. Sin conexión espera a la siguiente vez. Las reglas no leen la habitación de cada tarea, porque un plan de todo el hotel crea unas 30 en una escritura y Firestore lee como máximo 20 documentos por escritura; sí comprueban que la tarea dice lo del plan, que el día es del calendario del plan y ya llegó, y que se marca en la misma escritura. Un plan nuevo, o uno al que se le cambia el primer día, empieza hoy o después, para no crear tareas de días pasados. Las tareas atrasadas se juzgan con los tiempos objetivo de hoy, y "empezó a tiempo" cuenta solo las tareas del mes con plazo vencido, sin las canceladas ni las de prioridad baja. Las noches bloqueadas se cuentan dentro del mes, con los bloqueos que empezaron hasta 30 noches antes. Hay cuatro índices compuestos nuevos: `RoomTasks` por `roomId` y `createdAt` (descendente), por `kind` y `createdAt`, y por `kind` y `finishedAt`, y `RoomNights` por `roomId` y `date`. Los planes van enteros en el respaldo. Las reglas pasaron 134 de 134 casos en el emulador local, con los 106 de los PR anteriores y una escritura de 30 tareas preventivas a la vez. | Quinto PR de M14 |
| 2026-12-05 | Las reglas del cuarto y el quinto PR de M14, y los cuatro índices nuevos, se comprobaron con peticiones reales después de publicarlos: 33 de 33 casos. Fotos: reportar con foto, cambiarla desde recepción y leerla; una foto de más de 500 KB, una suelta o borrar la vigente, negados. Planes: solo el administrador los crea, cambia o desactiva, nadie los borra ni mueve los días ya creados. Tareas preventivas: 30 en una sola escritura con su marca; negadas sin marca, de una habitación fuera del plan, con otra prioridad, de un día ya marcado, que no ha llegado o que no es del plan, o de un plan inactivo; tomar, iniciar y terminar una. Índices: el historial con "Ver más", los dos rangos del reporte y los días libres. Quedan datos de prueba con el prefijo `rules-test-m14e-bde6eb` (31 tareas canceladas, una terminada y tres planes inactivos), que borra una persona. | Comprobación del quinto PR de M14 |
| 2026-12-05 | M15 va en cuatro PR: tareas de limpieza y su ciclo; listas de chequeo y parámetros; objetos olvidados; y reportes de limpieza | Decisión 1A de M15 |
| 2026-12-05 | Limpieza abre en "Tareas", con "Habitaciones" de segunda en su barra | Decisión 2A de M15 (RF-EMP-05) |
| 2026-12-05 | Los repasos y las limpiezas profundas del día los crea la primera persona que abre "Tareas" en el día operativo, como las preventivas | Decisión 3A de M15 (RF-LIM-01) |
| 2026-12-05 | Toca repaso a las habitaciones ocupadas, menos las que salen hoy, que tendrán su limpieza de salida | Decisión 4A de M15 (RF-LIM-01) |
| 2026-12-05 | La limpieza profunda se cuenta por habitación desde la última terminada, y se crea solo si la habitación está libre y sin huésped esa noche; si no, el siguiente día libre. Al empezar, todas cuentan desde ese día | Decisión 5A de M15 (RF-LIM-01) |
| 2026-12-05 | La limpieza de salida la crean el check-out y el cambio de habitación, en el mismo cambio, para la habitación que queda libre | Decisión 6A de M15 (RF-LIM-01) |
| 2026-12-05 | La lista de limpieza se ordena sola: urgentes, habitaciones con llegada hoy, salidas, profundas, retoques y repasos; recepción marca una como urgente para subirla | Decisión 7A de M15 (RF-LIM-02) |
| 2026-12-05 | Una limpieza con "no molestar" queda no realizada y vuelve a aparecer pasadas las horas del parámetro en "Para volver a intentar"; quien la tenía la inicia de nuevo | Decisión 8A de M15 (RF-LIM-05) |
| 2026-12-05 | Desde M15 el estado de limpieza de las habitaciones solo lo cambian las tareas; el administrador lo corrige a mano desde el tablero | Decisión 9A de M15 (RF-HAB-03) |
| 2026-12-05 | El administrador cambia los parámetros de limpieza en Configuración, "Limpieza": repaso diario sí o no, cambio de sábanas cada 1 a 14 noches, limpieza profunda cada 7 a 180 días, "no molestar" de 1 a 12 h y objetos olvidados de 30 a 365 días | Decisión 10A de M15 (RF-EMP-06) |
| 2026-12-05 | El check-out cierra el repaso abierto de la habitación como no realizado, con el motivo "El huésped salió", y crea la salida | Decisión 1A del primer PR de M15 (RF-LIM-01, RF-LIM-05) |
| 2026-12-05 | Si el repaso de ayer sigue abierto, hoy no se crea otro: sigue el mismo, con la etiqueta del día en que quedó | Decisión 2A del primer PR de M15 (RF-LIM-01) |
| 2026-12-05 | Terminar una limpieza es un solo toque, sin formulario; el tiempo sale de cuándo se inició y se terminó | Decisión 3A del primer PR de M15 (RF-LIM-03) |
| 2026-12-05 | Primer PR de M15, decisiones técnicas: el día queda marcado en `CleaningDays/{date}` en la misma transacción que sus tareas y que el primer conteo de las profundas, así dos dispositivos nunca las duplican; antes de leer nada más, cada dispositivo pregunta por esa marca al servidor. Cada paso de una limpieza escribe la habitación en el mismo cambio con `housekeepingTaskId`, y las reglas comprueban que esa tarea cambió en la misma escritura. La salida y el cierre del repaso se escriben dentro de la transacción del check-out o del cambio de habitación, leyendo antes si ya existen. Una limpieza nunca está atrasada ni enciende la franja de urgentes de mantenimiento: los tiempos objetivo son de mantenimiento (sección 6.13). Recepción y administración filtran la lista por tipo. Los parámetros de limpieza se usan con sus valores por defecto hasta el segundo PR. `CleaningDays` va en el respaldo. Hay un índice compuesto nuevo, de `RoomTasks` por `notDoneReason` y `notDoneAt`. Las reglas pasaron 166 de 166 casos en el emulador local, con los 134 de M14 y un primer día de 30 habitaciones en una sola escritura. | Primer PR de M15 |
| 2026-12-05 | Las reglas del primer PR de M15 y su índice se comprobaron con peticiones reales después de publicarlos: 28 de 28 casos. Retoque solo de quien terminó el mantenimiento; tomar, iniciar y terminar una limpieza con su habitación, y negados mantenimiento tomándola, la habitación limpia sin terminar y terminar con lo que se hizo; a mano solo el administrador; las limpiezas de un día una sola vez y con su marca; urgente solo de recepción y solo para limpiezas; asignar solo a limpieza; "no molestar", reiniciarla y su índice; rechazo en curso con la habitación por limpiar. La salida dentro de un check-out real solo se probó en el emulador. Quedan datos de prueba con el prefijo `rules-test-m15a-6ec53a` (tareas terminadas o canceladas) y la marca `CleaningDays/2026-12-05`, que la app nunca vuelve a crear, ya que ese día pasó antes de publicar esta versión. | Comprobación del primer PR de M15 |
| 2026-12-06 | Las listas de chequeo se editan en Configuración, "Limpieza", una por tipo (salida, repaso, profunda y retoque): agregar, quitar, ordenar y marcar puntos obligatorios | Decisión 1A del segundo PR de M15 (RF-LIM-04) |
| 2026-12-06 | La app trae una lista básica por tipo, que el administrador cambia | Decisión 2A del segundo PR de M15 (RF-LIM-04) |
| 2026-12-06 | El cambio de sábanas se cuenta desde el último de la habitación; las salidas y las profundas siempre las cambian, y el repaso trae "Cambiar sábanas" como punto obligatorio cuando pasaron las noches del parámetro | Decisión 3A del segundo PR de M15 (RF-LIM-04) |
| 2026-12-06 | Cada punto marcado se guarda al momento, también sin conexión | Decisión 4A del segundo PR de M15 (RF-LIM-04) |
| 2026-12-06 | Un cambio en una lista aplica a las limpiezas que se crean desde ese momento; las abiertas conservan la suya | Decisión 5A del segundo PR de M15 (RF-LIM-04) |
| 2026-12-06 | Segundo PR de M15, decisiones técnicas: la lista va dentro de la tarea, así se marca sin leer nada más; las reglas no recorren listas, así que "terminar con los obligatorios marcados" lo aplica la app, y las reglas solo comprueban que quien marca tiene la limpieza en curso y que la lista conserva su tamaño. `sheetsChangedOn` empieza a contar como `deepCleaningSince`, con la marca del día, y lo reinicia el paso de terminar en la misma escritura. Los parámetros de limpieza, incluidos los días de los objetos olvidados para el tercer PR, se guardan con los demás en `Settings/hotel`. `ChecklistTemplates` va en el respaldo. Las reglas pasaron 181 de 181 casos en el emulador local, con los 166 del primer PR. | Segundo PR de M15 |
| 2026-12-06 | Las reglas del segundo PR de M15 se comprobaron con peticiones reales después de publicarlas: 17 de 17 casos. Listas: solo el administrador las guarda, nunca de un daño ni de más de 30 puntos, y limpieza las lee; parámetros de limpieza solo del administrador y en su rango; un retoque solo con su lista; marcar un punto solo quien tiene la limpieza en curso y sin cambiar el tamaño de la lista; un retoque no reinicia las sábanas, ni se empiezan a contar sin marcar el día. Para no cambiar la operación, la lista guardada fue la básica del retoque y los parámetros, los valores por defecto. Los repasos con sábanas solo se probaron en el emulador, porque crearlos exige marcar un día. Quedan datos de prueba con el prefijo `rules-test-m15b-9dde99`. | Comprobación del segundo PR de M15 |
| 2026-12-06 | Cualquier empleado registra un objeto olvidado desde el detalle de una limpieza o desde una habitación del tablero, con foto y sin conexión | Decisión 1A del tercer PR de M15 (RF-LIM-07) |
| 2026-12-06 | La lista de objetos es una sección "Objetos olvidados" para recepción y administración, en "Más" y en la navegación lateral, con "Guardados" y "Entregados y descartados" por mes, y búsqueda | Decisión 2A del tercer PR de M15 (RF-LIM-07) |
| 2026-12-06 | Dónde se guarda es texto libre, y la app sugiere el último lugar usado | Decisión 3A del tercer PR de M15 (RF-LIM-07) |
| 2026-12-06 | Al entregar un objeto se pide el nombre de quien lo recibe y un teléfono o documento opcional; la app guarda quién lo entregó y cuándo | Decisión 4A del tercer PR de M15 (RF-LIM-07) |
| 2026-12-06 | Pasados los días del parámetro, el objeto aparece "Para descartar" y se descarta con un toque; antes, se descarta con un motivo | Decisión 5A del tercer PR de M15 (RF-LIM-07) |
| 2026-12-06 | Tercer PR de M15, decisiones técnicas: los objetos guardados se escuchan en vivo (pocos) y los cerrados se leen por mes con `closedAt`, sin índices compuestos. Registrar, entregar y descartar funcionan sin conexión; las reglas rechazan cerrar un objeto que otro dispositivo cerró antes. Las fotos de objetos usan la misma colección `Photos`, con `ownerType` `lost_item`, y vencen igual que las de tareas. Los guardados los lee cualquier empleado activo, para sugerir el lugar; los cerrados solo recepción y administración (RNF-14). `LostItems` va en el respaldo por `foundAt`. Las reglas pasaron 197 de 197 casos en el emulador local, con los 181 del segundo PR. | Tercer PR de M15 |
| 2026-12-06 | Las reglas del tercer PR de M15 se comprobaron con peticiones reales después de publicarlas: 16 de 16 casos. Registrar con foto, y negados en una habitación inactiva, a nombre de otro, ya entregado o sin dónde se guarda; limpieza lee y consulta los guardados pero no los entregados ni entrega; entregar con quién lo recibe, una sola vez y empezando los días de su foto, que no se borra mientras está guardado; descartar antes de tiempo solo con motivo. Descartar sin motivo un objeto que cumplió sus días solo se probó en el emulador, porque exige un objeto de hace 90 días. Quedan datos de prueba con el prefijo `rules-test-m15c-ef1fa9`, entregados o descartados. | Comprobación del tercer PR de M15 |
| 2026-12-06 | Los reportes de limpieza van en una sección "Reportes de limpieza" del administrador, en "Más" y en la navegación lateral | Decisión 1A del cuarto PR de M15 (RF-TAR-09, P37) |
| 2026-12-06 | Los reportes de limpieza van por mes, con flechas, como los de mantenimiento y el balance; solo se lee ese mes | Decisión 2A del cuarto PR de M15 (RF-TAR-09) |
| 2026-12-06 | Por persona: las limpiezas terminadas de cada tipo, el total, las no realizadas y el tiempo promedio, y cada limpieza cuenta para quien la tenía. Por tipo: las terminadas, no realizadas y canceladas con su tiempo promedio | Decisión 3A del cuarto PR de M15 (RF-TAR-09) |
| 2026-12-06 | El tiempo de una limpieza va de que se inicia a que se termina; si se dejó por "no molestar" ya iniciada y se retomó, desde que se retomó, que la app guarda en `restartedAt` | Decisión 4A del cuarto PR de M15 (RF-TAR-09) |
| 2026-12-06 | Los pendientes al cierre van en una fila por día del mes, hasta hoy, con las limpiezas sin terminar al cierre del día operativo, incluidas las que venían de antes; al tocar un día se ven sus habitaciones y el tipo de cada limpieza | Decisión 5A del cuarto PR de M15 (RF-TAR-09) |
| 2026-12-06 | Cuarto PR de M15, decisiones técnicas: el reporte lee las limpiezas creadas en el mes y la semana anterior, con el índice de `kind` y `createdAt` que ya existía, más las abiertas ahora; una creada antes de esa semana y terminada en el mes no cuenta. Una limpieza en "no molestar" cuenta como pendiente hasta el cierre de su día; las que el huésped rechazó o cerró su salida dejan de estar pendientes en ese momento, y una cancelada, al cancelarse (su último cambio, `updatedAt`). Las no realizadas por la salida del huésped cuentan por tipo, no por persona. El día de hoy sale "hasta ahora" y no entra en el promedio por día. El selector de mes pasó al sistema de diseño (`MonthSwitcher`) y lo usan los reportes de mantenimiento, de limpieza y los objetos olvidados. Las reglas pasaron 202 de 202 casos en el emulador local, con los 197 del tercer PR. | Cuarto PR de M15 |
| 2026-12-07 | Las reglas del cuarto PR de M15 se comprobaron con peticiones reales después de publicarlas: 10 de 10 casos. Un retoque ya iniciado queda por "no molestar" y se retoma guardando cuándo, con su primer inicio intacto; se niega retomarlo sin decir cuándo, con otra hora o cambiando su primer inicio. El administrador lee las limpiezas del mes con el índice que ya existía. Quedan datos de prueba con el prefijo `rules-test-m15d-7e8d9b`, terminados, que salen en los reportes de diciembre hasta que se borren. | Comprobación del cuarto PR de M15 |
| 2026-12-07 | El piloto es en todo el hotel a la vez: recepción, restaurante y bar, caja, limpieza, mantenimiento y asistencia | Decisión 1A de M16 (P38). Reemplazada el 2026-12-08 por la fase de pruebas con un grupo pequeño. |
| 2026-12-07 | El piloto dura dos semanas | Decisión 2A de M16 (P38). Reemplazada el 2026-12-08: las pruebas no tienen duración fija. |
| 2026-12-07 | Durante el piloto siguen las comandas y los registros en papel, y en varios turnos se comparan con la app | Decisión 3A de M16 (O1). Ya no aplica desde el 2026-12-08: el hotel sigue con el papel hasta la salida a producción. |
| 2026-12-07 | El piloto se hace en el proyecto de Firebase de producción: antes de empezar se borran los datos de prueba y se cargan los reales, y lo que se registre queda | Decisión 4A de M16. Cambiada el 2026-12-08: las pruebas también son en producción, pero lo que dejen se borra antes de salir. |
| 2026-12-07 | Los instaladores del piloto son las versiones 0.9.1, 0.9.2 y siguientes, cada una instalada encima de la anterior, y producción es la 1.0.0. El `.msi` solo acepta versiones de números | Decisión 5A de M16. Sigue vigente en la fase de pruebas. |
| 2026-12-07 | El instalador `.msi` lo genera un flujo de GitHub Actions en Windows, con la configuración de Firebase de escritorio como secretos del repositorio que agrega una persona | Decisión 6A de M16. Sigue vigente en la fase de pruebas. |
| 2026-12-07 | Las fallas del piloto se anotan en una hoja compartida, "Fallas del piloto", que la persona a cargo revisa cada día | Decisión 7A de M16. Reemplazada el 2026-12-08 por la hoja "Hallazgos HotelManagement". |
| 2026-12-07 | Se sale a producción cuando no hay fallas abiertas que impidan trabajar, en los turnos comparados el 100 % de las comandas en papel están en la app (O1) y las lecturas diarias de Firestore quedaron por debajo del 70 % de la cuota gratuita (V4) | Decisión 8A de M16. Reemplazada el 2026-12-08: se sale cuando el negocio lo decide, sin fallas abiertas que impidan trabajar. |
| 2026-12-07 | Preparación del piloto, decisiones técnicas: la versión sale de `gradle.properties` (`app.versionName` y `app.versionCode`) para Android, el `.msi` y la app, que la muestra al final de "Más" y al pie de la navegación lateral. El APK de producción se firma con `androidApp/keystore.properties`, fuera del repositorio; sin él sale sin firmar. El escritorio solo genera `.msi`, con los módulos de Java que pide `suggestRuntimeModules`, un `upgradeUuid` fijo para instalar encima, menú y acceso directo; la imagen de Mac lleva 1.0.0 porque macOS no acepta versiones que empiezan en 0. El flujo `windows-installer.yml` corre en cada push a `release/**` y con el botón, y en un PR que cambia el empaque solo comprueba que el `.msi` se genera. La app empaquetada se probó en Mac: arrancó con la sesión guardada y siguió 40 segundos sin errores de Java. V4: la estimación de `docs/PILOT.md` da entre 26.000 y 40.000 lecturas en un día con 25 habitaciones, 20 empleados, 8 dispositivos y 120 pedidos; el riesgo está en los reportes de un mes y en volver a abrir la app. Se mide cada día del piloto en la consola. | Primer PR de M16 |
| 2026-12-08 | En vez del piloto, M16 tiene una fase de pruebas: un grupo pequeño usa la app para validar que las funciones sirven como se espera, ver qué flujos se pueden mejorar y corregir detalles. El hotel sigue trabajando como hoy hasta la salida a producción. `docs/PILOT.md` se retira; las guías que hagan falta se piden aparte. | Decisión del negocio |
| 2026-12-08 | La fase de pruebas no tiene duración fija: termina cuando el negocio lo decide, sin fallas abiertas que impidan trabajar | Decisión 1A del replanteo de M16 |
| 2026-12-08 | Las pruebas se hacen en el proyecto de Firebase de producción, que quedó limpio con los usuarios admin y edwin. Antes de salir a producción se borra lo que dejen las pruebas y se cargan los datos reales | Decisión 2A del replanteo de M16. Un solo proyecto, sin duplicar la configuración ni las reglas; los pagos de prueba entrarían en el primer cierre de caja (RF-BAL-06). Cambiada el 2026-12-17: las pruebas pasan al proyecto de desarrollo (RNF-19). |
| 2026-12-08 | Las mejoras de la fase de pruebas salen como hasta ahora, en ramas hacia `develop`. `release/1.0.0` se crea solo para la salida a producción | Decisión 3 del replanteo de M16. Una rama `release` es solo para corregir errores, y las pruebas pueden cambiar flujos |
| 2026-12-08 | En la fase de pruebas, Android usa el APK de debug, compilado en el computador cuya SHA-1 está en la restricción de la key de Android. La llave de producción se crea antes de salir a producción, y en cada celular de prueba se desinstala la app de debug antes de instalar la 1.0.0 | Decisión 4B del replanteo de M16. Android no instala una app encima de otra firmada con una llave distinta. Reemplazada el 2026-12-09 por la decisión 4A de la primera ronda de hallazgos. |
| 2026-12-08 | En la fase de pruebas, el escritorio usa el `.msi` del flujo de GitHub Actions, lanzado desde `develop` con "Run workflow". Para eso una persona agrega los cuatro secretos `FIREBASE_DESKTOP_*` | Decisión 5A del replanteo de M16 |
| 2026-12-08 | Los hallazgos de la fase de pruebas (fallas, mejoras de flujo y detalles) se anotan en una hoja compartida, "Hallazgos HotelManagement" | Decisión 6A del replanteo de M16 |
| 2026-12-08 | V4: en la fase de pruebas se mide cuántas lecturas cuesta cada acción (abrir la app con cada área, pedidos, reservas, check-in y check-out, limpiezas, daños, marcaciones y los reportes). Cada una se hace sola, sin nadie más usando la app ni la consola de Firestore, y se leen sus lecturas en Metrics Explorer de Google Cloud (Firestore Instance, Document Reads) con alineación de 1 minuto. Con las veces al día de cada acción se proyecta un día del hotel. En las primeras semanas de producción se anota el total de cada día de la consola de Firebase (Firestore Database, Uso). Las dos cosas van en la hoja "Hallazgos HotelManagement", pestañas Consumo y Consumo diario, con el límite de alerta en el 70 % de la cuota. App Inspection de Android Studio no sirve para esto: ve un solo dispositivo y no muestra las lecturas de Firestore. | Decisión 7A del replanteo de M16. Con pocas personas, el total del día no se parece a un día real del hotel; el costo de cada acción sí |
| 2026-12-09 | Hay dos roles, Empleado (`basic`) y Administrador (`admin`). Lo que hacía el rol Recepción lo da el área Recepción: reservas, huéspedes, check-in y check-out, quién está trabajando, ver y asignar todas las tareas, marcar urgente una limpieza, bloquear habitaciones y entregar objetos olvidados. Así no quedan combinaciones sin sentido, como un empleado de recepción sin reservas o el rol Recepción en limpieza. El formulario del empleado lo explica bajo "Área". La app no lee un perfil con `type` `reception` y las reglas ya no lo aceptan; el perfil de prueba que lo tenía lo borra una persona en la consola | Decisión 1A de la primera ronda de hallazgos de la fase de pruebas. Reemplaza la respuesta a P23 |
| 2026-12-09 | Las áreas siguen siendo una lista fija: servicio, recepción, limpieza, mantenimiento y administración. No se configuran desde la app, porque cada una cambia la barra, dónde abre la app y qué tareas ve el empleado | Decisión 2A de la primera ronda de hallazgos |
| 2026-12-09 | Las tarjetas del tablero de habitaciones miden lo mismo en cualquier estado: cada una guarda el espacio de las líneas que esa persona puede ver, la salida o el fin del mantenimiento para todos y el huésped para recepción y administración | Decisión 3A de la primera ronda de hallazgos. Antes, una ocupada con huésped y salida quedaba más alta que una libre de la misma fila |
| 2026-12-09 | En la fase de pruebas, Android usa el APK de producción, con R8 y firmado con la llave de producción, que una persona crea ahora. Cada celular de prueba desinstala una vez la app de debug antes de instalarlo | Decisión 4A de la primera ronda de hallazgos. Reemplaza la 4B del replanteo de M16: en un celular sencillo la app de debug se sentía lenta al abrir una tarea, y una app de debug con Compose corre sin las optimizaciones de Android. El detalle de una tarea se dibuja con lo que ya está en el celular, sin esperar a internet, así que ahí no hacen falta indicadores de carga |
| 2026-12-10 | El administrador abre la app en un panel, "Inicio", con el día del hotel y accesos rápidos a la administración, en vez de abrir en Pedidos | Decisión 1A del panel del administrador (RF-EMP-08). Abrir en Caja leería todos los pagos del mes cada vez |
| 2026-12-10 | El panel muestra el dinero de hoy (cobrado y por cobrar), las habitaciones por estado, las llegadas y salidas pendientes, las tareas urgentes, atrasadas y sin asignar, quién está trabajando, los avisos de caja sin cerrar y salidas sin marcar, y accesos rápidos a Configuración, Empleados, Inventario, Horarios, Mantenimiento y Reportes de limpieza. Cada cifra abre su sección | Decisión 2A del panel del administrador |
| 2026-12-10 | La barra del administrador del área Administración es Inicio, Caja, Habitaciones y Reservas; Pedidos, Tareas y lo demás van en "Más". Un empleado del área Administración que no es administrador abre en Habitaciones, con Pedidos y Asistencia | Decisión 3A del panel del administrador; lo del empleado lo propuso Claude, porque nadie tiene hoy ese perfil |
| 2026-12-10 | "Inicio" es la sección donde abre el área Administración: un administrador de otra área sigue abriendo en la suya y tiene "Inicio" de primero en "Más" | Decisión 4A del panel del administrador. Mantiene la regla de que el área decide la barra |
| 2026-12-10 | Panel Inicio, decisiones técnicas: lo cobrado hoy (con propinas, en el día operativo) y el estado de la caja se leen cada vez que el panel se muestra, con `count()` y `sum()` en el servidor, que cuestan una lectura por cada mil pagos; las sumas necesitan dos índices compuestos de `Payments` (`receivedAt` con `amount` y con `tipAmount`), que publica una persona. Lo demás se escucha en vivo con las consultas que ya usan el tablero, las reservas de hoy, las tareas, quién está trabajando y la caja. "Tareas urgentes" cuenta lo mismo que la franja de urgencia (RF-MAN-02). V4: unas 150 lecturas al abrirlo con 47 habitaciones, menos si esas secciones se abrieron hace menos de 30 minutos | Primer PR del panel del administrador |
| 2026-12-10 | Se quitan los accesos rápidos del panel Inicio: las secciones de la administración siguen en "Más" | Decisión del negocio al probar el panel. Reemplaza esa parte de la decisión 2A |
| 2026-12-10 | Pedidos lleva la flecha para volver a "Más", como las demás secciones, porque el administrador la tiene ahí | Falla encontrada al probar el panel: era la única sección sin flecha, porque hasta entonces siempre estaba en la barra |
| 2026-12-11 | El control de existencias entra antes del lanzamiento, en la fase de pruebas, como una versión 0.9.N. Las existencias bajan al registrar el pago del pedido, no al tomarlo, y cancelar un pedido sin pagar no las toca | Decisiones 1, 3 y 6 del control de existencias. Reemplaza la respuesta a P5 del 2026-11-02 |
| 2026-12-11 | Vender sin existencias se permite: quedan negativas y se ven en rojo. En la fase de pruebas se cuenta cuántas veces pasa antes de cambiar algo | Decisión 2 del control de existencias |
| 2026-12-11 | Solo los administradores ven el aviso de stock bajo y registran entradas y ajustes. Todo se cuenta en unidades enteras, basta el historial de cada producto sin reporte por fechas, "Quedan N" no resta lo que está en pedidos sin pagar y no se anulan pedidos pagados | Decisiones 4, 5, 7, 8, 9 y 10 del control de existencias |
| 2026-12-11 | El control de existencias va en dos PR: el primero con V9, el modelo, todas las reglas y el índice, el descuento al pagar, el interruptor con el conteo inicial, "Quedan N" y el respaldo; el segundo con las entradas, los ajustes y el historial, el filtro, el aviso en Inicio y los contadores | Decisión 1A del plan. Las reglas se publican una sola vez |
| 2026-12-11 | El formulario del producto guarda solo nombre, precio, categoría, impuesto, activo, mínimo y si controla existencias, mezclado con el documento, y sigue funcionando sin conexión. Encender el control es un conteo: necesita conexión y sin ella se desactiva con un aviso | Decisión 2A del plan. Guardar el producto entero, como antes, pisaría las existencias que un pago bajó mientras tanto |
| 2026-12-11 | Las entradas, los ajustes y el historial van en un bloque "Existencias" arriba del detalle del producto, con los últimos 20 movimientos y "Ver más". Cada botón abre una hoja que guarda en el momento, aparte del botón Guardar. Un ajuste sin diferencia se guarda como movimiento de 0 | Decisiones 3A y 4A del plan |
| 2026-12-11 | El selector dice "Sin existencias" en rojo con 0 o menos, sin cifras negativas. Un producto inactivo no cuenta en el aviso, el filtro ni el contador, pero en la lista se sigue viendo en rojo | Decisiones 5A y 6A del plan |
| 2026-12-11 | Cada fila de "Más" muestra su contador: Inventario, y también Pedidos y Tareas, que hasta ahora lo perdían ahí. El aviso y los contadores salen de un listener de los productos inventariables, solo para administradores | Decisiones 7A y 8A del plan. Cuesta una lectura por producto inventariable al abrir la app y una por cada cambio de existencias mientras está abierta |
| 2026-12-11 | V9: todo cambio de existencias apunta a un movimiento nuevo, que las reglas reconocen porque su `createdAt` es la hora de la petición; así nadie reusa un movimiento viejo. Cada movimiento exige que su producto apunte a él, y una venta, que su pedido pase de `closed` a `paid` en la misma transacción | Resultado de V9. Un pago con 20 productos inventariables distintos pasó en producción con esta regla, así que no hace falta la alternativa |
| 2026-12-11 | Cuando otro dispositivo cambió primero el pedido o las existencias, Firestore niega por las reglas el segundo cambio de estado en vez de dejar que la transacción se repita. La app repite la transacción una vez, y así lee el pedido y las existencias como quedaron | Resultado de V9 con peticiones reales: el cobro que choca vuelve como permiso negado, no como conflicto |
| 2026-12-11 | El pago lee cada producto distinto del pedido para saber si es inventariable en ese momento: una lectura más por producto en cada cobro | RF-INV-08: la configuración que vale es la del momento del pago |
| 2026-12-11 | En el historial de un producto, una venta muestra "Ver el pedido" y abre su detalle, en vez de leer cada pedido para mostrar su destino | Segundo PR del control de existencias. Mostrar el destino costaría una lectura por cada venta de la lista; quién hizo cada movimiento sale de la lista de empleados |
| 2026-12-11 | El aviso de Inicio abre el inventario con el filtro "Stock bajo" puesto, y el contador de "Inventario" cuenta lo mismo que el filtro: los productos activos en su mínimo o por debajo | Segundo PR del control de existencias (RF-INV-10, decisiones 4 y 6A) |
| 2026-12-12 | En "Nueva reserva", cambiar adultos o niños filtra en el dispositivo las habitaciones libres que ya se leyeron, sin otra consulta. Las noches de "Llega ahora" buscan una sola vez tras una pausa de 400 ms entre toques, y mientras se busca, la lista anterior queda atenuada y sin poder elegirse | RF-RES-03 y RNF-12: antes, cada toque de "+" o "−" volvía a leer las noches ocupadas y la lista desaparecía mientras tanto. Versión 0.9.4 |
| 2026-12-12 | En "Nueva reserva" (también "Llega ahora") y en el check-in, la habitación ocupa una sola fila del formulario, con la elegida y "Cambiar" o con cuántas hay para elegir. Esa fila abre un selector (hoja en el celular, diálogo en tablet y escritorio) con búsqueda por el comienzo del número, chips por tipo con su cantidad y una grilla de recuadros con número, tipo y tarifa; elegir una lo cierra. Filtra lo ya leído, sin consultas nuevas | RF-RES-03 y RF-EST-03: con muchas habitaciones, el listado completo obligaba a recorrerlo para terminar el formulario. Versión 0.9.5 |
| 2026-12-12 | Con saldo, el check-out cobra lo que falta de la estadía hasta hoy con un solo botón, "Cobrar $X y hacer check-out", y el método se elige cada vez, sin uno marcado (1A y 3A). Los pedidos sin pagar siguen con su aviso y se cobran aparte (P16). Son dos transacciones seguidas, sin cambiar las reglas: si el check-out falla después del cobro, la estadía queda pagada y el botón pasa a "Hacer check-out" (4A). Un administrador conserva "Hacer check-out sin cobrar", con motivo, como opción secundaria (6A) | RF-EST-07 y RF-EST-09: recepción tenía que salir del check-out, registrar el pago y volver a empezar. Versión 0.9.6 |
| 2026-12-12 | Cada llegada de Reservas > Hoy tiene su botón de check-in, y el estado de la habitación pasa debajo del nombre. Al terminar el check-in, también el de "Llega ahora", se abre la estadía con el pago del saldo listo como "Cobro de llegada", una sola vez y con "Cobrar después" (5A). La llegada sale de la lista, y al terminar el check-out la app muestra el mensaje y vuelve atrás | RF-EST-01 y RF-EST-09: el prototipo revisado por Juan. Versión 0.9.6 |
| 2026-12-12 | La habitación de un pedido se elige con el selector de habitaciones, entre las ocupadas y activas, y elegirla cierra el destino; ya no se escribe el número. Recepción y los administradores ven el huésped de cada una y la buscan por número o por nombre; los demás, solo número y tipo (2A, RNF-14). Las habitaciones se escuchan solo mientras el selector está abierto (RNF-12). Un daño también se reporta eligiendo la habitación de la lista de las activas | RF-ORD-03 y RF-MAN-01: un número mal escrito dejaba el pedido fuera del aviso del check-out y podía quedar sin cobrar. Versión 0.9.6 |
| 2026-12-13 | En "Pedidos", los filtros siguen siendo dos que se combinan: de quién ("Todos" o "Míos", siempre uno) y en qué estado ("En curso" o "Cerrados", ninguno o uno). Una línea vertical entre los dos grupos los separa en la misma fila, sin quitar la combinación (opción A; la B, un solo grupo, se descartó) | RF-CUR-02: con dos chips marcados en la misma fila, parecía un solo grupo con dos opciones elegidas. Versión 0.9.7 |
| 2026-12-17 | Plan de lecturas de Firestore (RNF-12), solo esta fase, sin multi-tenant ni cambios en la estructura de datos. 1A: el selector de productos toma el catálogo de la caché mientras `Settings/catalog` no cambie, y escucha en vivo solo las existencias de los productos inventariables mientras está abierto. 2A: las reglas exigen que cada cambio del catálogo escriba `Settings/catalog` en la misma petición, así un dispositivo con 0.9.7 no puede cambiarlo sin que los demás se enteren. 3A: los nombres y áreas de los empleados salen de `Settings/employees`; el administrador lo escribe con cada perfil, Empleados lo reconstruye si falta o no coincide, y mientras no exista la app lee `Users`. 4A: "Próximas" escucha en vivo los próximos 14 días y "Ver más adelante" lee las siguientes una vez, de 20 en 20; la búsqueda cubre solo lo cargado. 5A: los 32 ViewModels que escuchan, con los contadores de la barra, lo hacen solo mientras su pantalla se ve, y paran 5 s después de dejarla o de mandar la app al fondo. 6A: el historial de existencias deja en vivo la primera página y lee las anteriores una vez, con cursor | Abrir la app como Servicio costaba unas 120 lecturas, casi todas del catálogo y de los perfiles; se estima que baja a unas 20 (V4 lo medirá). Versión 0.9.8 |
| 2026-12-17 | Los impuestos de recepción (habitaciones libres, el plan de la estadía y los tipos de habitación) se siguen leyendo en vivo, sin la versión del catálogo; solo el selector de productos usa la caché | Con la versión, cualquier cambio de un producto obligaría a releer todo el catálogo para saber un impuesto, que son pocos documentos (decisión técnica del plan de lecturas) |
| 2026-12-17 | Dos ambientes (RNF-19): el proyecto `hotelmanagementpdc` queda como producción y se crea `hotelmanagementpdc-dev` como desarrollo, también en Spark. La fase de pruebas pasa a desarrollo desde la versión 0.9.9, con sus propias cuentas, y producción recibe en la 1.0.0 los datos reales | Las pruebas, y las comprobaciones de reglas con peticiones reales, dejaban datos en producción y gastaban su cuota. Cada proyecto tiene su propia cuota gratuita |
| 2026-12-17 | Cada plataforma elige el proyecto al compilar, y si no se dice otra cosa, es desarrollo: Android Studio abre el flavor `dev` y el escritorio necesita `-Pfirebase.env=prod` para producción. El `.msi` de una rama `release/**` es el del hotel; el de cualquier otra rama, el de pruebas. En iOS, Debug es desarrollo y Release, producción. La app de desarrollo se instala junto a la del hotel, guarda aparte su sesión y sus datos locales, y dice "pruebas" en el nombre y junto a la versión | Decisión técnica de RNF-19. Así un descuido al compilar no escribe en los datos del hotel, y un computador que cambia de app no le pasa a un proyecto los pedidos pendientes ni la sesión del otro |
| 2026-12-17 | Claude puede crear y configurar el proyecto de desarrollo, publicar en él reglas e índices, comprobarlos con peticiones reales y borrar lo que dejen esas comprobaciones. En producción, las reglas, los índices, la configuración y los datos siguen a cargo de una persona. Las reglas nuevas se publican y se comprueban primero en desarrollo | Decisión del dueño del proyecto (RNF-19). Las contraseñas las escribe siempre una persona |
| 2026-12-18 | La llave de release de Android (`hotel-juan-majestic`, SHA-1 `D9:64:7D:88:15:93:5F:93:03:A6:31:51:B1:53:34:06:64:DE:97:E7`) se creó fuera del repo, y su contraseña quedó en un gestor de contraseñas. Firma `devRelease` y `prodRelease`. En los dos proyectos, la key de Android acepta esa SHA-1 y la de debug del computador de desarrollo (`FB:ED:91:DE:…`), y la app Android de Firebase tiene la de release. La SHA-1 `be:a1:35:5f:…`, de una llave de debug anterior que ya no firma nada, se borró. La Browser key de 2024 de producción, que ninguna app usa, se conserva | Cumple la decisión del 2026-11-17 y la 4A del 2026-12-09. La Browser key se conserva porque el enlace del correo para cambiar la contraseña puede depender de ella. Claude hizo los cambios de producción por pedido expreso de una persona, solo esa vez |
| 2026-12-21 | Ocho ajustes de la revisión de la app en desarrollo, versión 0.9.10. 1: marcar "Por limpiar" a mano crea una limpieza tipo salida con su lista, en la misma escritura que la marca y solo si la habitación no tiene una abierta; la habitación apunta a ella (`housekeepingTaskId`) y las reglas la aceptan solo con esa marca. Marcar "Limpia" con una limpieza pendiente pide confirmación y la cancela con el motivo "Marcada limpia a mano" (B: cancelada, no hecha, así no cuenta como trabajo en el reporte). 2: un turno nuevo va en varios días a la vez, todos o ninguno; editar sigue siendo de un día. 3: el área del turno es la del empleado, sin "La suya"; se guarda solo si cubre otra. 4: en escritorio, los filtros de una lista pasan a otra línea. 5: con el buscador vacío, "Nueva reserva" muestra los 10 últimos huéspedes creados (D), y el teléfono entra en `searchKeys`, entero y por sus últimos 10 dígitos; los huéspedes de antes se encuentran por teléfono cuando se editen. 6: el detalle del pedido dice el día con la hora. 7: las horas y las fechas se eligen en un reloj o un calendario, nunca se escriben. 8: el fin de un bloqueo se elige en un calendario o con atajos (1 noche, 1 semana, 1 mes), y un bloqueo puede no tener fecha de fin (C): no escribe noches, la habitación guarda `blockedSince` y `openBlockId`, las reglas rechazan cualquier noche de una reserva desde ese día, y levantar el bloqueo los borra. Antes de bloquear así se leen las noches de la habitación desde ese día, para mostrar a quién hay que mover. Las reglas se publicaron y se comprobaron primero en desarrollo y, a pedido del usuario, se publicaron en producción el mismo día (A) | El usuario lo pidió al revisar la app por voz. Con noches escritas hasta una fecha lejana habría que renovarlas y ocuparían lecturas y escrituras; con la marca en la habitación, una sola escritura bloquea y la regla de `RoomNights` lee un documento más por noche |
| 2026-12-23 | El check-out cobra también los pedidos sin pagar a la habitación, en el mismo paso y con el mismo método. Son varias transacciones seguidas, sin cambiar las reglas: primero el saldo de la estadía, después cada pedido con su propio pago, y al final el check-out; el balance sigue separando alojamiento y consumo. Si algo falla a mitad de camino, lo cobrado queda cobrado, la app dice cuánto fue y el botón sigue con lo que falta. Con un saldo a favor no se cobra nada hasta la devolución. Van sin propina: un pedido con propina se cobra desde Pedidos. Todos vienen marcados; desmarcar uno, por ejemplo de un huésped anterior, lo deja en Pedidos. "Hacer check-out sin cobrar" tampoco cobra los pedidos | RF-EST-07: revisión de usabilidad por rol, mejora 5. Reemplaza el "se cobran aparte" del 2026-12-12; el cargo a la habitación sigue fuera (P16) |
| 2026-12-23 | Una limpieza libre se toma y se inicia con "Empezar": son dos cambios seguidos, cada uno con su evento, así que necesita conexión, y si el inicio falla la tarea queda tomada. "Tomar para después" conserva la opción de solo tomarla. "Todo hecho" marca toda la lista, también los puntos opcionales, y cada uno se puede desmarcar. Mantenimiento sigue igual | RF-LIM-03, RF-LIM-04 y RF-TAR-03: revisión de usabilidad por rol, mejora 3. De unos 12 toques a 4 |
| 2026-12-24 | Una pantalla que lee una sola vez lo que otros pueden cambiar lo vuelve a leer cuando se muestra de nuevo, después de estar oculta más de 5 s (por otra sección o con la app en segundo plano), sin señal de carga: los reportes de limpieza y de mantenimiento, Caja y balance, el cierre de caja, Marcaciones, los objetos cerrados y los historiales de una reserva, de una estadía y de una habitación (de esta, solo la primera página y si no se abrieron las anteriores). Los objetos cerrados se leen también después de entregar o descartar uno. El cierre de caja lee los pagos antes de pedir confirmación, y si otro administrador cerró mientras tanto, lo avisa en vez de confirmar. No cambia lo que se lee una vez a propósito ("Ver más adelante", los movimientos anteriores de existencias, las fotos), ni el check-in, que al confirmar ya vuelve a buscar las habitaciones (RF-RES-03) y no debe borrar lo escrito | La navegación guarda cada sección con su ViewModel, así que al volver no se leía de nuevo: el reporte de limpieza seguía mostrando una limpieza ya hecha hasta reiniciar la app, y el cierre de caja podía guardar un efectivo esperado sin los pagos recibidos después de abrirlo. Escuchar en vivo el periodo costaría menos al volver antes de 30 minutos, pero contradice RNF-12; se revisa con lo que mida V4. Ajustada el mismo día en la fila siguiente |
| 2026-12-24 | Volver a una pantalla no repite la lectura de todo el periodo (ajuste de la fila anterior). Caja y balance y el cierre de caja leen al volver, y el cierre también antes de confirmar, solo lo guardado después de lo que ya tienen: los pagos y los cierres no se editan, así que sin nada nuevo cuesta una lectura de cada uno. Los reportes de limpieza y de mantenimiento y Marcaciones se leen de nuevo al volver solo si cambió lo abierto mientras no se miraban (una limpieza o una tarea de mantenimiento terminada, cancelada o creada, o una entrada o una salida marcada), y como mucho una vez por vuelta; una corrección hecha en otro equipo espera a "Actualizar". Los historiales y los objetos cerrados siguen leyéndose al volver, porque son una página | Con la fila anterior, volver a "Caja" a fin de mes leía unos 3.600 pagos cada vez (con 120 pedidos al día) y diez vueltas se acercaban a la cuota diaria. Lo abierto ya se escucha en vivo, y si se vuelve antes de 30 minutos Firestore solo cobra lo que cambió |
| 2026-12-25 | Un día cerrado de "Pendientes al cierre" no cambia cuando la limpieza se hace después: sigue contando lo que quedó sin terminar a su cierre, y al tocarlo cada habitación dice cómo terminó y qué día ("Terminada el vie 25 dic", "No realizada…", "Quedó en “no molestar”…" o "Cancelada…") | En la revisión del PR #68, un repaso de la Hab 14 terminado el 25 seguía en el 24 y parecía duplicado. Es la misma tarea: el 24 cerró con ella sin hacer, y ese número alimenta el promedio y el máximo por día (5A del cuarto PR de M15) |
| 2026-12-25 | Cuando la salida prevista ya pasó, el check-out pregunta qué día salió el huésped, desde la mañana siguiente al check-in hasta hoy, y empieza en hoy mostrando lo que se cobra de más. Un día posterior al previsto extiende antes la estadía a la tarifa de la reserva, si esas noches siguen libres; uno anterior la acorta y libera las noches, y lo pagado de más lo devuelve primero un administrador (10A). Lo eligen recepción y los administradores; el historial guarda quién hizo el check-out y cuándo. Antes de la salida prevista y ese mismo día, el check-out sigue igual. Las reglas dejan extender una estadía vencida hasta un día ya pasado y acortarla en el check-out hasta cualquier día anterior | Reemplaza la decisión 3A del tercer PR de M12. En la revisión, una estadía del 20 al 23 con check-out el 25 solo cobraba hasta el 23, y "Cambiar salida" no dejaba poner la salida en hoy. Las noches de más no estaban reservadas, así que otra reserva podía tomarlas |
| 2026-12-26 | Las ramas se llaman `tipo/modulo-cambio`, en inglés, en minúsculas y con guiones, sin nombres generados. Las reglas están en el README | Las sesiones en la nube creaban ramas como `claude/dreamy-fermi-yqr7n2`, que no dicen qué cambian |
| 2026-12-26 | La franja de urgentes es de una sola línea, de 48 dp: con una urgente sin iniciar dice su habitación y abre su detalle; con varias dice cuántas y abre "Tareas" solo con ellas. Sale en todas las pantallas menos "Inicio" y "Tareas", y cuenta lo mismo que antes. El contador de "Tareas" va en rojo mientras haya una, en la barra, en "Más" y en la navegación lateral, que ahora también muestra los contadores cuando es angosta | Rediseño, módulo 1 (RF-MAN-02). Reemplaza la decisión 7A del segundo PR de M14 |
| 2026-12-26 | "Inicio" lleva la fecha de título y reúne los avisos en "Por atender", cada uno con su botón; "Cerrar caja" va directo al cierre. Lo cobrado y lo que falta por cobrar van en una tarjeta que abre Caja, y se quita la fila "Caja y balance" con los pagos sin cerrar. Las habitaciones se resumen en ocupadas, libres y por atender (por limpiar, en limpieza y en mantenimiento). Con 760 dp o más de contenido hay dos columnas | Rediseño, módulo 1 (RF-EMP-08). Cambia la presentación de la decisión 2A del 2026-12-10 |
| 2026-12-26 | En "Por atender", una urgente que ya tiene quien la haga y sigue sin iniciar dice quién la tiene, y su botón es "Ver" en vez de "Asignar". Varias urgentes van en una sola fila, que abre "Tareas" solo con ellas | Rediseño, módulo 1 (RF-EMP-08). "Asignar" queda para las que no tienen a nadie |
| 2026-12-26 | Cada habitación del tablero dice qué sigue, en una sola línea. Si hay varias cosas gana la primera de este orden: en mantenimiento ("Libre desde el…"); "Daño urgente", hasta que se termine la tarea; "Sale hoy", con lo que debe o "Al día", o "Debía salir el…"; "Llega hoy" o "Reserva sin llegar"; "La limpia…"; y "Sale mañana", "Sale el…" o "Libre esta noche". Lo que debe suma el saldo de la estadía y los pedidos sin pagar a la habitación. Quien no es de recepción ni administración no ve nombres, valores ni "Libre esta noche" (RNF-14) | Rediseño, módulo 2 (RF-HAB-04). El tablero escucha también las llegadas, los pedidos abiertos (solo recepción y administración) y las tareas abiertas: son consultas que ya existían, sin reglas ni índices nuevos (RNF-12) |
| 2026-12-26 | El detalle de una habitación tiene un botón principal según su estado. Recepción y administración: sale hoy o ya debía salir, "Cobrar y hacer check-out" o, si está al día, "Hacer check-out"; ocupada sin salida hoy, "Ver estadía"; disponible, "Hacer check-in" de la llegada de hoy o "Check-in sin reserva"; por limpiar o en limpieza, "Ver limpieza"; en mantenimiento, "Ver mantenimiento". Limpieza y mantenimiento solo ven el que abre su tarea. Una reserva de un día anterior que no llegó no tiene botón de check-in. "Cobrar y hacer check-out" abre la estadía con el formulario de salida abierto, y no cobra nada hasta elegir el método y confirmar | Rediseño, módulo 2 (RF-HAB-04, RF-EST-07). "Ver estadía" evita un check-out por error cuando el huésped se queda |
| 2026-12-26 | "Marcar limpia" y "Marcar por limpiar" pasan a un enlace en la línea de limpieza del detalle, solo para administradores. Si la habitación está por limpiar y no tiene una tarea abierta, "Marcar limpia" es su botón principal. La última limpieza se muestra solo mientras la habitación está limpia, porque se guarda el último cambio y no la última limpieza terminada | Rediseño, módulo 2 (RF-HAB-04). Es una corrección: lo normal es terminar la tarea. Cambia la presentación de la decisión 9A de M15 |
| 2026-12-26 | "Tipos de habitación" y "Agregar habitación" van en un menú de tres puntos, solo para administradores. El detalle va al lado del tablero con 760 dp o más de contenido; con menos es una ventana y, en el celular, una hoja | Rediseño, módulo 2 (RF-HAB-01, RF-HAB-02 y RF-HAB-04). Reemplaza dónde los ponía la decisión 1A de M10 |
| 2026-12-26 | Cada llegada de hoy dice cómo está su habitación y lleva el botón de lo que sigue: lista, "Check-in"; por limpiar, "Priorizar", que sube su limpieza y después dice "Priorizada"; por limpiar sin una limpieza abierta, "Check-in"; en mantenimiento, "Cambiar habitación"; en limpieza u ocupada, ninguno. La fila sigue abriendo la reserva, con su check-in. "Priorizar" no hace salir la franja de urgentes, que sigue siendo solo para daños | Rediseño, módulo 3 (RF-RES-09, RF-EST-01 y RF-LIM-02). Cambia el botón de check-in de cada llegada; la franja perdería fuerza si saliera por cada una |
| 2026-12-26 | Cada salida lleva "Cobrar" si debe algo, con el saldo de la estadía y los pedidos sin pagar a la habitación, o "Check-out" si está al día. Los dos abren la estadía con el formulario de salida, y nada se cobra sin confirmar. Quien debía salir antes sale también en la lista | Rediseño, módulo 3 (RF-RES-09) |
| 2026-12-26 | Con 760 dp o más de contenido, "Reservas" muestra el panel del día junto al calendario, con "En casa" y "Próximas" dentro del panel. El calendario va por semanas (una con el panel abierto y dos con el panel oculto) o por mes, y cada equipo recuerda si el panel está oculto. Con menos ancho siguen las cuatro pestañas. El buscador filtra las listas y el calendario, solo entre lo ya cargado | Rediseño, módulo 3 (RF-RES-04 y RF-RES-09) |
| 2026-12-26 | La fila "Libres" del calendario cuenta las habitaciones activas sin reserva ni bloqueo esa noche. Los días pasados van vacíos | Rediseño, módulo 3 (RF-RES-04) |
| 2026-12-26 | El calendario de las dos semanas desde hoy se arma con las reservas que ya escuchan "Hoy", "En casa" y "Próximas", sin otra consulta de reservas. Los demás días y el mes se leen al pedirlos, como antes. "Reservas" escucha también los pedidos, las tareas y los bloqueos abiertos | Rediseño, módulo 3 (RNF-12). Tenerlo siempre a la vista con su consulta de antes costaba unas 440 lecturas por apertura; así son unas 10 (estimado, con 10 llegadas al día). Sin reglas ni índices nuevos |
| 2026-12-26 | La lista de "Tareas" pasa de tarjetas a filas de dos líneas. La segunda dice primero lo que la destaca ("Urgente", "Atrasada", "Llega hoy", "Bloqueo pendiente" o "Pendiente de enviar"), después quién la tiene y hace cuánto se reportó. Van en rojo las urgentes sin iniciar, incluidas las limpiezas priorizadas. La descripción, las demás prioridades y si la habitación está bloqueada quedan en el detalle. Con 760 dp o más de contenido, los filtros van a todo el ancho con su cantidad, y el detalle va al lado de la lista; con menos, sobre ella. Al entrar no se abre ninguna tarea | Rediseño, módulo 4 (RF-TAR-01, RF-MAN-02). Los grupos no cambian. La lista no lee nada nuevo (RNF-12) |
| 2026-12-26 | Recepción y administración asignan desde la fila o el detalle con un toque, sin confirmar; también al reasignar o al dejarla sin asignar. El orden es: en turno y sin tareas, en turno con menos tareas y, al final, quien no está en turno, y cada persona dice cuántas tiene en curso y pendientes. A un administrador le sale primero "Tomar tarea", solo si la tarea no la tiene nadie. El proveedor sigue pidiendo nombre y teléfono | Rediseño, módulo 4 (RF-TAR-02, RF-MAN-04). Completa la decisión 1A del segundo PR de M14. Las tareas de cada persona se cuentan con las que la lista ya escucha. Con el detalle al lado, abrir una tarea sin asignar escucha quién está en turno, lo que antes pasaba al tocar "Asignar" (RNF-12) |
| 2026-12-26 | "Empezar" se queda solo en el detalle. La fila de una limpieza sin asignar dice "Tomar tarea" y solo la toma | Rediseño, módulo 4 (RF-TAR-03, RF-LIM-03). Un toque por error en la lista no pone una habitación en limpieza. Mantiene la decisión del 2026-12-23 en el detalle |
| 2026-12-26 | "Estadía" muestra una sola cifra grande, lo que falta por cobrar con los pedidos a la habitación. Si el huésped sale hoy o ya debía salir, el método y "Cobrar $X y hacer check-out" están en la misma pantalla, sin un método marcado y con el botón inactivo hasta elegirlo. Las transacciones son las de antes: el saldo, cada pedido y el check-out. Con 760 dp o más de contenido, la cuenta y el historial van a la izquierda y el cobro a la derecha; en el celular, el botón queda fijo abajo | Rediseño, módulo 5 (RF-EST-07, RF-EST-09). Cambia la presentación de las decisiones del 2026-12-12 y del 2026-12-23 |
| 2026-12-26 | Si el huésped no sale hoy, el botón principal es "Registrar pago" y "Hacer check-out hoy" va debajo: primero avisa que la salida se adelanta y cómo cambia el total, y solo después aparecen el método y el cobro. Sin nada por cobrar no hay un método que elegir, así que "Hacer check-out" pide confirmar | Rediseño, módulo 5 (RF-EST-07). Evita un check-out por error |
| 2026-12-26 | Con la salida prevista vencida, "¿Qué día salió?" va en la misma pantalla, encima de la cuenta, y la cifra y el botón cambian con el día. Empieza en hoy | Rediseño, módulo 5 (RF-EST-07). Mantiene la decisión del 2026-12-25 |
| 2026-12-26 | "Cambiar habitación", "Registrar devolución" y "Hacer check-out sin cobrar" pasan al menú de tres puntos, con los permisos de antes. Con un saldo a favor, "Registrar devolución" también sale en el aviso. "Cambiar salida", el pago parcial y el historial siguen a la vista | Rediseño, módulo 5 (RF-EST-05, RF-EST-06, RF-EST-07 y RF-EST-09). Reemplaza dónde los ponía la decisión 1A del cuarto PR de M12 |
| 2026-12-26 | El check-out solo cobra si lo que se debe sigue siendo lo que dice el botón; si cambió, no cobra nada y muestra la cifra nueva. Cada pedido se compara otra vez dentro de su transacción: si cambió en ese momento, ese pedido no se cobra, y lo cobrado antes queda cobrado. Un pago parcial no pasa de lo que costaría la estadía si el huésped sale ya | Rediseño, módulo 5 (RF-EST-07). Con la pantalla abierta desde ayer, una salida anticipada cobraba una noche más de la que mostraba. Sin reglas ni índices nuevos |
| 2026-12-26 | Los pagos de la cuenta salen del historial de la reserva, que la pantalla ya leía. Si no suman lo pagado, por ejemplo porque se pagó en otro equipo, va solo el total | Rediseño, módulo 5 (RF-EST-09, RNF-12). Sin lecturas nuevas |
| 2026-12-27 | "Cambiar habitación" lista solo las habitaciones Disponibles y libres las noches que faltan, también para un administrador, y ya no pide un motivo. Los botones quedan fijos debajo de la lista, que es lo único que se desplaza | RF-EST-06. Reemplaza, solo para el cambio de habitación, la decisión 2A del tercer PR de M12 y la 3A del cuarto; en el check-in, un administrador sigue pudiendo entregar una que no está lista (RF-EST-03). Las reglas de Firestore no cambian: siguen aceptando el motivo de un administrador, que la app ya no envía. Sin lecturas nuevas |
| 2026-12-27 | Cada pantalla, sus formularios y los componentes del sistema de diseño tienen vista previa para Android Studio, en un archivo `…Previews.kt` a su lado, en tema claro y oscuro, y las pantallas que cambian con el ancho, también en ventana ancha. Usan datos inventados (`ui/preview`) y no leen Firebase. `PreviewsTest` las dibuja todas, para que ninguna se dañe sin que se note | RNF-18: ver y ajustar una pantalla sin abrir la app ni entrar con una cuenta |
| 2026-12-28 | El `.msi` se genera con `packageReleaseMsi` e incluye una caché de arranque (AOT de Java 25, con Compose 1.13.0): al empaquetar, la app se abre unos segundos con una sesión y una carpeta vacías, y se cierra sola. El flujo de GitHub Actions instala el `.msi` en Windows y falla si la app no puede usar la caché. El instalador se arma con la hora de Colombia: en un computador con otra zona horaria la app abre igual, pero sin la caché. La versión web se decide después, con mediciones en un equipo del hotel | La app tardaba en abrir y algunos computadores del hotel tienen pocos recursos (RNF-01). Compose para web sigue en Beta |
| 2026-12-28 | Al grabar la caché de arranque también se dibujan todas las pantallas, con los datos de ejemplo de sus vistas previas | La primera vez que se abre cada sección es lo que más traba la app en un equipo modesto (RNF-01). Procesar los datos de Firebase pesa cerca de una décima parte, así que se queda donde está |
| 2026-12-28 | Convertir los documentos de Firestore y armar Inicio, Habitaciones, Reservas y Tareas se hace fuera del hilo que dibuja la pantalla. Reemplaza lo dicho en la fila anterior sobre procesar los datos. No cambian las consultas ni las pantallas | Hoy la mejora es pequeña: con un solo núcleo, las trabas al abrir cinco secciones bajaron de 1,8 a 1,5 segundos, y con dos núcleos no se notó diferencia. Se hace para que la app no se trabe más cuando crezcan los datos (RNF-01) |
| 2026-12-29 | "Registrar pago" en "Estadía" cobra el alojamiento y los pedidos sin pagar a la habitación con el mismo método y sin propina, como el check-out: todos vienen marcados y uno se puede dejar aparte. El monto parcial es solo del alojamiento, porque un pedido se paga completo. Con el alojamiento pagado, los pedidos también se pueden cobrar así mientras el huésped sigue en el hotel. El cobro de llegada no los incluye: serían de un huésped anterior. Son las mismas transacciones del check-out, primero el alojamiento y después cada pedido; si algo falla, lo cobrado queda cobrado y la app dice cuánto fue | Pedido de Juan (RF-EST-09). La pantalla mostraba $60.000 por cobrar y solo dejaba pagar los $50.000 del alojamiento. Sin reglas ni índices nuevos |
| 2026-12-29 | Un día sin "Cierre del día" deja de estar marcado cuando un "Cierre del día" posterior cubre todos sus pagos. Un cierre de turno sigue sin quitar la marca. Si el periodo ya terminó, el balance lee también los 10 cierres más recientes, para encontrar el que cubrió sus últimos días | RF-BAL-06. Ajusta la decisión del 2026-11-17: el aviso no se podía quitar aunque el dinero ya estuviera contado. Se descartó un botón para ocultarlo, que taparía dinero sin contar, y elegir a qué día pertenece un cierre, porque cada cierre cubre todo lo recibido desde el anterior |
| 2026-12-29 | "Por día" en Caja y balance va del día más reciente al más antiguo | Pedido de Juan (RF-BAL-03) |
| 2026-12-30 | Lo urgente es urgente, sin importar el área: una limpieza marcada urgente y sin iniciar cuenta igual que un daño en "Inicio", en el encabezado de "Tareas", en el contador rojo y en la franja, también si se subió con "Priorizar" en una llegada. El filtro "Urgentes" de "Tareas" sale siempre que haya una sin iniciar, se entre por donde se entre. Una limpieza sigue sin marcarse "Atrasada" | Pedido de Juan (RF-MAN-02, RF-LIM-02 y RF-EMP-08): "Inicio" decía 2 y la lista mostraba 3 en rojo, y el filtro solo salía al llegar desde un aviso. Reemplaza lo dicho sobre la franja el 2026-12-05 (primer PR de M15) y el 2026-12-26 (módulo 3) |

## 14. Riesgos

| # | Riesgo | Impacto | Mitigación |
|---|---|---|---|
| R1 | Los empleados siguen anotando en papel y la app queda incompleta | Alto: el balance no cuadra (O1 y O3) | Fase de pruebas con un grupo pequeño, capacitación corta y O4 (pedido en menos de 1 minuto) como prioridad de diseño |
| R2 | Varios empleados comparten una sola cuenta en el computador de la caja | Medio: no se sabe quién cobró | Cerrar sesión rápido en escritorio, y un usuario por empleado como regla del hotel |
| R3 | Las reglas nuevas bloquean a todos o dejan huecos | Alto | S6, S8 y la revisión manual de S7. Sin tests automáticos, un error puede aparecer solo después de publicar. |
| R4 | Con una sola entrega al final, el hotel tarda más en usar la app, y los problemas de uso aparecen tarde y todos a la vez | Medio | Alcance cerrado, cada hito con sus tests y su revisión por PR, y una fase de pruebas con un grupo pequeño antes de la salida (M16). La fase 1 ya está terminada, por si el negocio decide adelantar su uso. |
| R5 | Pedidos guardados sin conexión que nunca se envían (celular perdido o sesión cerrada) | Medio | RF-ORD-09 y RF-AUTH-03: aviso visible, y no se cierra sesión con pedidos pendientes |
| R6 | Un día se pasa la cuota gratuita y Firestore deja de responder | Alto si pasa en plena operación | Listeners limitados, medición en la fase de pruebas y en las primeras semanas de producción (V4) y Blaze como plan B con una decisión nueva |
| R7 | GitLive `firebase-kotlin-sdk` es una librería de terceros y puede quedarse atrás de los SDK oficiales | Medio | Mantener Firebase dentro de la capa de datos de `shared`, para poder cambiar de librería sin tocar el dominio ni la UI |
| R8 | El comportamiento sin conexión puede no ser igual en Android, iOS y escritorio | Medio | V2, y probar RF-ORD-09, RF-ASI-05 y RF-TAR-05 en cada plataforma |
| R9 | Dos reservas, o una reserva y un bloqueo, en la misma habitación y noche | Alto | `RoomNights` en una transacción, y reservas y bloqueos solo con conexión |
| R10 | Filtración de datos personales de huéspedes | Alto | RNF-14, S9 y reglas por rol |
| R11 | El hotel incumple el reporte a la TRA o al SIRE | Alto: sanciones | Queda en el proceso actual del hotel (P28). Revisarlo con el hotel antes de la fase 3. |
| R12 | Marcaciones con ubicación falsa | Medio | RF-ASI-10 (rechaza ubicaciones simuladas) y revisión del administrador. Las reglas no pueden comprobar la ubicación, y App Check no se usa (V3). |
| R13 | El GPS es impreciso dentro del edificio y un empleado no logra marcar | Medio | Radio y precisión configurables (V5), y siempre la alternativa del computador de recepción |
| R14 | Sin servidor, las tareas del día no se crean si nadie abre la app | Bajo | Se crean al abrir cualquier pantalla de tareas, con ids fijos |
| R15 | El personal de limpieza o mantenimiento no usa la app | Alto para O8 y O9 | Pantallas simples con botones grandes (RNF-08), tareas que se pueden tomar sin esperar asignación y probar limpieza y mantenimiento en la fase de pruebas (M16) |
| R16 | Las fotos llenan el almacenamiento gratuito | Bajo | Compresión y borrado automático según los parámetros (RF-TAR-07) |

## 15. Glosario

| Término | Significado |
|---|---|
| Pedido | Lista de productos para un destino. Se guarda en `Orders`. |
| Destino | Dónde se entrega el pedido: habitación, mesa, piscina, bar u otro lugar (`typeOrder`). |
| En curso | Pedido abierto al que se le pueden agregar o quitar productos (`in_progress`). |
| Cerrar la cuenta | Pasar el pedido a `closed`: se culminó y queda pendiente de cobro. Para editarlo hay que reabrirlo. |
| Pago | Dinero recibido por un pedido o una reserva. Se guarda en `Payments`. |
| Catálogo | Productos activos del inventario (`Products`) que se pueden pedir, agrupados por categoría. |
| Balance | Resumen de lo cobrado en un periodo, con filtros y desgloses. |
| Día operativo | De 6:00 a. m. a 5:59 a. m. del día siguiente por defecto, en hora de Colombia. |
| Cierre de caja | Comparación entre el efectivo contado y el esperado desde el cierre anterior. Puede ser diario o manual (cierre de turno). |
| Parámetro | Valor de operación que el administrador puede cambiar (RF-EMP-06). |
| Área | Parte del hotel donde trabaja un empleado: servicio, recepción, limpieza, mantenimiento o administración. |
| Turno | Horario asignado a un empleado (`Shifts`). |
| Marcación | Registro de la entrada o la salida de un empleado (`Attendance`). |
| Zona del hotel | Radio alrededor de la ubicación del hotel dentro del cual se puede marcar desde el celular. |
| Computador autorizado | Computador de recepción que el administrador habilitó para marcar asistencia. |
| Reserva | Una habitación apartada para un huésped entre dos fechas. |
| Estadía | Una reserva desde el check-in hasta el check-out. |
| Check-in y check-out | Llegada y salida del huésped. |
| No show | Reserva cuyo huésped no llegó. |
| Tarea de habitación | Trabajo de limpieza o mantenimiento sobre una habitación (`RoomTasks`). Se asigna o se toma. |
| Tomar una tarea | Cuando un empleado del área se asigna a sí mismo una tarea pendiente. |
| En mantenimiento | Habitación bloqueada entre dos fechas, que no se puede reservar ni entregar (`RoomBlocks`). |
| Mantenimiento preventivo | Trabajo que se repite cada cierto número de días, aunque nada esté dañado (`MaintenancePlans`). |
| Salida, repaso, profunda y retoque | Los tipos de limpieza (sección 6.12). |
| Objeto olvidado | Algo que un huésped dejó en el hotel (`LostItems`). |
| Spark y Blaze | Los planes de Firebase: el gratuito, que usa esta app, y el de pago por uso. |
| TRA | Tarjeta de Registro de Alojamiento del MinCIT, para todos los huéspedes. |
| SIRE | Sistema de Información para el Reporte de Extranjeros, de Migración Colombia. |
| Empleado activo | Usuario con `active: true`. Solo los activos pueden usar la app. |
| Legacy | El módulo `app`, la app Android original en XML y Hilt, que se eliminó en M1. |
| Fase | Cada una de las cuatro partes en que se construye el alcance (sección 5). En las decisiones anteriores al 2026-11-17 se llamaban v1.0 a v1.3. |
| Versión 1.0.0 | La primera versión que se instala en el hotel, con las cuatro fases (M16) |
| Fase de pruebas | Uso de la app por un grupo pequeño antes de la salida a producción, para validar que las funciones sirven, mejorar flujos y corregir detalles (M16). Reemplazó al piloto el 2026-12-08. |
| Sistema de diseño | Los colores, la letra, los espacios y los componentes con que se arman todas las pantallas (Majestic, RNF-18) |

## 16. Diagramas

Se escriben en Mermaid dentro de este archivo, porque GitHub los muestra como imagen y quedan versionados con el PRD.
Resumen las secciones 6 y 8: si un diagrama y el texto no coinciden, manda el texto, y el diagrama se corrige en el mismo PR.
Los wireframes de las pantallas pendientes se enlazarán aparte.

### 16.1 Ciclo de vida del pedido
Estados, transiciones y quién puede hacer cada una (secciones 3, 6.3 y 8).

```mermaid
stateDiagram-v2
    state "En curso · in_progress" as in_progress
    state "Cerrado · closed" as closed
    state "Pagado · paid" as paid
    state "Cancelado · cancelled" as cancelled

    [*] --> in_progress: confirmar el pedido, cualquier empleado (RF-ORD-04)
    in_progress --> in_progress: agregar o quitar productos (RF-CUR-06)
    in_progress --> closed: cerrar la cuenta, cualquier empleado (RF-CUR-04)
    closed --> in_progress: reabrir para editar, cualquier empleado (RF-CUR-10)
    closed --> paid: registrar el pago, cualquier empleado (RF-CUR-05)
    in_progress --> cancelled: cancelar con motivo, solo administradores (RF-CUR-07)
    closed --> cancelled: cancelar con motivo, solo administradores (RF-CUR-07)
    paid --> [*]
    cancelled --> [*]

    note right of in_progress
        Agregar productos funciona sin conexión (RF-CUR-13).
        Quitar productos y cambiar de estado necesitan conexión (RF-CUR-12, RF-CUR-13).
    end note
    note right of paid
        Crea el registro en Payments en la misma transacción.
        Ya no se modifica.
    end note
```

### 16.2 Estado de la habitación
Las tres partes del estado y qué cambia cada una (secciones 6.8 y 6.11 a 6.13).

```mermaid
flowchart LR
    subgraph occupancy ["Ocupación"]
        vacant["Libre · vacant"] -->|"check-in · RF-EST-01"| occupied["Ocupada · occupied"]
        occupied -->|"check-out o cambio de habitación · RF-EST-07, RF-EST-06"| vacant
    end
    subgraph housekeeping ["Limpieza"]
        dirty["Por limpiar · dirty"] -->|"iniciar la limpieza · RF-LIM-03"| cleaning["En limpieza · cleaning"]
        cleaning -->|"terminar la limpieza"| clean["Limpia · clean"]
        clean -->|"check-out, cambio de habitación, repaso del día o fin de un mantenimiento"| dirty
        dirty -.->|"solo en la fase 3: cualquier empleado la marca limpia · RF-HAB-03"| clean
        clean -.->|"solo en la fase 3: devolverla a por limpiar, para deshacer un error"| dirty
    end
    subgraph roomBlock ["Bloqueo"]
        unblocked["Sin bloqueo"] -->|"bloquear entre dos fechas · RF-MAN-03"| blocked["En mantenimiento"]
        blocked -->|"terminar el mantenimiento · RF-MAN-05"| unblocked
    end
```

Cómo se combinan las tres partes en el único estado que muestra el tablero (RF-HAB-04):

```mermaid
flowchart TD
    hasBlock{"¿Tiene un bloqueo vigente hoy?"} -->|"Sí"| shownMaintenance["En mantenimiento"]
    hasBlock -->|"No"| isOccupied{"¿Está occupied?"}
    isOccupied -->|"Sí"| shownOccupied["Ocupada<br/>con el estado de su repaso del día"]
    isOccupied -->|"No"| cleaningState{"¿Cómo está la limpieza?"}
    cleaningState -->|"cleaning"| shownCleaning["En limpieza"]
    cleaningState -->|"dirty"| shownDirty["Por limpiar"]
    cleaningState -->|"clean"| shownAvailable["Disponible"]
```

### 16.3 Ciclo de vida de la reserva
Estados de una reserva (secciones 6.9 y 6.10). Todas las acciones las hacen recepción o administración, con conexión.

```mermaid
stateDiagram-v2
    state "Confirmada · confirmed" as confirmed
    state "Hospedado · checked_in" as checked_in
    state "Finalizada · checked_out" as checked_out
    state "Cancelada · cancelled" as cancelled
    state "No llegó · no_show" as no_show

    [*] --> confirmed: crear la reserva (RF-RES-02)
    [*] --> checked_in: check-in sin reserva (RF-EST-02)
    confirmed --> confirmed: modificar fechas, ocupantes o habitación (RF-RES-05)
    confirmed --> checked_in: check-in (RF-EST-01)
    checked_in --> checked_in: pagos, extender o acortar, cambio de habitación (RF-EST-09, RF-EST-05, RF-EST-06)
    checked_in --> checked_out: check-out con saldo en cero o autorizado por un administrador (RF-EST-07)
    confirmed --> cancelled: cancelar con motivo (RF-RES-06)
    confirmed --> no_show: no llegó (RF-RES-07)
    checked_out --> [*]
    cancelled --> [*]
    no_show --> [*]

    note right of confirmed
        Crear, modificar, cancelar y no show apartan
        o liberan noches en RoomNights, en la misma
        transacción (RF-RES-03).
    end note
```

### 16.4 Ciclo de vida de una tarea de habitación
Estados, asignar o tomar, y su efecto en la habitación (secciones 6.11 a 6.13).

```mermaid
stateDiagram-v2
    state "Pendiente · pending" as pending
    state "En curso · in_progress" as in_progress
    state "Terminada · done" as done
    state "No realizada · not_done" as not_done
    state "Cancelada · cancelled" as cancelled

    [*] --> pending: la app (tareas automáticas) o un reporte de daño
    pending --> pending: asignar, recepción o administración (RF-TAR-02)
    pending --> pending: tomar, empleado del área, en transacción (RF-TAR-03)
    pending --> in_progress: iniciar, quien la tiene
    in_progress --> pending: devolver con una nota
    in_progress --> done: terminar
    pending --> not_done: no molestar o servicio rechazado, solo limpieza (RF-LIM-05)
    in_progress --> not_done: no molestar o servicio rechazado, solo limpieza (RF-LIM-05)
    pending --> cancelled: cancelar con motivo, solo administradores (RF-TAR-06)
    in_progress --> cancelled: cancelar con motivo, solo administradores (RF-TAR-06)
    done --> [*]
    not_done --> [*]
    cancelled --> [*]

    note right of in_progress
        Limpieza: la habitación pasa a cleaning.
        Mantenimiento: se puede bloquear la habitación (RF-MAN-03).
        Si la tiene un proveedor, la mueven recepción o administración (RF-MAN-04).
    end note
    note right of done
        Limpieza: la habitación pasa a clean.
        Mantenimiento: se levanta el bloqueo, la habitación
        queda dirty y se crea un retoque de limpieza (RF-MAN-05).
    end note
```

### 16.5 Mapa de navegación
Pantallas de la app y quién llega a cada una según el rol y el área (secciones 3 y 6). Es el destino de la versión 1.0.0, con las cuatro fases. La pantalla de registro desapareció en M2 (RF-AUTH-02) y la introducción en M17.

```mermaid
flowchart TD
    login["Iniciar sesión · RF-AUTH-01"]
    login -.-> forgotPassword["Recuperar contraseña · RF-AUTH-04"]
    login -->|"cuenta con documento activo en Users · RF-AUTH-07"| menu["Navegación por área<br/>barra inferior en celular, navegación lateral en escritorio<br/>abre en la primera sección del área · RF-AUTH-05, RF-EMP-05"]

    subgraph orders ["Pedidos · fase 1 · todos"]
        newOrder["Crear pedido"]
        currentOrders["Pedidos en curso"] --> orderDetail["Detalle del pedido<br/>cobrar, agregar productos, cerrar y reabrir"]
        orderDetail -.->|"solo administradores"| cancelOrder["Cancelar con motivo"]
    end

    subgraph attendance ["Asistencia · fase 2"]
        clockInOut["Marcar entrada y salida · todos"]
        mySchedule["Mi horario · todos"]
        whoIsWorking["Quién está trabajando<br/>recepción y administración"]
    end

    subgraph roomsAndReservations ["Habitaciones y reservas · fase 3"]
        roomBoard["Tablero de habitaciones · todos<br/>sin datos de huéspedes fuera de recepción<br/>recepción, limpieza y mantenimiento abren aquí"]
        roomBoard -.->|"solo administradores"| roomSetup["Tipos de habitación, agregar y editar habitaciones · M10"]
        reservationCalendar["Calendario y reservas<br/>recepción y administración"]
        arrivalsAndDepartures["Llegadas y salidas del día<br/>recepción y administración"] --> checkIn["Check-in"]
        guestsInHouse["Huéspedes en casa<br/>recepción y administración"] --> checkOut["Check-out y pagos de la estadía"]
    end

    subgraph roomTasks ["Tareas de habitación · fase 4"]
        taskList["Lista de tareas<br/>limpieza y mantenimiento ven las de su área<br/>recepción y administración ven todas"] --> taskDetail["Detalle de la tarea<br/>iniciar, devolver, terminar y lista de chequeo"]
        reportDamage["Reportar un daño · todos"]
        lostItems["Objetos olvidados<br/>todos registran; recepción y administración entregan"]
    end

    subgraph administration ["Administración · solo administradores"]
        home["Inicio · el día del hotel<br/>abre aquí el área Administración · RF-EMP-08"]
        balance["Balance y cierre de caja · fase 1"]
        inventory["Productos, categorías e impuestos · fase 1"]
        employees["Empleados · fase 1"]
        settings["Parámetros · fase 1"]
        backup["Respaldo · solo escritorio · fase 1"]
        shifts["Horarios · fase 2"]
        authorizedComputers["Computadores autorizados · solo escritorio · fase 2"]
        maintenancePlans["Planes preventivos y listas de chequeo · fase 4"]
        hoursReport["Marcaciones: salidas pendientes, horas por confirmar,<br/>correcciones y reporte de horas · fase 2"]
        taskReports["Reportes de limpieza y mantenimiento · fase 4"]
        roomHistory["Historial por habitación · fase 4"]
    end

    menu --> orders
    menu --> attendance
    menu --> roomsAndReservations
    menu --> roomTasks
    menu --> administration
```

### 16.6 Flujo de un pedido
Pasos desde tomar el pedido hasta registrar el pago (secciones 6.2 y 6.3).

```mermaid
flowchart TD
    guestOrders(["El huésped pide"]) --> chooseDestination["Elegir destino: habitación, mesa, piscina, bar u otro<br/>RF-ORD-03, RF-ORD-08"]
    chooseDestination --> addProducts["Agregar productos del catálogo<br/>RF-ORD-01, RF-ORD-02"]
    addProducts --> confirmOrder["Confirmar · RF-ORD-04"]
    confirmOrder --> isOnline{"¿Hay conexión?"}
    isOnline -->|"Sí"| inProgress["Pedido En curso en Firestore"]
    isOnline -->|"No"| pendingToSend["Guardado en el dispositivo como pendiente de enviar<br/>RF-ORD-09"]
    pendingToSend -->|"vuelve la conexión, sin duplicarse"| inProgress
    inProgress --> wantsMore{"¿Pide algo más?"}
    wantsMore -->|"Sí"| addMore["Agregar productos al mismo pedido<br/>también sin conexión · RF-CUR-13"]
    addMore --> wantsMore
    wantsMore -->|"No, pide la cuenta"| closeBill["Cerrar la cuenta · RF-CUR-04<br/>necesita conexión"]
    closeBill --> moreAfterClosing{"¿Pide algo más antes de pagar?"}
    moreAfterClosing -->|"Sí"| reopen["Reabrir · RF-CUR-10"]
    reopen --> addMore
    moreAfterClosing -->|"No"| registerPayment["Registrar el pago: efectivo o transferencia, con propina opcional<br/>RF-CUR-05 · crea el registro en Payments"]
    registerPayment --> paidOrder(["Pagado: sale de la lista de pedidos en curso"])
```

### 16.7 Flujo de check-in y check-out
Pasos de recepción con y sin reserva (secciones 6.9 y 6.10).

```mermaid
flowchart TD
    guestArrives(["Llega el huésped"]) --> hasReservation{"¿Tiene reserva?"}
    hasReservation -->|"Sí"| findReservation["Buscarla en las llegadas del día · RF-RES-09"]
    hasReservation -->|"No"| walkIn["Buscar habitación libre y crear la reserva<br/>RF-EST-02, con la validación de RF-RES-03"]
    findReservation --> isAvailable{"¿La habitación está Disponible?"}
    walkIn --> isAvailable
    isAvailable -->|"No"| notReady{"¿Qué hace recepción?"}
    notReady -->|"cambia la habitación"| isAvailable
    notReady -->|"un administrador la entrega igual, con motivo"| guestData
    isAvailable -->|"Sí"| guestData["Confirmar documento, acompañantes y autorización de datos<br/>RF-EST-01"]
    guestData --> checkedIn["Reserva checked_in y habitación occupied<br/>con la salida prevista"]
    checkedIn --> stay["Durante la estadía: pagos, extender o acortar y cambio de habitación<br/>RF-EST-09, RF-EST-05, RF-EST-06"]
    stay --> checkOut["Check-out · RF-EST-07"]
    checkOut --> unpaidOrders{"¿Hay pedidos sin pagar con destino a la habitación?"}
    unpaidOrders -->|"Sí"| chargeOrders["Se cobran en el mismo paso, con el saldo;<br/>uno se puede dejar aparte · RF-EST-07"]
    chargeOrders --> zeroBalance
    unpaidOrders -->|"No"| zeroBalance{"¿El saldo está en cero?"}
    zeroBalance -->|"No"| settleBalance["Registrar el pago del saldo,<br/>o un administrador autoriza con motivo"]
    settleBalance --> checkedOut
    zeroBalance -->|"Sí"| checkedOut(["Reserva checked_out y habitación vacant y dirty<br/>desde la fase 4 se crea la tarea de salida"])
```

### 16.8 Día de limpieza
Desde la creación de las tareas hasta dejar las habitaciones disponibles (sección 6.12).

```mermaid
flowchart TD
    firstDevice(["El primer dispositivo del día operativo abre una pantalla de tareas"]) --> dailyTasks["Crea los repasos de las habitaciones ocupadas, que quedan dirty,<br/>y las limpiezas profundas que tocan · RF-LIM-01<br/>id fijo roomId_fecha_tipo, así nunca se duplican"]
    guestChecksOut(["Check-out durante el día"]) --> departureTask["Crea la tarea de salida al instante"]
    dailyTasks --> taskList["Lista por prioridad: llegada hoy, salidas y repasos · RF-LIM-02"]
    departureTask --> taskList
    taskList --> howAssigned{"¿Quién la hace?"}
    howAssigned -->|"recepción o administración la asigna · RF-TAR-02"| startCleaning
    howAssigned -->|"un empleado de limpieza la toma, en transacción · RF-TAR-03"| startCleaning["Empezar · la habitación pasa a cleaning"]
    startCleaning --> canClean{"¿No molestar o servicio rechazado?"}
    canClean -->|"Sí"| notDone["No realizada, con motivo · RF-LIM-05<br/>si fue no molestar, vuelve a aparecer pasadas las horas del parámetro (2 h)"]
    canClean -->|"No"| checklist["Lista de chequeo con puntos obligatorios · RF-LIM-04"]
    checklist --> findings{"¿Encuentra algo?"}
    findings -->|"un daño"| reportDamage["Reporta el daño: tarea de mantenimiento · RF-LIM-06"]
    findings -->|"un objeto"| registerLostItem["Registra el objeto olvidado · RF-LIM-07"]
    reportDamage --> finishCleaning
    registerLostItem --> finishCleaning
    findings -->|"nada"| finishCleaning["Terminar · la habitación pasa a clean"]
    finishCleaning --> roomResult(["Disponible si está libre y sin bloqueo<br/>Ocupada con el repaso hecho si tiene huésped"])
```

### 16.9 Flujo de asistencia
Marcación con ubicación o en recepción, olvidos y correcciones (sección 6.7).

```mermaid
flowchart TD
    employeeArrives(["El empleado llega o se va"]) --> where{"¿Dónde marca?"}
    where -->|"en su celular"| askLocation["Pide la ubicación solo al marcar · S10"]
    askLocation --> hasLocation{"¿El celular da ubicación?"}
    hasLocation -->|"No"| goToReception["La app indica que marque en recepción"]
    goToReception --> authorizedComputer
    hasLocation -->|"Sí"| insideZone{"¿Ubicación real, dentro del radio<br/>y con la precisión mínima? · RF-ASI-10"}
    insideZone -->|"No"| retry["Intentar de nuevo o marcar en recepción"]
    insideZone -->|"Sí"| hasOpenEntry
    where -->|"en el computador autorizado de recepción"| authorizedComputer["Se identifica con su cuenta, sin cerrar<br/>la sesión del computador · RF-ASI-11"]
    authorizedComputer --> hasOpenEntry{"¿Tiene una entrada abierta?"}
    hasOpenEntry -->|"No"| clockIn["Entrada con la hora del servidor · RF-ASI-03<br/>guarda distancia y precisión, nunca coordenadas"]
    hasOpenEntry -->|"Sí"| clockOut["Salida: cierra la entrada y muestra<br/>las horas trabajadas · RF-ASI-04"]
    clockIn -.->|"sin conexión en el celular · RF-ASI-05"| needsReview["Guarda la hora del dispositivo<br/>y queda por revisar"]
    clockOut -.->|"sin conexión en el celular · RF-ASI-05"| needsReview
    clockIn -.->|"pasan las horas máximas del parámetro (16 h) sin salida · RF-ASI-06"| missingClockOut["Salida pendiente"]
    needsReview --> correction["El administrador escoge una de las dos horas con un toque,<br/>o pone otra con motivo; las marcaciones no cambian · RF-ASI-07"]
    missingClockOut --> setExit["El administrador pone la salida con motivo · RF-ASI-06"]
    shiftWithoutMarks(["Un turno termina sin marcaciones"]) --> registerMarks["El administrador registra la entrada<br/>y la salida con motivo · RF-ASI-07"]
    correction & setExit & registerMarks --> hoursReport["Reporte de horas por empleado · RF-ASI-08"]
```

### 16.10 Modelo de datos
Colecciones de Firestore y sus relaciones (sección 8). Los campos de cada colección están en las tablas de esa sección.

```mermaid
erDiagram
    Users ||--o{ Orders : "idEmployee"
    Orders ||--o{ OrderEvents : "subcolección events"
    Orders ||--o| Payments : "source order"
    Reservations ||--o{ Payments : "source reservation"
    Users ||--o{ Payments : "receivedBy"
    CashClosings |o--o{ Payments : "receivedAt entre from y to"
    Users ||--o{ CashClosings : "closedBy"
    Orders }o--o{ Products : "líneas con productId y precio copiado"
    Products }o--o| Taxes : "taxId"
    Products ||--o{ StockMovements : "productId y lastMovementId"
    Orders |o--o{ StockMovements : "orderId de una venta"
    Users ||--o{ StockMovements : "createdBy"
    Users ||--o{ Shifts : "employeeId"
    Users ||--o{ Attendance : "employeeId"
    Devices |o--o{ Attendance : "deviceId"
    RoomTypes ||--o{ Rooms : "roomTypeId"
    RoomTypes }o--o| Taxes : "taxId"
    Guests ||--o{ Reservations : "guestId"
    Rooms ||--o{ Reservations : "roomId"
    Rooms ||--o{ RoomNights : "roomId_date"
    Reservations |o--o{ RoomNights : "reservationId"
    RoomBlocks |o--o{ RoomNights : "blockId"
    Rooms ||--o{ RoomBlocks : "roomId"
    Rooms ||--o{ RoomTasks : "roomId"
    Users |o--o{ RoomTasks : "assignedTo"
    RoomTasks |o--o| RoomBlocks : "blockId y taskId"
    MaintenancePlans |o--o{ RoomTasks : "planId"
    ChecklistTemplates |o--o{ RoomTasks : "checklist por tipo de limpieza"
    RoomTasks |o--o| Photos : "photoId"
    LostItems |o--o| Photos : "photoId"
    Rooms ||--o{ LostItems : "roomId"
    Settings {
        string id "hotel"
        string updatedBy
        timestamp updatedAt
    }
```

### 16.11 Arquitectura
Módulos de Kotlin Multiplatform, capas de `shared` y servicios de Firebase (secciones 1 y 4). Las flechas apuntan hacia la dependencia.

```mermaid
flowchart TB
    subgraph entryPoints ["Puntos de entrada"]
        androidApp["androidApp · Android"]
        desktopApp["desktopApp · JVM: macOS, Windows y Linux"]
        iosApp["iosApp · Xcode"]
    end

    subgraph shared ["shared · Kotlin Multiplatform"]
        presentation["presentation, en el paquete ui<br/>Compose Multiplatform y MVI: State, Intent, Effect y ViewModel"]
        domain["domain · Kotlin puro<br/>entidades, casos de uso e interfaces de repositorio"]
        data["data<br/>repositorios con GitLive firebase-kotlin-sdk, DTOs y mappers"]
        platform["expect/actual<br/>ubicación y archivos locales"]
        koin["Koin<br/>enlaza las implementaciones"]
    end

    subgraph firebase ["Firebase · plan Spark"]
        authentication["Authentication"]
        firestore["Cloud Firestore<br/>reglas e índices versionados en el repo"]
    end

    entryPoints --> shared
    presentation --> domain
    data --> domain
    platform --> domain
    koin -.-> presentation
    koin -.-> data
    data --> authentication
    data --> firestore
```

### 16.12 Hoja de ruta
Hitos, fases y dependencias (sección 10). M7, M9 y M13 se unieron a M16.

```mermaid
flowchart LR
    M0["M0 · PRD y diagramas"]

    subgraph phase1 ["Fase 1 · pedidos, balance y administración · terminada"]
        M1["M1 · Quitar el legacy y CI"]
        M2["M2 · Seguridad base"]
        M3["M3 · Pedidos en curso"]
        M4["M4 · Inventario"]
        M5["M5 · Balance y cierre de caja"]
        M6["M6 · Roles y administración"]
        M17["M17 · Diseño y navegación"]
    end

    subgraph phase2 ["Fase 2 · asistencia · terminada"]
        M8["M8 · Asistencia"]
    end

    subgraph phase3 ["Fase 3 · reservas y estadías · terminada"]
        M10["M10 · Habitaciones"]
        M11["M11 · Reservas"]
        M12["M12 · Estadías"]
    end

    subgraph phase4 ["Fase 4 · limpieza y mantenimiento"]
        M14["M14 · Mantenimiento y tareas"]
        M15["M15 · Limpieza"]
    end

    M16["M16 · Versión 1.0.0<br/>fase de pruebas con un grupo pequeño<br/>y salida a producción"]

    M0 --> M1 --> M2
    M2 --> M3 & M4 & M6
    M3 & M4 --> M5
    M6 --> M17
    M6 --> M8
    M6 --> M10 --> M11 --> M12
    M11 --> M14
    M12 & M14 --> M15
    M5 & M8 & M15 --> M16
```
