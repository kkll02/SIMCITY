package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Landscape
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.auth.attemptAutoSignIn
import com.example.auth.onGoogleSignInClicked
import com.example.game.BuildingType
import com.example.game.TerrainType
import com.example.game.TileState
import com.example.ui.theme.AlertCoral
import com.example.ui.theme.DeepSlateBg
import com.example.ui.theme.ForestEmerald
import com.example.ui.theme.ForestEmeraldLight
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldTreasury
import com.example.ui.theme.GrassTopA
import com.example.ui.theme.GrassTopB
import com.example.ui.theme.HudBorder
import com.example.ui.theme.HudGlassSurface
import com.example.ui.theme.TextPrimaryLight
import com.example.ui.theme.TextSecondaryLight
import com.example.ui.theme.WaterCyan
import com.example.ui.theme.WaterTop
import kotlinx.coroutines.delay
import kotlin.math.sin

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var animTime by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = {},
            scope = scope
        )
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(33L)
            animTime += 0.033f
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0C2332),
                        Color(0xFF143844),
                        DeepSlateBg
                    )
                )
            )
    ) {
        // Live animated 2.5D isometric diorama showing prairie evolving into metropolis
        AuthDioramaCanvas(
            animTime = animTime,
            modifier = Modifier
                .fillMaxWidth()
                .height(380.dp)
                .align(Alignment.TopCenter)
        )

        // Bottom atmospheric vignette
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.38f to Color(0x660F1923),
                        0.68f to Color(0xEE0F1923),
                        1.0f to DeepSlateBg
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 20.dp)
                .widthIn(max = 520.dp)
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Bottom
        ) {
            Spacer(modifier = Modifier.weight(1f))

            // Brand Badge
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = ForestEmerald.copy(alpha = 0.35f),
                modifier = Modifier.border(1.dp, ForestEmeraldLight.copy(alpha = 0.5f), RoundedCornerShape(999.dp))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(GoldBright)
                    )
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.labelLarge,
                        color = GoldBright
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = stringResource(R.string.auth_headline),
                style = MaterialTheme.typography.displaySmall,
                color = TextPrimaryLight,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = stringResource(R.string.auth_description),
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondaryLight,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Feature highlights
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AuthFeaturePill(
                    icon = Icons.Filled.Landscape,
                    label = stringResource(R.string.auth_feature_iso),
                    tint = ForestEmeraldLight,
                    modifier = Modifier.weight(1f)
                )
                AuthFeaturePill(
                    icon = Icons.Filled.AccountBalance,
                    label = stringResource(R.string.auth_feature_era),
                    tint = GoldBright,
                    modifier = Modifier.weight(1f)
                )
                AuthFeaturePill(
                    icon = Icons.Filled.CloudDone,
                    label = stringResource(R.string.auth_feature_cloud),
                    tint = WaterCyan,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            if (errorMessage != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = AlertCoral.copy(alpha = 0.16f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, AlertCoral.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Warning,
                            contentDescription = null,
                            tint = AlertCoral,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = errorMessage!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimaryLight
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            Button(
                onClick = {
                    errorMessage = null
                    isLoading = true
                    onGoogleSignInClicked(
                        context = context,
                        credentialManager = credentialManager,
                        onAuthSuccess = {
                            isLoading = false
                            onAuthSuccess()
                        },
                        onAuthError = { msg ->
                            isLoading = false
                            errorMessage = msg
                        },
                        scope = scope,
                        onAuthCancelled = {
                            isLoading = false
                        }
                    )
                },
                enabled = !isLoading,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ForestEmeraldLight,
                    contentColor = Color(0xFF042216)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("google_sign_in_button")
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = Color(0xFF042216),
                        strokeWidth = 2.5.dp
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = stringResource(R.string.auth_signing_in),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.Login,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.auth_sign_in_google),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@Composable
private fun AuthFeaturePill(
    icon: ImageVector,
    label: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = HudGlassSurface,
        modifier = modifier.border(1.dp, HudBorder, RoundedCornerShape(14.dp))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = TextPrimaryLight,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun AuthDioramaCanvas(animTime: Float, modifier: Modifier = Modifier) {
    val sampleTiles = remember {
        listOf(
            // Back-to-front 5x5 showcase transitioning from prairie trees/camp to modern skyline
            TileState(0, 0, TerrainType.FOREST),
            TileState(1, 0, TerrainType.GRASS, BuildingType.PWR_WINDMILL, 1),
            TileState(2, 0, TerrainType.GRASS, BuildingType.RES_HIGHRISE, 2),
            TileState(3, 0, TerrainType.GRASS, BuildingType.COM_CBD, 2),
            TileState(4, 0, TerrainType.GRASS, BuildingType.CIVIC_LANDMARK, 1),
            TileState(0, 1, TerrainType.GRASS, BuildingType.RES_CAMP, 1),
            TileState(1, 1, TerrainType.WATER),
            TileState(2, 1, TerrainType.GRASS, BuildingType.RES_COTTAGE, 2),
            TileState(3, 1, TerrainType.GRASS, BuildingType.COM_OFFICE, 2),
            TileState(4, 1, TerrainType.GRASS, BuildingType.RES_ARCOLOGY, 1),
            TileState(0, 2, TerrainType.WATER),
            TileState(1, 2, TerrainType.WATER),
            TileState(2, 2, TerrainType.GRASS, BuildingType.CIVIC_PARK, 1),
            TileState(3, 2, TerrainType.GRASS, BuildingType.RES_APARTMENT, 2),
            TileState(4, 2, TerrainType.GRASS, BuildingType.PWR_FUSION, 1),
            TileState(0, 3, TerrainType.GRASS, BuildingType.RES_CAMP, 1),
            TileState(1, 3, TerrainType.GRASS, BuildingType.WTR_WELL, 1),
            TileState(2, 3, TerrainType.WATER),
            TileState(3, 3, TerrainType.GRASS, BuildingType.COM_MALL, 1),
            TileState(4, 3, TerrainType.GRASS, BuildingType.PWR_SOLAR, 1)
        )
    }

    Canvas(modifier = modifier) {
        val hw = (size.width / 10.5f).coerceIn(28f, 46f)
        val hh = hw * 0.5f
        val floatY = sin(animTime * 1.4f) * 6f
        val origin = Offset(size.width * 0.52f, size.height * 0.36f + floatY)

        // Subtle sunlit radial glow behind skyline
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(GoldTreasury.copy(alpha = 0.25f), Color.Transparent),
                center = Offset(size.width * 0.65f, size.height * 0.38f),
                radius = size.width * 0.45f
            ),
            radius = size.width * 0.45f,
            center = Offset(size.width * 0.65f, size.height * 0.38f)
        )

        val sorted = sampleTiles.sortedBy { it.x + it.y }
        for (tile in sorted) {
            val center = Offset(
                x = origin.x + (tile.x - tile.y) * hw,
                y = origin.y + (tile.x + tile.y) * hh
            )
            val baseCol = when (tile.terrain) {
                TerrainType.WATER -> WaterTop
                else -> if ((tile.x + tile.y) % 2 == 0) GrassTopA else GrassTopB
            }
            drawIsoDiamond(center, hw, hh, baseCol, strokeColor = Color(0x22FFFFFF), strokeWidth = 1f)
            if (tile.building != null) {
                drawIsoBuilding(tile, center, hw, hh, animTime)
            } else if (tile.terrain == TerrainType.FOREST) {
                drawForestCluster(center, hw, hh, tile.x + tile.y)
            }
        }
    }
}
