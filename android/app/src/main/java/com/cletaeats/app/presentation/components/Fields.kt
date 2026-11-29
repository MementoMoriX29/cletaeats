package com.cletaeats.app.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cletaeats.app.ui.icons.Lucide
import com.cletaeats.app.ui.theme.Archivo
import com.cletaeats.app.ui.theme.Brand600
import com.cletaeats.app.ui.theme.Canvas
import com.cletaeats.app.ui.theme.Danger600
import com.cletaeats.app.ui.theme.Ink
import com.cletaeats.app.ui.theme.Ink2
import com.cletaeats.app.ui.theme.Ink3
import com.cletaeats.app.ui.theme.LineStrong
import com.cletaeats.app.ui.theme.TABULAR_NUMBERS
import com.cletaeats.app.ui.theme.White

// Campos de formulario como los de la web (web/src/components/ui/Field.tsx): la etiqueta va arriba
// del campo, la ayuda o el error abajo, y el borde se pone verde al escribir o rojo si hay error.

private val InputShape = RoundedCornerShape(8.dp)
private val InputText = TextStyle(fontFamily = Archivo, fontSize = 15.sp, color = Ink, fontFeatureSettings = TABULAR_NUMBERS)

/** Etiqueta, campo y debajo el error (si hay) o la ayuda. */
@Composable
fun Field(
    label: String?,
    modifier: Modifier = Modifier,
    hint: String? = null,
    error: String? = null,
    content: @Composable (isError: Boolean) -> Unit
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (label != null) Text(label, style = MaterialTheme.typography.labelLarge, color = Ink)
        content(error != null)
        when {
            error != null -> Text(error, style = MaterialTheme.typography.bodyMedium, color = Danger600)
            hint != null -> Text(hint, style = MaterialTheme.typography.bodyMedium, color = Ink3)
        }
    }
}

/**
 * Campo de texto. Con [cursorAtEnd] el cursor queda siempre al final: sirve para los campos que se
 * formatean mientras se escribe (tarjeta, vencimiento), donde el texto cambia de largo.
 */
@Composable
fun CletaInput(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    isError: Boolean = false,
    enabled: Boolean = true,
    keyboardType: KeyboardType = KeyboardType.Text,
    capitalization: KeyboardCapitalization = KeyboardCapitalization.None,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLength: Int? = null,
    cursorAtEnd: Boolean = false,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    shape: Shape = InputShape,
    height: Dp? = 44.dp,
    trailing: (@Composable () -> Unit)? = null
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val borderColor = when {
        isError -> Danger600
        focused -> Brand600
        else -> LineStrong
    }
    val clean: (String) -> String = { text -> if (maxLength != null) text.take(maxLength) else text }
    val box = modifier
        .fillMaxWidth()
        .then(if (height != null) Modifier.height(height) else Modifier.heightIn(min = 88.dp))
        // Anillo suave alrededor del campo activo (ring-2 de la web)
        .drawBehind {
            if (focused) {
                val ring = 3.dp.toPx()
                val radius = if (shape == CircleShape) size.height / 2 + ring else 8.dp.toPx() + ring
                drawRoundRect(
                    color = borderColor.copy(alpha = 0.2f),
                    topLeft = Offset(-ring / 2, -ring / 2),
                    size = Size(size.width + ring, size.height + ring),
                    cornerRadius = CornerRadius(radius),
                    style = Stroke(ring)
                )
            }
        }
        .clip(shape)
        .background(if (enabled) White else Canvas)
        .border(1.dp, borderColor, shape)
        .padding(start = 12.dp, end = if (trailing != null) 4.dp else 12.dp)

    val decoration: @Composable (@Composable () -> Unit) -> Unit = { inner ->
        Row(verticalAlignment = if (height != null) Alignment.CenterVertically else Alignment.Top) {
            Box(Modifier.weight(1f).padding(vertical = if (height != null) 0.dp else 10.dp)) {
                if (value.isEmpty() && placeholder != null) Text(placeholder, style = InputText, color = Ink3, maxLines = 1)
                inner()
            }
            trailing?.invoke()
        }
    }
    val options = KeyboardOptions(capitalization = capitalization, keyboardType = keyboardType)
    if (cursorAtEnd) {
        BasicTextField(
            value = TextFieldValue(value, TextRange(value.length)),
            onValueChange = { onValueChange(clean(it.text)) },
            modifier = box,
            enabled = enabled,
            textStyle = InputText,
            keyboardOptions = options,
            keyboardActions = keyboardActions,
            singleLine = singleLine,
            minLines = minLines,
            visualTransformation = visualTransformation,
            interactionSource = interaction,
            cursorBrush = SolidColor(Brand600),
            decorationBox = decoration
        )
    } else {
        BasicTextField(
            value = value,
            onValueChange = { onValueChange(clean(it)) },
            modifier = box,
            enabled = enabled,
            textStyle = InputText.copy(color = if (enabled) Ink else Ink2),
            keyboardOptions = options,
            keyboardActions = keyboardActions,
            singleLine = singleLine,
            minLines = minLines,
            visualTransformation = visualTransformation,
            interactionSource = interaction,
            cursorBrush = SolidColor(Brand600),
            decorationBox = decoration
        )
    }
}

