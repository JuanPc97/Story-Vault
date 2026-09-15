package com.shadow.storyvault.ui.events

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.ChangeHistory
import androidx.compose.material.icons.outlined.Diversity3
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.FlashOn
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Handshake
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.HourglassBottom
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MilitaryTech
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.QuestionMark
import androidx.compose.material.icons.outlined.RocketLaunch
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.SportsKabaddi
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.TheaterComedy
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VolunteerActivism
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.outlined.WavingHand
import androidx.compose.material.icons.outlined.Whatshot
import androidx.compose.ui.graphics.vector.ImageVector
import com.shadow.storyvault.domain.EventTypeKind

fun EventTypeKind.icon(): ImageVector = when (this) {
    EventTypeKind.FIGHT -> Icons.Outlined.SportsKabaddi
    EventTypeKind.BATTLE -> Icons.Outlined.MilitaryTech
    EventTypeKind.CHASE -> Icons.Outlined.Bolt
    EventTypeKind.ATTACK -> Icons.Outlined.Whatshot
    EventTypeKind.DEFENSE -> Icons.Outlined.Shield
    EventTypeKind.ESCAPE -> Icons.Outlined.RocketLaunch
    EventTypeKind.VICTORY -> Icons.Outlined.Star
    EventTypeKind.DEFEAT -> Icons.Outlined.Flag
    EventTypeKind.DEATH -> Icons.Outlined.HourglassBottom
    EventTypeKind.LOSS -> Icons.Outlined.WarningAmber
    EventTypeKind.FAREWELL -> Icons.Outlined.WavingHand
    EventTypeKind.ARGUMENT -> Icons.Outlined.Forum
    EventTypeKind.CONFRONTATION -> Icons.Outlined.Gavel
    EventTypeKind.BREAKUP -> Icons.Outlined.Favorite
    EventTypeKind.SACRIFICE -> Icons.Outlined.VolunteerActivism
    EventTypeKind.FIRST_MEETING -> Icons.Outlined.WavingHand
    EventTypeKind.FRIENDSHIP -> Icons.Outlined.Diversity3
    EventTypeKind.ROMANCE -> Icons.Outlined.Favorite
    EventTypeKind.RIVALRY -> Icons.Outlined.LocalFireDepartment
    EventTypeKind.ALLIANCE -> Icons.Outlined.Handshake
    EventTypeKind.BETRAYAL -> Icons.Outlined.Lock
    EventTypeKind.DEVELOPMENT -> Icons.Outlined.Psychology
    EventTypeKind.CHANGE -> Icons.Outlined.SwapHoriz
    EventTypeKind.REVELATION -> Icons.Outlined.Visibility
    EventTypeKind.DISCOVERY -> Icons.Outlined.Search
    EventTypeKind.MYSTERY -> Icons.Outlined.QuestionMark
    EventTypeKind.CLUE -> Icons.Outlined.Key
    EventTypeKind.OMEN -> Icons.Outlined.AutoFixHigh
    EventTypeKind.TWIST -> Icons.Outlined.ChangeHistory
    EventTypeKind.WORLDBUILDING -> Icons.Outlined.Public
    EventTypeKind.NEW_PLACE -> Icons.Outlined.LocationOn
    EventTypeKind.NEW_CHARACTER -> Icons.Outlined.PersonAdd
    EventTypeKind.HISTORICAL -> Icons.Outlined.History
    EventTypeKind.POLITICAL -> Icons.Outlined.Gavel
    EventTypeKind.INTRODUCTION -> Icons.Outlined.Flag
    EventTypeKind.INCIDENT -> Icons.Outlined.FlashOn
    EventTypeKind.OBSTACLE -> Icons.Outlined.Security
    EventTypeKind.ESCALATION -> Icons.AutoMirrored.Outlined.TrendingUp
    EventTypeKind.CLIMAX -> Icons.Outlined.LocalFireDepartment
    EventTypeKind.RESOLUTION -> Icons.Outlined.TheaterComedy
    EventTypeKind.FLASHBACK -> Icons.Outlined.History
    EventTypeKind.TIME_SKIP -> Icons.Outlined.HourglassBottom
    EventTypeKind.CUSTOM -> Icons.Outlined.Explore
}
