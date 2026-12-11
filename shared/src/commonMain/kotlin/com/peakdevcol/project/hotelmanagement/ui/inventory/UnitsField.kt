package com.peakdevcol.project.hotelmanagement.ui.inventory

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticTextField

/** A count of units of stock: whole numbers only, with the number keyboard. */
@Composable
internal fun UnitsField(value: String, onValueChange: (String) -> Unit, label: String, help: String? = null, error: String? = null) {
    MajesticTextField(
        value = value,
        onValueChange = onValueChange,
        label = label,
        help = help,
        error = error,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
        modifier = Modifier.fillMaxWidth(),
    )
}
