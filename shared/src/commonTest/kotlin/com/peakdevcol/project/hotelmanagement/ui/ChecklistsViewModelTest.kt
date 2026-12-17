package com.peakdevcol.project.hotelmanagement.ui

import com.peakdevcol.project.hotelmanagement.domain.model.ChecklistItem
import com.peakdevcol.project.hotelmanagement.domain.model.DEFAULT_CHECKLISTS
import com.peakdevcol.project.hotelmanagement.domain.model.TaskType
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveChecklistTemplatesUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.SaveChecklistUseCase
import com.peakdevcol.project.hotelmanagement.fakes.FakeAuthRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeChecklistTemplateRepository
import com.peakdevcol.project.hotelmanagement.ui.settings.ChecklistsEffect
import com.peakdevcol.project.hotelmanagement.ui.settings.ChecklistsIntent
import com.peakdevcol.project.hotelmanagement.ui.settings.ChecklistsViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** RF-LIM-04 with decisions 1A, 2A and 5A of the second PR of M15. */
class ChecklistsViewModelTest : MainDispatcherTest() {
    private val templates = FakeChecklistTemplateRepository()
    // Lazy, so it is created on the test dispatcher that each test sets.
    private val viewModel by lazy { ChecklistsViewModel(ObserveChecklistTemplatesUseCase(templates), SaveChecklistUseCase(FakeAuthRepository(userId = "admin"), templates)).also { it.state.shown() } }

    @Test
    fun eachKindOpensWithItsBasicListUntilOneIsSaved() {
        assertEquals(TaskType.DEPARTURE, viewModel.state.value.type)
        assertEquals(DEFAULT_CHECKLISTS.getValue(TaskType.DEPARTURE), viewModel.state.value.items)

        viewModel.onIntent(ChecklistsIntent.SelectType(TaskType.TOUCH_UP))

        assertEquals(DEFAULT_CHECKLISTS.getValue(TaskType.TOUCH_UP), viewModel.state.value.items)
        assertFalse(viewModel.state.value.hasChanges)
    }

    @Test
    fun theListIsEditedMovedAndSaved() = runTest {
        viewModel.onIntent(ChecklistsIntent.SelectType(TaskType.TOUCH_UP))
        viewModel.onIntent(ChecklistsIntent.Add)
        viewModel.onIntent(ChecklistsIntent.TextChange(3, "Revisar el piso"))
        viewModel.onIntent(ChecklistsIntent.RequiredChange(3, true))
        viewModel.onIntent(ChecklistsIntent.MoveUp(3))
        viewModel.onIntent(ChecklistsIntent.Remove(0))
        // Changing tab keeps what is being written.
        viewModel.onIntent(ChecklistsIntent.SelectType(TaskType.DEEP))
        viewModel.onIntent(ChecklistsIntent.SelectType(TaskType.TOUCH_UP))
        assertTrue(viewModel.state.value.hasChanges)

        viewModel.onIntent(ChecklistsIntent.Save)

        assertEquals(ChecklistsEffect.Saved, viewModel.effects.first())
        assertEquals(
            listOf("Limpiar superficies", "Revisar el piso", "Barrer y trapear"),
            templates.templates.value.getValue(TaskType.TOUCH_UP).map { it.text },
        )
        assertTrue(templates.templates.value.getValue(TaskType.TOUCH_UP)[1].required)
        assertFalse(viewModel.state.value.hasChanges)
    }

    @Test
    fun aPointWithoutTextStaysWithItsErrorAndDiscardingGoesBack() {
        viewModel.onIntent(ChecklistsIntent.Add)
        viewModel.onIntent(ChecklistsIntent.Save)

        assertTrue(viewModel.state.value.showError)
        assertEquals(DEFAULT_CHECKLISTS.getValue(TaskType.DEPARTURE) + ChecklistItem("", required = false), viewModel.state.value.items)
        viewModel.onIntent(ChecklistsIntent.Discard)
        assertEquals(DEFAULT_CHECKLISTS.getValue(TaskType.DEPARTURE), viewModel.state.value.items)
    }
}
