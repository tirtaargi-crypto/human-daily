package com.huly.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp

private val controlShape = RoundedCornerShape(14.dp)

enum class ButtonKind { PRIMARY, SECONDARY }

@Composable
fun HulyButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    kind: ButtonKind = ButtonKind.PRIMARY,
    enabled: Boolean = true,
    loading: Boolean = false,
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val focused by source.collectIsFocusedAsState()
    val c = Huly.colors
    val primary = kind == ButtonKind.PRIMARY
    val content = if (primary) c.onAccent else c.textPrimary
    Box(
        modifier
            .alpha(if (enabled) 1f else .45f)
            .heightIn(min = 48.dp)
            .hulyDepth(controlShape, if (pressed) Depth.PRESSED else Depth.RAISED, if (primary) c.accent else c.surface)
            .then(if (focused) Modifier.border(BorderStroke(2.dp, c.outline), controlShape) else Modifier)
            .clickable(source, null, enabled && !loading, role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (loading) {
            CircularProgressIndicator(
                Modifier.size(20.dp).semantics { contentDescription = "Memuat" },
                color = content, strokeWidth = 2.dp,
            )
        } else {
            Text(text, color = content, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
fun HulyIconButton(
    icon: Int,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val focused by source.collectIsFocusedAsState()
    val c = Huly.colors
    Box(
        modifier
            .alpha(if (enabled) 1f else .45f)
            .size(48.dp)
            .hulyDepth(controlShape, if (pressed) Depth.PRESSED else Depth.RAISED, c.surface)
            .then(if (focused) Modifier.border(2.dp, c.outline, controlShape) else Modifier)
            .clickable(source, null, enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(painterResource(icon), description, Modifier.size(22.dp), tint = c.textPrimary)
    }
}

@Composable
fun HulyTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    enabled: Boolean = true,
    error: String? = null,
    leadingIcon: Int? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    secret: Boolean = false,
    /** More than one makes a box for longer writing that grows with the text. */
    lines: Int = 1,
) {
    val source = remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    val c = Huly.colors
    val ring: Color = when {
        error != null -> c.error
        focused -> c.accent
        else -> c.outline
    }
    Column(modifier.alpha(if (enabled) 1f else .45f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, color = c.textSecondary, style = MaterialTheme.typography.labelMedium)
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            singleLine = lines == 1,
            minLines = lines,
            keyboardOptions = KeyboardOptions(
                keyboardType = keyboardType,
                capitalization = if (lines > 1) KeyboardCapitalization.Sentences else KeyboardCapitalization.None,
            ),
            visualTransformation = if (secret) PasswordVisualTransformation() else VisualTransformation.None,
            interactionSource = source,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = c.textPrimary),
            cursorBrush = SolidColor(c.accent),
            modifier = Modifier.fillMaxWidth().semantics { contentDescription = label },
            decorationBox = { inner ->
                Row(
                    Modifier
                        .heightIn(min = 52.dp)
                        .hulyDepth(controlShape, Depth.PRESSED, c.surface)
                        .border(if (focused) 2.dp else 1.dp, ring, controlShape)
                        .padding(horizontal = 16.dp, vertical = if (lines > 1) 14.dp else 0.dp),
                    verticalAlignment = if (lines > 1) Alignment.Top else Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (leadingIcon != null) {
                        Icon(painterResource(leadingIcon), null, Modifier.size(20.dp), tint = c.textSecondary)
                    }
                    Box(Modifier.weight(1f)) {
                        if (value.isEmpty()) {
                            Text(placeholder, color = c.textSecondary, style = MaterialTheme.typography.bodyLarge)
                        }
                        inner()
                    }
                }
            },
        )
        if (error != null) Text(error, color = c.error, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
fun HulySearchField(value: String, onValueChange: (String) -> Unit, modifier: Modifier = Modifier) =
    HulyTextField(value, onValueChange, "Cari", modifier, leadingIcon = R.drawable.ic_search)

/** Segmented control, also used as tab navigation inside modules. */
@Composable
fun HulyTabs(
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Huly.colors
    Row(
        modifier.fillMaxWidth()
            .hulyDepth(controlShape, Depth.PRESSED, c.pressed)
            .padding(4.dp)
            .selectableGroup(),
    ) {
        options.forEachIndexed { index, label ->
            val active = index == selected
            Box(
                Modifier.weight(1f)
                    .heightIn(min = 48.dp)
                    .then(if (active) Modifier.hulyDepth(RoundedCornerShape(11.dp), Depth.RAISED, c.accentSoft) else Modifier)
                    .selectable(active, role = Role.Tab) { onSelect(index) }
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    color = if (active) c.textPrimary else c.textSecondary,
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

@Composable
private fun OptionRow(label: String, modifier: Modifier, control: @Composable () -> Unit) {
    Row(
        modifier.fillMaxWidth().heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(label, Modifier.weight(1f), color = Huly.colors.textPrimary, style = MaterialTheme.typography.bodyLarge)
        control()
    }
}

@Composable
fun HulySwitch(label: String, checked: Boolean, onChange: (Boolean) -> Unit, enabled: Boolean = true) =
    OptionRow(label, Modifier.toggleable(checked, enabled, Role.Switch, onValueChange = onChange)) {
        Switch(checked, null, enabled = enabled)
    }

@Composable
fun HulyCheckbox(label: String, checked: Boolean, onChange: (Boolean) -> Unit, enabled: Boolean = true) =
    OptionRow(label, Modifier.toggleable(checked, enabled, Role.Checkbox, onValueChange = onChange)) {
        Checkbox(checked, null, enabled = enabled)
    }

@Composable
fun HulyRadio(label: String, selected: Boolean, onSelect: () -> Unit, enabled: Boolean = true) =
    OptionRow(label, Modifier.selectable(selected, enabled, Role.RadioButton, onClick = onSelect)) {
        RadioButton(selected, null, enabled = enabled)
    }

@Composable
fun HulyDropdown(options: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    var open by remember { mutableStateOf(false) }
    Box(modifier.sizeIn(minWidth = 160.dp)) {
        HulyButton(options[selected] + "  ▾", { open = true }, kind = ButtonKind.SECONDARY)
        DropdownMenu(open, { open = false }) {
            options.forEachIndexed { index, label ->
                DropdownMenuItem(text = { Text(label) }, onClick = { onSelect(index); open = false })
            }
        }
    }
}
