package com.example.ui.components

import android.os.Build
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Attractions
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Hotel
import androidx.compose.material.icons.rounded.LocalBar
import androidx.compose.material.icons.rounded.LocalGroceryStore
import androidx.compose.material.icons.rounded.LocalTaxi
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material.icons.rounded.Train
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.domain.model.ExpenseCategory
import com.example.domain.model.NoteAccent
import com.example.ui.theme.AuroraMint
import com.example.ui.theme.BackdropImageAlpha
import com.example.ui.theme.BackdropOverlayBottom
import com.example.ui.theme.BackdropOverlayMid
import com.example.ui.theme.BackdropOverlayTop
import com.example.ui.theme.CoralRose
import com.example.ui.theme.DeepOceanBg
import com.example.ui.theme.FjordSlate
import com.example.ui.theme.GlassBorderDim
import com.example.ui.theme.GlassBorderLight
import com.example.ui.theme.GlassChipUnselected
import com.example.ui.theme.GlassFillBottom
import com.example.ui.theme.GlassFillTop
import com.example.ui.theme.IceCyan
import com.example.ui.theme.MistViolet
import com.example.ui.theme.NavBarBottomBg
import com.example.ui.theme.NavBarTopBg
import com.example.ui.theme.SunsetAmber
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TwilightNavy
import java.util.Locale

@Composable
fun FrostedBackdrop(
    backgroundImageUrl: String? = null,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "backdrop_motion")
    val kenBurnsScale by infiniteTransition.animateFloat(
        initialValue = 1.02f,
        targetValue = 1.10f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ken_burns"
    )
    val orbDrift by infiniteTransition.animateFloat(
        initialValue = -0.06f,
        targetValue = 0.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_drift"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(DeepOceanBg, TwilightNavy, FjordSlate)
                )
            )
    ) {
        val blurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = kenBurnsScale
                    scaleY = kenBurnsScale
                }
                .blur(16.dp)
        } else {
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = kenBurnsScale
                    scaleY = kenBurnsScale
                }
        }

        // Crossfade between live destination photography and bundled scenic art
        Crossfade(
            targetState = backgroundImageUrl,
            animationSpec = tween(durationMillis = 850),
            label = "destination_bg_crossfade"
        ) { url ->
            if (!url.isNullOrBlank()) {
                AsyncImage(
                    model = url,
                    contentDescription = "Destination scenic background",
                    contentScale = ContentScale.Crop,
                    alpha = BackdropImageAlpha,
                    placeholder = painterResource(id = R.drawable.img_trip_backdrop_1797412554739),
                    error = painterResource(id = R.drawable.img_trip_backdrop_1797412554739),
                    modifier = blurModifier
                )
            } else {
                Image(
                    painter = painterResource(id = R.drawable.img_trip_backdrop_1797412554739),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alpha = BackdropImageAlpha,
                    modifier = blurModifier
                )
            }
        }

        // Animated luminous aurora ambient orbs for rich 3D depth behind frosted panels
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(IceCyan.copy(alpha = 0.24f), Color.Transparent),
                    center = Offset(size.width * (0.86f + orbDrift), size.height * (0.14f - orbDrift * 0.5f)),
                    radius = size.width * 0.58f
                ),
                center = Offset(size.width * (0.86f + orbDrift), size.height * (0.14f - orbDrift * 0.5f)),
                radius = size.width * 0.58f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(AuroraMint.copy(alpha = 0.18f), Color.Transparent),
                    center = Offset(size.width * (0.12f - orbDrift), size.height * (0.46f + orbDrift * 0.7f)),
                    radius = size.width * 0.52f
                ),
                center = Offset(size.width * (0.12f - orbDrift), size.height * (0.46f + orbDrift * 0.7f)),
                radius = size.width * 0.52f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(SunsetAmber.copy(alpha = 0.14f), Color.Transparent),
                    center = Offset(size.width * 0.78f, size.height * (0.82f - orbDrift)),
                    radius = size.width * 0.50f
                ),
                center = Offset(size.width * 0.78f, size.height * (0.82f - orbDrift)),
                radius = size.width * 0.50f
            )
        }

        // Atmospheric scrim for guaranteed WCAG text legibility over destination photos
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            BackdropOverlayTop,
                            BackdropOverlayMid,
                            BackdropOverlayBottom
                        )
                    )
                )
        )

        content()
    }
}

