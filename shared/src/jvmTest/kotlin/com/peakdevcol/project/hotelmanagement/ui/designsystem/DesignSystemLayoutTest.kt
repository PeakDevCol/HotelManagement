package com.peakdevcol.project.hotelmanagement.ui.designsystem

import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.FilterSegments
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.TaskArrivalBadge
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.TaskRowTone
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.TaskRowAction
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.TaskRow
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.AccountCheckRow
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.AccountLine
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.AccountRow
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.AccountTable
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ActionTiles
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.BottomActionBar
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.DepartureBadge
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.DepartureTiming
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.GridAction
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ActionGrid
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.AmountDueRow
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.FactRow
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.FactGroup
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.SheetHeaderExtras
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.SheetHeader
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.RoomDetailTone
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.CountBadge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.SectionCard
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.SearchTopBar
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MenuAction
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticSwitchRow
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticCheckRow
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticOverflowMenu
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticLoading
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticProgressBar
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.HotelBrandHeader
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.FieldLabel
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.dp
import com.peakdevcol.project.hotelmanagement.domain.model.OrderDestination
import com.peakdevcol.project.hotelmanagement.domain.model.OrderState
import com.peakdevcol.project.hotelmanagement.domain.model.PaymentMethod
import com.peakdevcol.project.hotelmanagement.domain.model.RoomStatus
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.AmountRow
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.Avatar
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.Banner
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.BannerTone
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ButtonSize
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ButtonStyle
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.EmptyState
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ListDivider
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ListGroup
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ListRow
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.AmountText
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticButton
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticChip
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticFloatingActionButton
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticNavigationBar
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticTabs
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticTextField
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticTopBar
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticIconButton
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MoneyField
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.NavigationDestination
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.NavigationSection
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.OrderCard
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.OrderSummaryBar
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.PendingToSendBadge
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ProductTile
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ProductTileMinWidth
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.OccupancyBar
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.OccupancyDay
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.OccupancyFooter
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.OccupancyGrid
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.OccupancyLegend
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.OccupancyRow
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.OccupancyTone
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.QuantityStepper
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.CountStepper
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.RoomStatusBadge
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.RoomStatusLine
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.RoomTile
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.RoomTileMinWidth
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ChipGroupDivider
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ScrollingChipRow
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.SearchField
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.SegmentedControl
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.SideNavigation
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.StatEmphasis
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.StatTileData
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.StatTileRow
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.StatusBadge
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.StockBadge
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.StockLevel
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.TaskLateBadge
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.TaskPriorityBadge
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.TaskStateBadge
import com.peakdevcol.project.hotelmanagement.domain.model.TaskPriority
import com.peakdevcol.project.hotelmanagement.domain.model.TaskState
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticIcons
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticTheme
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.icon
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.PhotoThumbnail
import androidx.compose.runtime.remember
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.LostItemStateBadge
import com.peakdevcol.project.hotelmanagement.domain.model.LostItemState
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MonthSwitcher
import com.peakdevcol.project.hotelmanagement.domain.model.ReportMonth
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.RoomChoiceTile
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.RoomChoiceTileMinWidth
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.TaskSheet
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.TileGrid
import kotlin.test.Test
import kotlin.test.assertEquals
import androidx.compose.runtime.CompositionLocalProvider
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.LocalUsesPointer
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.AttentionRow
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.AttentionTone
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.BrandFigureCard
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.UrgentStrip

/**
 * RNF-18: every component of the design system, at the narrowest phone (320 dp), a common phone
 * (360 dp) and a tablet (720 dp), with the text of the device at 100 % and 130 %.
 */
@OptIn(ExperimentalTestApi::class, ExperimentalLayoutApi::class)
class DesignSystemLayoutTest {
    private val frames = listOf(320.dp, 360.dp, 720.dp).flatMap { width -> listOf(1f, 1.3f).map { scale -> LayoutFrame(width, scale) } }

    // A tall window, so that a tall component at 130 % is not cut by the bottom of the window.
    private fun checkEveryFrame(name: String, content: @Composable () -> Unit) = runDesktopComposeUiTest(width = 1024, height = 2400) {
        var frame by mutableStateOf(frames.first())
        setContent { LayoutFrameBox(frame, content) }
        frames.forEach { next ->
            frame = next
            waitForIdle()
            assertNothingSpills("$name a $next")
        }
        listOf(false, true).forEach { dark ->
            frame = LayoutFrame(360.dp, 1f, dark)
            waitForIdle()
            saveSnapshotIfAsked(name, frame)
        }
    }

