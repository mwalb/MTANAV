package tz.mtanav.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import tz.mtanav.model.AppLanguage
import tz.mtanav.model.MtanavStrings
import tz.mtanav.theme.*

/**
 * Strips non-digits, removes optional Tanzania country prefixes (00255 / 255),
 * removes any leading '0' (so pasting 0712... or 0655... never fails), and caps at 9 local digits.
 */
fun sanitizeTzLocalDigits(raw: String): String {
    val trimmed = raw.trimStart()
    val withoutPlus255 = if (trimmed.startsWith("+255")) trimmed.drop(4) else trimmed
    var digits = withoutPlus255.filter { it.isDigit() }
    if (digits.startsWith("00255")) {
        digits = digits.drop(5)
    } else if (digits.startsWith("255") && digits.length > 9) {
        digits = digits.drop(3)
    }
    return digits.trimStart('0').take(9)
}

fun isTzPhoneValid(localDigits: String): Boolean = localDigits.length == 9

fun toE164TzPhone(localDigits: String): String = "+255${sanitizeTzLocalDigits(localDigits)}"

fun toPhoneDerivedEmail(localDigits: String): String = "255${sanitizeTzLocalDigits(localDigits)}@mtanav.tz"

fun formatTzDisplayPhone(localDigits: String): String {
    val clean = sanitizeTzLocalDigits(localDigits)
    if (clean.isEmpty()) return "+255"
    val grouped = buildString {
        for (i in clean.indices) {
            if (i == 3 || i == 6) append(' ')
            append(clean[i])
        }
    }
    return "+255 $grouped"
}

/**
 * Visual transformation grouping 9 local Tanzanian digits as "712 345 678".
 */
object TzPhoneVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text.take(9)
        val formatted = buildString {
            for (i in raw.indices) {
                if (i == 3 || i == 6) append(' ')
                append(raw[i])
            }
        }
        val offsetMapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                val clamped = offset.coerceIn(0, raw.length)
                val mapped = when {
                    clamped <= 3 -> clamped
                    clamped <= 6 -> clamped + 1
                    else -> clamped + 2
                }
                return mapped.coerceIn(0, formatted.length)
            }

            override fun transformedToOriginal(offset: Int): Int {
                val clamped = offset.coerceIn(0, formatted.length)
                val mapped = when {
                    clamped <= 3 -> clamped
                    clamped <= 7 -> clamped - 1
                    else -> clamped - 2
                }
                return mapped.coerceIn(0, raw.length)
            }
        }
        return TransformedText(AnnotatedString(formatted), offsetMapping)
    }
}

/**
 * Vector-drawn Tanzanian flag using Canvas (avoids missing color emoji boxes in Web/Skiko).
 */
