@file:OptIn(ExperimentalLayoutApi::class)

package com.cletaeats.app.presentation.address

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.cletaeats.app.core.location.HEREDIA
import com.cletaeats.app.core.location.hasLocationPermission
import com.cletaeats.app.presentation.components.BackBar
import com.cletaeats.app.presentation.components.ButtonSize
import com.cletaeats.app.presentation.components.ButtonVariant
import com.cletaeats.app.presentation.components.ChoicePill
import com.cletaeats.app.presentation.components.CletaButton
import com.cletaeats.app.presentation.components.CletaInput
import com.cletaeats.app.presentation.components.Field
import com.cletaeats.app.presentation.components.MapMarker
import com.cletaeats.app.presentation.components.MarkerKind
import com.cletaeats.app.presentation.components.Notice
import com.cletaeats.app.presentation.components.OsmMap
import com.cletaeats.app.presentation.components.TextLink
import com.cletaeats.app.ui.icons.Lucide
import com.cletaeats.app.ui.theme.Danger600
import com.cletaeats.app.ui.theme.Ink3
import com.cletaeats.app.ui.theme.Line
import com.cletaeats.app.ui.theme.White

/**
 * "Nueva dirección" / "Editar dirección": el mismo formulario de la web. Primero el punto en el
 * mapa; la dirección se completa sola y se pueden agregar señas para el repartidor.
 */
@Composable
fun AddressEditorScreen(
    onBack: () -> Unit,
    onSaved: () -> Unit,
    viewModel: AddressEditorViewModel = viewModel()
) {
    val draft by viewModel.draft.collectAsStateWithLifecycle()
    val errors by viewModel.errors.collectAsStateWithLifecycle()
    val formError by viewModel.formError.collectAsStateWithLifecycle()
    val looking by viewModel.looking.collectAsStateWithLifecycle()
    val locating by viewModel.locating.collectAsStateWithLifecycle()
    val focus by viewModel.focus.collectAsStateWithLifecycle()
    val saving by viewModel.saving.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(Unit) { viewModel.saved.collect { onSaved() } }

    // Permiso de ubicación: se pide recién cuando la persona toca "Mi ubicación"
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { granted ->
        if (granted.values.any { it }) viewModel.useMyLocation() else viewModel.locationDenied()
    }

    Column(Modifier.fillMaxSize().background(White)) {
        BackBar(onBack, title = if (viewModel.isEditing) "Editar dirección" else "Nueva dirección")
        Column(
            Modifier
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            val point = draft.point
            val pointError = errors["point"] ?: errors["lat"]
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val shape = RoundedCornerShape(12.dp)
                OsmMap(
                    center = point ?: HEREDIA,
                    zoom = if (point != null) 16.0 else 14.0,
                    markers = listOfNotNull(point?.let { MapMarker(it, MarkerKind.Picker) }),
                    focus = focus,
                    onTap = viewModel::setPoint,
                    modifier = Modifier.fillMaxWidth().height(256.dp).clip(shape).border(1.dp, Line, shape)
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        if (point == null) "Tocá el mapa donde hay que entregar." else "Tocá el mapa para mover el punto.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Ink3,
                        modifier = Modifier.weight(1f)
                    )
                    CletaButton(
                        text = "Mi ubicación",
                        icon = Lucide.LocateFixed,
                        variant = ButtonVariant.Outline,
                        size = ButtonSize.Sm,
                        loading = locating,
                        onClick = {
                            if (hasLocationPermission(context)) viewModel.useMyLocation()
                            else permissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                        }
                    )
                }
                pointError?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = Danger600) }
            }

            Field(
                "Dirección",
                hint = when {
                    looking -> "Buscando la dirección…"
                    point != null -> "Revisala y agregá una referencia si hace falta."
                    else -> null
                },
                error = errors["line"]
            ) { isError ->
                CletaInput(draft.line, viewModel::setLine, isError = isError, capitalization = KeyboardCapitalization.Sentences, maxLength = 200)
            }

            Field("Señas para el repartidor (opcional)", hint = "Color de la casa, portón, número de apartamento.", error = errors["details"]) { isError ->
                CletaInput(draft.details, viewModel::setDetails, isError = isError, capitalization = KeyboardCapitalization.Sentences, maxLength = 150)
            }

            Field("Guardar como", error = errors["label"]) { isError ->
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ADDRESS_LABELS.forEach { label ->
                            ChoicePill(label, selected = draft.label == label, onClick = { viewModel.setLabel(label) }, height = 32.dp)
                        }
                    }
                    if (draft.label !in ADDRESS_LABELS) {
                        CletaInput(draft.label, viewModel::setLabel, isError = isError, capitalization = KeyboardCapitalization.Sentences, maxLength = 30)
                    } else {
                        TextLink("Otro nombre", { viewModel.setLabel("") })
                    }
                }
            }

            formError?.let { Notice(it) }
            CletaButton("Guardar dirección", viewModel::save, size = ButtonSize.Lg, loading = saving, modifier = Modifier.fillMaxWidth())
        }
    }
}