    @Test
    fun buttons() = checkEveryFrame("botones") {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                MajesticButton(text = "Confirmar pedido", onClick = {})
                MajesticButton(text = "Agregar productos", onClick = {}, style = ButtonStyle.Tonal, icon = MajesticIcons.add)
                MajesticButton(text = "Reabrir", onClick = {}, style = ButtonStyle.Outline)
                MajesticButton(text = "Cancelar", onClick = {}, style = ButtonStyle.Text)
                MajesticButton(text = "Cancelar pedido", onClick = {}, style = ButtonStyle.Danger)
                MajesticButton(text = "Guardar", onClick = {}, enabled = false)
                MajesticButton(text = "Guardando", onClick = {}, loading = true)
            }
            MajesticButton(text = "Registrar pago · $1.284.000 en efectivo con propina", onClick = {}, size = ButtonSize.Large, modifier = Modifier.fillMaxWidth())
            MajesticButton(text = "Cobrar $9.999.999.999 y hacer check-out", onClick = {}, size = ButtonSize.Large, maxLines = 2, modifier = Modifier.fillMaxWidth())
            FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MajesticFloatingActionButton(text = "Nuevo pedido", icon = MajesticIcons.add, onClick = {})
                MajesticFloatingActionButton(text = "Nuevo pedido", icon = MajesticIcons.add, onClick = {}, expanded = false)
                MajesticIconButton(icon = MajesticIcons.moreOptions, contentDescription = "Más opciones", onClick = {})
            }
        }
    }

    @Test
    fun fields() = checkEveryFrame("campos") {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            MajesticTextField(value = "Limonada de coco con hierbabuena y jengibre", onValueChange = {}, label = "Nombre del producto", help = "Así aparece en el catálogo y en los pedidos.")
            MoneyField(digits = "1250000", onDigitsChange = {}, label = "Efectivo contado", error = "Explica la diferencia en la nota antes de guardar el cierre.")
            SearchField(query = "Cerveza", onQueryChange = {}, placeholder = "Buscar producto")
            SearchField(query = "", onQueryChange = {}, placeholder = "Buscar mesa, habitación o mesero")
        }
    }

    @Test
    fun choices() = checkEveryFrame("selección") {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            SegmentedControl(options = PaymentMethod.entries, selected = PaymentMethod.CASH, onSelect = {}, label = { if (it == PaymentMethod.CASH) "Efectivo" else "Transferencia" }, modifier = Modifier.fillMaxWidth())
            SegmentedControl(options = listOf("Cierre del día", "Cierre de turno"), selected = null, onSelect = {}, label = { it }, modifier = Modifier.fillMaxWidth())
            FilterSegments(options = listOf("Todas", "Limpieza", "Mantenimiento"), selected = "Todas", onSelect = {}, label = { it })
            FilterSegments(options = listOf("Todas 126", "Urgentes 12", "Limpieza 84", "Mantenimiento 42"), selected = "Urgentes 12", onSelect = {}, label = { it })
            ScrollingChipRow {
                MajesticChip(text = "Todos", selected = true, onClick = {}, count = 7)
                MajesticChip(text = "Míos", selected = false, onClick = {}, count = 3)
                ChipGroupDivider()
                MajesticChip(text = "En curso", selected = true, onClick = {}, count = 5)
                MajesticChip(text = "Cerrados", selected = false, onClick = {}, count = 2)
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(OrderDestination.Table(4), OrderDestination.Room(204), OrderDestination.Pool(), OrderDestination.Bar(), OrderDestination.Other).forEachIndexed { index, destination ->
                    MajesticChip(text = listOf("Mesa", "Habitación", "Piscina", "Bar", "Otro")[index], selected = index == 0, onClick = {}, icon = destination.icon(), selectedIcon = destination.icon(filled = true))
                }
            }
            QuantityStepper(quantity = 1, onIncrease = {}, onDecrease = {}, onRemove = {})
            QuantityStepper(quantity = 12, onIncrease = {}, onDecrease = {}, onRemove = {}, modifier = Modifier.fillMaxWidth())
            CountStepper(label = "Adultos que se quedan en la habitación", count = 1, onCountChange = {}, minimum = 1, maximum = 20)
            CountStepper(label = "Niños", count = 19, onCountChange = {}, maximum = 19)
        }
    }

    @Test
    fun filtersWithAMouseWrapInsteadOfScrolling() = checkEveryFrame("filtros con mouse") {
        CompositionLocalProvider(LocalUsesPointer provides true) {
            ScrollingChipRow {
                MajesticChip(text = "Todos los pedidos de hoy", selected = true, onClick = {}, count = 128)
                MajesticChip(text = "Míos", selected = false, onClick = {}, count = 3)
                ChipGroupDivider()
                MajesticChip(text = "En curso", selected = true, onClick = {}, count = 5)
                MajesticChip(text = "Cerrados por cobrar", selected = false, onClick = {}, count = 2)
                MajesticChip(text = "Pendientes de enviar", selected = false, onClick = {}, count = 14)
            }
        }
    }

    @Test
    fun orders() = checkEveryFrame("pedidos") {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OrderState.entries.forEach { StatusBadge(it) }
                PendingToSendBadge()
            }
            OrderCard(
                destination = "Habitación 1204 · cama extra y cuna",
                destinationIcon = OrderDestination.Room(1204).icon(),
                state = OrderState.CLOSED,
                meta = "Ana María Rojas · 14 productos · cerrado por Andrés Gómez",
                age = "Hace 2 h 15 min",
                totalAmount = 1_284_000,
                onClick = {},
                isPendingToSend = true,
                selected = true,
            )
            OrderSummaryBar(detail = "Habitación 1204 · 14 productos sin enviar todavía", totalAmount = 1_284_000, actionText = "Confirmar", onAction = {})
        }
    }

    // RF-RES-04: two weeks with today, past nights, bars of one night and of more than the period,
    // long names, a four-digit room and a long type.
    @Test
    fun occupancyGrid() = checkEveryFrame("calendario de ocupación") {
        val weekdays = listOf("lun", "mar", "mié", "jue", "vie", "sáb", "dom")
        OccupancyGrid(
            days = (0 until 14).map { OccupancyDay(weekday = weekdays[it % 7], day = (21 + it).toString(), isToday = it == 2, isPast = it < 2) },
            rows = listOf(
                OccupancyRow(
                    "r-9999",
                    "9999",
                    "Suite presidencial con jacuzzi y vista al mar",
                    listOf(
                        OccupancyBar("a", "Ana María Rojas Restrepo de la Cruz", "Ana, 20 nov – 10 dic", 0, 13, OccupancyTone.InHouse, continuesBefore = true, continuesAfter = true),
                    ),
                ),
                OccupancyRow(
                    "r-204",
                    "204",
                    "Doble",
                    listOf(
                        OccupancyBar("b", "Luis", "Luis, 23 – 24 nov", 2, 2, OccupancyTone.Confirmed),
                        OccupancyBar("c", "Marta Gómez", "Marta, 25 – 28 nov", 4, 6, OccupancyTone.Confirmed),
                    ),
                ),
                OccupancyRow("r-101", "101", null, emptyList()),
            ),
            onBarClick = {},
            onFreeNightClick = { _, _ -> },
            freeNightDescription = { row, column -> "Reservar la habitación ${row.title} la noche $column" },
            modifier = Modifier.height(320.dp),
        )
    }

    // Redesign of 2026-12-26: a week shares the width, the free rooms stay in sight and the colors are explained.
    @Test
    fun occupancyWeekWithFreeRooms() = checkEveryFrame("semana del calendario con habitaciones libres") {
        val weekdays = listOf("sáb", "dom", "lun", "mar", "mié", "jue", "vie")
        Column {
            OccupancyGrid(
                days = weekdays.mapIndexed { index, weekday -> OccupancyDay(weekday = weekday, day = (25 + index).toString(), isToday = index == 1, isPast = index < 1) },
                rows = (1..8).map { room ->
                    OccupancyRow("r-$room", "120$room", "Suite presidencial con jacuzzi", listOf(OccupancyBar("b-$room", "Ana María Rojas Restrepo", "Ana", 1, 3, OccupancyTone.InHouse)))
                },
                onBarClick = {},
                onFreeNightClick = { _, _ -> },
                freeNightDescription = { row, column -> "Reservar la habitación ${row.title} la noche $column" },
                modifier = Modifier.height(320.dp),
                footer = OccupancyFooter("Libres", listOf("", "128", "0", "9", "30", "5", "12")),
            )
            OccupancyLegend()
        }
    }

    // RF-HAB-04: every state, a number of four digits, a long type and an inactive room.
    @Test
    fun rooms() = checkEveryFrame("tarjetas de habitación") {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                RoomStatus.entries.forEach { RoomStatusBadge(it) }
                RoomStatus.entries.forEach { RoomStatusLine(it) }
                RoomStatusLine(RoomStatus.DIRTY, text = "Por limpiar · Priorizada")
            }
            LazyVerticalGrid(columns = GridCells.Adaptive(RoomTileMinWidth), modifier = Modifier.height(700.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                val rooms = listOf(
                    Triple(204, "Doble", RoomStatus.AVAILABLE),
                    Triple(9_999, "Suite presidencial con jacuzzi y vista al mar", RoomStatus.OCCUPIED),
                    Triple(305, "Sencilla", RoomStatus.DIRTY),
                    Triple(1_204, "Familiar", RoomStatus.CLEANING),
                )
                items(rooms) { (number, type, status) ->
                    val occupied = status == RoomStatus.OCCUPIED
                    RoomTile(
                        number = number,
                        typeName = type,
                        status = status,
                        onClick = {},
                        detail = if (occupied) "Sale el dom 22 nov" else null,
                        guest = if (occupied) "Ana María Rojas Restrepo de la Cruz" else null,
                        showsGuests = true,
                    )
                }
                item { RoomTile(number = 101, typeName = "Doble", status = RoomStatus.AVAILABLE, onClick = {}, inactive = true, showsGuests = true) }
                items(RoomDetailTone.entries) { tone ->
                    RoomTile(
                        number = 304,
                        typeName = "Doble",
                        status = RoomStatus.DIRTY,
                        onClick = {},
                        detail = "Sale hoy · \$1.284.000",
                        detailTone = tone,
                        showsGuests = true,
                        selected = tone == RoomDetailTone.Today,
                    )
                }
            }
        }
    }

    // Redesign of 2026-12-26: the detail of a room, with its longest state and the largest amount.
    @Test
    fun detail() = checkEveryFrame("detalle de una habitación") {
        val edit: @Composable () -> Unit = { MajesticIconButton(icon = MajesticIcons.edit, contentDescription = "Editar", onClick = {}) }
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            SheetHeader(title = "Habitación 204", subtitle = "Doble · 2 personas · Piso 2", extras = SheetHeaderExtras(badge = { RoomStatusBadge(RoomStatus.OCCUPIED) }, action = edit))
            SheetHeader(
                title = "Habitación 9999",
                subtitle = "Suite presidencial con jacuzzi y vista al mar · 12 personas · Piso 99",
                extras = SheetHeaderExtras(badge = { RoomStatusBadge(RoomStatus.MAINTENANCE) }, action = edit),
            )
            SheetHeader(title = "Agregar habitación")
            FactGroup {
                FactRow(icon = MajesticIcons.person, title = "Ana María Rojas Restrepo de la Cruz", supporting = "12 adultos · 8 niños · Sale hoy, sáb 26 dic")
                FactRow(icon = MajesticIcons.error, title = "Daño urgente", supporting = "El aire acondicionado gotea sobre la cama", danger = true)
                FactRow(icon = MajesticIcons.cleaning, title = "Última limpieza: hoy, 9:10 a. m.", supporting = "Rosa Díaz") {
                    MajesticButton(text = "Marcar por limpiar", onClick = {}, style = ButtonStyle.Text)
                }
            }
            AmountDueRow(label = "Por cobrar", supporting = "Saldo \$999.999.999 + 12 pedidos \$999.999.999", amount = 1_999_999_998)
            ActionGrid(actions = listOf("Ver estadía", "Reportar daño", "Objeto olvidado").map { GridAction(it, MajesticIcons.search, onClick = {}) })
        }
    }

    // Redesign of 2026-12-26: the account of a stay, with what can be left aside, and the button below.
    @Test
    fun stayAccount() = checkEveryFrame("cuenta de la estadía") {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            DepartureTiming.entries.forEach { DepartureBadge(text = "Debía salir el mié 30 dic", timing = it) }
            AccountTable(
                lines = listOf(
                    AccountLine("Alojamiento, 30 noches", total = 999_999_990, quantity = 30, unitPrice = 33_333_333),
                    AccountLine("Hamburguesa de la casa con papas a la francesa", total = 64_000, quantity = 2, unitPrice = 32_000),
                    AccountLine("Pago por transferencia, 24 dic", total = -999_999_990),
                ),
            )
            AccountRow(label = "Impuestos incluidos", amount = 999_999_999, muted = true)
            listOf(true, false).forEach { checked ->
                AccountCheckRow(label = "Pedido del 25 dic", amount = 999_999_999, supporting = "2 Hamburguesa de la casa con papas, 12 Cerveza Club Colombia dorada", checked = checked, onCheckedChange = {}, enabled = checked)
            }
            ActionTiles(actions = listOf("Cambiar salida", "Pago parcial", "Historial").map { GridAction(it, MajesticIcons.schedule, onClick = {}) })
            BottomActionBar { MajesticButton(text = "Cobrar \$999.999.999 y hacer check-out", onClick = {}, maxLines = 2, modifier = Modifier.fillMaxWidth()) }
        }
    }

    @Test
    fun roomChoices() = checkEveryFrame("habitaciones para elegir") {
        listOf(false, true).forEach { withStatus ->
            TileGrid(items = listOf(204, 9_999), minTileWidth = RoomChoiceTileMinWidth) { number ->
                val chosen = number == 9_999
                RoomChoiceTile(
                    number = number,
                    typeName = if (chosen) "Suite presidencial con jacuzzi y vista al mar" else "Doble",
                    nightlyRate = if (chosen) 999_999_999 else 119_000,
                    selected = chosen,
                    onClick = {},
                    status = (if (chosen) RoomStatus.DIRTY else RoomStatus.AVAILABLE).takeIf { withStatus },
                )
            }
        }
        TileGrid(items = (9_990..9_999).toList(), minTileWidth = RoomChoiceTileMinWidth) { number ->
            RoomChoiceTile(number = number, typeName = "Familiar con balcón", nightlyRate = 1_284_000, selected = number == 9_991, onClick = {})
        }
        // RF-ORD-03: the room of an order, without a rate and with its guest, or an empty line without one.
        TileGrid(items = listOf(204, 9_998, 9_999), minTileWidth = RoomChoiceTileMinWidth) { number ->
            RoomChoiceTile(
                number = number,
                typeName = "Suite presidencial con jacuzzi y vista al mar",
                nightlyRate = null,
                selected = number == 9_999,
                onClick = {},
                label = when (number) {
                    204 -> ""
                    9_998 -> "Ana"
                    else -> "María Fernanda Restrepo de la Cruz Villegas"
                },
            )
        }
    }

    // RF-ORD-03: a room without a guest is as tall as one with a long one, so the rows stay even.
    @Test
    fun roomChoiceTilesWithAndWithoutAGuestAreAsTall() = runDesktopComposeUiTest(width = 1024, height = 800) {
        setContent {
            LayoutFrameBox(LayoutFrame(360.dp, 1.3f)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    val tile = Modifier.weight(1f)
                    RoomChoiceTile(204, "Doble", null, selected = false, onClick = {}, modifier = tile.testTag("empty"), label = "")
                    RoomChoiceTile(9_999, "Suite", null, selected = true, onClick = {}, modifier = tile.testTag("guest"), label = "María Fernanda Restrepo de la Cruz")
                }
            }
        }
        val empty = onNodeWithTag("empty").getBoundsInRoot().let { it.bottom - it.top }
        assertEquals(empty, onNodeWithTag("guest").getBoundsInRoot().let { it.bottom - it.top })
    }

    // RF-RES-03: in the grid of the room selector, the chosen room is as tall as the rest.
    @Test
    fun roomChoiceTilesAreAsTallChosenOrNot() = runDesktopComposeUiTest(width = 1024, height = 800) {
        setContent {
            LayoutFrameBox(LayoutFrame(360.dp, 1.3f)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    val tile = Modifier.weight(1f)
                    RoomChoiceTile(204, "Doble", 119_000, selected = false, onClick = {}, modifier = tile.testTag("free"))
                    RoomChoiceTile(9_999, "Suite presidencial con jacuzzi", 999_999_999, selected = true, onClick = {}, modifier = tile.testTag("chosen"))
                }
            }
        }
        val free = onNodeWithTag("free").getBoundsInRoot().let { it.bottom - it.top }
        assertEquals(free, onNodeWithTag("chosen").getBoundsInRoot().let { it.bottom - it.top })
    }

    // Decision 3A of 2026-12-09: in a row of the board, a free room is as tall as an occupied one
    // with its departure, and for reception, with its guest too.
    @Test
    fun roomTilesAreAsTallInEveryState() = runDesktopComposeUiTest(width = 1024, height = 800) {
        setContent {
            LayoutFrameBox(LayoutFrame(360.dp, 1.3f)) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    listOf(true, false).forEach { showsGuests ->
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            val tile = Modifier.weight(1f)
                            RoomTile(204, "Doble", RoomStatus.AVAILABLE, onClick = {}, modifier = tile.testTag("free-$showsGuests"), showsGuests = showsGuests)
                            RoomTile(
                                305,
                                "Doble",
                                RoomStatus.OCCUPIED,
                                onClick = {},
                                modifier = tile.testTag("occupied-$showsGuests"),
                                detail = "Sale el dom 22 nov",
                                guest = "Ana María Rojas".takeIf { showsGuests },
                                showsGuests = showsGuests,
                            )
                            RoomTile(101, "Doble", RoomStatus.AVAILABLE, onClick = {}, modifier = tile.testTag("inactive-$showsGuests"), inactive = true, showsGuests = showsGuests)
                        }
                    }
                }
            }
        }
        listOf(true, false).forEach { showsGuests ->
            val free = onNodeWithTag("free-$showsGuests").getBoundsInRoot().let { it.bottom - it.top }
            assertEquals(free, onNodeWithTag("occupied-$showsGuests").getBoundsInRoot().let { it.bottom - it.top }, "con huéspedes: $showsGuests")
            assertEquals(free, onNodeWithTag("inactive-$showsGuests").getBoundsInRoot().let { it.bottom - it.top }, "con huéspedes: $showsGuests")
        }
    }

    @Test
    fun tasks() = checkEveryFrame("filas de tarea") {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TaskPriority.entries.forEach { TaskPriorityBadge(it) }
                TaskState.entries.forEach { TaskStateBadge(it) }
                TaskLateBadge()
                TaskArrivalBadge()
            }
            ListGroup {
                TaskRow(
                    title = "9999 · Aire acondicionado",
                    supporting = "Urgente · Atrasada · Bloqueo pendiente · Pendiente de enviar · Hace 2 h 45 min",
                    icon = MajesticIcons.maintenance,
                    state = TaskState.PENDING,
                    tone = TaskRowTone.Urgent,
                    action = TaskRowAction(text = "Tomar tarea", onClick = {}),
                    onClick = {},
                )
                ListDivider()
                TaskRow(
                    title = "1204 · Limpieza de salida",
                    supporting = "Llega hoy · Hace 1 h",
                    icon = MajesticIcons.cleaning,
                    state = TaskState.PENDING,
                    tone = TaskRowTone.Warning,
                    action = TaskRowAction(text = "Asignar", onClick = {}, enabled = false),
                    onClick = {},
                )
                ListDivider()
                TaskRow(
                    title = "204 · Mobiliario",
                    supporting = "Hace un momento",
                    icon = MajesticIcons.maintenance,
                    state = TaskState.PENDING,
                    action = TaskRowAction(text = "Asignar", onClick = {}),
                    selected = true,
                    onClick = {},
                )
                ListDivider()
                TaskRow(
                    title = "Habitación desconocida · Limpieza profunda",
                    supporting = "Proveedor: Refrigeración y Plomería Andina de Colombia · Hace 3 h",
                    icon = MajesticIcons.cleaning,
                    state = TaskState.IN_PROGRESS,
                    onClick = {},
                )
            }
        }
    }

    @Test
    fun monthSwitcher() = checkEveryFrame("selector de mes") {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            MonthSwitcher(month = ReportMonth(2026, 9), canGoForward = true, onPrevious = {}, onNext = {})
            MonthSwitcher(month = ReportMonth(2026, 12), canGoForward = false, onPrevious = {}, onNext = {}, note = "Actualizando el reporte del mes con los datos más recientes del servidor")
            MonthSwitcher(month = null, canGoForward = false, onPrevious = {}, onNext = {})
        }
    }

    @Test
    fun lostItemBadges() = checkEveryFrame("objetos olvidados") {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            LostItemStateBadge(LostItemState.STORED)
            LostItemStateBadge(LostItemState.STORED, dueToDiscard = true)
            LostItemStateBadge(LostItemState.RETURNED)
            LostItemStateBadge(LostItemState.DISCARDED)
        }
    }

    @Test
    fun photos() = checkEveryFrame("fotos") {
        val wide = remember { sampleJpeg() }
        val tall = remember { sampleJpeg(width = 900, height = 1_600) }
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            PhotoThumbnail(jpeg = wide, contentDescription = "Foto del daño", onClick = {})
            PhotoThumbnail(jpeg = tall, contentDescription = "Foto del daño", onClick = {})
            PhotoThumbnail(jpeg = byteArrayOf(1, 2, 3), contentDescription = "Foto dañada", onClick = {})
        }
    }

    @Test
    fun productGrid() = checkEveryFrame("productos") {
        LazyVerticalGrid(columns = GridCells.Adaptive(ProductTileMinWidth), modifier = Modifier.height(560.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            val products = listOf(
                Triple("Cerveza Club Colombia", 7_000L, 2),
                Triple("Limonada de coco", 9_500L, 0),
                Triple("Hamburguesa de la casa con papas a la francesa y ensalada", 32_000L, 1),
                Triple("Agua", 5_000L, 99),
                Triple("Botella de vino reserva especial", 1_250_000L, 0),
            )
            items(products) { (name, price, quantity) ->
                ProductTile(name = name, price = price, quantity = quantity, onAdd = {}, onIncrease = {}, onDecrease = {}, onRemove = {})
            }
            // RF-INV-08: what is left, also with five digits and sold out, in and out of the order.
            item { ProductTile(name = "Cerveza Club Colombia", price = 7_000, quantity = 3, onAdd = {}, onIncrease = {}, onDecrease = {}, onRemove = {}, stockNote = "Quedan 12.345") }
            item { ProductTile(name = "Gaseosa de naranja en botella de vidrio retornable", price = 4_500, quantity = 0, onAdd = {}, onIncrease = {}, onDecrease = {}, onRemove = {}, stockNote = "Sin existencias", stockLevel = StockLevel.Out) }
        }
    }

    @Test
    fun stockBadges() = checkEveryFrame("existencias") {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // Decision 7A of 2026-12-11: the counters of the rows of "Más".
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CountBadge(count = 1)
                CountBadge(count = 42)
                CountBadge(count = 12_345)
                CountBadge(count = 3, urgent = true)
            }
            StockBadge(text = "12.345 und.", level = StockLevel.Normal)
            StockBadge(text = "8 und.", level = StockLevel.Low)
            StockBadge(text = "-12.345 und.", level = StockLevel.Out)
            ListGroup {
                ListRow(
                    title = "Gaseosa de naranja en botella de vidrio retornable",
                    subtitle = "Inactivo · Impuesto nacional al consumo de restaurantes (8 %)",
                    trailing = {
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            AmountText(amount = 1_250_000)
                            StockBadge(text = "-12.345 und.", level = StockLevel.Out)
                        }
                    },
                )
            }
        }
    }

    @Test
    fun data() = checkEveryFrame("datos") {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            StatTileRow(
                tiles = listOf(
                    StatTileData("Total recibido", "$18.430.500", "1.284 pagos · ventas sin impuestos $15.214.000 · impuestos $2.124.500", StatEmphasis.Brand),
                    StatTileData("Propinas", "$1.092.000", "Aparte de las ventas"),
                    StatTileData("Por cobrar ahora", "$412.000", "9 pedidos abiertos"),
                ),
            )
            ListGroup {
                ListRow(title = "Ana María Rojas Villamizar de la Torre", subtitle = "Administración · Administrador", leading = { Avatar(initials = "AR") }, trailing = { AmountText(amount = 1_284_000) }, onClick = {})
                ListDivider()
                ListRow(title = "Cerveza Club Colombia", subtitle = "Bebidas · Impuesto al consumo 8 %", leading = { Avatar(icon = MajesticIcons.category) }, trailing = { AmountText(amount = 7_000) })
            }
            BrandFigureCard(
                figure = StatTileData("Cobrado hoy", "$118.430.500", "1.284 pagos, propinas incluidas", StatEmphasis.Brand),
                secondaryLabel = "Por cobrar ahora · 1.284 pedidos",
                secondaryAmount = 11_284_000,
                onClick = {},
            )
            ListGroup {
                AttentionRow(
                    tone = AttentionTone.Urgent,
                    icon = MajesticIcons.error,
                    title = "Habitación 1204 · Aire acondicionado",
                    subtitle = "Urgente · El aire gotea sobre la cama y hace un ruido muy fuerte de noche · Hace 12 min",
                    actionText = "Asignar",
                    onAction = {},
                )
                ListDivider()
                AttentionRow(tone = AttentionTone.Pending, icon = MajesticIcons.inventory, title = "1.284 productos con stock bajo", actionText = "Ver productos", onAction = {})
            }
            AmountRow(label = "Total a recibir", amount = 1_250_600, emphasized = true)
            AmountRow(label = "Propina", amount = 4_600)
        }
    }

    @Test
    fun notices() = checkEveryFrame("avisos") {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            UrgentStrip(text = "Urgente · Habitación desconocida con un nombre muy largo", onClick = {})
            Banner(tone = BannerTone.Warning, title = "1 pedido pendiente de enviar", message = "Se enviará solo cuando vuelva la conexión.", icon = MajesticIcons.cloudUpload)
            Banner(tone = BannerTone.Danger, title = "No se pudo cargar el balance", message = "Revisa la conexión e inténtalo de nuevo.", actionText = "Reintentar", onAction = {})
            Banner(tone = BannerTone.Info, message = "Cada día va de las 6:00 a. m. a las 5:59 a. m., para no partir el turno de la noche.")
            EmptyState(icon = MajesticIcons.receipt, title = "No hay pedidos en curso", message = "Los pedidos que tomes aparecen aquí y en los demás dispositivos al instante.", actionText = "Nuevo pedido", actionIcon = MajesticIcons.add, onAction = {})
        }
    }

    @Test
    fun navigation() = checkEveryFrame("navegación") {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            MajesticTopBar(title = "Habitación 1204 · pedido de la cama extra", onBack = {}, actions = { MajesticIconButton(icon = MajesticIcons.moreOptions, contentDescription = "Más opciones", onClick = {}) })
            MajesticTopBar(title = "Hoy, mié 30 sep", subtitle = "12 asuntos por atender en el hotel y sus alrededores", onBack = {})
            MajesticNavigationBar(
                destinations = listOf(
                    NavigationDestination("orders", "Pedidos", MajesticIcons.receipt, MajesticIcons.receiptFilled, badgeCount = 3, badgeUrgent = true),
                    NavigationDestination("cash", "Caja", MajesticIcons.payments, MajesticIcons.paymentsFilled),
                    NavigationDestination("rooms", "Habitaciones", MajesticIcons.room, MajesticIcons.roomFilled),
                    NavigationDestination("more", "Más", MajesticIcons.menu, MajesticIcons.menu),
                ),
                selected = "cash",
                onSelect = {},
            )
            // Decision 2A of M11: the bar of reception, the longest one, with four sections and "Más".
            MajesticNavigationBar(
                destinations = listOf(
                    NavigationDestination("rooms", "Habitaciones", MajesticIcons.room, MajesticIcons.roomFilled),
                    NavigationDestination("reservations", "Reservas", MajesticIcons.reservation, MajesticIcons.reservationFilled),
                    NavigationDestination("orders", "Pedidos", MajesticIcons.receipt, MajesticIcons.receiptFilled, badgeCount = 12),
                    NavigationDestination("attendance", "Asistencia", MajesticIcons.attendance, MajesticIcons.attendanceFilled),
                    NavigationDestination("more", "Más", MajesticIcons.menu, MajesticIcons.menu),
                ),
                selected = "reservations",
                onSelect = {},
            )
            MajesticTabs(tabs = listOf("Por día", "Por método", "Por empleado", "Por producto"), selectedIndex = 0, onSelect = {})
        }
    }

    @Test
    fun sideNavigation() = checkEveryFrame("navegación lateral") {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            val sections = listOf(
                NavigationSection(
                    "Operación",
                    listOf(
                        NavigationDestination("orders", "Pedidos", MajesticIcons.receipt, MajesticIcons.receiptFilled, badgeCount = 2),
                        NavigationDestination("rooms", "Habitaciones", MajesticIcons.room, MajesticIcons.roomFilled),
                    ),
                ),
                NavigationSection(
                    "Administración",
                    listOf(
                        NavigationDestination("cash", "Caja y balance", MajesticIcons.payments, MajesticIcons.paymentsFilled),
                        NavigationDestination("inventory", "Inventario", MajesticIcons.inventory, MajesticIcons.inventoryFilled),
                        NavigationDestination("employees", "Empleados", MajesticIcons.employees, MajesticIcons.employeesFilled),
                        NavigationDestination("settings", "Configuración", MajesticIcons.settings, MajesticIcons.settingsFilled),
                    ),
                ),
            )
            SideNavigation(sections = sections, selected = "orders", onSelect = {}, employeeName = "Laura Méndez Restrepo de la Cruz", employeeArea = "Administración", onLogOut = {}, modifier = Modifier.height(420.dp), version = "Versión 10.99.999 · pruebas")
            SideNavigation(sections = sections, selected = "cash", onSelect = {}, employeeName = "Laura Méndez", employeeArea = "Administración", onLogOut = {}, modifier = Modifier.height(420.dp), compact = true, version = "10.99.999 · pruebas")
        }
    }

    // Decision of 2026-12-27: the footer of a sheet or a dialog stays in sight under a list of any length.
    @Test
    fun theFooterOfATaskStaysInSight() = listOf(320 to false, 360 to false, 720 to true).forEach { (width, asDialog) ->
        runDesktopComposeUiTest(width = width, height = 640) {
            setContent {
                MajesticTheme {
                    TaskSheet(
                        title = "Cambiar habitación",
                        onDismiss = {},
                        asDialog = asDialog,
                        footer = { MajesticButton(text = "Confirmar", onClick = {}) },
                    ) {
                        repeat(60) { index -> ListRow(title = "Habitación ${101 + index}") }
                    }
                }
            }
            waitForIdle()

            onNodeWithText("Habitación 101").assertIsDisplayed()
            onNodeWithText("Habitación 160").assertIsNotDisplayed()
            onNodeWithText("Confirmar").assertIsDisplayed()
        }
    }

    @Test
    fun blocks() = checkEveryFrame("bloques") {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            HotelBrandHeader()
            SectionCard(
                title = "Inicio del día operativo de la recepción y del restaurante",
                help = "Las ventas de la madrugada cuentan para el día anterior hasta esta hora.",
            ) {
                FieldLabel(text = "Método de pago con el que el huésped canceló la cuenta")
                MajesticSwitchRow(title = "Activo", help = "Un producto inactivo no aparece al crear pedidos, pero se conserva.", checked = true, onCheckedChange = {})
                MajesticSwitchRow(title = "No puedes cambiar tu propio acceso de administrador", checked = false, onCheckedChange = {}, enabled = false)
                MajesticCheckRow(title = "Retirar ropa de cama, toallas, tapetes de baño y cortinas de la ducha para lavar", help = "Obligatorio", checked = true, onCheckedChange = {})
                MajesticCheckRow(title = "Revisar el minibar", checked = false, onCheckedChange = {}, enabled = false)
            }
            SearchTopBar(
                query = "Habitación 1204 de Ana María",
                onQueryChange = {},
                placeholder = "Número de destino o mesero",
                closeDescription = "Cerrar la búsqueda",
                onClose = {},
            )
            MajesticTopBar(title = "Habitación 1204 · pedido de la cama extra") {
                MajesticOverflowMenu(actions = listOf(MenuAction(text = "Cancelar pedido", icon = MajesticIcons.block, onClick = {}, destructive = true)))
            }
            Box(modifier = Modifier.height(96.dp)) { MajesticLoading() }
            MajesticProgressBar()
        }
    }
}

/** A photo for the layout tests: wide like a phone camera, with a gradient to see where it is cut. */
internal fun sampleJpeg(width: Int = 1_600, height: Int = 1_200): ByteArray {
    val image = java.awt.image.BufferedImage(width, height, java.awt.image.BufferedImage.TYPE_INT_RGB)
    for (y in 0 until height step 4) for (x in 0 until width step 4) {
        val rgb = ((x * 255 / width) shl 16) or ((y * 255 / height) shl 8) or 120
        for (dy in 0 until 4) for (dx in 0 until 4) if (x + dx < width && y + dy < height) image.setRGB(x + dx, y + dy, rgb)
    }
    return java.io.ByteArrayOutputStream().also { javax.imageio.ImageIO.write(image, "jpg", it) }.toByteArray()
}
