package tz.mtanav.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import tz.mtanav.model.AppLanguage
import tz.mtanav.theme.*

@Composable
fun CompactAnimatedTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    leadingIcon: ImageVector,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
    singleLine: Boolean = true,
    enabled: Boolean = true,
    trailingSlot: (@Composable () -> Unit)? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val floated = isFocused || value.isNotEmpty()

    val bgColor by animateColorAsState(
        targetValue = if (isFocused) Color.White else Color(0xFFF9FAFB),
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing)
    )
    val borderColor by animateColorAsState(
        targetValue = if (isFocused) AuthPrimaryGreen else Color(0xFFE5E7EB),
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing)
    )
    val ringAlpha by animateFloatAsState(
        targetValue = if (isFocused) 0.20f else 0f,
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing)
    )
    val labelTopOffset by animateDpAsState(
        targetValue = if (floated) 5.dp else 15.dp,
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing)
    )
    val labelSizeSp by animateFloatAsState(
        targetValue = if (floated) 10f else 13f,
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing)
    )
    val labelColor by animateColorAsState(
        targetValue = if (isFocused) AuthPrimaryGreen else TextSecondary,
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing)
    )
    val iconTint by animateColorAsState(
        targetValue = if (isFocused) AuthPrimaryGreen else TextSecondary.copy(alpha = 0.85f),
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing)
    )

    val outerShape = RoundedCornerShape(14.dp)
    val innerShape = RoundedCornerShape(12.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = 2.dp,
                color = AuthPrimaryGreen.copy(alpha = ringAlpha),
                shape = outerShape
            )
            .padding(2.dp)
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = singleLine,
            enabled = enabled,
            interactionSource = interactionSource,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            textStyle = TextStyle(
                color = TextPrimary,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Medium
            ),
            cursorBrush = SolidColor(AuthPrimaryGreen),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(innerShape)
                .background(bgColor)
                .border(
                    width = if (isFocused) 1.4.dp else 1.dp,
                    color = borderColor,
                    shape = innerShape
                ),
            decorationBox = { innerTextField ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 12.dp, end = if (trailingSlot != null) 6.dp else 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        Text(
                            text = label,
                            color = labelColor,
                            fontSize = labelSizeSp.sp,
                            fontWeight = if (floated) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .offset(y = labelTopOffset)
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .padding(bottom = 7.dp)
                        ) {
                            innerTextField()
                        }
                    }
                    if (trailingSlot != null) {
                        Spacer(modifier = Modifier.width(6.dp))
                        trailingSlot()
                    }
                }
            }
        )
    }
}

@Composable
fun AnimatedScaleButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColor: Color = AuthPrimaryGreen,
    contentColor: Color = SurfaceWhite,
    shape: RoundedCornerShape = RoundedCornerShape(12.dp),
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
    content: @Composable RowScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.98f else 1f,
        animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing)
    )

    Button(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = containerColor.copy(alpha = 0.55f),
            disabledContentColor = contentColor.copy(alpha = 0.8f)
        ),
        shape = shape,
        contentPadding = contentPadding,
        modifier = modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
        },
        content = content
    )
}

@Composable
fun AnimatedScaleOutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    borderColor: Color = AuthPrimaryGreen,
    containerColor: Color = Color.White,
    shape: RoundedCornerShape = RoundedCornerShape(12.dp),
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
    content: @Composable RowScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.98f else 1f,
        animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing)
    )

    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        border = BorderStroke(1.2.dp, if (enabled) borderColor else borderColor.copy(alpha = 0.4f)),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = containerColor,
            contentColor = borderColor
        ),
        shape = shape,
        contentPadding = contentPadding,
        modifier = modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
        },
        content = content
    )
}

@Composable
fun CompactCoverPhotoCard(
    photoUrl: String?,
    sizeKb: Int?,
    language: AppLanguage,
    onPickPhoto: () -> Unit,
    onRemovePhoto: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val isPressed by interactionSource.collectIsPressedAsState()

    val elevation by animateDpAsState(
        targetValue = when {
            isPressed -> 1.dp
            isHovered -> 7.dp
            else -> 2.dp
        },
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)
    )
    val liftY by animateFloatAsState(
        targetValue = if (isHovered && !isPressed) -3f else 0f,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)
    )
    val borderColor by animateColorAsState(
        targetValue = if (isHovered || isPressed) AuthPrimaryGreen else Border,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)
    )

    val shape = RoundedCornerShape(14.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(128.dp)
            .graphicsLayer { translationY = liftY }
            .shadow(elevation = elevation, shape = shape, clip = false)
            .clip(shape)
            .background(Color(0xFFF9FAFB))
            .border(1.2.dp, borderColor, shape)
            .clickable(interactionSource = interactionSource, indication = null) { onPickPhoto() }
    ) {
        if (!photoUrl.isNullOrBlank()) {
            AppImage(
                imageUrl = photoUrl,
                fallbackIcon = "shop",
                categoryType = "BUSINESS",
                contentDescription = "Shop cover photo",
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.08f),
                                Color.Black.copy(alpha = 0.56f)
                            )
                        )
                    )
            )
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (language == AppLanguage.SW) "Picha Kuu ya Duka" else "Shop Cover Photo",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    sizeKb?.let { kb ->
                        Text(
                            text = "${kb} KB",
                            fontSize = 10.5.sp,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color.White.copy(alpha = 0.94f),
                        modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { onPickPhoto() }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                        ) {
                            Icon(MtanavIcons.PhotoCamera, contentDescription = null, tint = AuthPrimaryGreen, modifier = Modifier.size(13.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (language == AppLanguage.SW) "Badili" else "Change",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = AuthPrimaryGreen
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = ErrorRed.copy(alpha = 0.9f),
                        modifier = Modifier.size(26.dp).clip(CircleShape).clickable { onRemovePhoto() }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(MtanavIcons.Close, contentDescription = "Remove cover photo", tint = Color.White, modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxSize().padding(14.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = CircleShape,
                    color = PrimaryLight,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = MtanavIcons.PhotoCamera,
                            contentDescription = null,
                            tint = AuthPrimaryGreen,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (language == AppLanguage.SW) "Pakia Picha ya Duka" else "Upload Shop Cover Photo",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = AuthPrimaryGreen
                )
                Text(
                    text = if (language == AppLanguage.SW) "Bonyeza kuchagua picha au kupiga sasa" else "Tap to choose from gallery or camera",
                    fontSize = 11.sp,
                    color = TextSecondary
                )
            }
        }
    }
}