@Composable
fun Frosted3DHeroCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 26.dp,
    tintColor: Color? = IceCyan,
    contentPadding: Dp = 18.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    var targetRotX by remember { mutableFloatStateOf(0f) }
    var targetRotY by remember { mutableFloatStateOf(0f) }
    val ambientTransition = rememberInfiniteTransition(label = "hero_ambient")
    val ambientSway by ambientTransition.animateFloat(
        initialValue = -1.6f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "hero_ambient_sway"
    )

    val rotX by animateFloatAsState(
        targetValue = targetRotX,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "hero_rot_x"
    )
    val rotY by animateFloatAsState(
        targetValue = targetRotY + ambientSway,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "hero_rot_y"
    )

    val shape = RoundedCornerShape(cornerRadius)
    val fillBrush = Brush.linearGradient(
        colors = listOf(
            tintColor?.copy(alpha = 0.28f) ?: GlassFillTop,
            tintColor?.copy(alpha = 0.10f) ?: GlassFillBottom
        ),
        start = Offset.Zero,
        end = Offset(750f, 750f)
    )
    val borderBrush = Brush.linearGradient(
        colors = listOf(
            tintColor?.copy(alpha = 0.68f) ?: GlassBorderLight,
            GlassBorderDim
        ),
        start = Offset.Zero,
        end = Offset(550f, 550f)
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                rotationX = rotX
                rotationY = rotY
                cameraDistance = 14f * density
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragEnd = {
                        targetRotX = 0f
                        targetRotY = 0f
                    },
                    onDragCancel = {
                        targetRotX = 0f
                        targetRotY = 0f
                    },
                    onDrag = { _, dragAmount ->
                        targetRotY = (targetRotY + dragAmount.x * 0.08f).coerceIn(-10f, 10f)
                        targetRotX = (targetRotX - dragAmount.y * 0.08f).coerceIn(-8f, 8f)
                    }
                )
            }
            .clip(shape)
            .background(fillBrush, shape)
            .border(width = 1.2.dp, brush = borderBrush, shape = shape)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun Frosted3DFlipCard(
    isFlipped: Boolean,
    onToggleFlip: () -> Unit,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 26.dp,
    tintColor: Color? = IceCyan,
    contentPadding: Dp = 18.dp,
    frontContent: @Composable ColumnScope.() -> Unit,
    backContent: @Composable ColumnScope.() -> Unit
) {
    val rotation by animateFloatAsState(
        targetValue = if (isFlipped) 180f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "flip_card_rotation"
    )
    val shape = RoundedCornerShape(cornerRadius)
    val fillBrush = Brush.linearGradient(
        colors = listOf(
            tintColor?.copy(alpha = 0.28f) ?: GlassFillTop,
            tintColor?.copy(alpha = 0.10f) ?: GlassFillBottom
        ),
        start = Offset.Zero,
        end = Offset(750f, 750f)
    )
    val borderBrush = Brush.linearGradient(
        colors = listOf(
            tintColor?.copy(alpha = 0.70f) ?: GlassBorderLight,
            GlassBorderDim
        ),
        start = Offset.Zero,
        end = Offset(550f, 550f)
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                rotationY = rotation
                cameraDistance = 14f * density
            }
            .clip(shape)
            .background(fillBrush, shape)
            .border(width = 1.2.dp, brush = borderBrush, shape = shape)
            .clickable { onToggleFlip() }
    ) {
        if (rotation <= 90f) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(contentPadding),
                content = frontContent
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { rotationY = 180f }
                    .padding(contentPadding),
                content = backContent
            )
        }
    }
}

