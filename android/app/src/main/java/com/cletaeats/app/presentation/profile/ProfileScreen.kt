package com.cletaeats.app.presentation.profile

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.cletaeats.app.core.utils.UiState
import com.cletaeats.app.data.remote.dto.AddressDto
import com.cletaeats.app.data.remote.dto.CourierProfileDto
import com.cletaeats.app.presentation.components.Badge
import com.cletaeats.app.presentation.components.ButtonSize
import com.cletaeats.app.presentation.components.ButtonVariant
import com.cletaeats.app.presentation.components.CletaButton
import com.cletaeats.app.presentation.components.CletaIconButton
import com.cletaeats.app.presentation.components.CletaInput
import com.cletaeats.app.presentation.components.ErrorState
import com.cletaeats.app.presentation.components.Field
import com.cletaeats.app.presentation.components.MainBottomBar
import com.cletaeats.app.presentation.components.MainTab
import com.cletaeats.app.presentation.components.PageSpinner
import com.cletaeats.app.presentation.components.PageTitle
import com.cletaeats.app.presentation.components.PasswordInput
import com.cletaeats.app.presentation.components.PhoneInput
import com.cletaeats.app.presentation.components.SectionTitle
import com.cletaeats.app.presentation.components.Tone
import com.cletaeats.app.ui.icons.Lucide
import com.cletaeats.app.ui.theme.Danger600
import com.cletaeats.app.ui.theme.Ink
import com.cletaeats.app.ui.theme.Ink2
import com.cletaeats.app.ui.theme.Ink3
import com.cletaeats.app.ui.theme.Line
import com.cletaeats.app.ui.theme.White

// Mi cuenta, igual que la web: datos personales, direcciones, contraseña y cerrar sesión.

@Composable
fun ProfileScreen(
    onTab: (MainTab) -> Unit,
    onAddAddress: () -> Unit,
    onEditAddress: (Int) -> Unit,
    onLogout: () -> Unit,
    onCourierApply: () -> Unit,
    onCourierMode: () -> Unit,
    viewModel: ProfileViewModel = viewModel()
) {
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val addresses by viewModel.addresses.collectAsStateWithLifecycle()
    val deleting by viewModel.deleting.collectAsStateWithLifecycle()

    Scaffold(bottomBar = { MainBottomBar(MainTab.ACCOUNT, onTab) }, containerColor = White) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 32.dp, bottom = 80.dp)
        ) {
            PageTitle("Mi cuenta")
            when (val state = profile) {
                is UiState.Error -> ErrorState(viewModel::load, message = state.message)
                is UiState.Success -> {
                    val user = state.data
                    SectionTitle("Datos personales", Modifier.padding(top = 32.dp, bottom = 16.dp))
                    PersonalDataForm(viewModel, user.email)

                    // Direcciones
                    Divider()
                    Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        SectionTitle("Direcciones", Modifier.weight(1f))
                        CletaButton("Agregar", onAddAddress, variant = ButtonVariant.Outline, size = ButtonSize.Sm, icon = Lucide.Plus)
                    }
                    AddressList(addresses, deleting, onEditAddress, viewModel::deleteAddress)

                    // Contraseña
                    Divider()
                    SectionTitle("Contraseña", Modifier.padding(bottom = 16.dp))
                    PasswordForm(viewModel)

                    // Repartir: en la web está en el menú de la cuenta
                    Divider()
                    CourierSection(user.courier, onApply = onCourierApply, onCourierMode = onCourierMode)
                }
                else -> PageSpinner()
            }

            Divider()
            CletaButton("Cerrar sesión", onLogout, variant = ButtonVariant.Ghost, contentColor = Danger600)
        }
    }
}

@Composable
private fun Divider() {
    Spacer(Modifier.height(40.dp))
    HorizontalDivider(color = Line)
    Spacer(Modifier.height(32.dp))
}

@Composable
private fun ErrorText(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = Danger600)
}

