package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.ElvoraAppShell
import com.example.ui.ElvoraViewModel
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CustomerQrMenuScreen
import com.example.ui.screens.QrScannerScreen
import com.example.ui.theme.ElvoraTheme
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
  private var pendingQrDeepLink by mutableStateOf<String?>(null)

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    pendingQrDeepLink = extractElvoraQrDeepLink(intent)

    setContent {
      val viewModel: ElvoraViewModel = viewModel(factory = ElvoraViewModel.Factory(applicationContext))
      val state by viewModel.uiState.collectAsStateWithLifecycle()
      var showSplash by remember { mutableStateOf(true) }

      LaunchedEffect(Unit) {
        delay(1500)
        showSplash = false
      }

      LaunchedEffect(pendingQrDeepLink) {
        val url = pendingQrDeepLink ?: return@LaunchedEffect
        viewModel.handleScannedQrPayload(url)
        pendingQrDeepLink = null
        showSplash = false
      }

      ElvoraTheme(darkTheme = state.darkMode, colorTheme = state.colorTheme) {
        Box(modifier = Modifier.fillMaxSize()) {
          when {
            state.isBootstrapping -> {
              ElvoraSplashScreen(onTapContinue = {})
            }
            state.showQrScanner -> {
              QrScannerScreen(
                state = state,
                onQrDecoded = { viewModel.handleScannedQrPayload(it) },
                onQuickSelectTable = { viewModel.openCustomerBrowseMode(it) },
                onClose = { viewModel.closeQrScanner() },
                onClearBanner = { viewModel.clearBanner() },
              )
            }
            state.customerQrSession != null || state.qrCustomerModeTable != null -> {
              val fallbackTable = state.customerQrSession?.table ?: state.qrCustomerModeTable ?: state.tables.firstOrNull() ?: com.example.data.model.DiningTableEntity(
                id = "tbl_fallback", restaurantId = state.restaurant?.id ?: "", branchId = state.activeBranch?.id ?: "", tableNumber = "1", name = "Table 1", area = "Main", capacity = 4
              )
              CustomerQrMenuScreen(
                table = fallbackTable,
                state = state,
                viewModel = viewModel,
                onExit = { viewModel.closeCustomerQrMenu() },
              )
            }
            state.currentUser == null -> AuthScreen(state = state, viewModel = viewModel)
            else -> ElvoraAppShell(state = state, viewModel = viewModel)
          }

          AnimatedVisibility(
            visible = showSplash && !state.isBootstrapping && pendingQrDeepLink == null,
            enter = fadeIn(),
            exit = fadeOut(),
          ) {
            ElvoraSplashScreen(onTapContinue = { showSplash = false })
          }
        }
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    extractElvoraQrDeepLink(intent)?.let { pendingQrDeepLink = it }
  }

  private fun extractElvoraQrDeepLink(intent: Intent?): String? {
    val data = intent?.data ?: return null
    val scheme = data.scheme?.lowercase() ?: return null
    if (scheme == "elvora") return data.toString()
    if ((scheme == "https" || scheme == "http") && (data.host?.contains("elvora") == true || data.path?.contains("menu") == true)) {
      return data.toString()
    }
    return null
  }
}

@Composable
fun ElvoraSplashScreen(onTapContinue: () -> Unit) {
  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .clickable { onTapContinue() },
    contentAlignment = Alignment.Center,
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(16.dp),
      modifier = Modifier.padding(32.dp),
    ) {
      Surface(
        color = Color(0xFFFCF8ED),
        shape = RoundedCornerShape(32.dp),
        shadowElevation = 12.dp,
        border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)),
      ) {
        Image(
          painter = painterResource(id = R.drawable.elvora_brand_logo),
          contentDescription = "ELVORA Brand Logo",
          contentScale = ContentScale.Fit,
          modifier = Modifier
            .size(164.dp)
            .padding(14.dp),
        )
      }
      Text(
        text = "ELVORA",
        style = MaterialTheme.typography.displayLarge.copy(
          fontSize = 42.sp,
          letterSpacing = 5.sp,
          fontWeight = FontWeight.Bold,
        ),
        color = MaterialTheme.colorScheme.onBackground,
      )
      Text(
        text = "RESTAURANT MANAGEMENT & POS",
        style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 2.sp),
        color = MaterialTheme.colorScheme.primary,
      )
      Spacer(Modifier.height(12.dp))
      CircularProgressIndicator(
        modifier = Modifier.size(28.dp),
        strokeWidth = 2.5.dp,
        color = MaterialTheme.colorScheme.primary,
      )
    }
  }
}