@Composable
fun TanzaniaFlagIcon(
    modifier: Modifier = Modifier.size(width = 22.dp, height = 15.dp)
) {
    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(3.dp))
            .border(0.5.dp, Color.Black.copy(alpha = 0.14f), RoundedCornerShape(3.dp))
    ) {
        val w = size.width
        val h = size.height

        // Upper-left green triangle
        val greenPath = Path().apply {
            moveTo(0f, 0f)
            lineTo(w, 0f)
            lineTo(0f, h)
            close()
        }
        drawPath(path = greenPath, color = Color(0xFF1EB53A))

        // Lower-right blue triangle
        val bluePath = Path().apply {
            moveTo(w, 0f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(path = bluePath, color = Color(0xFF00A3DD))

        // Diagonal gold border stripe
        drawLine(
            color = Color(0xFFFCD116),
            start = Offset(0f, h),
            end = Offset(w, 0f),
            strokeWidth = h * 0.44f,
            cap = StrokeCap.Square
        )

        // Diagonal black center stripe
        drawLine(
            color = Color(0xFF000000),
            start = Offset(0f, h),
            end = Offset(w, 0f),
            strokeWidth = h * 0.28f,
            cap = StrokeCap.Square
        )
    }
}

/**
 * Compact Tanzanian phone input with fixed [+255] flag prefix and automatic leading-zero stripping.
 */
@Composable
fun TzPhoneNumberField(
    localDigits: String,
    onLocalDigitsChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isError: Boolean = false,
    placeholder: String = "712 345 678",
    imeAction: ImeAction = ImeAction.Done,
    onImeAction: () -> Unit = {}
) {
    var isFocused by remember { mutableStateOf(false) }
    val borderColor = when {
        isError -> ErrorRed
        isFocused -> AuthPrimaryGreen
        else -> AuthInputBorder
    }
    val borderWidth = if (isFocused || isError) 1.5.dp else 1.dp
    val shape = RoundedCornerShape(10.dp)

    Surface(
        shape = shape,
        color = Color.White,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = BorderStroke(borderWidth, borderColor),
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxSize()
        ) {
            // Fixed Tanzania flag + +255 prefix box
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxHeight()
                    .background(Color(0xFFF1F5F9))
                    .padding(horizontal = 11.dp)
            ) {
                TanzaniaFlagIcon()
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "+255",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            }

            // Vertical divider
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(1.dp)
                    .background(AuthInputBorder)
            )

            // 9-digit input
            Box(
                contentAlignment = Alignment.CenterStart,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(horizontal = 12.dp)
            ) {
                if (localDigits.isEmpty()) {
                    Text(
                        text = placeholder,
                        fontSize = 14.5.sp,
                        color = TextSecondary.copy(alpha = 0.55f),
                        maxLines = 1
                    )
                }
                BasicTextField(
                    value = localDigits,
                    onValueChange = { onLocalDigitsChange(sanitizeTzLocalDigits(it)) },
                    enabled = enabled,
                    singleLine = true,
                    textStyle = TextStyle(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary,
                        letterSpacing = 0.4.sp
                    ),
                    cursorBrush = SolidColor(AuthPrimaryGreen),
                    visualTransformation = TzPhoneVisualTransformation,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Phone,
                        imeAction = imeAction
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = { onImeAction() },
                        onNext = { onImeAction() },
                        onGo = { onImeAction() },
                        onSend = { onImeAction() }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { isFocused = it.isFocused }
                )
            }

            if (isTzPhoneValid(localDigits)) {
                Icon(
                    imageVector = MtanavIcons.CheckCircle,
                    contentDescription = null,
                    tint = SuccessGreen,
                    modifier = Modifier
                        .padding(end = 12.dp)
                        .size(18.dp)
                )
            }
        }
    }
}

/**
 * Compact 48dp single-line input matching TzPhoneNumberField so auth forms fit with zero scrolling.
 */
@Composable
fun AuthCompactTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isError: Boolean = false,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next,
    onImeAction: () -> Unit = {}
) {
    var isFocused by remember { mutableStateOf(false) }
    val borderColor = when {
        isError -> ErrorRed
        isFocused -> AuthPrimaryGreen
        else -> AuthInputBorder
    }
    val borderWidth = if (isFocused || isError) 1.5.dp else 1.dp

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color.White,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = BorderStroke(borderWidth, borderColor),
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
    ) {
        Box(
            contentAlignment = Alignment.CenterStart,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 13.dp)
        ) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    fontSize = 13.5.sp,
                    color = TextSecondary.copy(alpha = 0.55f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                enabled = enabled,
                singleLine = true,
                textStyle = TextStyle(
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = TextPrimary
                ),
                cursorBrush = SolidColor(AuthPrimaryGreen),
                visualTransformation = visualTransformation,
                keyboardOptions = KeyboardOptions(
                    keyboardType = keyboardType,
                    imeAction = imeAction
                ),
                keyboardActions = KeyboardActions(
                    onDone = { onImeAction() },
                    onNext = { onImeAction() },
                    onGo = { onImeAction() },
                    onSend = { onImeAction() }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { isFocused = it.isFocused }
            )
        }
    }
}

/**
 * High-contrast dark green primary action button with readable white text in both enabled and disabled states.
 */