@Composable
private fun AddressList(addresses: List<AddressDto>?, deleting: Boolean, onEdit: (Int) -> Unit, onDelete: (AddressDto) -> Unit) {
    if (addresses.isNullOrEmpty()) {
        if (addresses != null) Text("No tenés direcciones guardadas.", style = MaterialTheme.typography.bodyLarge, color = Ink2)
        return
    }
    val shape = RoundedCornerShape(12.dp)
    Column(Modifier.fillMaxWidth().clip(shape).border(1.dp, Line, shape)) {
        addresses.forEachIndexed { index, address ->
            if (index > 0) HorizontalDivider(color = Line)
            Row(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(Lucide.MapPin, contentDescription = null, tint = Ink3, modifier = Modifier.size(20.dp))
                Column(Modifier.weight(1f)) {
                    Text(address.label, style = MaterialTheme.typography.titleSmall, color = Ink)
                    Text(
                        address.line + (address.details?.takeIf { it.isNotBlank() }?.let { ". $it" } ?: ""),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Ink2,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                CletaIconButton(Lucide.Pencil, "Editar ${address.label}", { onEdit(address.id) }, iconSize = 16.dp)
                CletaIconButton(Lucide.Trash2, "Borrar ${address.label}", { onDelete(address) }, enabled = !deleting, iconSize = 16.dp)
            }
        }
    }
}

/** Nombre, teléfono y correo (el correo solo lo cambia soporte). También lo usa la cuenta del repartidor. */
@Composable
fun PersonalDataForm(viewModel: ProfileViewModel, email: String) {
    val name by viewModel.name.collectAsStateWithLifecycle()
    val phone by viewModel.phone.collectAsStateWithLifecycle()
    val form by viewModel.profileForm.collectAsStateWithLifecycle()
    // Al guardar se baja el teclado, para que se vea el aviso y el resto de la pantalla
    val focusManager = LocalFocusManager.current
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Field("Nombre completo", error = form.fields["name"]) { isError ->
            CletaInput(name, viewModel::setName, isError = isError, capitalization = KeyboardCapitalization.Words)
        }
        Field("Teléfono", error = form.fields["phone"]) { isError ->
            PhoneInput(phone, viewModel::setPhone, isError = isError)
        }
        Field("Correo", hint = "Para cambiar el correo escribinos a soporte.") {
            CletaInput(email, {}, enabled = false)
        }
        if (form.fields.isEmpty()) form.error?.let { ErrorText(it) }
        CletaButton("Guardar cambios", { focusManager.clearFocus(); viewModel.saveProfile() }, loading = form.saving)
    }
}

/** Cambiar la contraseña. También lo usa la cuenta del repartidor. */
@Composable
fun PasswordForm(viewModel: ProfileViewModel) {
    val currentPassword by viewModel.currentPassword.collectAsStateWithLifecycle()
    val newPassword by viewModel.newPassword.collectAsStateWithLifecycle()
    val form by viewModel.passwordForm.collectAsStateWithLifecycle()
    val focusManager = LocalFocusManager.current
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Field("Contraseña actual", error = form.fields["current_password"]) { isError ->
            PasswordInput(currentPassword, viewModel::setCurrentPassword, isError = isError)
        }
        Field("Contraseña nueva", hint = "Al menos 8 caracteres.", error = form.fields["new_password"]) { isError ->
            PasswordInput(newPassword, viewModel::setNewPassword, isError = isError)
        }
        if (form.fields.isEmpty()) form.error?.let { ErrorText(it) }
        CletaButton(
            "Cambiar contraseña",
            { focusManager.clearFocus(); viewModel.changePassword() },
            variant = ButtonVariant.Outline,
            enabled = currentPassword.isNotEmpty() && newPassword.isNotEmpty(),
            loading = form.saving
        )
    }
}

/** "Repartí con nosotros": estado de la solicitud y el paso que sigue (solicitar o cambiar al modo repartidor). */
@Composable
private fun CourierSection(courier: CourierProfileDto?, onApply: () -> Unit, onCourierMode: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Lucide.Bike, contentDescription = null, tint = Ink, modifier = Modifier.size(20.dp))
        SectionTitle("Repartí con nosotros", Modifier.weight(1f))
        when (courier?.status) {
            "pending" -> Badge("En revisión", tone = Tone.Warning)
            "active" -> Badge("Activo", tone = Tone.Brand)
            "suspended" -> Badge("Suspendido", tone = Tone.Danger)
            "rejected" -> Badge("No aprobada", tone = Tone.Neutral)
        }
    }
    Spacer(Modifier.height(8.dp))
    Text(
        when (courier?.status) {
            "pending" -> "Soporte está revisando tus datos. Mientras tanto podés seguir pidiendo comida con tu cuenta."
            "active" -> "Ya podés repartir con esta misma cuenta."
            "suspended" -> "Mientras soporte lo revisa no podés tomar pedidos. Tu cuenta sigue funcionando para pedir comida."
            "rejected" -> "Tu solicitud no fue aprobada. Si corregiste tus datos, podés enviarla de nuevo."
            else -> "Ganás la tarifa de envío completa y el 100 % de las propinas, con esta misma cuenta."
        },
        style = MaterialTheme.typography.bodyMedium,
        color = Ink2
    )
    Spacer(Modifier.height(16.dp))
    when (courier?.status) {
        "active" -> CletaButton("Cambiar a modo repartidor", onCourierMode, icon = Lucide.Bike)
        "pending", "suspended" -> CletaButton("Ver mi perfil de repartidor", onCourierMode, variant = ButtonVariant.Outline)
        "rejected" -> CletaButton("Enviar la solicitud de nuevo", onApply, variant = ButtonVariant.Outline)
        else -> CletaButton("Quiero repartir", onApply, variant = ButtonVariant.Outline, icon = Lucide.Bike)
    }
}