@Composable
fun Floating3DArtFrame(
    drawableResId: Int,
    contentDescription: String,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 18.dp,
    borderColor: Color = IceCyan
) {
    val infiniteTransition = rememberInfiniteTransition(label = "art_float_motion")
    val floatY by infiniteTransition.animateFloat(
        initialValue = -3f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "art_float_y"
    )
    val tiltY by infiniteTransition.animateFloat(
        initialValue = -4f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "art_tilt_y"
    )
    val shape = RoundedCornerShape(cornerRadius)

    Image(
        painter = painterResource(id = drawableResId),
        contentDescription = contentDescription,
        contentScale = ContentScale.Crop,
        modifier = modifier
            .graphicsLayer {
                translationY = floatY * density
                rotationY = tiltY
                cameraDistance = 10f * density
            }
            .clip(shape)
            .border(1.2.dp, borderColor.copy(alpha = 0.65f), shape)
    )
}

@Composable
fun FrostedGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    tintColor: Color? = null,
    onClick: (() -> Unit)? = null,
    contentPadding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && onClick != null) 0.978f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "card_press_scale"
    )
    val pressRotX by animateFloatAsState(
        targetValue = if (isPressed && onClick != null) 2.5f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "card_press_rot_x"
    )

    val fillBrush = Brush.linearGradient(
        colors = listOf(
            tintColor?.copy(alpha = 0.22f) ?: GlassFillTop,
            tintColor?.copy(alpha = 0.08f) ?: GlassFillBottom
        ),
        start = Offset.Zero,
        end = Offset(600f, 600f)
    )
    val borderBrush = Brush.linearGradient(
        colors = listOf(
            tintColor?.copy(alpha = 0.55f) ?: GlassBorderLight,
            GlassBorderDim
        ),
        start = Offset.Zero,
        end = Offset(450f, 450f)
    )

    val clickMod = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = androidx.compose.material3.ripple(),
            onClick = onClick
        )
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
                rotationX = pressRotX
                cameraDistance = 12f * density
            }
            .clip(shape)
            .background(fillBrush, shape)
            .border(width = 1.dp, brush = borderBrush, shape = shape)
            .then(clickMod)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun FrostedActionChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    accentColor: Color = IceCyan
) {
    val shape = RoundedCornerShape(50)
    val bgColor = if (selected) accentColor.copy(alpha = 0.24f) else GlassChipUnselected
    val borderColor = if (selected) accentColor.copy(alpha = 0.85f) else GlassBorderDim

    Surface(
        onClick = onClick,
        shape = shape,
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = if (selected) accentColor else TextSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) TextPrimary else TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun AttendeeAvatar(
    name: String,
    colorHex: Long,
    size: Dp = 36.dp,
    modifier: Modifier = Modifier
) {
    val color = Color(colorHex)
    val initials = name.trim()
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercaseChar().toString() }
        .ifBlank { "?" }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(color.copy(alpha = 0.25f))
            .border(1.5.dp, color.copy(alpha = 0.85f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initials,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = TextPrimary
        )
    }
}

data class NavTabItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

