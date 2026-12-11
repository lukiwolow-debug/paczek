package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.auth.attemptAutoSignIn
import com.example.auth.onGoogleSignInClicked
import com.example.game.DonutPreviewCanvas
import com.example.model.DonutSkin
import com.example.ui.components.ArcadePrimaryButton
import com.example.ui.theme.CocoaInk
import com.example.ui.theme.CocoaMuted
import com.example.ui.theme.DangerRed
import com.example.ui.theme.GoldenDough
import com.example.ui.theme.MintEmerald
import com.example.ui.theme.StrawberryPink
import kotlin.math.PI

@Composable
fun AuthScreen(
  onAuthSuccess: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }

  var isCheckingAutoSignIn by remember { mutableStateOf(true) }
  var isSigningIn by remember { mutableStateOf(false) }
  var errorMessage by remember { mutableStateOf<String?>(null) }

  LaunchedEffect(Unit) {
    attemptAutoSignIn(
      context = context,
      credentialManager = credentialManager,
      onAuthSuccess = {
        isCheckingAutoSignIn = false
        onAuthSuccess()
      },
      onUnauthenticated = { isCheckingAutoSignIn = false },
      scope = scope,
    )
  }

  val infiniteTransition = rememberInfiniteTransition(label = "auth_donut_bob")
  val bobPhase by
    infiniteTransition.animateFloat(
      initialValue = 0f,
      targetValue = 2f * PI.toFloat(),
      animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
      label = "auth_bob_phase",
    )

  Box(modifier = Modifier.fillMaxSize()) {
    Image(
      painter = painterResource(id = R.drawable.img_sky_bakery_bg_1796919693540),
      contentDescription = "Tło nieba i chmurek",
      contentScale = ContentScale.Crop,
      modifier = Modifier.fillMaxSize(),
    )

    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(
            Brush.verticalGradient(
              colors =
                listOf(
                  Color.White.copy(alpha = 0.16f),
                  Color.White.copy(alpha = 0.18f),
                  Color(0xFFFFFBF5).copy(alpha = 0.85f),
                )
            )
          )
    )

    Column(
      modifier =
        Modifier.fillMaxSize()
          .statusBarsPadding()
          .navigationBarsPadding()
          .padding(horizontal = 24.dp, vertical = 20.dp)
          .widthIn(max = 520.dp)
          .align(Alignment.Center),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      Surface(
        shape = RoundedCornerShape(28.dp),
        color = Color.White.copy(alpha = 0.94f),
        shadowElevation = 6.dp,
        modifier = Modifier.border(3.dp, CocoaInk, RoundedCornerShape(28.dp)),
      ) {
        Column(
          modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Text(
            text = "PĄCZEK JUMP",
            style = MaterialTheme.typography.displayLarge,
            color = StrawberryPink,
            textAlign = TextAlign.Center,
          )
          Text(
            text = "Podniebna przygoda lukrowanego pączka",
            style = MaterialTheme.typography.bodyMedium,
            color = CocoaMuted,
            textAlign = TextAlign.Center,
          )
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      DonutPreviewCanvas(
        skin = DonutSkin.STRAWBERRY,
        bobPhase = bobPhase,
        modifier = Modifier.size(170.dp),
      )

      Spacer(modifier = Modifier.height(10.dp))

      Surface(
        shape = RoundedCornerShape(26.dp),
        color = Color.White.copy(alpha = 0.96f),
        shadowElevation = 6.dp,
        modifier = Modifier.fillMaxWidth().border(2.5.dp, CocoaInk, RoundedCornerShape(26.dp)),
      ) {
        Column(
          modifier = Modifier.padding(22.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Text(
            text = "Zapis w chmurze i Ranking",
            style = MaterialTheme.typography.headlineMedium,
            color = CocoaInk,
            textAlign = TextAlign.Center,
          )

          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Icon(
              imageVector = Icons.Rounded.CloudDone,
              contentDescription = null,
              tint = MintEmerald,
              modifier = Modifier.size(22.dp),
            )
            Text(
              text = "Automatyczny zapis monet, skinów i ulepszeń w Firebase.",
              style = MaterialTheme.typography.bodyMedium,
              color = CocoaMuted,
            )
          }

          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Icon(
              imageVector = Icons.Rounded.EmojiEvents,
              contentDescription = null,
              tint = GoldenDough,
              modifier = Modifier.size(22.dp),
            )
            Text(
              text = "Globalna tabela wyników i rywalizacja z innymi graczami.",
              style = MaterialTheme.typography.bodyMedium,
              color = CocoaMuted,
            )
          }

          if (errorMessage != null) {
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = DangerRed.copy(alpha = 0.12f),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = errorMessage!!,
                style = MaterialTheme.typography.bodyMedium,
                color = DangerRed,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(10.dp),
              )
            }
          }

          Spacer(modifier = Modifier.height(4.dp))

          if (isCheckingAutoSignIn || isSigningIn) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.Center,
              modifier = Modifier.padding(vertical = 8.dp),
            ) {
              CircularProgressIndicator(
                modifier = Modifier.size(26.dp),
                color = StrawberryPink,
                strokeWidth = 3.dp,
              )
              Spacer(modifier = Modifier.width(12.dp))
              Text(
                text = if (isCheckingAutoSignIn) "Sprawdzanie sesji..." else "Logowanie Google...",
                style = MaterialTheme.typography.titleMedium,
                color = CocoaInk,
              )
            }
          } else {
            ArcadePrimaryButton(
              text = "ZALOGUJ PRZEZ GOOGLE",
              icon = Icons.Rounded.Login,
              onClick = {
                errorMessage = null
                isSigningIn = true
                onGoogleSignInClicked(
                  context = context,
                  credentialManager = credentialManager,
                  onAuthSuccess = {
                    isSigningIn = false
                    onAuthSuccess()
                  },
                  onAuthError = { msg ->
                    isSigningIn = false
                    errorMessage = msg
                  },
                  scope = scope,
                  onAuthCancelled = { isSigningIn = false },
                )
              },
              containerColor = StrawberryPink,
              shadowColor = Color(0xFFB31B54),
              modifier = Modifier.fillMaxWidth(),
              testTag = "google_sign_in_button",
            )
          }
        }
      }
    }
  }
}
