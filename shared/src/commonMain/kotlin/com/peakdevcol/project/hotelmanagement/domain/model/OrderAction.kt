package com.peakdevcol.project.hotelmanagement.domain.model

/** What can be done to an order after it is created (PRD, section 6.3). */
enum class OrderAction {
    CLOSE,
    REOPEN,
    PAY,
    CANCEL,
}

/** The state the order moves to, or null when the action is not allowed from this state. */
fun OrderState.after(action: OrderAction): OrderState? = when (this) {
    OrderState.IN_PROGRESS -> when (action) {
        OrderAction.CLOSE -> OrderState.CLOSED
        OrderAction.CANCEL -> OrderState.CANCELLED
        OrderAction.REOPEN, OrderAction.PAY -> null
    }
    OrderState.CLOSED -> when (action) {
        OrderAction.REOPEN -> OrderState.IN_PROGRESS
        OrderAction.PAY -> OrderState.PAID
        OrderAction.CANCEL -> OrderState.CANCELLED
        OrderAction.CLOSE -> null
    }
    OrderState.PAID, OrderState.CANCELLED -> null
}

/** P20: only an administrator cancels an order. Everything else is open to any employee. */
fun OrderAction.isAllowedFor(userType: UserType): Boolean =
    this != OrderAction.CANCEL || userType == UserType.ADMIN

/**
 * The actions an employee of this role can take on an order in this state, in the order they are
 * offered. Charging is also offered in progress: it closes the order and then charges it (RF-CUR-05).
 */
fun OrderState.actionsFor(userType: UserType): List<OrderAction> =
    OrderAction.entries.filter { action -> isOffered(action) && action.isAllowedFor(userType) }

private fun OrderState.isOffered(action: OrderAction): Boolean =
    after(action) != null || (this == OrderState.IN_PROGRESS && action == OrderAction.PAY)

enum class PaymentMethod {
    CASH,
    TRANSFER,
}

/** A change of state with the data it must leave on the order. */
sealed interface OrderStateChange {
    val action: OrderAction
    val employeeId: String

    data class Close(override val employeeId: String) : OrderStateChange {
        override val action = OrderAction.CLOSE
    }

    data class Reopen(override val employeeId: String) : OrderStateChange {
        override val action = OrderAction.REOPEN
    }

    /**
     * P15: the tip is optional and is kept apart from the amount of the order. With [expectedAmount],
     * the order is only paid if it still costs what the employee saw.
     */
    data class Pay(
        override val employeeId: String,
        val method: PaymentMethod,
        val tipAmount: Long,
        val expectedAmount: Long? = null,
    ) : OrderStateChange {
        override val action = OrderAction.PAY
    }

    data class Cancel(override val employeeId: String, val reason: String) : OrderStateChange {
        override val action = OrderAction.CANCEL
    }
}

/** Why an action on an order was not done. */
sealed class OrderActionError(message: String) : Exception(message) {
    data object NoSession : OrderActionError("There is no logged-in employee")
    data object NotAllowed : OrderActionError("The employee cannot do this action")
    data object MissingReason : OrderActionError("Cancelling needs a reason")
    data object InvalidTip : OrderActionError("The tip cannot be negative")
    data object NotFound : OrderActionError("The order does not exist")

    /** A product cannot be removed when it is the only one left: the order would be empty. */
    data object LastProduct : OrderActionError("An order needs at least one product")
    data object NoProducts : OrderActionError("There are no products to add")

    /** RF-CUR-08: another device changed the order first. */
    data class StateChanged(val currentState: OrderState) : OrderActionError("The order is now $currentState")

    /** RF-EST-07: the order no longer costs what the employee saw when charging it. */
    data object AmountChanged : OrderActionError("The amount of the order changed")

    /** RF-CUR-12: changes of state need the server. */
    data object NoConnection : OrderActionError("The server could not be reached")
    data object Unknown : OrderActionError("Unknown error")
}
