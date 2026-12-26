package com.peakdevcol.project.hotelmanagement.fakes

import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveRoomActivityUseCase

/** What happens in the rooms, without tasks nor orders unless they are given. */
fun roomActivity(
    reservations: FakeReservationRepository = FakeReservationRepository(),
    tasks: FakeRoomTaskRepository = FakeRoomTaskRepository(),
    orders: FakeOrderRepository = FakeOrderRepository(),
) = ObserveRoomActivityUseCase(reservations, reservations, tasks, orders)
