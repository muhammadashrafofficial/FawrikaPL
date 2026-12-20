// ==========================================
// File: NavigationBars.kt
// ==========================================

package com.fawrika.app.core.designsystem

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fawrika.app.R
import com.fawrika.app.core.localization.AppLanguage
import com.fawrika.app.core.localization.LocalAppLanguage
import com.fawrika.app.core.localization.LocalAppStrings
import com.fawrika.app.core.localization.tr

enum class NavTab(
    val title: String,
    val icon: ImageVector,
    val showInBottomBar: Boolean = true,
    val shortLabel: String = title
) {
    HOME("Home", Icons.Default.Home),
    HUB("Hub", Icons.Default.BarChart),
    BOARDS("Boards", Icons.Default.Folder),

    PITCH("3la nejela", Icons.Default.SportsSoccer),
    LOGIN("Account", Icons.Default.Person),
    MARKET("Players", Icons.Default.Search, showInBottomBar = false);

    @Composable
    fun localizedLabel(): String {
        val strings = LocalAppStrings.current
        val isArabic = LocalAppLanguage.current == AppLanguage.ARABIC
        return when (this) {
            HOME -> strings.navHome
            HUB -> strings.navHub
            BOARDS -> if (isArabic) "قوائمي" else "Boards"
            PITCH -> strings.navPitch
            LOGIN -> strings.navAccount
            MARKET -> strings.navMarket
        }
    }
}

@Composable
fun FplTopAppBar(currentGwName: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 18.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Brush.linearGradient(listOf(FplGreen, FplCyan))),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(R.drawable.logoo),
                    contentDescription = null,
                    modifier = Modifier.background(Color.Black)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = "FAWRIKA",
                    color = FplText,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp,
                    letterSpacing = 1.sp
                )
                Text(
                    text = tr("فانتازي الدوري الإنجليزي", "Premier League"),
                    color = FplGreen,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        Surface(
            color = FplText.copy(alpha = 0.1f),
            shape = RoundedCornerShape(50),
            border = androidx.compose.foundation.BorderStroke(1.dp, FplGreen.copy(alpha = 0.4f))
        ) {
            Text(
                text = currentGwName,
                color = FplGreen,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
            )
        }
    }
}


@Composable
fun FplCompactTopAppBar(title: String, currentGwName: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            color = FplText,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 16.sp,
            letterSpacing = 0.5.sp
        )
        Surface(
            color = FplText.copy(alpha = 0.1f),
            shape = RoundedCornerShape(50),
            border = androidx.compose.foundation.BorderStroke(1.dp, FplGreen.copy(alpha = 0.4f))
        ) {
            Text(
                text = currentGwName,
                color = FplGreen,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
            )
        }
    }
}


@Composable
fun StandardBottomNavigationBar(
    currentTab: NavTab,
    onTabSelected: (NavTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val pillShape = RoundedCornerShape(50)
    val itemShape = RoundedCornerShape(50)
    val visibleTabs = NavTab.entries.filter { it.showInBottomBar }
    val isDark = ThemeState.currentMode == AppThemeMode.DARK
    val containerColor = if (isDark) FplPurple else FplSurface
    val borderColor = FplText.copy(alpha = if (isDark) 0.12f else 0.10f)
    val shadowColor = Color.Black.copy(alpha = if (isDark) 0.55f else 0.20f)
    val inactiveColor = FplText.copy(alpha = if (isDark) 0.58f else 0.55f)

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 14.dp, end = 14.dp, bottom = FplDimens.BottomBarMargin)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(FplDimens.BottomBarHeight)
                    .shadow(
                        elevation = 14.dp,
                        shape = pillShape,
                        ambientColor = shadowColor,
                        spotColor = shadowColor
                    )
                    .clip(pillShape)
                    .background(containerColor)
                    .border(width = 1.dp, color = borderColor, shape = pillShape)
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                visibleTabs.forEach { tab ->
                    val isSelected = currentTab == tab
                    val contentColor by animateColorAsState(
                        targetValue = if (isSelected) FplGreen else inactiveColor,
                        animationSpec = tween(durationMillis = 200),
                        label = "navItemColor"
                    )
                    val bgColor by animateColorAsState(
                        targetValue = if (isSelected) FplGreen.copy(alpha = 0.16f) else Color.Transparent,
                        animationSpec = tween(durationMillis = 200),
                        label = "navItemBg"
                    )
                    val itemBorderColor by animateColorAsState(
                        targetValue = if (isSelected) FplGreen.copy(alpha = 0.42f) else Color.Transparent,
                        animationSpec = tween(durationMillis = 200),
                        label = "navItemBorder"
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(itemShape)
                            .background(bgColor)
                            .border(1.dp, itemBorderColor, itemShape)
                            .clickable(
                                role = Role.Tab,
                                onClick = { onTabSelected(tab) }
                            )
                            .padding(horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.localizedLabel(),
                            tint = contentColor,
                            modifier = Modifier.size(21.dp)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = tab.localizedLabel(),
                            color = contentColor,
                            fontSize = 10.sp,
                            lineHeight = 12.sp,
                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

object FplDimens {
    val BottomBarHeight: Dp = 68.dp
    val BottomBarMargin: Dp = 12.dp
    val ContentBottomGap: Dp = 14.dp
}

@Composable
fun bottomBarContentPadding(): Dp {
    val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    return FplDimens.BottomBarHeight + FplDimens.BottomBarMargin + navInset + FplDimens.ContentBottomGap
}