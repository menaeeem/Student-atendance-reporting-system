package com.example.ui.welcome

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.UserAccount
import com.example.data.repository.AuthRepository
import com.example.ui.attendance.AttendanceViewModel
import com.example.util.AppConstants
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull

@Composable
fun SplashScreen(
    viewModel: AttendanceViewModel,
    authRepository: AuthRepository,
    onSplashComplete: (savedUser: UserAccount?, isParent: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()

    // Animation states
    var startAnimation by remember { mutableStateOf(false) }

    val logoAlpha by animateFloatAsState(
        targetValue = if (startAnimation) 1f else 0f,
        animationSpec = tween(durationMillis = 1000, easing = FastOutSlowInEasing),
        label = "logo_fade"
    )

    val logoScale by animateFloatAsState(
        targetValue = if (startAnimation) 1f else 0.72f,
        animationSpec = tween(durationMillis = 1000, easing = FastOutSlowInEasing),
        label = "logo_scale"
    )

    val contentAlpha by animateFloatAsState(
        targetValue = if (startAnimation) 1f else 0f,
        animationSpec = tween(durationMillis = 1200, delayMillis = 300, easing = FastOutSlowInEasing),
        label = "content_fade"
    )

    // Trigger animations and session verification on entry
    LaunchedEffect(Unit) {
        startAnimation = true
        val startTime = System.currentTimeMillis()

        // Asynchronously check saved user session with timeout
        var authenticatedUser: UserAccount? = null
        var isParentSaved = false

        withTimeoutOrNull(AppConstants.MAX_SPLASH_TIME_MS) {
            // Check Firebase Auth session first across restarts
            val firebaseUser = authRepository.restoreSession()
            if (firebaseUser != null) {
                authenticatedUser = firebaseUser
            } else {
                val userProfile = viewModel.userProfile.value
                if (userProfile.isLoggedIn && userProfile.name.isNotBlank()) {
                    val foundUser = authRepository.loginWithBiometric(userProfile.emailOrPhone)
                    if (foundUser is com.example.data.repository.AuthResult.Success) {
                        authenticatedUser = foundUser.user
                    } else if (userProfile.authType == "CELL" && userProfile.role.contains("Parent", ignoreCase = true)) {
                        isParentSaved = true
                    }
                }
            }
        }

        // Guarantee minimum display time of 2.0s and maximum 4.0s
        val elapsed = System.currentTimeMillis() - startTime
        val remaining = (AppConstants.MIN_SPLASH_TIME_MS - elapsed).coerceAtLeast(0L)
        delay(remaining)

        onSplashComplete(authenticatedUser, isParentSaved)
    }

    val backgroundBrush = if (isDark) {
        Brush.verticalGradient(
            colorStops = arrayOf(
                0.00f to Color(0xFF0E7C66),
                0.30f to Color(0xFFBFEFE2),
                0.48f to Color(0xFFF3FCF9),
                1.00f to Color(0xFFF3FCF9)
            )
        )
    } else {
        Brush.verticalGradient(
            colorStops = arrayOf(
                0.00f to Color(0xFF0E7C66),
                0.30f to Color(0xFFBFEFE2),
                0.48f to Color(0xFFF3FCF9),
                1.00f to Color(0xFFF3FCF9)
            )
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(backgroundBrush)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("splash_screen_root")
    ) {
        // CENTERED SECTION (Logo + App Name + Spinner)
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Centered App Logo with Fade + Scale-in
            Surface(
                shape = CircleShape,
                color = Color.White,
                border = BorderStroke(3.dp, Color(0xFF10B981)),
                shadowElevation = 10.dp,
                modifier = Modifier
                    .size(110.dp)
                    .scale(logoScale)
                    .alpha(logoAlpha)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.sars_logo),
                    contentDescription = stringResource(R.string.app_display_name),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // App Name below Logo
            Text(
                text = stringResource(R.string.app_display_name),
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                textAlign = TextAlign.Center,
                lineHeight = 26.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(contentAlpha)
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Monogram / Tagline
            Text(
                text = stringResource(R.string.app_monogram_tagline),
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFFD1FAE5),
                textAlign = TextAlign.Center,
                modifier = Modifier.alpha(contentAlpha)
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Small Circular Progress Indicator below Name
            CircularProgressIndicator(
                modifier = Modifier
                    .size(24.dp)
                    .alpha(contentAlpha),
                color = Color(0xFF34D399),
                strokeWidth = 2.5.dp
            )
        }

        // PINNED FOOTER (Bottom Section)
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(bottom = 20.dp, start = 16.dp, end = 16.dp)
                .alpha(contentAlpha),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Developer Credits
            Text(
                text = stringResource(R.string.developer_credits),
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                color = if (isDark) Color(0xFF94A3B8) else Color(0xFFD1FAE5).copy(alpha = 0.85f),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(2.dp))

            // Institute Credits
            Text(
                text = stringResource(R.string.institute_credits),
                fontSize = 11.sp,
                fontWeight = FontWeight.Normal,
                color = if (isDark) Color(0xFF64748B) else Color(0xFFA7F3D0).copy(alpha = 0.75f),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(2.dp))

            // Version Number
            Text(
                text = stringResource(R.string.app_version),
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Light,
                color = if (isDark) Color(0xFF475569) else Color.White.copy(alpha = 0.65f),
                textAlign = TextAlign.Center
            )
        }
    }
}
