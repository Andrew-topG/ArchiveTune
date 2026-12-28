/*
 * ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package moe.rukamori.archivetune.ui.screens.settings

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.Morph
import coil3.compose.AsyncImage
import kotlinx.coroutines.delay
import moe.rukamori.archivetune.LocalAnimationsDisabled
import moe.rukamori.archivetune.R
import moe.rukamori.archivetune.ui.player.EditorialMorphShape

private const val RevealStaggerMillis = 45L
private const val RevealMaxStaggerSteps = 10
private const val RevealStartScale = 0.94f

@Stable
class SettingsRevealState internal constructor(
    private val animate: Boolean,
) {
    private val revealedKeys = HashSet<Any>()

    var isInitialPass: Boolean = true
        private set

    fun claim(key: Any): Boolean = animate && revealedKeys.add(key)

    fun finishInitialPass() {
        isInitialPass = false
    }
}

@Composable
fun rememberSettingsRevealState(): SettingsRevealState {
    val animationsDisabled = LocalAnimationsDisabled.current
    var hasPlayedEntrance by rememberSaveable { mutableStateOf(false) }
    val state = remember { SettingsRevealState(animate = !hasPlayedEntrance && !animationsDisabled) }
    LaunchedEffect(state) {
        withFrameNanos { }
        state.finishInitialPass()
        hasPlayedEntrance = true
    }
    return state
}

@Composable
fun Modifier.settingsReveal(
    state: SettingsRevealState,
    key: Any,
    order: Int,
): Modifier {
    val shouldAnimate = remember(state, key) { state.claim(key) }
    val progress = remember(state, key) { Animatable(if (shouldAnimate) 0f else 1f) }
    val spec = MaterialTheme.motionScheme.slowSpatialSpec<Float>()
    val offsetPx = with(LocalDensity.current) { SettingsDimensions.RevealOffset.toPx() }

    LaunchedEffect(progress) {
        if (progress.value < 1f) {
            if (state.isInitialPass) {
                delay(order.coerceIn(0, RevealMaxStaggerSteps) * RevealStaggerMillis)
            }
            progress.animateTo(1f, spec)
        }
    }

    return graphicsLayer {
        val value = progress.value
        val scale = RevealStartScale + (1f - RevealStartScale) * value
        alpha = value.coerceIn(0f, 1f)
        translationY = (1f - value) * offsetPx
        scaleX = scale
        scaleY = scale
    }
}

@Composable
fun SettingsHighlightGrid(
    highlights: List<SettingsHighlight>,
    revealState: SettingsRevealState,
    revealOrderStart: Int,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val columns = if (maxWidth >= SettingsDimensions.HighlightTileWideBreakpoint) 4 else 2

        Column(verticalArrangement = Arrangement.spacedBy(SettingsDimensions.HighlightTileGap)) {
            highlights.chunked(columns).forEachIndexed { rowIndex, row ->
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(SettingsDimensions.HighlightTileGap),
                ) {
                    row.forEachIndexed { columnIndex, highlight ->
                        SettingsHighlightTile(
                            highlight = highlight,
                            modifier =
                                Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .settingsReveal(
                                        state = revealState,
                                        key = highlight.item.key,
                                        order = revealOrderStart + rowIndex * columns + columnIndex,
                                    ),
                        )
                    }
                    repeat(columns - row.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsHighlightTile(
    highlight: SettingsHighlight,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    val animationsDisabled = LocalAnimationsDisabled.current
    val item = highlight.item
    val containerColor: Color
    val contentColor: Color
    val glyphColor: Color
    val glyphContentColor: Color
    when (highlight.tone) {
        SettingsTone.Primary -> {
            containerColor = colorScheme.primaryContainer
            contentColor = colorScheme.onPrimaryContainer
            glyphColor = colorScheme.primary
            glyphContentColor = colorScheme.onPrimary
        }

        SettingsTone.Secondary -> {
            containerColor = colorScheme.secondaryContainer
            contentColor = colorScheme.onSecondaryContainer
            glyphColor = colorScheme.secondary
            glyphContentColor = colorScheme.onSecondary
        }

        SettingsTone.Tertiary -> {
            containerColor = colorScheme.tertiaryContainer
            contentColor = colorScheme.onTertiaryContainer
            glyphColor = colorScheme.tertiary
            glyphContentColor = colorScheme.onTertiary
        }

        SettingsTone.Neutral -> {
            containerColor = colorScheme.surfaceContainerHighest
            contentColor = colorScheme.onSurface
            glyphColor = colorScheme.inverseSurface
            glyphContentColor = colorScheme.inverseOnSurface
        }
    }

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val cornerRadius by animateDpAsState(
        targetValue = if (isPressed) 40.dp else 28.dp,
        animationSpec = if (animationsDisabled) snap() else motion.fastSpatialSpec(),
        label = "highlightTileCorner",
    )
    val glyphRotation =
        animateFloatAsState(
            targetValue = if (isPressed) 45f else 0f,
            animationSpec = if (animationsDisabled) snap() else motion.defaultSpatialSpec(),
            label = "highlightGlyphRotation",
        )
    val glyphScale =
        animateFloatAsState(
            targetValue = if (isPressed) 1.1f else 1f,
            animationSpec = if (animationsDisabled) snap() else motion.fastSpatialSpec(),
            label = "highlightGlyphScale",
        )

    Surface(
        onClick = item.onClick,
        modifier = modifier.heightIn(min = SettingsDimensions.HighlightTileMinHeight),
        shape = RoundedCornerShape(cornerRadius),
        color = containerColor,
        contentColor = contentColor,
        interactionSource = interactionSource,
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(SettingsDimensions.HubContentInset),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                modifier = Modifier.size(SettingsDimensions.HighlightGlyphSize),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier =
                        Modifier
                            .matchParentSize()
                            .graphicsLayer {
                                rotationZ = glyphRotation.value
                                scaleX = glyphScale.value
                                scaleY = glyphScale.value
                            }.background(glyphColor, highlight.glyph.toShape()),
                )
                Icon(
                    painter = item.icon,
                    contentDescription = null,
                    tint = glyphContentColor,
                    modifier = Modifier.size(SettingsDimensions.HighlightGlyphIconSize),
                )
            }

            Column(
                modifier = Modifier.padding(top = 16.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMediumEmphasized,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                item.subtitle?.let { subtitle ->
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = contentColor.copy(alpha = 0.78f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
fun SettingsSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmallEmphasized,
        color = MaterialTheme.colorScheme.primary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier =
            modifier
                .fillMaxWidth()
                .padding(
                    start = SettingsDimensions.HubContentInset,
                    end = SettingsDimensions.HubContentInset,
                    bottom = SettingsDimensions.HubSectionHeaderBottomPadding,
                ).semantics { heading() },
    )
}

@Composable
fun SettingsHubListItem(
    item: SettingsItem,
    index: Int,
    count: Int,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    val animationsDisabled = LocalAnimationsDisabled.current
    val accent = if (item.accentColor.isSpecified) item.accentColor else colorScheme.primary
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val iconCorner by animateDpAsState(
        targetValue = if (isPressed) SettingsDimensions.ListItemIconSize / 2 else 14.dp,
        animationSpec = if (animationsDisabled) snap() else motion.fastSpatialSpec(),
        label = "settingsItemIconCorner",
    )
    val chevronShift by animateDpAsState(
        targetValue = if (isPressed) 4.dp else 0.dp,
        animationSpec = if (animationsDisabled) snap() else motion.fastSpatialSpec(),
        label = "settingsItemChevron",
    )

    SegmentedListItem(
        onClick = item.onClick,
        shapes = ListItemDefaults.segmentedShapes(index = index, count = count),
        colors = ListItemDefaults.segmentedColors(containerColor = colorScheme.surfaceContainer),
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = SettingsDimensions.ListItemMinHeight),
        contentPadding = PaddingValues(horizontal = SettingsDimensions.HubContentInset, vertical = 12.dp),
        interactionSource = interactionSource,
        leadingContent = {
            Box(
                modifier =
                    Modifier
                        .size(SettingsDimensions.ListItemIconSize)
                        .background(accent.copy(alpha = 0.16f), RoundedCornerShape(iconCorner)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = item.icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(SettingsDimensions.ListItemIconInnerSize),
                )
            }
        },
        trailingContent = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                item.badge?.let { badge ->
                    Surface(
                        shape = CircleShape,
                        color = colorScheme.surfaceContainerHighest,
                        contentColor = colorScheme.onSurfaceVariant,
                    ) {
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Icon(
                    painter = painterResource(R.drawable.navigate_next),
                    contentDescription = null,
                    tint = colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    modifier =
                        Modifier
                            .size(SettingsDimensions.ChevronSize)
                            .offset(x = chevronShift),
                )
            }
        },
        supportingContent =
            item.subtitle?.let { subtitle ->
                {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            },
    ) {
        Text(
            text = item.title,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun SettingsPermissionBanner(
    onRequestPermission: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = colorScheme.secondaryContainer,
        contentColor = colorScheme.onSecondaryContainer,
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = SettingsDimensions.HubContentInset, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SettingsBannerGlyph(
                iconRes = R.drawable.security,
                containerColor = colorScheme.secondary,
                contentColor = colorScheme.onSecondary,
                glyphShape = MaterialShapes.Cookie4Sided.toShape(),
            )

            Spacer(modifier = Modifier.width(14.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = stringResource(R.string.permissions_title),
                    style = MaterialTheme.typography.titleSmallEmphasized,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(R.string.permissions_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSecondaryContainer.copy(alpha = 0.8f),
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Button(
                onClick = onRequestPermission,
                shapes = ButtonDefaults.shapes(),
                colors =
                    ButtonDefaults.buttonColors(
                        containerColor = colorScheme.secondary,
                        contentColor = colorScheme.onSecondary,
                    ),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Text(
                    text = stringResource(R.string.allow),
                    style = MaterialTheme.typography.labelLargeEmphasized,
                )
            }
        }
    }
}

@Composable
private fun SettingsBannerGlyph(
    iconRes: Int,
    containerColor: Color,
    contentColor: Color,
    glyphShape: Shape,
) {
    Box(
        modifier =
            Modifier
                .size(SettingsDimensions.BannerIconSize)
                .background(containerColor, glyphShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(SettingsDimensions.BannerIconInnerSize),
        )
    }
}
