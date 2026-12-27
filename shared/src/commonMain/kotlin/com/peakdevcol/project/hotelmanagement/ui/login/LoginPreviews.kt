package com.peakdevcol.project.hotelmanagement.ui.login

import androidx.compose.runtime.Composable
import com.peakdevcol.project.hotelmanagement.ui.preview.PhonePreviews
import com.peakdevcol.project.hotelmanagement.ui.preview.PreviewPeople
import com.peakdevcol.project.hotelmanagement.ui.preview.ScreenPreview
import com.peakdevcol.project.hotelmanagement.ui.preview.WidePreviews

@PhonePreviews
@WidePreviews
@Composable
private fun LoginPreview() = ScreenPreview {
    LoginContent(state = LoginState(), onIntent = {})
}

@PhonePreviews
@Composable
private fun LoginWithMessagePreview() = ScreenPreview {
    LoginContent(state = LoginState(email = PreviewPeople.receptionist.email, message = LoginMessage.PasswordEmailRequested), onIntent = {})
}
