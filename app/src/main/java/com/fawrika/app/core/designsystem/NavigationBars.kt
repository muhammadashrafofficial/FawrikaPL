// ==========================================
// File: NavigationBars.kt
// ==========================================

package com.fawrika.app.core.designsystem

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fawrika.app.R
import com.fawrika.app.core.localization.AppLanguage
import com.fawrika.app.core.localization.LocalAppLanguage
import com.fawrika.app.core.localization.LocalAppStrings
import com.fawrika.app.core.localization.tr
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.ui.unit.Dp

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
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        NavigationBar(
            modifier = modifier.fillMaxWidth(),
            containerColor = FplPurple,
            contentColor = Color.White,
            tonalElevation = 3.dp
            // windowInsets الافتراضي بيتعامل مع شريط النظام لوحده
        ) {
            NavTab.entries.filter { it.showInBottomBar }.forEach { tab ->
                val isSelected = currentTab == tab
                NavigationBarItem(
                    selected = isSelected,
                    onClick = { onTabSelected(tab) },
                    icon = {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = null,
                            modifier = Modifier.size(24.dp)
                        )
                    },
                    label = {
                        Text(
                            text = tab.localizedLabel(),
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                            maxLines = 1
                        )
                    },
                    alwaysShowLabel = true,
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = FplGreen,
                        selectedTextColor = FplGreen,
                        unselectedIconColor = Color.White.copy(alpha = 0.6f),
                        unselectedTextColor = Color.White.copy(alpha = 0.6f),
                        indicatorColor = Color.White.copy(alpha = 0.11f)
                    )
                )
            }
        }
    }
}

object FplDimens {
    val BottomBarHeight: Dp = 80.dp
    val BottomBarMargin: Dp = 0.dp
    val ContentBottomGap: Dp = 12.dp
}

@Composable
fun bottomBarContentPadding(): Dp {
    val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    return FplDimens.BottomBarHeight + FplDimens.BottomBarMargin + navInset + FplDimens.ContentBottomGap
}