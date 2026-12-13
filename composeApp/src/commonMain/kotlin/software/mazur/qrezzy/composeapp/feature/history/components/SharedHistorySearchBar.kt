package software.mazur.qrezzy.composeapp.feature.history.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ShapeDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import software.mazur.brutalkit.BrutalIconSize
import software.mazur.brutalkit.BrutalSpacing
import software.mazur.brutalkit.BrutalTheme
import software.mazur.qrezzy.composeapp.components.SharedClose
import software.mazur.qrezzy.composeapp.components.SharedSearch
import software.mazur.qrezzy.composeapp.resources.QrezzyRes
import software.mazur.qrezzy.composeapp.resources.accessibility_clear_search
import software.mazur.qrezzy.composeapp.resources.history_search_placeholder

@Composable
fun SharedHistorySearchBar(query: String, onQueryChange: (String) -> Unit, onClearClick: () -> Unit, enabled: Boolean = true) {
    var isFocused by remember { mutableStateOf(false) }
    val borderColor = if (isFocused && enabled) BrutalTheme.accents.purple else MaterialTheme.colorScheme.surfaceContainer

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else SharedHistorySearchBarDefaults.DISABLED_ALPHA)
            .height(SharedHistorySearchBarDefaults.height)
            .border(
                width = SharedHistorySearchBarDefaults.borderWidth,
                color = borderColor,
                shape = ShapeDefaults.ExtraLarge
            )
            .background(color = MaterialTheme.colorScheme.surface, shape = ShapeDefaults.ExtraLarge)
            .padding(
                start = SharedHistorySearchBarDefaults.horizontalPadding,
                end = SharedHistorySearchBarDefaults.horizontalPadding / 2
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = SharedSearch,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(BrutalIconSize.Size24)
        )
        BasicTextField(
            value = query,
            onValueChange = onQueryChange,
            enabled = enabled,
            singleLine = true,
            cursorBrush = SolidColor(BrutalTheme.accents.mint),
            textStyle = MaterialTheme.typography.bodyMedium.copy(
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Medium
            ),
            modifier = Modifier
                .weight(SharedHistorySearchBarDefaults.TEXT_FIELD_WEIGHT)
                .padding(horizontal = SharedHistorySearchBarDefaults.textHorizontalPadding)
                .onFocusChanged { state -> isFocused = state.isFocused },
            decorationBox = { innerTextField ->
                if (query.isBlank()) {
                    Text(
                        text = stringResource(QrezzyRes.string.history_search_placeholder),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                }
                innerTextField()
            }
        )

        if (query.isNotBlank()) {
            IconButton(onClick = onClearClick) {
                Icon(
                    imageVector = SharedClose,
                    contentDescription = stringResource(QrezzyRes.string.accessibility_clear_search),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(BrutalIconSize.Size24)
                )
            }
        }
    }
}

private object SharedHistorySearchBarDefaults {
    val height = 48.dp
    val borderWidth = 1.5.dp
    val horizontalPadding = BrutalSpacing.Space12
    val textHorizontalPadding = BrutalSpacing.Space10
    const val DISABLED_ALPHA = 0.4f
    const val TEXT_FIELD_WEIGHT = 1f
}
