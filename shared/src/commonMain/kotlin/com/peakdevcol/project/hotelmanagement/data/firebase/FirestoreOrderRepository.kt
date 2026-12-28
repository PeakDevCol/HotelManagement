package com.peakdevcol.project.hotelmanagement.data.firebase

import com.peakdevcol.project.hotelmanagement.data.firebase.dto.InventoryProductDto
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.ProductStockFields
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.OrderDto
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.code
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.OrderEventDto
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.orderPaymentId
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.productsEventDto
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.saleMovementId
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toDto
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toEvent
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toEventDto
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toFirestoreMap
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toMovementDto
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toOrder
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toPaymentDto
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toProduct
import com.peakdevcol.project.hotelmanagement.domain.model.Order
import com.peakdevcol.project.hotelmanagement.domain.model.OrderActionError
import com.peakdevcol.project.hotelmanagement.domain.model.OrderDelivery
import com.peakdevcol.project.hotelmanagement.domain.model.OrderEvent
import com.peakdevcol.project.hotelmanagement.domain.model.OrderEventType
import com.peakdevcol.project.hotelmanagement.domain.model.OrderState
import com.peakdevcol.project.hotelmanagement.domain.model.OrderStateChange
import com.peakdevcol.project.hotelmanagement.domain.model.Product
import com.peakdevcol.project.hotelmanagement.domain.model.StockSale
import com.peakdevcol.project.hotelmanagement.domain.model.after
import com.peakdevcol.project.hotelmanagement.domain.model.stockSalesOf
import com.peakdevcol.project.hotelmanagement.domain.model.taxAmount
import com.peakdevcol.project.hotelmanagement.domain.model.totalAmount
import com.peakdevcol.project.hotelmanagement.domain.repository.OrderRepository
import dev.gitlive.firebase.firestore.Direction
import dev.gitlive.firebase.firestore.DocumentSnapshot
import dev.gitlive.firebase.firestore.FieldValue
import dev.gitlive.firebase.firestore.FirebaseFirestore
import dev.gitlive.firebase.firestore.FirebaseFirestoreException
import dev.gitlive.firebase.firestore.FirestoreExceptionCode
import dev.gitlive.firebase.firestore.ServerTimestampBehavior
import dev.gitlive.firebase.firestore.Transaction
import dev.gitlive.firebase.firestore.code
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

