package com.cletaeats.app.presentation.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.cletaeats.app.BuildConfig
import com.cletaeats.app.presentation.components.ButtonSize
import com.cletaeats.app.presentation.components.CletaButton
import com.cletaeats.app.presentation.components.CletaInput
import com.cletaeats.app.presentation.components.Field
import com.cletaeats.app.presentation.components.Logo
import com.cletaeats.app.presentation.components.Notice
import com.cletaeats.app.presentation.components.PasswordInput
import com.cletaeats.app.presentation.components.PhoneInput
import com.cletaeats.app.presentation.components.TextLink
import com.cletaeats.app.ui.icons.Lucide
import com.cletaeats.app.ui.theme.Canvas
import com.cletaeats.app.ui.theme.Ink
import com.cletaeats.app.ui.theme.Ink2
import com.cletaeats.app.ui.theme.White

// Ingresar y crear la cuenta, con los mismos textos y el mismo marco que la web (AuthShell).

private val DEMO_ACCOUNTS = listOf(
    "Cliente" to "maria.garcia@example.com",
    "Repartidor" to "andres.jimenez@example.com"
)
private const val DEMO_PASSWORD = "Password123"

/** Marco de ingresar y registro: el logo arriba, el título grande, el formulario y el pie. */
@Composable
private fun AuthShell(
    title: String,
    subtitle: String? = null,
    footer: @Composable () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(Modifier.fillMaxSize().background(White).systemBarsPadding().imePadding()) {
        Box(Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 16.dp), contentAlignment = Alignment.CenterStart) { Logo() }
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 64.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(Modifier.widthIn(max = 384.dp).fillMaxWidth()) {
                Text(title, style = MaterialTheme.typography.headlineLarge, color = Ink)
                if (subtitle != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(subtitle, style = MaterialTheme.typography.bodyLarge, color = Ink2)
                }
                Spacer(Modifier.height(28.dp))
                content()
                Spacer(Modifier.height(32.dp))
                footer()
            }
        }
    }
}

/** "¿No tenés cuenta? Creá una" */
@Composable
private fun FooterLink(question: String, link: String, onClick: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("$question ", style = MaterialTheme.typography.bodyMedium, color = Ink2)
        TextLink(link, onClick)
    }
}

@Composable
fun LoginScreen(
    onLoggedIn: () -> Unit,
    onRegister: () -> Unit,
    viewModel: AuthViewModel = viewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(Unit) { viewModel.done.collect { onLoggedIn() } }

    AuthShell(
        title = "Ingresá a tu cuenta",
        footer = { FooterLink("¿No tenés cuenta?", "Creá una", onRegister) }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Field("Correo", error = state.fields["email"]) { isError ->
                CletaInput(email, { email = it; viewModel.clearField("email") }, isError = isError, keyboardType = KeyboardType.Email)
            }
            Field("Contraseña", error = state.fields["password"]) { isError ->
                PasswordInput(password, { password = it; viewModel.clearField("password") }, isError = isError)
            }
            // Un error de un campo va debajo de ese campo; el resto ("Correo o contraseña incorrectos") va acá
            if (state.fields.isEmpty()) state.error?.let { Notice(it) }
            CletaButton(
                text = "Ingresar",
                onClick = { viewModel.login(email, password) },
                size = ButtonSize.Lg,
                loading = state.loading,
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (BuildConfig.DEMO) {
            Spacer(Modifier.height(24.dp))
            DemoAccounts { account ->
                email = account
                password = DEMO_PASSWORD
            }
        }
    }
}

/** "Cuentas de prueba de la demo": se abre y, al tocar una, llena el formulario. */
@Composable
private fun DemoAccounts(onPick: (String) -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Canvas).padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            Modifier.fillMaxWidth().clickable { open = !open },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(Lucide.ChevronRight, contentDescription = null, tint = Ink2, modifier = Modifier.size(16.dp).rotate(if (open) 90f else 0f))
            Text("Cuentas de prueba de la demo", style = MaterialTheme.typography.labelLarge, color = Ink2)
        }
        if (open) {
            Spacer(Modifier.height(8.dp))
            Text(
                buildAnnotatedString {
                    append("Contraseña de todas: ")
                    withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = Ink)) { append(DEMO_PASSWORD) }
                },
                style = MaterialTheme.typography.bodyMedium,
                color = Ink2
            )
            DEMO_ACCOUNTS.forEach { (label, account) ->
                Text(
                    buildAnnotatedString {
                        withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append("$label:") }
                        append(" $account")
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = Ink,
                    modifier = Modifier.fillMaxWidth().clickable { onPick(account) }.padding(vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
fun RegisterScreen(
    onRegistered: () -> Unit,
    onLogin: () -> Unit,
    viewModel: AuthViewModel = viewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(Unit) { viewModel.done.collect { onRegistered() } }

    AuthShell(
        title = "Creá tu cuenta",
        subtitle = "Para pedir y seguir tus pedidos en tiempo real.",
        footer = { FooterLink("¿Ya tenés cuenta?", "Ingresá", onLogin) }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Field("Nombre completo", error = state.fields["name"]) { isError ->
                CletaInput(name, { name = it; viewModel.clearField("name") }, isError = isError, capitalization = KeyboardCapitalization.Words)
            }
            Field("Correo", error = state.fields["email"]) { isError ->
                CletaInput(email, { email = it; viewModel.clearField("email") }, isError = isError, keyboardType = KeyboardType.Email)
            }
            Field("Teléfono", hint = "El repartidor te llama a este número si hace falta.", error = state.fields["phone"]) { isError ->
                PhoneInput(phone, { phone = it; viewModel.clearField("phone") }, isError = isError)
            }
            Field("Contraseña", hint = "Al menos 8 caracteres.", error = state.fields["password"]) { isError ->
                PasswordInput(password, { password = it; viewModel.clearField("password") }, isError = isError)
            }
            if (state.fields.isEmpty()) state.error?.let { Notice(it) }
            CletaButton(
                text = "Crear cuenta",
                onClick = { viewModel.register(name, email, phone, password) },
                size = ButtonSize.Lg,
                loading = state.loading,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
