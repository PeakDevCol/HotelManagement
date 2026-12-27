package com.peakdevcol.project.hotelmanagement.ui.employees

import androidx.compose.runtime.Composable
import com.peakdevcol.project.hotelmanagement.domain.model.UserArea
import com.peakdevcol.project.hotelmanagement.domain.model.UserType
import com.peakdevcol.project.hotelmanagement.ui.main.LocalWideWindow
import com.peakdevcol.project.hotelmanagement.ui.preview.PhonePreviews
import com.peakdevcol.project.hotelmanagement.ui.preview.PreviewPeople
import com.peakdevcol.project.hotelmanagement.ui.preview.ScreenPreview
import com.peakdevcol.project.hotelmanagement.ui.preview.WidePreviews

@PhonePreviews
@WidePreviews
@Composable
private fun EmployeesPreview() = ScreenPreview {
    EmployeesContent(
        state = EmployeesState(
            isLoading = false,
            employees = PreviewPeople.employees,
            openEmployee = OpenEmployee(PreviewPeople.receptionist.id).takeIf { LocalWideWindow.current },
        ),
        onIntent = {},
        employeeForm = { _, _ -> EmployeeFormContent(state = employeeFormState, onIntent = {}, onBack = {}) },
    )
}

@PhonePreviews
@Composable
private fun EmployeeFormPreview() = ScreenPreview {
    EmployeeFormContent(state = employeeFormState, onIntent = {}, onBack = {})
}

private val employeeFormState = EmployeeFormState(
    isLoading = false,
    isNew = false,
    fullName = PreviewPeople.receptionist.fullName,
    email = PreviewPeople.receptionist.email,
    type = UserType.BASIC,
    area = UserArea.RECEPTION,
)
