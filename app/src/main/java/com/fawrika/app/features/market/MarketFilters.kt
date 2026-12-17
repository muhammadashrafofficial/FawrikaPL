package com.fawrika.app.features.market

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fawrika.app.core.designsystem.FplCyan
import com.fawrika.app.core.designsystem.FplGreen
import com.fawrika.app.core.designsystem.FplPurple
import com.fawrika.app.core.designsystem.FplSurface
import com.fawrika.app.core.designsystem.FplText
import com.fawrika.app.core.designsystem.TeamBadgeIcon
import com.fawrika.app.core.model.TeamDto

private data class PositionFilterOption(
    val id: Int,
    val menuLabel: String,
    val chipLabel: String
)

private val PositionOptions = listOf(
    PositionFilterOption(0, "All Positions", "Position: All"),
    PositionFilterOption(1, "Goalkeepers", "Pos: GKP"),
    PositionFilterOption(2, "Defenders", "Pos: DEF"),
    PositionFilterOption(3, "Midfielders", "Pos: MID"),
    PositionFilterOption(4, "Forwards", "Pos: FWD")
)

@Composable
internal fun PositionFilterDropdown(
    selectedPosition: Int,
    onSelectPosition: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val activeOption = remember(selectedPosition) {
        PositionOptions.find { it.id == selectedPosition } ?: PositionOptions.first()
    }
    val isFiltered = selectedPosition != 0

    Box(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(if (isFiltered) FplGreen else FplSurface)
                .border(
                    width = 1.dp,
                    color = if (isFiltered) FplGreen else FplText.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(12.dp)
                )
                .clickable { expanded = true }
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Default.FilterList,
                    contentDescription = null,
                    tint = if (isFiltered) FplPurple else FplGreen,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = activeOption.chipLabel,
                    color = if (isFiltered) FplPurple else FplText,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Default.ArrowDropDown,
                contentDescription = null,
                tint = if (isFiltered) FplPurple else FplText.copy(alpha = 0.7f),
                modifier = Modifier.size(18.dp)
            )
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.background(FplSurface)
        ) {
            PositionOptions.forEach { option ->
                val isSelected = selectedPosition == option.id
                DropdownMenuItem(
                    text = {
                        Text(
                            text = option.menuLabel,
                            color = if (isSelected) FplGreen else FplText,
                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                            fontSize = 13.sp
                        )
                    },
                    onClick = {
                        onSelectPosition(option.id)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
internal fun TeamFilterDropdown(
    selectedTeamFilter: Int,
    teamsMap: Map<Int, TeamDto>,
    sortedTeams: List<TeamDto>,
    onSelectTeamFilter: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedTeamObj = teamsMap[selectedTeamFilter]
    val activeTeamLabel = when {
        selectedTeamFilter == 0 -> "Team: All"
        selectedTeamFilter == -1 -> "Sorted by Team"
        else -> "Club: ${selectedTeamObj?.shortName ?: "Team"}"
    }
    val isTeamActive = selectedTeamFilter != 0

    Box(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(if (isTeamActive) FplCyan else FplSurface)
                .border(
                    width = 1.dp,
                    color = if (isTeamActive) FplCyan else FplText.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(12.dp)
                )
                .clickable { expanded = true }
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                if (selectedTeamObj != null) {
                    TeamBadgeIcon(
                        teamCode = selectedTeamObj.code,
                        teamShort = selectedTeamObj.shortName,
                        modifier = Modifier.size(18.dp)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Groups,
                        contentDescription = null,
                        tint = if (isTeamActive) FplPurple else FplCyan,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = activeTeamLabel,
                    color = if (isTeamActive) FplPurple else FplText,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Default.ArrowDropDown,
                contentDescription = null,
                tint = if (isTeamActive) FplPurple else FplText.copy(alpha = 0.7f),
                modifier = Modifier.size(18.dp)
            )
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier
                .background(FplSurface)
                .heightIn(max = 360.dp)
        ) {
            DropdownMenuItem(
                text = {
                    Text(
                        text = "All Teams (By Points)",
                        color = if (selectedTeamFilter == 0) FplGreen else FplText,
                        fontWeight = if (selectedTeamFilter == 0) FontWeight.ExtraBold else FontWeight.Medium,
                        fontSize = 13.sp
                    )
                },
                onClick = {
                    onSelectTeamFilter(0)
                    expanded = false
                }
            )

            DropdownMenuItem(
                text = {
                    Text(
                        text = "Sort All by Team (A - Z)",
                        color = if (selectedTeamFilter == -1) FplCyan else FplText,
                        fontWeight = if (selectedTeamFilter == -1) FontWeight.ExtraBold else FontWeight.Medium,
                        fontSize = 13.sp
                    )
                },
                onClick = {
                    onSelectTeamFilter(-1)
                    expanded = false
                }
            )

            sortedTeams.forEach { team ->
                val isSelected = selectedTeamFilter == team.id
                DropdownMenuItem(
                    leadingIcon = {
                        TeamBadgeIcon(
                            teamCode = team.code,
                            teamShort = team.shortName,
                            modifier = Modifier.size(26.dp)
                        )
                    },
                    text = {
                        Text(
                            text = team.name,
                            color = if (isSelected) FplGreen else FplText,
                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                            fontSize = 13.sp
                        )
                    },
                    onClick = {
                        onSelectTeamFilter(team.id)
                        expanded = false
                    }
                )
            }
        }
    }
}
