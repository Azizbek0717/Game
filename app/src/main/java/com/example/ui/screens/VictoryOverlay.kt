package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.game.GameSnapshot
import com.example.ui.theme.ArenaBorder
import com.example.ui.theme.ArenaDeepNavy
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.ArenaVoid
import com.example.ui.theme.BlazeOrange
import com.example.ui.theme.BlazeRed
import com.example.ui.theme.ChakraPetchFamily
import com.example.ui.theme.IceCyan
import com.example.ui.theme.IceMist
import com.example.ui.theme.IceWhite
import com.example.ui.theme.RussoOneFamily
import com.example.ui.theme.TrophyGold
import com.example.ui.theme.VictoryEmerald

@Composable
fun VictoryOverlay(
    snapshot: GameSnapshot,
    isTwoPlayer: Boolean,
    isNewRecordSpeed: Boolean,
    onRematch: () -> Unit,
    onMenu: () -> Unit,
    modifier: Modifier = Modifier
) {
    val player1Won = snapshot.winner == 1
    val accent = when {
        isTwoPlayer && player1Won -> IceCyan
        isTwoPlayer && !player1Won -> BlazeOrange
        player1Won -> TrophyGold
        else -> BlazeRed
    }
    val title = when {
        isTwoPlayer && player1Won -> stringResource(R.string.victory_p1)
        isTwoPlayer -> stringResource(R.string.victory_p2)
        player1Won -> stringResource(R.string.victory_you)
        else -> stringResource(R.string.victory_defeat)
    }

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_championship_cup_1798320877083)
    } else null

    val infinite = rememberInfiniteTransition(label = "victory_glow")
    val cupScale by infinite.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cup_pulse"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ArenaVoid.copy(alpha = 0.78f))
            .clickable(enabled = true, onClick = {}),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(30.dp),
            color = ArenaDeepNavy.copy(alpha = 0.96f),
            border = BorderStroke(1.5.dp, accent.copy(alpha = 0.65f)),
            modifier = Modifier
                .padding(22.dp)
                .fillMaxWidth()
                .widthIn(max = 380.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Glowing Trophy Artwork
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(136.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(134.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(accent.copy(alpha = 0.42f), Color.Transparent)
                                )
                            )
                    )
                    AsyncImage(
                        model = R.drawable.img_championship_cup_1798320877083,
                        contentDescription = stringResource(R.string.cd_trophy),
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(116.dp)
                            .scale(cupScale)
                            .clip(CircleShape)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = title,
                    style = MaterialTheme.typography.displayMedium.copy(
                        fontFamily = RussoOneFamily,
                        fontSize = if (isTwoPlayer) 26.sp else 34.sp,
                        letterSpacing = 1.8.sp
                    ),
                    color = accent,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Final Score Display
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = snapshot.p1Score.toString(),
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontFamily = RussoOneFamily,
                            fontSize = 48.sp
                        ),
                        color = IceCyan
                    )
                    Text(
                        text = ":",
                        style = MaterialTheme.typography.displayMedium,
                        color = IceMist
                    )
                    Text(
                        text = snapshot.p2Score.toString(),
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontFamily = RussoOneFamily,
                            fontSize = 48.sp
                        ),
                        color = BlazeOrange
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Match Stats Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MatchStatCard(
                        icon = Icons.Rounded.Bolt,
                        tint = if (isNewRecordSpeed) TrophyGold else IceCyan,
                        value = "${snapshot.maxSpeedKmh}",
                        label = stringResource(R.string.stat_fastest),
                        modifier = Modifier.weight(1f)
                    )
                    MatchStatCard(
                        icon = Icons.Rounded.Shield,
                        tint = VictoryEmerald,
                        value = snapshot.p1Saves.toString(),
                        label = stringResource(R.string.stat_saves),
                        modifier = Modifier.weight(1f)
                    )
                    MatchStatCard(
                        icon = Icons.Rounded.LocalFireDepartment,
                        tint = BlazeOrange,
                        value = snapshot.p1Slapshots.toString(),
                        label = stringResource(R.string.stat_slapshots),
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(22.dp))

                OverlayActionButton(
                    text = stringResource(R.string.btn_rematch),
                    icon = Icons.Rounded.Refresh,
                    primary = true,
                    testTag = "rematch_button",
                    onClick = onRematch
                )
                Spacer(modifier = Modifier.height(10.dp))
                OverlayActionButton(
                    text = stringResource(R.string.btn_menu),
                    icon = Icons.Rounded.Home,
                    primary = false,
                    testTag = "victory_menu_button",
                    onClick = onMenu
                )
            }
        }
    }
}

@Composable
private fun MatchStatCard(
    icon: ImageVector,
    tint: Color,
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ArenaSurface.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, ArenaBorder.copy(alpha = 0.7f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = ChakraPetchFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = IceWhite
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = IceMist.copy(alpha = 0.82f),
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}
