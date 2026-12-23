package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.InkColor
import com.example.data.parseHexColor
import com.example.ui.theme.BrandBookLeft
import com.example.ui.theme.BrandBookLeftFold
import com.example.ui.theme.BrandBookRight
import com.example.ui.theme.BrandBookRightFold
import com.example.ui.theme.BrandWordmarkMint
import com.example.ui.theme.EstudaProThemeDefaults

/**
 * Exact open-book BrandMark from components/estudapro/brand-mark.tsx
 */
@Composable
fun FocoBrandMark(
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
    containerColor: Color = Color.Transparent,
    showContainer: Boolean = false
) {
    val book: @Composable () -> Unit = {
        Canvas(modifier = Modifier.size(width = size, height = size * (32f / 36f))) {
            val sx = this.size.width / 36f
            val sy = this.size.height / 32f

            // Left page: M2 3Q11 2 17 9V30Q11 25 2 25Z
            val leftPage = Path().apply {
                moveTo(2f * sx, 3f * sy)
                quadraticTo(11f * sx, 2f * sy, 17f * sx, 9f * sy)
                lineTo(17f * sx, 30f * sy)
                quadraticTo(11f * sx, 25f * sy, 2f * sx, 25f * sy)
                close()
            }
            drawPath(leftPage, color = BrandBookLeft)

            // Right page: M34 3Q25 2 19 9V30Q25 25 34 25Z
            val rightPage = Path().apply {
                moveTo(34f * sx, 3f * sy)
                quadraticTo(25f * sx, 2f * sy, 19f * sx, 9f * sy)
                lineTo(19f * sx, 30f * sy)
                quadraticTo(25f * sx, 25f * sy, 34f * sx, 25f * sy)
                close()
            }
            drawPath(rightPage, color = BrandBookRight)

            // Left fold shadow: M2 3L17 30Q11 25 2 25Z
            val leftFold = Path().apply {
                moveTo(2f * sx, 3f * sy)
                lineTo(17f * sx, 30f * sy)
                quadraticTo(11f * sx, 25f * sy, 2f * sx, 25f * sy)
                close()
            }
            drawPath(leftFold, color = BrandBookLeftFold)

            // Right fold shadow: M34 3L19 30Q25 25 34 25Z
            val rightFold = Path().apply {
                moveTo(34f * sx, 3f * sy)
                lineTo(19f * sx, 30f * sy)
                quadraticTo(25f * sx, 25f * sy, 34f * sx, 25f * sy)
                close()
            }
            drawPath(rightFold, color = BrandBookRightFold)
        }
    }

    if (showContainer) {
        Box(
            modifier = modifier
                .size(size)
                .clip(RoundedCornerShape(size * 0.25f))
                .background(containerColor),
            contentAlignment = Alignment.Center
        ) {
            book()
        }
    } else {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            book()
        }
    }
}

/**
 * Exact EstudaPro Wordmark from components/estudapro/brand-mark.tsx:
 * serif-styled "EstudaPro" with the slanted mint (#46ebbe) highlight bar behind "Pro".
 */
@Composable
fun EstudaProWordmark(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onBackground,
    fontSize: TextUnit = 21.sp,
    highlightColor: Color = BrandWordmarkMint
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = buildAnnotatedString {
                withStyle(
                    SpanStyle(
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        color = color,
                        letterSpacing = (-0.6).sp
                    )
                ) {
                    append("Estuda")
                }
            },
            fontSize = fontSize,
            maxLines = 1
        )
        Box(
            modifier = Modifier
                .drawBehind {
                    val h = this.size.height
                    val w = this.size.width
                    val bar = Path().apply {
                        moveTo(2f, h * 0.62f)
                        lineTo(w + 6f, h * 0.62f)
                        lineTo(w + 1f, h * 0.90f)
                        lineTo(-3f, h * 0.90f)
                        close()
                    }
                    drawPath(bar, color = highlightColor)
                }
        ) {
            Text(
                text = "Pro",
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                fontSize = fontSize,
                letterSpacing = (-0.6).sp,
                color = color,
                maxLines = 1
            )
        }
    }
}

@Composable
fun PaperCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    contentPadding: Dp = 16.dp,
    cornerRadius: Dp = 18.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val border = BorderStroke(1.dp, borderColor)
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier.fillMaxWidth(),
            shape = shape,
            color = containerColor,
            border = border,
            tonalElevation = 0.dp
        ) {
            Column(modifier = Modifier.padding(contentPadding), content = content)
        }
    } else {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = shape,
            color = containerColor,
            border = border,
            tonalElevation = 0.dp
        ) {
            Column(modifier = Modifier.padding(contentPadding), content = content)
        }
    }
}

@Composable
fun FunctionTag(
    label: String,
    accent: Color,
    container: Color,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(container)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(14.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun SubjectDotBadge(
    name: String,
    hexColor: String,
    modifier: Modifier = Modifier
) {
    val color = parseHexColor(hexColor)
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(color.copy(alpha = 0.12f))
            .padding(horizontal = 9.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = name,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun EmptyStatePanel(
    icon: ImageVector,
    title: String,
    description: String,
    accent: Color,
    container: Color,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    PaperCard(
        modifier = modifier,
        contentPadding = 28.dp
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(container),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(28.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(6.dp))
                Button(
                    onClick = onAction,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accent)
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}

@Composable
fun InkColorPickerRow(
    selected: InkColor,
    onSelect: (InkColor) -> Unit,
    modifier: Modifier = Modifier,
    darkSurface: Boolean = false
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        InkColor.entries.forEach { ink ->
            val isSelected = selected == ink
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(30.dp)
                    .clip(CircleShape)
                    .border(
                        width = if (isSelected) 2.5.dp else 1.dp,
                        color = if (isSelected) {
                            if (darkSurface) Color.White else MaterialTheme.colorScheme.onSurface
                        } else {
                            if (darkSurface) Color.White.copy(alpha = 0.25f) else MaterialTheme.colorScheme.outlineVariant
                        },
                        shape = CircleShape
                    )
                    .clickable { onSelect(ink) }
                    .padding(4.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(ink.fill)
                )
            }
        }
    }
}

@Composable
fun ConfirmDeleteDialog(
    title: String,
    message: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val fn = EstudaProThemeDefaults.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = fn.danger)
            ) {
                Text("Excluir", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