@Composable
fun AuthPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    trailingIcon: ImageVector? = null
) {
    Button(
        onClick = onClick,
        enabled = enabled && !isLoading,
        colors = ButtonDefaults.buttonColors(
            containerColor = AuthPrimaryGreen,
            contentColor = SurfaceWhite,
            disabledContainerColor = AuthPrimaryGreenDisabled,
            disabledContentColor = SurfaceWhite.copy(alpha = 0.94f)
        ),
        shape = RoundedCornerShape(10.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = SurfaceWhite,
                strokeWidth = 2.dp
            )
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = text,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (trailingIcon != null) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = trailingIcon,
                        contentDescription = null,
                        tint = SurfaceWhite,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

/**
 * Thin horizontal "— or —" divider separating Phone OTP from Google Sign-In.
 */
@Composable
fun AuthOrDivider(
    language: AppLanguage,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth()
    ) {
        HorizontalDivider(modifier = Modifier.weight(1f), thickness = 1.dp, color = Color(0xFFE5E7EB))
        Text(
            text = MtanavStrings.orDivider(language),
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = TextSecondary,
            modifier = Modifier.padding(horizontal = 12.dp)
        )
        HorizontalDivider(modifier = Modifier.weight(1f), thickness = 1.dp, color = Color(0xFFE5E7EB))
    }
}

/**
 * Clean "Continue with Google" button with official 4-color Google 'G' mark.
 */
@Composable
fun GoogleSignInButton(
    language: AppLanguage,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false
) {
    Surface(
        onClick = onClick,
        enabled = enabled && !isLoading,
        shape = RoundedCornerShape(10.dp),
        color = Color.White,
        contentColor = TextPrimary,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = BorderStroke(1.dp, AuthInputBorder),
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    color = AuthPrimaryGreen,
                    strokeWidth = 2.dp
                )
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Image(
                        imageVector = MtanavIcons.GoogleG,
                        contentDescription = "Google",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = MtanavStrings.continueWithGoogle(language),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (enabled) TextPrimary else TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Clean fallback dialog when Google OAuth Web Client ID is not provisioned in the environment.
 * Allows seamless Google Sign-In flow testing/onboarding via /api/auth/google.
 */
@Composable
fun GoogleAccountFallbackDialog(
    language: AppLanguage,
    onDismiss: () -> Unit,
    onConfirm: (email: String, fullName: String) -> Unit
) {
    var email by remember { mutableStateOf("") }
    var fullName by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceWhite,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Image(
                    imageVector = MtanavIcons.GoogleG,
                    contentDescription = "Google",
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = MtanavStrings.continueWithGoogle(language),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = if (language == AppLanguage.SW) {
                        "Weka barua pepe ya Google ili kuendelea na akaunti yako."
                    } else {
                        "Enter your Google email and name to continue."
                    },
                    fontSize = 12.5.sp,
                    color = TextSecondary
                )
                localError?.let {
                    Text(it, color = ErrorRed, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                }
                Column {
                    Text(
                        text = if (language == AppLanguage.SW) "Barua Pepe ya Google *" else "Google Email *",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                    AuthCompactTextField(
                        value = email,
                        onValueChange = { email = it; localError = null },
                        placeholder = "jina@gmail.com",
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Next
                    )
                }
                Column {
                    Text(
                        text = if (language == AppLanguage.SW) "Jina Kamili" else "Full Name",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                    AuthCompactTextField(
                        value = fullName,
                        onValueChange = { fullName = it },
                        placeholder = if (language == AppLanguage.SW) "Mf. Juma Hamisi" else "e.g., Juma Hamisi",
                        imeAction = ImeAction.Done,
                        onImeAction = {
                            val trimmed = email.trim()
                            if (trimmed.contains("@")) {
                                onConfirm(trimmed, fullName.trim().ifBlank { trimmed.substringBefore("@") })
                            } else {
                                localError = if (language == AppLanguage.SW) "Weka barua pepe sahihi." else "Enter a valid email address."
                            }
                        }
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = email.trim()
                    if (!trimmed.contains("@") || trimmed.length < 5) {
                        localError = if (language == AppLanguage.SW) "Weka barua pepe sahihi." else "Enter a valid email address."
                    } else {
                        onConfirm(trimmed, fullName.trim().ifBlank { trimmed.substringBefore("@") })
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = AuthPrimaryGreen),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(if (language == AppLanguage.SW) "Endelea" else "Continue", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (language == AppLanguage.SW) "Ghairi" else "Cancel", color = TextSecondary)
            }
        }
    )
}
