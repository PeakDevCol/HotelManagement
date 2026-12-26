package com.peakdevcol.project.hotelmanagement.ui

import androidx.compose.ui.test.DesktopComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.runDesktopComposeUiTest
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.peakdevcol.project.hotelmanagement.domain.model.User
import com.peakdevcol.project.hotelmanagement.domain.model.UserArea
import com.peakdevcol.project.hotelmanagement.domain.model.UserType
import com.peakdevcol.project.hotelmanagement.domain.model.navigationFor
import com.peakdevcol.project.hotelmanagement.ui.main.CashClosingRoute
import com.peakdevcol.project.hotelmanagement.ui.main.HomeRoute
import com.peakdevcol.project.hotelmanagement.ui.main.TasksRoute
import com.peakdevcol.project.hotelmanagement.ui.main.openSection
import kotlin.test.Test
import kotlin.test.assertTrue

/** RF-EMP-08: what "Por atender" opens from "Inicio" is left by touching "Inicio" again. */
@OptIn(ExperimentalTestApi::class)
class SectionNavigationTest {
    private val navigation = navigationFor(User("admin", "Laura Méndez", "laura@hotel.com", UserType.ADMIN, UserArea.MANAGEMENT, active = true))

    @Test
    fun inicioLeavesTheCashClosingOpenedFromIt() = runDesktopComposeUiTest {
        val controller = navigationHost()
        repeat(2) {
            runOnIdle { controller.openSection(CashClosingRoute, navigation, restoreState = false) }
            runOnIdle { assertTrue(controller.currentDestination!!.hasRoute(CashClosingRoute::class)) }

            runOnIdle { controller.openSection(HomeRoute, navigation) }
            runOnIdle { assertTrue(controller.currentDestination!!.hasRoute(HomeRoute::class)) }

            runOnIdle { controller.openSection(TasksRoute, navigation) }
            runOnIdle { controller.openSection(HomeRoute, navigation) }
            runOnIdle { assertTrue(controller.currentDestination!!.hasRoute(HomeRoute::class)) }
        }
    }

    @Test
    fun goingBackFromTheCashClosingReturnsToInicio() = runDesktopComposeUiTest {
        val controller = navigationHost()
        runOnIdle { controller.openSection(CashClosingRoute, navigation, restoreState = false) }

        runOnIdle { assertTrue(controller.popBackStack()) }

        runOnIdle { assertTrue(controller.currentDestination!!.hasRoute(HomeRoute::class)) }
    }

    private fun DesktopComposeUiTest.navigationHost(): NavHostController {
        lateinit var controller: NavHostController
        setContent {
            controller = rememberNavController()
            NavHost(navController = controller, startDestination = HomeRoute) {
                composable<HomeRoute> {}
                composable<CashClosingRoute> {}
                composable<TasksRoute> {}
            }
        }
        waitForIdle()
        return controller
    }
}