internal class FirestoreOrderRepository(
    private val firestore: Lazy<FirebaseFirestore>,
    private val serverWait: Duration = 3.seconds,
    private val transactionWait: Duration = 15.seconds,
) : OrderRepository {

    // RF-ORD-06: Firestore saves the order on the device at once and only then talks to the
    // server. Without connection that answer never comes, so the wait is short: the write
    // stays queued, survives closing the app and is sent when the connection comes back.
    override suspend fun saveOrder(order: Order): Result<OrderDelivery> = try {
        val confirmed = withTimeoutOrNull(serverWait) {
            firestore.value
                .collection(FirestorePaths.ORDERS)
                .document(order.id)
                .set(order.toDto())
        }
        Result.success(if (confirmed == null) OrderDelivery.PENDING else OrderDelivery.SENT)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    // An order waits to be sent only while it is new, so the listener covers just the
    // employee's own orders in progress (RNF-12).
    override fun observePendingOrderCount(employeeId: String): Flow<Int> =
        firestore.value
            .collection(FirestorePaths.ORDERS)
            .where { "idEmployee" equalTo employeeId }
            .where { "state" equalTo OrderState.IN_PROGRESS.code() }
            .snapshots(includeMetadataChanges = true)
            .mapInBackground { orders -> orders.documents.count { it.metadata.hasPendingWrites } }
            .distinctUntilChanged()

    // RNF-12: only what is open is listened to. Paid and cancelled orders leave the query by themselves.
    override fun observeOpenOrders(): Flow<List<Order>> =
        firestore.value
            .collection(FirestorePaths.ORDERS)
            .where { "state" inArray OPEN_STATES }
            .snapshots(includeMetadataChanges = true)
            .mapInBackground { orders -> orders.documents.mapNotNull { it.toOrder() } }

    override fun observeOrder(orderId: String): Flow<Order?> =
        firestore.value
            .collection(FirestorePaths.ORDERS)
            .document(orderId)
            .snapshots(includeMetadataChanges = true)
            .mapInBackground { snapshot -> if (snapshot.exists) snapshot.toOrder() else null }

    override fun observeOrderEvents(orderId: String): Flow<List<OrderEvent>> =
        orderDocument(orderId)
            .collection(FirestorePaths.ORDER_EVENTS)
            .orderBy("at", Direction.ASCENDING)
            .snapshots
            .mapInBackground { events ->
                events.documents.mapNotNull { it.data<OrderEventDto>(ServerTimestampBehavior.ESTIMATE).toEvent() }
            }

    // A transaction reads the order from the server, so two devices cannot both change it from the
    // same state (RF-CUR-08). It cannot run without connection (RF-CUR-12).
    override suspend fun changeState(orderId: String, change: OrderStateChange): Result<Unit> = try {
        withTimeoutOrNull(transactionWait) { runStateChange(orderId, change) }
            ?: Result.failure(OrderActionError.NoConnection)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e.toOrderActionError())
    }

    // V9: when another device changed the same documents first, Firestore answers with a denial of
    // the rules, which already see the new state or stock, instead of letting the transaction retry.
    // Running it once more reads them as they are now: the order has moved on, or the stock is new.
    private suspend fun runStateChange(orderId: String, change: OrderStateChange): Result<Unit> = try {
        firestore.value.runTransaction { changeStateIn(this, orderId, change) }
    } catch (e: FirebaseFirestoreException) {
        if (e.code != FirestoreExceptionCode.PERMISSION_DENIED) throw e
        firestore.value.runTransaction { changeStateIn(this, orderId, change) }
    }

    private suspend fun changeStateIn(transaction: Transaction, orderId: String, change: OrderStateChange): Result<Unit> {
        val orderReference = orderDocument(orderId)
        val snapshot = transaction.get(orderReference)
        if (!snapshot.exists) return Result.failure(OrderActionError.NotFound)
        val orderDto = snapshot.data<OrderDto>(ServerTimestampBehavior.ESTIMATE)
        val order = orderDto.toOrder(isPendingToSend = false) ?: return Result.failure(OrderActionError.NotFound)
        val newState = order.state.after(change.action)
            ?: return Result.failure(OrderActionError.StateChanged(order.state))
        if (change is OrderStateChange.Pay && change.expectedAmount != null && change.expectedAmount != order.totalAmount) {
            return Result.failure(OrderActionError.AmountChanged)
        }
        // Firestore needs every read of a transaction before its first write.
        val stockSales = if (change is OrderStateChange.Pay) stockSalesIn(transaction, order) else emptyList()

        transaction.update(orderReference, *change.orderFields(newState, order))
        transaction.set(orderReference.collection(FirestorePaths.ORDER_EVENTS).document, change.toEventDto())
        if (change is OrderStateChange.Pay) {
            val paymentReference = firestore.value.collection(FirestorePaths.PAYMENTS).document(orderPaymentId(orderId))
            transaction.set(paymentReference, change.toPaymentDto(orderId, orderDto, orderAmount = order.totalAmount))
            stockSales.forEach { sale -> writeSale(transaction, orderId, sale, change.employeeId) }
        }
        return Result.success(Unit)
    }

    // RF-INV-08: whether a product keeps a stock, and how much, is read from the server when the order is paid.
    private suspend fun stockSalesIn(transaction: Transaction, order: Order): List<StockSale> {
        val products = order.products.map { it.id }.distinct().mapNotNull { productId ->
            val snapshot = transaction.get(productDocument(productId))
            if (snapshot.exists) snapshot.data<InventoryProductDto>().toProduct(productId) else null
        }
        return stockSalesOf(order.products, products)
    }

    // The stock is written as the exact value, never incremented: the SDK sends increments as
    // decimals, which the rules reject (V6). The rules match the change with its movement.
    private fun writeSale(transaction: Transaction, orderId: String, sale: StockSale, employeeId: String) {
        val movementId = saleMovementId(orderId, sale.productId)
        transaction.update(productDocument(sale.productId), ProductStockFields.STOCK to sale.stockAfter, ProductStockFields.LAST_MOVEMENT to movementId)
        transaction.set(
            firestore.value.collection(FirestorePaths.STOCK_MOVEMENTS).document(movementId),
            sale.toMovementDto(orderId, employeeId),
        )
    }

    private fun OrderStateChange.orderFields(newState: OrderState, order: Order): Array<Pair<String, Any?>> {
        val state = "state" to newState.code()
        return when (this) {
            // Lines added from several devices do not update the stored total or its tax (V6), so
            // closing the bill is where they are settled: the products cannot change after this.
            is OrderStateChange.Close -> arrayOf(
                state,
                "closedAt" to FieldValue.serverTimestamp,
                "closedBy" to employeeId,
                TOTAL_FIELD to order.totalAmount,
                TAX_FIELD to order.taxAmount,
            )
            is OrderStateChange.Reopen -> arrayOf(state)
            is OrderStateChange.Pay -> arrayOf(
                state,
                "paidAt" to FieldValue.serverTimestamp,
                "paidBy" to employeeId,
                "paymentMethod" to method.code(),
                "tipAmount" to tipAmount,
            )
            is OrderStateChange.Cancel -> arrayOf(
                state,
                "cancelReason" to reason,
                "cancelledAt" to FieldValue.serverTimestamp,
                "cancelledBy" to employeeId,
            )
        }
    }

    // RF-CUR-13 (V6): arrayUnion adds the lines to whatever the server has, so two devices never
    // replace each other's lines, also without connection. The total is not incremented here:
    // the SDK sends increments as decimals, which the rules reject, and the lines already say it.
    override suspend fun addProducts(orderId: String, lines: List<Product>, employeeId: String): Result<OrderDelivery> = try {
        val orderReference = orderDocument(orderId)
        val batch = firestore.value.batch()
        batch.update(orderReference, PRODUCTS_FIELD to FieldValue.arrayUnion(*lines.map { it.toFirestoreMap() }.toTypedArray()))
        batch.set(
            orderReference.collection(FirestorePaths.ORDER_EVENTS).document,
            productsEventDto(OrderEventType.PRODUCTS_ADDED, employeeId, lines),
        )
        val confirmed = withTimeoutOrNull(serverWait) { batch.commit() }
        Result.success(if (confirmed == null) OrderDelivery.PENDING else OrderDelivery.SENT)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e.toOrderActionError())
    }

    override suspend fun removeProduct(orderId: String, lineId: String, employeeId: String): Result<Unit> = try {
        withTimeoutOrNull(transactionWait) {
            firestore.value.runTransaction { removeProductIn(this, orderId, lineId, employeeId) }
        } ?: Result.failure(OrderActionError.NoConnection)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e.toOrderActionError())
    }

    private suspend fun removeProductIn(transaction: Transaction, orderId: String, lineId: String, employeeId: String): Result<Unit> {
        val orderReference = orderDocument(orderId)
        val snapshot = transaction.get(orderReference)
        if (!snapshot.exists) return Result.failure(OrderActionError.NotFound)
        val order = snapshot.data<OrderDto>(ServerTimestampBehavior.ESTIMATE).toOrder(isPendingToSend = false)
            ?: return Result.failure(OrderActionError.NotFound)
        if (order.state != OrderState.IN_PROGRESS) return Result.failure(OrderActionError.StateChanged(order.state))

        val (removed, remaining) = order.products.partition { it.lineId == lineId }
        if (removed.isEmpty()) return Result.success(Unit)
        if (remaining.isEmpty()) return Result.failure(OrderActionError.LastProduct)

        transaction.update(
            orderReference,
            PRODUCTS_FIELD to remaining.map { it.toFirestoreMap() },
            TOTAL_FIELD to remaining.totalAmount(),
            TAX_FIELD to remaining.taxAmount(),
        )
        transaction.set(
            orderReference.collection(FirestorePaths.ORDER_EVENTS).document,
            productsEventDto(OrderEventType.PRODUCTS_REMOVED, employeeId, removed),
        )
        return Result.success(Unit)
    }

    private fun Exception.toOrderActionError(): OrderActionError = when ((this as? FirebaseFirestoreException)?.code) {
        FirestoreExceptionCode.UNAVAILABLE, FirestoreExceptionCode.DEADLINE_EXCEEDED -> OrderActionError.NoConnection
        FirestoreExceptionCode.PERMISSION_DENIED -> OrderActionError.NotAllowed
        FirestoreExceptionCode.NOT_FOUND -> OrderActionError.NotFound
        else -> OrderActionError.Unknown
    }

    private fun orderDocument(orderId: String) =
        firestore.value.collection(FirestorePaths.ORDERS).document(orderId)

    private fun productDocument(productId: String) =
        firestore.value.collection(FirestorePaths.PRODUCTS).document(productId)

    // An order saved offline has no server date yet: the estimate of the device keeps it readable.
    private fun DocumentSnapshot.toOrder(): Order? =
        data<OrderDto>(ServerTimestampBehavior.ESTIMATE).toOrder(
            isPendingToSend = metadata.hasPendingWrites,
            isUpToDate = !metadata.isFromCache,
        )

    private companion object {
        val OPEN_STATES = listOf(OrderState.IN_PROGRESS.code(), OrderState.CLOSED.code())
        const val PRODUCTS_FIELD = "products"
        const val TOTAL_FIELD = "totalPayAmount"
        const val TAX_FIELD = "taxAmount"
    }
}
