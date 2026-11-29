package com.peakdevcol.project.hotelmanagement.ui.reservations

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import com.peakdevcol.project.hotelmanagement.domain.model.CompanionFields
import com.peakdevcol.project.hotelmanagement.domain.model.DocumentType
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationError
import com.peakdevcol.project.hotelmanagement.resources.Res
import com.peakdevcol.project.hotelmanagement.resources.check_in_companion_adult
import com.peakdevcol.project.hotelmanagement.resources.check_in_companion_child
import com.peakdevcol.project.hotelmanagement.resources.check_in_companion_child_document_hint
import com.peakdevcol.project.hotelmanagement.resources.check_in_companion_name
import com.peakdevcol.project.hotelmanagement.resources.check_in_companions
import com.peakdevcol.project.hotelmanagement.resources.check_in_companions_hint
import com.peakdevcol.project.hotelmanagement.resources.check_in_companions_none
import com.peakdevcol.project.hotelmanagement.resources.check_in_consent
import com.peakdevcol.project.hotelmanagement.resources.check_in_consent_hint
import com.peakdevcol.project.hotelmanagement.resources.check_in_guest_document
import com.peakdevcol.project.hotelmanagement.resources.check_in_hand_over_reason
import com.peakdevcol.project.hotelmanagement.resources.check_in_hand_over_reason_error
import com.peakdevcol.project.hotelmanagement.resources.guest_form_document_number
import com.peakdevcol.project.hotelmanagement.resources.guest_form_document_type
import com.peakdevcol.project.hotelmanagement.resources.guest_form_nationality
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.FieldLabel
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticChip
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticSwitchRow
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticTextField
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.SectionCard
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.SectionLabel
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticSpacing
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticTheme
import org.jetbrains.compose.resources.stringResource

/** The errors of the check-in that belong to one field, so they are shown next to it and not in a banner. */
val ReservationError.isCheckInFieldError: Boolean
    get() = this == ReservationError.GuestWithoutDocument ||
        this == ReservationError.DuplicateDocument ||
        this is ReservationError.IncompleteCompanion ||
        this == ReservationError.NoDataConsent ||
        this == ReservationError.BlankReason

/**
 * RF-EST-01 and RF-EST-03: the form of the check-in, shared by the check-in of a reservation and
 * the one without a reservation. [showHandoverReason] when an administrator hands over a room that
 * is not ready. [error] marks the field the last attempt found wrong.
 */
@Composable
fun CheckInFormFields(form: CheckInForm, error: ReservationError?, showHandoverReason: Boolean, onChange: (CheckInFormIntent) -> Unit) {
    if (showHandoverReason) {
        MajesticTextField(
            value = form.handoverReason,
            onValueChange = { onChange(CheckInFormIntent.HandoverReasonChange(it)) },
            label = stringResource(Res.string.check_in_hand_over_reason),
            error = if (error == ReservationError.BlankReason) stringResource(Res.string.check_in_hand_over_reason_error) else null,
            singleLine = false,
            minLines = 2,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            modifier = Modifier.fillMaxWidth(),
        )
    }
    SectionLabel(text = stringResource(Res.string.check_in_guest_document), modifier = Modifier.padding(top = MajesticSpacing.space2))
    SectionCard {
        val documentError = error.takeIf { it == ReservationError.GuestWithoutDocument || it == ReservationError.DuplicateDocument }
        DocumentFields(
            type = form.documentType,
            number = form.documentNumber,
            numberError = documentError?.text(),
            numberHelp = null,
            onTypeSelect = { onChange(CheckInFormIntent.DocumentTypeSelect(it)) },
            onNumberChange = { onChange(CheckInFormIntent.DocumentNumberChange(it)) },
        )
        MajesticTextField(
            value = form.nationality,
            onValueChange = { onChange(CheckInFormIntent.NationalityChange(it)) },
            label = stringResource(Res.string.guest_form_nationality),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
            modifier = Modifier.fillMaxWidth(),
        )
    }
    SectionLabel(text = stringResource(Res.string.check_in_companions), modifier = Modifier.padding(top = MajesticSpacing.space2))
    Companions(form = form, error = error, onChange = onChange)
    SectionCard {
        MajesticSwitchRow(
            title = stringResource(Res.string.check_in_consent),
            help = stringResource(Res.string.check_in_consent_hint),
            checked = form.dataConsent,
            onCheckedChange = { onChange(CheckInFormIntent.DataConsentChange(it)) },
        )
        if (error == ReservationError.NoDataConsent) {
            Text(text = error.text(), style = MajesticTheme.typography.caption, color = MajesticTheme.colors.danger, maxLines = 3, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** Decision 5A: the adults first, then the children, each with their own card. */
@Composable
private fun Companions(form: CheckInForm, error: ReservationError?, onChange: (CheckInFormIntent) -> Unit) {
    if (form.companions.isEmpty()) {
        Hint(stringResource(Res.string.check_in_companions_none))
        return
    }
    Hint(stringResource(Res.string.check_in_companions_hint))
    val incompleteIndex = (error as? ReservationError.IncompleteCompanion)?.index
    var adultNumber = 0
    var childNumber = 0
    form.companions.forEachIndexed { index, companion ->
        val title = if (companion.adult) {
            stringResource(Res.string.check_in_companion_adult, ++adultNumber)
        } else {
            stringResource(Res.string.check_in_companion_child, ++childNumber)
        }
        CompanionCard(title = title, companion = companion, error = error.takeIf { incompleteIndex == index }, index = index, onChange = onChange)
    }
}

@Composable
private fun CompanionCard(title: String, companion: CompanionFields, error: ReservationError?, index: Int, onChange: (CheckInFormIntent) -> Unit) {
    SectionCard(title = title) {
        MajesticTextField(
            value = companion.fullName,
            onValueChange = { onChange(CheckInFormIntent.CompanionNameChange(index, it)) },
            label = stringResource(Res.string.check_in_companion_name),
            error = error?.text(),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
            modifier = Modifier.fillMaxWidth(),
        )
        DocumentFields(
            type = companion.documentType,
            number = companion.documentNumber,
            numberError = null,
            numberHelp = if (companion.adult) null else stringResource(Res.string.check_in_companion_child_document_hint),
            onTypeSelect = { onChange(CheckInFormIntent.CompanionDocumentTypeSelect(index, it)) },
            onNumberChange = { onChange(CheckInFormIntent.CompanionDocumentNumberChange(index, it)) },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DocumentFields(
    type: DocumentType?,
    number: String,
    numberError: String?,
    numberHelp: String?,
    onTypeSelect: (DocumentType) -> Unit,
    onNumberChange: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space2)) {
        FieldLabel(text = stringResource(Res.string.guest_form_document_type))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(MajesticSpacing.space2), verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space2)) {
            DocumentType.entries.forEach { option ->
                MajesticChip(text = stringResource(option.label()), selected = type == option, onClick = { onTypeSelect(option) })
            }
        }
    }
    MajesticTextField(
        value = number,
        onValueChange = onNumberChange,
        label = stringResource(Res.string.guest_form_document_number),
        help = numberHelp,
        error = numberError,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, imeAction = ImeAction.Next),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun Hint(text: String) {
    Text(text = text, style = MajesticTheme.typography.body, color = MajesticTheme.colors.inkMuted, maxLines = 3, overflow = TextOverflow.Ellipsis)
}
