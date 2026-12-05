// ==========================================
// File: TransferShareCard.kt
// كارت الشير: كارت اللاعب الخارج + سهم مرسوم بإيد + كارت اللاعب الداخل
// ==========================================

package com.example.fawrikapl.features.home.transfers

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.example.fawrikapl.core.designsystem.TeamKitIcon
import com.example.fawrikapl.core.localization.AppStrings
import com.example.fawrikapl.ui.theme.FplCyan
import com.example.fawrikapl.ui.theme.FplGreen
import com.example.fawrikapl.ui.theme.FplPink
import com.example.fawrikapl.ui.theme.FplSurface
import com.example.fawrikapl.ui.theme.FplText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

private val ShareBg = Color(0xFF0A0A0A)
private val ShareSummaryBg = Color(0xFF1A1A1E)

/** تحويل واحد جاهز للعرض في صورة المشاركة. */
data class ShareMove(
    val outId: Int,
    val outName: String,
    val outSub: String,
    val outPriceTenths: Int,
    val outTeamCode: Int?,
    val outTeamShort: String,
    val outIsGoalkeeper: Boolean,
    val outXPts: Double,
    val outDifficulties: List<Int>,
    val inName: String,
    val inSub: String,
    val inPriceTenths: Int,
    val inTeamCode: Int?,
    val inTeamShort: String,
    val inIsGoalkeeper: Boolean,
    val inXPts: Double,
    val inDifficulties: List<Int>
)

private fun shareMoney(tenths: Int): String = String.format(Locale.US, "£%.1fm", tenths / 10.0)
private fun shareDecimal(v: Double): String = String.format(Locale.US, "%.1f", v)
private fun shareSigned(v: Double): String = (if (v >= 0) "+" else "") + shareDecimal(v)

/** ارتفاع صورة تحويل واحد. */
fun moveCardHeightDp(): Int = 470

/**
 * سهم التبديل مرسوم بإيد: خطين منحنيين بموجة خفيفة، رأس سهم بخطين،
 * وتمريرة تانية باهتة زي القلم اللي عدّى على الخط مرتين.
 */
@Composable
fun HandDrawnSwapArrow(
    modifier: Modifier = Modifier,
    color: Color = FplCyan
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val main = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val ghost = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)

        val topCurve = Path().apply {
            moveTo(w * 0.06f, h * 0.31f)
            cubicTo(w * 0.32f, h * 0.12f, w * 0.60f, h * 0.37f, w * 0.94f, h * 0.20f)
        }
        val bottomCurve = Path().apply {
            moveTo(w * 0.94f, h * 0.73f)
            cubicTo(w * 0.66f, h * 0.52f, w * 0.33f, h * 0.80f, w * 0.06f, h * 0.61f)
        }
        val topHead = Path().apply {
            moveTo(w * 0.94f, h * 0.20f)
            lineTo(w * 0.75f, h * 0.09f)
            moveTo(w * 0.94f, h * 0.20f)
            lineTo(w * 0.79f, h * 0.35f)
        }
        val bottomHead = Path().apply {
            moveTo(w * 0.06f, h * 0.61f)
            lineTo(w * 0.25f, h * 0.50f)
            moveTo(w * 0.06f, h * 0.61f)
            lineTo(w * 0.21f, h * 0.75f)
        }

        translate(left = 0.8.dp.toPx(), top = -0.8.dp.toPx()) {
            drawPath(topCurve, color = color.copy(alpha = 0.30f), style = ghost)
        }
        translate(left = -0.8.dp.toPx(), top = 0.8.dp.toPx()) {
            drawPath(bottomCurve, color = color.copy(alpha = 0.30f), style = ghost)
        }
        drawPath(topCurve, color = color, style = main)
        drawPath(bottomCurve, color = color, style = main)
        drawPath(topHead, color = color, style = main)
        drawPath(bottomHead, color = color, style = main)
    }
}

