package com.distractionapps.checkin.ui.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import com.distractionapps.checkin.ui.theme.CheckinBorder
import com.distractionapps.checkin.ui.theme.CheckinRadius
import com.distractionapps.checkin.ui.theme.CheckinSpacing
import com.distractionapps.checkin.ui.theme.CheckinSurface
import com.distractionapps.checkin.ui.theme.CheckinText
import com.distractionapps.checkin.ui.theme.CheckinTextMuted
import com.distractionapps.checkin.ui.theme.CheckinType

/** Spec UI §1 (TextField.tsx): caja propia, no el OutlinedTextField de Material (otro chrome). */
@Composable
fun CheckinTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    singleLine: Boolean = true,
    textStyle: TextStyle = CheckinType.body,
    imeAction: ImeAction = ImeAction.Default,
    keyboardType: KeyboardType = KeyboardType.Text,
    isPassword: Boolean = false,
    onSubmit: (() -> Unit)? = null,
) {
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = singleLine,
        textStyle = textStyle.copy(color = CheckinText),
        cursorBrush = androidx.compose.ui.graphics.SolidColor(CheckinText),
        visualTransformation = if (isPassword) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(imeAction = imeAction, keyboardType = keyboardType),
        keyboardActions = KeyboardActions(
            onDone = { onSubmit?.invoke() },
            onNext = { onSubmit?.invoke() },
            onGo = { onSubmit?.invoke() },
        ),
        modifier = modifier
            .background(CheckinSurface, RoundedCornerShape(CheckinRadius.md))
            .border(BorderStroke(1.dp, CheckinBorder), RoundedCornerShape(CheckinRadius.md))
            .padding(CheckinSpacing.md),
        decorationBox = { innerTextField ->
            if (value.isEmpty()) {
                Text(text = placeholder, style = textStyle.copy(color = CheckinTextMuted))
            }
            innerTextField()
        },
    )
}
