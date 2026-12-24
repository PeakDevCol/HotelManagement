package com.peakdevcol.project.hotelmanagement.di

import com.peakdevcol.project.hotelmanagement.AppConfig
import com.peakdevcol.project.hotelmanagement.domain.model.AppEnvironment
import com.peakdevcol.project.hotelmanagement.ui.settings.SettingsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.koin.core.Koin
import org.koin.core.annotation.KoinInternalApi
import org.koin.core.definition.BeanDefinition
import org.koin.core.parameter.parametersOf
import org.koin.dsl.koinApplication
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Koin resolves its definitions when a screen opens, so a missing one compiles and only fails
 * in front of the user. `viewModelOf` and `factoryOf` also ask Koin for the parameters with a default
 * value, such as a clock.
 */
@OptIn(ExperimentalCoroutinesApi::class, KoinInternalApi::class)
class KoinModulesTest {
    private val localDataDirectory = Files.createTempDirectory("koin-modules").toFile()

    // The dispatcher never advances, so the ViewModels are built without reaching Firebase.
    @BeforeTest
    fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
        localDataDirectory.deleteRecursively()
    }

    @Test
    fun everyDefinitionCanBeCreated() {
        val config = AppConfig(
            firebaseEnabled = false,
            environment = AppEnvironment.Development,
            localDataDirectory = localDataDirectory.path,
        )
        val koin = koinApplication { modules(appModules(config)) }.koin
        val definitions = koin.instanceRegistry.instances.values.map { it.beanDefinition }.distinct()
        assertTrue(definitions.any { it.primaryType == SettingsViewModel::class })

        val failures = definitions.mapNotNull { definition -> koin.creationFailureOf(definition) }

        assertEquals(emptyList(), failures)
        koin.close()
    }

    private fun Koin.creationFailureOf(definition: BeanDefinition<*>): String? =
        runCatching { get<Any>(definition.primaryType, definition.qualifier) { parametersOf(ANY_DOCUMENT_ID) } }
            .exceptionOrNull()
            ?.let { error -> "${definition.primaryType.simpleName}: ${error.cause?.message ?: error.message}" }

    private companion object {
        /** The screens of one document receive its id as a parameter. */
        const val ANY_DOCUMENT_ID = "any-document"
    }
}