@Composable
fun TransferMoveShareCard(
    strings: AppStrings,
    gw: Int,
    teamName: String,
    move: ShareMove,
    lookaheadGws: Int = 4
) {
    Column(modifier = Modifier.fillMaxWidth().background(ShareBg)) {
        Box(modifier = Modifier.fillMaxWidth().height(4.dp).background(FplCyan))

        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp)) {
            ShareHeader(strings = strings, gw = gw, teamName = teamName, lookaheadGws = lookaheadGws)

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = FplText.copy(alpha = 0.08f))
            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = strings.trPlannedMoves.uppercase(),
                color = FplText.copy(alpha = 0.45f),
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            SwapPairRow(move = move, strings = strings, compact = false)

            Spacer(modifier = Modifier.height(12.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(ShareSummaryBg)
                    .padding(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "xPts ${shareDecimal(move.outXPts)} → ${shareDecimal(move.inXPts)}",
                        color = FplText.copy(alpha = 0.7f),
                        fontSize = 10.sp,
                        modifier = Modifier.weight(1f),
                        maxLines = 1
                    )
                    Text(
                        text = "${shareSigned(move.inXPts - move.outXPts)} pts",
                        color = FplGreen,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                val diff = move.outPriceTenths - move.inPriceTenths
                Text(
                    text = when {
                        diff > 0 -> strings.trSaves(shareMoney(diff))
                        diff < 0 -> strings.trCosts(shareMoney(-diff))
                        else -> ""
                    },
                    color = if (diff >= 0) FplGreen else FplPink,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            ShareFooter(strings = strings)
        }
    }
}

@Composable
private fun ShareHeader(
    strings: AppStrings,
    gw: Int,
    teamName: String,
    lookaheadGws: Int
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "FAWRIKA",
                color = FplCyan,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.2.sp
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = strings.trTitle,
                color = FplText,
                fontSize = 23.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = if (teamName.isBlank()) {
                    "${strings.chipGwWord} $gw"
                } else {
                    "${strings.chipGwWord} $gw  ·  $teamName"
                },
                color = FplText.copy(alpha = 0.55f),
                fontSize = 10.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .border(1.5.dp, FplCyan.copy(alpha = 0.55f), RoundedCornerShape(50))
                .padding(horizontal = 12.dp, vertical = 5.dp)
        ) {
            Text(
                text = strings.trLookahead(lookaheadGws),
                color = FplCyan,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun ShareFooter(strings: AppStrings) {
    Spacer(modifier = Modifier.height(14.dp))
    HorizontalDivider(color = FplText.copy(alpha = 0.08f))
    Spacer(modifier = Modifier.height(8.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = strings.trDisclaimer,
            color = FplText.copy(alpha = 0.4f),
            fontSize = 8.5.sp,
            modifier = Modifier.weight(1f),
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = strings.trMadeWith,
            color = FplCyan.copy(alpha = 0.9f),
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

/** كارت اللاعب الخارج + السهم المرسوم + كارت اللاعب الداخل. */
@Composable
private fun SwapPairRow(move: ShareMove, strings: AppStrings, compact: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PlayerMiniCard(
            tag = strings.trOut,
            tagColor = FplPink,
            name = move.outName,
            sub = move.outSub,
            priceTenths = move.outPriceTenths,
            priceColor = FplText.copy(alpha = 0.9f),
            xPts = move.outXPts,
            difficulties = move.outDifficulties,
            teamCode = move.outTeamCode,
            teamShort = move.outTeamShort,
            isGoalkeeper = move.outIsGoalkeeper,
            compact = compact,
            highlight = false,
            modifier = Modifier.weight(1f)
        )
        HandDrawnSwapArrow(
            modifier = Modifier
                .padding(horizontal = if (compact) 4.dp else 8.dp)
                .size(
                    width = if (compact) 30.dp else 44.dp,
                    height = if (compact) 26.dp else 44.dp
                )
        )
        PlayerMiniCard(
            tag = strings.trIn,
            tagColor = FplGreen,
            name = move.inName,
            sub = move.inSub,
            priceTenths = move.inPriceTenths,
            priceColor = FplGreen,
            xPts = move.inXPts,
            difficulties = move.inDifficulties,
            teamCode = move.inTeamCode,
            teamShort = move.inTeamShort,
            isGoalkeeper = move.inIsGoalkeeper,
            compact = compact,
            highlight = true,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun PlayerMiniCard(
    tag: String,
    tagColor: Color,
    name: String,
    sub: String,
    priceTenths: Int,
    priceColor: Color,
    xPts: Double,
    difficulties: List<Int>,
    teamCode: Int?,
    teamShort: String,
    isGoalkeeper: Boolean,
    compact: Boolean,
    highlight: Boolean,
    modifier: Modifier = Modifier
) {
    val radius = if (compact) 12.dp else 14.dp
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(radius))
            .background(FplSurface)
            .then(
                if (highlight) {
                    Modifier.border(1.2.dp, FplGreen.copy(alpha = 0.55f), RoundedCornerShape(radius))
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 8.dp, vertical = if (compact) 7.dp else 9.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(4.dp))
                .background(tagColor.copy(alpha = 0.2f))
                .padding(horizontal = 7.dp, vertical = 2.dp)
        ) {
            Text(
                text = tag,
                color = tagColor,
                fontSize = 7.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
            )
        }
        Spacer(modifier = Modifier.height(if (compact) 4.dp else 6.dp))
        TeamKitIcon(
            teamCode = teamCode,
            teamShort = teamShort,
            isGoalkeeper = isGoalkeeper,
            modifier = Modifier.size(if (compact) 34.dp else 46.dp)
        )
        Spacer(modifier = Modifier.height(if (compact) 4.dp else 6.dp))
        Text(
            text = name,
            color = FplText,
            fontSize = if (compact) 11.5.sp else 12.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        Text(
            text = sub,
            color = FplText.copy(alpha = 0.55f),
            fontSize = if (compact) 8.5.sp else 9.sp,
            lineHeight = if (compact) 11.sp else 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = shareMoney(priceTenths),
            color = priceColor,
            fontSize = if (compact) 11.5.sp else 12.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
        if (!compact) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "xPts ${shareDecimal(xPts)}",
                color = FplText.copy(alpha = 0.6f),
                fontSize = 9.5.sp,
                maxLines = 1
            )
        }
        if (difficulties.isNotEmpty()) {
            Spacer(modifier = Modifier.height(if (compact) 4.dp else 5.dp))
            DifficultyPills(difficulties)
        }
    }
}

/**
 * يحفظ الصورة في الكاش ويفتح شيت المشاركة.
 * بيستخدم نفس الـFileProvider الموجود في المانيفست (applicationId.fileprovider).
 */
suspend fun shareTransferPlanImage(context: Context, bitmap: Bitmap, chooserTitle: String) {
    withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "shared_pitch").apply { mkdirs() }
        dir.listFiles()
            ?.filter {
                it.name.startsWith("transfer_plan_") &&
                    System.currentTimeMillis() - it.lastModified() > 24 * 60 * 60_000L
            }
            ?.forEach { it.delete() }
        val file = File(dir, "transfer_plan_${System.currentTimeMillis()}.png")
        file.outputStream().use { out -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, out) }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            clipData = ClipData.newRawUri("Transfer plan", uri)
        }
        withContext(Dispatchers.Main) {
            context.startActivity(Intent.createChooser(send, chooserTitle))
        }
    }
}
