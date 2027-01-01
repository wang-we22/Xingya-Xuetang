package com.englishstar.android.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

/** 田字格：红色外框 + 虚线横竖中线，中间显示大号生字 */
@Composable
fun TianZiGeBox(
    char: String,
    modifier: Modifier = Modifier,
    boxSize: Dp = 120.dp,
    showChar: Boolean = true
) {
    val gridColor = Color(0xFFD9534F)
    Box(
        modifier = modifier.size(boxSize),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val strokeW = 1.6.dp.toPx()
            drawRect(color = gridColor, style = Stroke(strokeW))
            val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 7f), 0f)
            drawLine(
                gridColor.copy(alpha = 0.55f),
                Offset(w / 2f, 0f),
                Offset(w / 2f, h),
                strokeWidth = 1.dp.toPx(),
                pathEffect = dash
            )
            drawLine(
                gridColor.copy(alpha = 0.55f),
                Offset(0f, h / 2f),
                Offset(w, h / 2f),
                strokeWidth = 1.dp.toPx(),
                pathEffect = dash
            )
        }
        if (showChar && char.isNotEmpty()) {
            Text(
                char,
                fontSize = (boxSize.value * 0.70f).sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF1F1F1F),
                textAlign = TextAlign.Center
            )
        }
    }
}

/** 生字田字格弹窗：大号田字格 + 拼音 + 部首组词提示 */
@Composable
fun TianZiGeDialog(word: WordItem, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 2.dp
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "田字格练写",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold
                )
                TianZiGeBox(word.word.take(1), boxSize = 220.dp)
                Text(
                    word.pinyin,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    word.tip,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Text(
                    "提示：先在田字格里观察字的位置，再在纸上按正确笔顺写一写。逐笔笔顺动画需要额外接入笔顺字库，当前版本暂未内置。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                SquishButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                    Text("关闭", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// ---------- 数字竖式计算展示 ----------

data class MathExpr(val a: BigDecimal, val op: Char, val b: BigDecimal, val result: BigDecimal?) {
    val aText: String = a.stripTrailingZeros().toPlainString()
    val bText: String = b.stripTrailingZeros().toPlainString()
    val resultText: String = (result ?: BigDecimal.ZERO).stripTrailingZeros().toPlainString()
    val expression: String = "$aText $op $bText = $resultText"
}

private val MATH_EXPR_REGEX = Regex("""(\d+(?:\.\d+)?)\s*([+\-×xX*÷/])\s*(\d+(?:\.\d+)?)""")

/**
 * 从单元要点文字里提取可计算的算式，例如 5+3、4×3=12、80÷20、3.6+2.45。
 */
fun extractMathExprs(text: String): List<MathExpr> {
    val out = ArrayList<MathExpr>()
    MATH_EXPR_REGEX.findAll(text).forEach { m ->
        val a = m.groupValues[1].toBigDecimalOrNull() ?: return@forEach
        val rawOp = m.groupValues[2][0]
        val b = m.groupValues[3].toBigDecimalOrNull() ?: return@forEach
        val op = when (rawOp) {
            'x', 'X', '*' -> '×'
            '/' -> '÷'
            else -> rawOp
        }
        val res: BigDecimal? = try {
            when (op) {
                '+' -> a.add(b)
                '-' -> a.subtract(b)
                '×' -> a.multiply(b)
                '÷' -> if (b.compareTo(BigDecimal.ZERO) == 0) null else a.divide(b, MathContext(10)).stripTrailingZeros()
                else -> null
            }
        } catch (_: Throwable) {
            null
        }
        val key = "${a.toPlainString()}${op}${b.toPlainString()}"
        if (out.none { "${it.a.toPlainString()}${it.op}${it.b.toPlainString()}" == key }) {
            out.add(MathExpr(a, op, b, res))
        }
    }
    return out
}

/** 竖式计算卡片：加减乘按位对齐列竖式，除法用长除法格式（整数时）或横式 */
@Composable
fun VerticalCalcCard(expr: MathExpr, modifier: Modifier = Modifier) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ) {
                    Text(
                        "竖式演示",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }
                Text(
                    expr.expression,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(start = 10.dp)
                )
            }
            if (expr.op == '÷' && expr.result != null) {
                VerticalDivision(expr)
            } else if (expr.op == '÷') {
                Text("除数不能为 0", style = MaterialTheme.typography.bodyMedium)
            } else {
                VerticalAddSubMul(expr)
            }
        }
    }
}

@Composable
private fun VerticalAddSubMul(expr: MathExpr) {
    val mono = FontFamily.Monospace
    val digitStyle = MaterialTheme.typography.titleLarge.copy(
        fontFamily = mono,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.5.sp
    )
    Column(
        modifier = Modifier
            .widthIn(min = 120.dp)
            .padding(start = 8.dp),
        horizontalAlignment = Alignment.End
    ) {
        Text(expr.aText, style = digitStyle)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                when (expr.op) {
                    '-' -> "−"
                    else -> expr.op.toString()
                },
                style = digitStyle,
                modifier = Modifier.width(26.dp),
                textAlign = TextAlign.Center
            )
            Text(expr.bText, style = digitStyle)
        }
        HorizontalDivider(
            modifier = Modifier.width(104.dp),
            thickness = 2.5.dp,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            expr.resultText,
            style = digitStyle,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun VerticalDivision(expr: MathExpr) {
    val mono = FontFamily.Monospace
    val digitStyle = MaterialTheme.typography.titleLarge.copy(
        fontFamily = mono,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.5.sp
    )
    val isInt = expr.a.stripTrailingZeros().scale() <= 0 && expr.b.stripTrailingZeros().scale() <= 0
    if (isInt && expr.b.toLong() != 0L) {
        val dividend = expr.a.toLong()
        val divisor = expr.b.toLong()
        val quotient = dividend / divisor
        val remainder = dividend % divisor
        Column(
            modifier = Modifier.padding(start = 8.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Row {
                Text(" ".repeat(divisor.toString().length + 2), style = digitStyle)
                Text(quotient.toString(), style = digitStyle, color = MaterialTheme.colorScheme.primary)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(divisor.toString(), style = digitStyle)
                Text(") ", style = digitStyle)
                Column {
                    Text(dividend.toString(), style = digitStyle)
                    HorizontalDivider(
                        modifier = Modifier.width((dividend.toString().length * 16 + 8).dp),
                        thickness = 2.5.dp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        if (remainder == 0L) "0" else "$remainder",
                        style = digitStyle,
                        color = if (remainder == 0L) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.error
                    )
                }
            }
            if (remainder != 0L) {
                Text(
                    "商 $quotient，余 $remainder",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    } else {
        Text(
            "除法竖式（小数/除不尽）可先列横式：${expr.aText} ÷ ${expr.bText} = ${expr.resultText}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
