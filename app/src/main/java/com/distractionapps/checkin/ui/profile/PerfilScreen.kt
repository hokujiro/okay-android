package com.distractionapps.checkin.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import com.distractionapps.checkin.ui.theme.CheckinBorder
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.hilt.navigation.compose.hiltViewModel
import com.distractionapps.checkin.ui.common.ScreenHeader
import com.distractionapps.checkin.ui.common.AppButton
import com.distractionapps.checkin.ui.common.ButtonVariant
import com.distractionapps.checkin.ui.common.CheckinTextField
import com.distractionapps.checkin.ui.common.Screen
import com.distractionapps.checkin.ui.theme.CheckinDanger
import com.distractionapps.checkin.ui.theme.CheckinSpacing
import com.distractionapps.checkin.ui.theme.CheckinText
import com.distractionapps.checkin.ui.theme.CheckinTextMuted
import com.distractionapps.checkin.ui.theme.CheckinType
import java.text.SimpleDateFormat
import java.util.Locale

/** Spec (account/ProfileContent.tsx + AuthForm.tsx + DeleteAccountButton.tsx). */
@Composable
fun PerfilScreen(viewModel: PerfilViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsState()
    var confirmingDelete by remember { mutableStateOf(false) }

    Screen {
        ScreenHeader(title = "Perfil")

        if (state.session == null) {
            Text(
                "Inicia sesión para sincronizar tus datos entre dispositivos. El resto de la app funciona igual sin cuenta.",
                style = CheckinType.body.copy(color = CheckinTextMuted),
                modifier = Modifier.padding(bottom = CheckinSpacing.lg),
            )
            AuthFormSection(state.form, viewModel)
        } else {
            val session = state.session
            Text("Cuenta", style = CheckinType.label.copy(color = CheckinTextMuted), modifier = Modifier.padding(bottom = CheckinSpacing.sm))
            Text(session?.email ?: "", style = CheckinType.body.copy(color = CheckinText), modifier = Modifier.padding(bottom = CheckinSpacing.xl))

            Text("Sincronización", style = CheckinType.label.copy(color = CheckinTextMuted), modifier = Modifier.padding(bottom = CheckinSpacing.sm))
            Text(
                when {
                    state.syncStatus.syncing -> "Sincronizando…"
                    state.lastSync.isNotEmpty() -> "Última: ${formatLastSync(state.lastSync)}"
                    else -> "Todavía no se ha sincronizado"
                },
                style = CheckinType.body.copy(color = CheckinTextMuted),
                modifier = Modifier.padding(bottom = CheckinSpacing.xl),
            )

            AppButton(label = "Cerrar sesión", variant = ButtonVariant.GHOST, onClick = viewModel::signOut, modifier = Modifier.fillMaxWidth())

            state.form.errorMessage?.let {
                Text(it, style = CheckinType.caption.copy(color = CheckinDanger), modifier = Modifier.padding(top = CheckinSpacing.md))
            }

            Text(
                if (state.deletingAccount) "Eliminando…" else "Eliminar cuenta",
                style = CheckinType.caption.copy(color = CheckinDanger),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = CheckinSpacing.lg)
                    .clickable(enabled = !state.deletingAccount) { confirmingDelete = true },
            )
        }
    }

    if (confirmingDelete) {
        AlertDialog(
            onDismissRequest = { confirmingDelete = false },
            title = { Text("¿Eliminar tu cuenta?") },
            text = {
                Text(
                    "Se borrarán para siempre tu cuenta y todos tus datos: notas, check-ins, rutinas y alarmas, también en este dispositivo. No se puede deshacer.",
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmingDelete = false
                    viewModel.deleteAccount {}
                }) { Text("Eliminar cuenta", color = CheckinDanger) }
            },
            dismissButton = { TextButton(onClick = { confirmingDelete = false }) { Text("Cancelar") } },
        )
    }
}

@Composable
private fun AuthFormSection(form: PerfilFormState, viewModel: PerfilViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(CheckinSpacing.md)) {
        CheckinTextField(value = form.email, onValueChange = viewModel::setEmail, placeholder = "Email", keyboardType = KeyboardType.Email, modifier = Modifier.fillMaxWidth())
        CheckinTextField(value = form.password, onValueChange = viewModel::setPassword, placeholder = "Contraseña", isPassword = true, modifier = Modifier.fillMaxWidth())
        if (form.mode == "signup") Text(PASSWORD_RULE, style = CheckinType.caption.copy(color = CheckinTextMuted))
        AppButton(
            label = if (form.busy) "…" else if (form.mode == "signup") "Crear cuenta" else "Iniciar sesión",
            enabled = !form.busy && form.email.isNotBlank() && form.password.isNotBlank(),
            onClick = viewModel::submit,
            modifier = Modifier.fillMaxWidth(),
        )
        val context = androidx.compose.ui.platform.LocalContext.current
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.sm)) {
            Box(Modifier.weight(1f).height(1.dp).background(CheckinBorder))
            Text("o", style = CheckinType.caption.copy(color = CheckinTextMuted))
            Box(Modifier.weight(1f).height(1.dp).background(CheckinBorder))
        }
        AppButton(
            label = "Continuar con Google",
            variant = ButtonVariant.SECONDARY,
            enabled = !form.busy,
            onClick = { viewModel.signInWithGoogle(context) },
            modifier = Modifier.fillMaxWidth(),
            leading = {
                androidx.compose.foundation.Image(
                    painter = androidx.compose.ui.res.painterResource(com.distractionapps.checkin.R.drawable.ic_google),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
            },
        )
        form.errorMessage?.let { Text(it, style = CheckinType.caption.copy(color = CheckinDanger)) }
        form.infoMessage?.let { Text(it, style = CheckinType.caption.copy(color = CheckinTextMuted)) }
        Text(
            if (form.mode == "signup") "¿Ya tienes cuenta? Inicia sesión" else "¿No tienes cuenta? Créala",
            style = CheckinType.label.copy(color = CheckinTextMuted),
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().clickable { viewModel.setMode(if (form.mode == "signup") "login" else "signup") },
        )
    }
}

private fun formatLastSync(iso: String): String {
    val patterns = listOf("yyyy-MM-dd'T'HH:mm:ss.SSSSSSXXX", "yyyy-MM-dd'T'HH:mm:ssXXX", "yyyy-MM-dd'T'HH:mm:ss.SSS")
    for (pattern in patterns) {
        val date = runCatching { SimpleDateFormat(pattern, Locale.US).parse(iso) }.getOrNull()
        if (date != null) return SimpleDateFormat("d MMM, HH:mm", Locale("es", "ES")).format(date)
    }
    return iso.take(16).replace('T', ' ')
}