/** Campo de varias líneas (instrucciones, comentarios). */
@Composable
fun CletaTextArea(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    isError: Boolean = false,
    rows: Int = 2,
    maxLength: Int? = null
) = CletaInput(
    value = value,
    onValueChange = onValueChange,
    modifier = modifier,
    placeholder = placeholder,
    isError = isError,
    capitalization = KeyboardCapitalization.Sentences,
    singleLine = false,
    minLines = rows,
    maxLength = maxLength,
    height = null
)

/** Contraseña con el botón del ojo para mostrarla u ocultarla. */
@Composable
fun PasswordInput(value: String, onValueChange: (String) -> Unit, modifier: Modifier = Modifier, isError: Boolean = false) {
    var visible by remember { mutableStateOf(false) }
    CletaInput(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        isError = isError,
        keyboardType = KeyboardType.Password,
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        trailing = {
            CletaIconButton(
                icon = if (visible) Lucide.EyeOff else Lucide.Eye,
                label = if (visible) "Ocultar contraseña" else "Mostrar contraseña",
                onClick = { visible = !visible },
                size = 36.dp,
                iconSize = 16.dp,
                tint = Ink2
            )
        }
    )
}

/** Teléfono de Costa Rica: se formatea mientras se escribe (8888-8888). */
@Composable
fun PhoneInput(value: String, onValueChange: (String) -> Unit, modifier: Modifier = Modifier, isError: Boolean = false) {
    CletaInput(
        value = value,
        onValueChange = { onValueChange(formatPhone(it)) },
        modifier = modifier,
        placeholder = "8888-8888",
        isError = isError,
        keyboardType = KeyboardType.Phone,
        cursorAtEnd = true
    )
}

/** Lista desplegable con el mismo aspecto que un campo (el <select> de la web). */
@Composable
fun <T> CletaSelect(
    value: T,
    options: List<Pair<T, String>>,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    var open by remember { mutableStateOf(false) }
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val fieldWidth = maxWidth
        Row(
            Modifier
                .fillMaxWidth()
                .height(44.dp)
                .clip(InputShape)
                .background(White)
                .border(1.dp, LineStrong, InputShape)
                .clickable { open = true }
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(options.firstOrNull { it.first == value }?.second ?: "", style = InputText, modifier = Modifier.weight(1f))
            Icon(Lucide.ChevronDown, contentDescription = null, tint = Ink2, modifier = Modifier.size(16.dp))
        }
        // El menú mide lo mismo que el campo, como el <select> de la web
        DropdownMenu(
            expanded = open,
            onDismissRequest = { open = false },
            modifier = Modifier.width(fieldWidth),
            shape = InputShape,
            containerColor = White
        ) {
            options.forEach { (option, label) ->
                DropdownMenuItem(
                    text = { Text(label, style = MaterialTheme.typography.bodyLarge, color = Ink) },
                    onClick = {
                        onSelect(option)
                        open = false
                    }
                )
            }
        }
    }
}

/** Opción redonda (propina, monto en efectivo, nombre de la dirección): elegida va en negro. */
@Composable
fun ChoicePill(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, height: Dp = 36.dp) {
    Box(
        modifier = modifier
            .height(height)
            .clip(CircleShape)
            .background(if (selected) Ink else Color.Transparent)
            .then(if (selected) Modifier else Modifier.border(1.dp, LineStrong, CircleShape))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = TABULAR_NUMBERS), color = if (selected) White else Ink)
    }
}
