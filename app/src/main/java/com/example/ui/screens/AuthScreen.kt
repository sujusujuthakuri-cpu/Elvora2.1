package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.clickable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.ElvoraUiState
import com.example.ui.ElvoraViewModel
import com.example.ui.components.ElvoraLogoMark

private enum class AuthTab { LOGIN, SIGN_UP, PIN_UNLOCK, FORGOT_OTP }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AuthScreen(
  state: ElvoraUiState,
  viewModel: ElvoraViewModel,
) {
  var activeTab by remember { mutableStateOf(AuthTab.LOGIN) }
  var identifier by remember { mutableStateOf("owner@elvora.com") }
  var password by remember { mutableStateOf("elvora123") }
  var showPassword by remember { mutableStateOf(false) }

  // Sign-up & restaurant setup fields
  var ownerName by remember { mutableStateOf("") }
  var regEmail by remember { mutableStateOf("") }
  var regPhone by remember { mutableStateOf("") }
  var regPassword by remember { mutableStateOf("") }
  var restName by remember { mutableStateOf("") }
  var restAddress by remember { mutableStateOf("") }
  var currency by remember { mutableStateOf("NPR") }
  var taxPct by remember { mutableStateOf("13") }

  // PIN unlock
  var pinCode by remember { mutableStateOf("") }

  // OTP Forgot password
  var otpIdentifier by remember { mutableStateOf("owner@elvora.com") }
  var generatedOtp by remember { mutableStateOf<String?>(null) }
  var enteredOtp by remember { mutableStateOf("") }
  var newPassword by remember { mutableStateOf("") }

  // Google Local Sign-In dialog
  var showGoogleDialog by remember { mutableStateOf(false) }
  var googleName by remember { mutableStateOf("Aayush Bishwas") }
  var googleEmail by remember { mutableStateOf("aayushbishwas1@gmail.com") }

  Scaffold(
    containerColor = MaterialTheme.colorScheme.background,
  ) { padding ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(padding)
        .statusBarsPadding()
        .navigationBarsPadding(),
      contentAlignment = Alignment.TopCenter,
    ) {
      Column(
        modifier = Modifier
          .widthIn(max = 640.dp)
          .fillMaxSize()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
      ) {
        // ELVORA Starting Brand Showcase Card
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          shape = MaterialTheme.shapes.large,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(vertical = 22.dp, horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Surface(
              color = Color(0xFFFCF8ED),
              shape = RoundedCornerShape(24.dp),
              shadowElevation = 6.dp,
              border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)),
            ) {
              Image(
                painter = painterResource(id = R.drawable.elvora_brand_logo),
                contentDescription = "ELVORA Official Logo",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                  .size(116.dp)
                  .padding(8.dp),
              )
            }
            Text(
              text = "ELVORA",
              style = MaterialTheme.typography.displayLarge,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = "Restaurant Management, POS, QR Menu & Analytics",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.primary,
            )
          }
        }

        // Direct Customer Table QR Menu Access
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
          shape = RoundedCornerShape(18.dp),
          border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
          modifier = Modifier
            .fillMaxWidth()
            .clickable { viewModel.openQrScanner() }
            .testTag("auth_scan_table_qr_button"),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(46.dp),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  Icons.Default.QrCodeScanner,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onPrimary,
                  modifier = Modifier.size(26.dp),
                )
              }
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Dine-In Customer? Scan Table QR",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
              )
              Text(
                text = "Tap here to scan QR code & browse menu immediately",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
              )
            }
            Icon(
              Icons.AutoMirrored.Filled.ArrowForward,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
            )
          }
        }

        // Auth mode chips
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          FilterChip(
            selected = activeTab == AuthTab.LOGIN,
            onClick = { activeTab = AuthTab.LOGIN; viewModel.clearAuthError() },
            label = { Text("Sign In") },
            modifier = Modifier.testTag("tab_login"),
          )
          FilterChip(
            selected = activeTab == AuthTab.SIGN_UP,
            onClick = { activeTab = AuthTab.SIGN_UP; viewModel.clearAuthError() },
            label = { Text("Create Restaurant") },
            modifier = Modifier.testTag("tab_signup"),
          )
          FilterChip(
            selected = activeTab == AuthTab.PIN_UNLOCK,
            onClick = { activeTab = AuthTab.PIN_UNLOCK; viewModel.clearAuthError() },
            label = { Text("Staff PIN") },
            modifier = Modifier.testTag("tab_pin"),
          )
          FilterChip(
            selected = activeTab == AuthTab.FORGOT_OTP,
            onClick = { activeTab = AuthTab.FORGOT_OTP; viewModel.clearAuthError() },
            label = { Text("Forgot / OTP") },
            modifier = Modifier.testTag("tab_otp"),
          )
        }

        AnimatedVisibility(visible = state.authError != null) {
          Surface(
            color = MaterialTheme.colorScheme.errorContainer,
            shape = MaterialTheme.shapes.small,
          ) {
            Text(
              text = state.authError.orEmpty(),
              color = MaterialTheme.colorScheme.onErrorContainer,
              style = MaterialTheme.typography.bodyMedium,
              modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            )
          }
        }

        AnimatedVisibility(visible = state.bannerMessage != null) {
          Surface(
            color = MaterialTheme.colorScheme.secondaryContainer,
            shape = MaterialTheme.shapes.small,
          ) {
            Text(
              text = state.bannerMessage.orEmpty(),
              color = MaterialTheme.colorScheme.onSecondaryContainer,
              style = MaterialTheme.typography.bodyMedium,
              modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            )
          }
        }

        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          shape = MaterialTheme.shapes.large,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            when (activeTab) {
              AuthTab.LOGIN -> {
                Text("Sign in to ELVORA Workspace", style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(
                  value = identifier,
                  onValueChange = { identifier = it },
                  label = { Text("Email or Phone Number") },
                  leadingIcon = { Icon(Icons.Default.Person, contentDescription = "Email or phone") },
                  singleLine = true,
                  modifier = Modifier.fillMaxWidth().testTag("login_identifier_input"),
                )
                OutlinedTextField(
                  value = password,
                  onValueChange = { password = it },
                  label = { Text("Password") },
                  leadingIcon = { Icon(Icons.Default.Lock, contentDescription = "Password") },
                  trailingIcon = {
                    IconButton(onClick = { showPassword = !showPassword }) {
                      Icon(
                        if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = "Toggle password",
                      )
                    }
                  },
                  visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                  singleLine = true,
                  modifier = Modifier.fillMaxWidth().testTag("login_password_input"),
                )
                Button(
                  onClick = { viewModel.loginWithCredentials(identifier, password) },
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("login_button"),
                ) {
                  Text("Sign In to Dashboard")
                }
                OutlinedButton(
                  onClick = { showGoogleDialog = true },
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("google_signin_button"),
                ) {
                  Text("Continue with Google Account")
                }

                HorizontalDivider()
                Text(
                  "Quick Role Access (Seeded ELVORA Staff • Password: elvora123)",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  listOf(
                    "Owner" to "owner@elvora.com",
                    "Manager" to "manager@elvora.com",
                    "Cashier" to "cashier@elvora.com",
                    "Waiter" to "waiter@elvora.com",
                    "Kitchen" to "kitchen@elvora.com",
                    "Delivery" to "delivery@elvora.com",
                    "Super Admin" to "superadmin@elvora.com",
                  ).forEach { (label, email) ->
                    AssistChip(
                      onClick = { viewModel.loginWithCredentials(email, "elvora123") },
                      leadingIcon = {
                        if (label == "Super Admin") {
                          Icon(Icons.Default.AdminPanelSettings, contentDescription = label, modifier = Modifier.size(16.dp))
                        }
                      },
                      label = { Text(label) },
                    )
                  }
                }
              }

              AuthTab.SIGN_UP -> {
                Text("Register Restaurant & Owner", style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(
                  value = ownerName,
                  onValueChange = { ownerName = it },
                  label = { Text("Owner Full Name") },
                  leadingIcon = { Icon(Icons.Default.Person, contentDescription = "Owner name") },
                  modifier = Modifier.fillMaxWidth().testTag("signup_owner_input"),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                  OutlinedTextField(
                    value = regEmail,
                    onValueChange = { regEmail = it },
                    label = { Text("Email") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.weight(1f),
                  )
                  OutlinedTextField(
                    value = regPhone,
                    onValueChange = { regPhone = it },
                    label = { Text("Phone") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.weight(1f),
                  )
                }
                OutlinedTextField(
                  value = regPassword,
                  onValueChange = { regPassword = it },
                  label = { Text("Create Password") },
                  visualTransformation = PasswordVisualTransformation(),
                  modifier = Modifier.fillMaxWidth(),
                )
                HorizontalDivider()
                OutlinedTextField(
                  value = restName,
                  onValueChange = { restName = it },
                  label = { Text("Restaurant / Cafe Name") },
                  leadingIcon = { Icon(Icons.Default.Restaurant, contentDescription = "Restaurant name") },
                  modifier = Modifier.fillMaxWidth().testTag("signup_restaurant_input"),
                )
                OutlinedTextField(
                  value = restAddress,
                  onValueChange = { restAddress = it },
                  label = { Text("Branch Address") },
                  modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                  OutlinedTextField(
                    value = currency,
                    onValueChange = { currency = it.uppercase().take(3) },
                    label = { Text("Currency (NPR)") },
                    modifier = Modifier.weight(1f),
                  )
                  OutlinedTextField(
                    value = taxPct,
                    onValueChange = { taxPct = it },
                    label = { Text("VAT %") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                  )
                }
                Button(
                  onClick = {
                    viewModel.registerOwner(
                      ownerName = ownerName,
                      email = regEmail,
                      phone = regPhone,
                      password = regPassword,
                      restaurantName = restName,
                      address = restAddress,
                      currency = currency.ifBlank { "NPR" },
                      taxPercent = taxPct.toDoubleOrNull() ?: 13.0,
                    )
                  },
                  modifier = Modifier.fillMaxWidth().height(50.dp).testTag("signup_submit_button"),
                ) {
                  Text("Launch ELVORA Restaurant")
                }
              }

              AuthTab.PIN_UNLOCK -> {
                Text("POS Terminal Staff PIN Unlock", style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(
                  value = identifier,
                  onValueChange = { identifier = it },
                  label = { Text("Staff Email or Phone") },
                  modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                  value = pinCode,
                  onValueChange = { pinCode = it.take(4) },
                  label = { Text("4-Digit PIN (e.g. 1111 Owner, 3333 Cashier)") },
                  leadingIcon = { Icon(Icons.Default.Key, contentDescription = "PIN") },
                  keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                  visualTransformation = PasswordVisualTransformation(),
                  modifier = Modifier.fillMaxWidth(),
                )
                Button(
                  onClick = { viewModel.loginWithPin(identifier, pinCode) },
                  modifier = Modifier.fillMaxWidth().height(50.dp),
                ) {
                  Text("Unlock Terminal")
                }
              }

              AuthTab.FORGOT_OTP -> {
                Text("Reset Password via OTP Verification", style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(
                  value = otpIdentifier,
                  onValueChange = { otpIdentifier = it },
                  label = { Text("Registered Email or Phone") },
                  leadingIcon = { Icon(Icons.Default.Phone, contentDescription = "Phone or email") },
                  modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                  OutlinedButton(
                    onClick = { generatedOtp = viewModel.requestOtpReset() },
                    modifier = Modifier.height(48.dp),
                  ) {
                    Text("Send OTP")
                  }
                  state.activeOtpHint?.let { hint ->
                    Text(hint, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                  }
                }
                if (generatedOtp != null) {
                  OutlinedTextField(
                    value = enteredOtp,
                    onValueChange = { enteredOtp = it },
                    label = { Text("Enter 6-Digit OTP") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                  )
                  OutlinedTextField(
                    value = newPassword,
                    onValueChange = { newPassword = it },
                    label = { Text("New Password") },
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth(),
                  )
                  Button(
                    onClick = {
                      if (enteredOtp.trim() == generatedOtp && newPassword.length >= 4) {
                        viewModel.completeOtpPasswordReset(otpIdentifier, newPassword)
                        activeTab = AuthTab.LOGIN
                      } else {
                        viewModel.showBanner("Enter matching 6-digit OTP and password (min 4 chars).")
                      }
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                  ) {
                    Text("Verify OTP & Reset Password")
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  if (showGoogleDialog) {
    AlertDialog(
      onDismissRequest = { showGoogleDialog = false },
      title = { Text("ELVORA Google Account Access") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            "Sign in with your Google profile to create or open your local ELVORA restaurant workspace.",
            style = MaterialTheme.typography.bodyMedium,
          )
          OutlinedTextField(
            value = googleName,
            onValueChange = { googleName = it },
            label = { Text("Display Name") },
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = googleEmail,
            onValueChange = { googleEmail = it },
            label = { Text("Google Email") },
            modifier = Modifier.fillMaxWidth(),
          )
        }
      },
      confirmButton = {
        Button(onClick = {
          showGoogleDialog = false
          viewModel.signInLocalGoogle(googleName, googleEmail)
        }) {
          Text("Continue")
        }
      },
      dismissButton = {
        TextButton(onClick = { showGoogleDialog = false }) { Text("Cancel") }
      },
    )
  }
}
