package com.peakdevcol.project.hotelmanagement.data

import com.peakdevcol.project.hotelmanagement.data.firebase.convertInBackground
import com.peakdevcol.project.hotelmanagement.data.firebase.mapInBackground
import kotlin.coroutines.ContinuationInterceptor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest

class BackgroundConversionTest {

    private suspend fun dispatcher() = currentCoroutineContext()[ContinuationInterceptor]

    @Test
    fun theDocumentsOfAListenerAreConvertedAwayFromWhoCollectsThem() = runTest {
        val converting = flowOf("document").mapInBackground { dispatcher() }.first()

        assertEquals<Any?>(Dispatchers.Default, converting)
        assertNotEquals<Any?>(converting, dispatcher())
    }

    @Test
    fun aListReadOnceIsConvertedAwayFromWhoAsksForIt() = runTest {
        assertEquals<Any?>(Dispatchers.Default, convertInBackground { dispatcher() })
    }

    @Test
    fun theChangesKeepTheirOrder() = runTest {
        val changes = (1..500).toList()

        assertEquals(changes, flowOf(*changes.toTypedArray()).mapInBackground { it }.toList())
    }

    @Test
    fun aFailedReadingStillReachesTheScreen() = runTest {
        val failing = flow<String> { throw IllegalStateException("denied") }

        assertFailsWith<IllegalStateException> { failing.mapInBackground { it }.first() }
    }
}
