package com.peakdevcol.project.hotelmanagement.ui

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest

/** ViewModels run on Dispatchers.Main, which tests have to replace. */
@OptIn(ExperimentalCoroutinesApi::class)
abstract class MainDispatcherTest {
    private lateinit var shownScreens: CoroutineScope

    @BeforeTest
    fun setMainDispatcher() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        shownScreens = CoroutineScope(Dispatchers.Main + Job())
    }

    @AfterTest
    fun resetMainDispatcher() {
        shownScreens.cancel()
        Dispatchers.resetMain()
    }

    /** Decision 5A of the reads plan: a ViewModel listens only while a screen collects its state, as this does. */
    protected fun <T> StateFlow<T>.shown() {
        shownScreens.launch { collect { } }
    }
}
