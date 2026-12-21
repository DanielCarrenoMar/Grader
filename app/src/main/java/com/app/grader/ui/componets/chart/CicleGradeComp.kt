package com.app.grader.ui.componets.chart

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.app.grader.core.lib.gradeColor
import com.app.grader.domain.types.GradeValue

@Composable
fun CircleGrade(
    modifier: Modifier = Modifier,
    gradeValue: GradeValue,
    textStyle: TextStyle = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
    symbolTextStyle: TextStyle = MaterialTheme.typography.bodySmall,
    radius: Dp = 40.dp,
    isPercentage: Boolean = false,
    suggestedGradeValue: GradeValue? = null,
) {
    if (radius < 0.dp) throw IllegalArgumentException("Radius must be positive")

    val colorOnBase = gradeColor(gradeValue)
    val isShowingSuggestion = gradeValue.isBlank() && suggestedGradeValue != null
    val textGrade = when {
        isShowingSuggestion -> suggestedGradeValue.toString()
        gradeValue.isBlank() -> "--"
        else -> gradeValue.toString()
    }
    val showPercentageSymbol = isPercentage && (isShowingSuggestion || !gradeValue.isBlank())
    val contentAlpha = if (isShowingSuggestion) 0.5f else 1f

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(radius * 2)
            .drawBehind {
                drawCircle(
                    colorOnBase,
                    radius = radius.toPx(),
                )
            }
            .then(modifier)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.alpha(contentAlpha)
        ) {
            Text(
                textGrade,
                style = textStyle,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.surface,
            )
            if (showPercentageSymbol) {
                Text(
                    text = "%",
                    style = symbolTextStyle,
                    color = MaterialTheme.colorScheme.surface,
                )
            }
        }
    }
}