@Composable
fun FrostedBottomNavBar(
    items: List<NavTabItem>,
    selectedRoute: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        val shape = RoundedCornerShape(28.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(NavBarTopBg, NavBarBottomBg)
                    ),
                    shape
                )
                .border(
                    1.dp,
                    Brush.linearGradient(listOf(GlassBorderLight, GlassBorderDim)),
                    shape
                )
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { item ->
                val isSelected = item.route == selectedRoute
                val pillBg = if (isSelected) IceCyan.copy(alpha = 0.24f) else Color.Transparent
                val itemColor = if (isSelected) IceCyan else TextSecondary.copy(alpha = 0.78f)
                val iconScale by animateFloatAsState(
                    targetValue = if (isSelected) 1.12f else 1.0f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                    label = "nav_scale_${item.route}"
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(22.dp))
                        .background(pillBg)
                        .clickable { onSelect(item.route) }
                        .padding(vertical = 8.dp, horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                        contentDescription = item.label,
                        tint = itemColor,
                        modifier = Modifier
                            .size(22.dp)
                            .graphicsLayer {
                                scaleX = iconScale
                                scaleY = iconScale
                            }
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSelected) TextPrimary else itemColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

fun categoryColor(category: ExpenseCategory): Color = when (category) {
    ExpenseCategory.ACCOMMODATION -> IceCyan
    ExpenseCategory.TRANSPORTATION -> AuroraMint
    ExpenseCategory.ATTRACTION -> MistViolet
    ExpenseCategory.ENTERTAINMENT -> CoralRose
    ExpenseCategory.FOOD -> SunsetAmber
    ExpenseCategory.GROCERIES -> Color(0xFFA3E635)
    ExpenseCategory.TIPPING -> Color(0xFF2DD4BF)
}

fun categoryIcon(category: ExpenseCategory, subCategory: String = ""): ImageVector {
    return when (category) {
        ExpenseCategory.ACCOMMODATION -> Icons.Rounded.Hotel
        ExpenseCategory.TRANSPORTATION -> when {
            subCategory.equals("bus", ignoreCase = true) -> Icons.Rounded.DirectionsBus
            subCategory.equals("train", ignoreCase = true) -> Icons.Rounded.Train
            subCategory.equals("taxi", ignoreCase = true) -> Icons.Rounded.LocalTaxi
            subCategory.contains("air", ignoreCase = true) || subCategory.contains("flight", ignoreCase = true) -> Icons.Rounded.Flight
            else -> Icons.Rounded.DirectionsCar
        }
        ExpenseCategory.ATTRACTION -> Icons.Rounded.Attractions
        ExpenseCategory.ENTERTAINMENT -> when (subCategory.lowercase(Locale.US)) {
            "liquor", "chasers" -> Icons.Rounded.LocalBar
            else -> Icons.Rounded.Celebration
        }
        ExpenseCategory.FOOD -> Icons.Rounded.Restaurant
        ExpenseCategory.GROCERIES -> Icons.Rounded.LocalGroceryStore
        ExpenseCategory.TIPPING -> Icons.Rounded.VolunteerActivism
    }
}

fun noteAccentColor(accent: NoteAccent): Color = when (accent) {
    NoteAccent.CYAN -> IceCyan
    NoteAccent.AMBER -> SunsetAmber
    NoteAccent.EMERALD -> AuroraMint
    NoteAccent.ROSE -> CoralRose
    NoteAccent.VIOLET -> MistViolet
}

@Composable
fun WeatherConditionIcon(
    weatherCode: Int,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp
) {
    val (icon, tint) = when (weatherCode) {
        0, 1 -> Icons.Rounded.WbSunny to SunsetAmber
        2, 3 -> Icons.Rounded.Cloud to TextSecondary
        45, 48 -> Icons.Rounded.Air to TextSecondary
        in 51..67, in 80..82 -> Icons.Rounded.WaterDrop to IceCyan
        in 71..77, 85, 86 -> Icons.Rounded.AcUnit to TextPrimary
        in 95..99 -> Icons.Rounded.Thunderstorm to CoralRose
        else -> Icons.Rounded.WbSunny to SunsetAmber
    }
    Icon(
        imageVector = icon,
        contentDescription = null,
        tint = tint,
        modifier = modifier.size(size)
    )
}

fun formatMoney(currency: String, amount: Double): String {
    val prefix = if (currency.length > 1) "$currency " else currency
    return "$prefix${String.format(Locale.US, "%,.2f", amount)}"
}
