package com.example.ui.components

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.TeamSettings
import com.example.ui.theme.ArenaBorder
import com.example.ui.theme.ArenaDeepNavy
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.ArenaVoid
import com.example.ui.theme.BlazeOrange
import com.example.ui.theme.ChakraPetchFamily
import com.example.ui.theme.IceCyan
import com.example.ui.theme.IceMist
import com.example.ui.theme.IceWhite
import com.example.ui.theme.RussoOneFamily
import com.example.ui.theme.TrophyGold
import kotlin.math.roundToInt

private val VOLUME_PRESETS = listOf(0, 10, 20, 50, 100)

@Composable
fun SettingsDialog(
    settings: TeamSettings,
    onMusicVolumeChange: (Int) -> Unit,
    onSfxVolumeChange: (Int) -> Unit,
    onToggleHaptics: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onDismiss)
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ArenaVoid.copy(alpha = 0.78f))
            .clickable(enabled = true, onClick = onDismiss),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = ArenaDeepNavy.copy(alpha = 0.97f),
            border = BorderStroke(1.5.dp, IceCyan.copy(alpha = 0.52f)),
            modifier = Modifier
                .padding(horizontal = 20.dp, vertical = 14.dp)
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .clickable(enabled = true, onClick = {})
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = null,
                            tint = IceCyan,
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = stringResource(R.string.settings_title),
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = RussoOneFamily,
                                letterSpacing = 1.6.sp
                            ),
                            color = IceWhite
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("settings_close_icon")
                    ) {
                        Icon(Icons.Rounded.Close, stringResource(R.string.settings_close), tint = IceMist)
                    }
                }

                VolumeControlSection(
                    title = stringResource(R.string.settings_music),
                    icon = Icons.Rounded.MusicNote,
                    volume = settings.musicVolume,
                    accent = IceCyan,
                    sliderTag = "music_volume_slider",
                    presetPrefix = "music_preset",
                    onChange = onMusicVolumeChange
                )

                VolumeControlSection(
                    title = stringResource(R.string.settings_sfx),
                    icon = Icons.Rounded.VolumeUp,
                    volume = settings.sfxVolume,
                    accent = BlazeOrange,
                    sliderTag = "sfx_volume_slider",
                    presetPrefix = "sfx_preset",
                    onChange = onSfxVolumeChange
                )

                // Haptics toggle
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ArenaSurface.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, ArenaBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggleHaptics() }
                        .testTag("settings_haptics_row")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Vibration,
                                contentDescription = null,
                                tint = TrophyGold,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = stringResource(R.string.settings_haptics),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = ChakraPetchFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = IceWhite
                            )
                        }
                        Switch(
                            checked = settings.hapticsEnabled,
                            onCheckedChange = { onToggleHaptics() },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = ArenaVoid,
                                checkedTrackColor = IceCyan,
                                uncheckedThumbColor = IceMist,
                                uncheckedTrackColor = ArenaVoid
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.4.dp, IceWhite.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .background(Brush.horizontalGradient(listOf(Color(0xFF0088EE), IceCyan)))
                        .clickable(onClick = onDismiss)
                        .testTag("settings_done_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = stringResource(R.string.settings_close),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = RussoOneFamily,
                                letterSpacing = 1.6.sp
                            ),
                            color = ArenaVoid
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VolumeControlSection(
    title: String,
    icon: ImageVector,
    volume: Int,
    accent: Color,
    sliderTag: String,
    presetPrefix: String,
    onChange: (Int) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ArenaSurface.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(icon, null, tint = accent, modifier = Modifier.size(20.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = ChakraPetchFamily,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        ),
                        color = IceWhite
                    )
                }
                Text(
                    text = "$volume%",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = RussoOneFamily,
                        fontSize = 16.sp
                    ),
                    color = accent
                )
            }

            Slider(
                value = volume.toFloat(),
                onValueChange = { onChange(it.roundToInt().coerceIn(0, 100)) },
                valueRange = 0f..100f,
                colors = SliderDefaults.colors(
                    thumbColor = IceWhite,
                    activeTrackColor = accent,
                    inactiveTrackColor = ArenaVoid
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(sliderTag)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                VOLUME_PRESETS.forEach { preset ->
                    val selected = volume == preset
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) accent.copy(alpha = 0.25f) else ArenaVoid.copy(alpha = 0.55f),
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) accent else ArenaBorder.copy(alpha = 0.7f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onChange(preset) }
                            .testTag("${presetPrefix}_$preset")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "$preset",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = ChakraPetchFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (selected) IceWhite else IceMist,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}
