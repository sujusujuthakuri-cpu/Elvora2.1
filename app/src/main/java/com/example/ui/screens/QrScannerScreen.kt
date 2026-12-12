package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.os.Build
import android.util.Size
import android.view.MotionEvent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.model.DiningTableEntity
import com.example.ui.ElvoraUiState
import com.example.util.ElvoraQrDecoder
import com.example.util.ElvoraQrParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QrScannerScreen(
  state: ElvoraUiState,
  onQrDecoded: (String) -> Unit,
  onQuickSelectTable: (DiningTableEntity?) -> Unit,
  onClose: () -> Unit,
  onClearBanner: () -> Unit = {},
) {
  BackHandler { onClose() }

  val context = LocalContext.current
  val scope = rememberCoroutineScope()

  var hasCameraPermission by remember {
    mutableStateOf(
      ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
        PackageManager.PERMISSION_GRANTED
    )
  }
  val permissionLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.RequestPermission(),
  ) { granted ->
    hasCameraPermission = granted
  }

  LaunchedEffect(Unit) {
    if (!hasCameraPermission) {
      permissionLauncher.launch(Manifest.permission.CAMERA)
    }
  }

  var torchEnabled by remember { mutableStateOf(false) }
  var scanFeedback by remember { mutableStateOf<String?>(null) }
  var manualQrInput by remember { mutableStateOf("") }
  var activeCamera by remember { mutableStateOf<Camera?>(null) }

  val galleryQrPicker = rememberLauncherForActivityResult(
    ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    if (uri != null) {
      scope.launch {
        val decoded = withContext(Dispatchers.IO) {
          runCatching {
            val bmp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
              val source = ImageDecoder.createSource(context.contentResolver, uri)
              ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
              }
            } else {
              context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
              }
            }
            bmp?.let {
              try {
                ElvoraQrDecoder.decodeBitmap(it)
              } finally {
                it.recycle()
              }
            }
          }.getOrNull()
        }
        if (!decoded.isNullOrBlank()) {
          onQrDecoded(decoded)
        } else {
          scanFeedback = "No valid QR code found in the selected photo. Try a clearer QR image or enter table code below."
        }
      }
    }
  }

  val availableTables = remember(state.tables) { state.tables }
  val snackbarHostState = remember { SnackbarHostState() }
  LaunchedEffect(state.bannerMessage) {
    state.bannerMessage?.let { msg ->
      scanFeedback = msg
      snackbarHostState.showSnackbar(msg)
      onClearBanner()
    }
  }

  Scaffold(
    containerColor = MaterialTheme.colorScheme.background,
    snackbarHost = { SnackbarHost(snackbarHostState) },
    topBar = {
      Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 4.dp,
        modifier = Modifier.statusBarsPadding(),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IconButton(onClick = onClose, modifier = Modifier.testTag("qr_scanner_back")) {
              Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Close QR Scanner")
            }
            Column {
              Text("Scan Table QR Menu", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
              Text(
                "Point camera at any ELVORA table QR code",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          if (hasCameraPermission && activeCamera?.cameraInfo?.hasFlashUnit() == true) {
            IconButton(
              onClick = {
                val next = !torchEnabled
                torchEnabled = next
                activeCamera?.cameraControl?.enableTorch(next)
              },
            ) {
              Icon(
                if (torchEnabled) Icons.Default.FlashOn else Icons.Default.FlashOff,
                contentDescription = "Toggle Flashlight",
                tint = MaterialTheme.colorScheme.primary,
              )
            }
          }
        }
      }
    },
  ) { padding ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(padding)
        .navigationBarsPadding()
        .verticalScroll(rememberScrollState())
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Card(
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0B1120)),
        modifier = Modifier
          .fillMaxWidth()
          .height(310.dp),
      ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          if (hasCameraPermission) {
            CameraQrPreview(
              onQrDetected = { code ->
                if (ElvoraQrParser.parse(code) != null) {
                  scanFeedback = null
                  onQrDecoded(code)
                } else {
                  scanFeedback = "Scanned \"$code\" — not an ELVORA table QR code."
                }
              },
              onCameraBound = { cam -> activeCamera = cam },
              onError = { msg -> scanFeedback = msg },
            )
            Box(
              modifier = Modifier
                .size(210.dp)
                .border(2.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(20.dp)),
            )
            Surface(
              color = Color.Black.copy(alpha = 0.6f),
              shape = RoundedCornerShape(50),
              modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 12.dp),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Icon(Icons.Default.QrCodeScanner, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                Text(
                  "Align QR code inside the frame",
                  style = MaterialTheme.typography.labelMedium,
                  color = Color.White,
                )
              }
            }
          } else {
            Column(
              modifier = Modifier.padding(24.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Icon(
                Icons.Default.CameraAlt,
                contentDescription = "Camera Permission Needed",
                tint = Color.White,
                modifier = Modifier.size(44.dp),
              )
              Text(
                "Camera access lets customers scan table QR codes directly",
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                textAlign = TextAlign.Center,
              )
              Button(
                onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                modifier = Modifier.testTag("grant_camera_qr_button"),
              ) {
                Text("Enable Camera Scanner")
              }
            }
          }
        }
      }

      scanFeedback?.let { msg ->
        Surface(
          color = MaterialTheme.colorScheme.errorContainer,
          shape = RoundedCornerShape(12.dp),
        ) {
          Text(
            text = msg,
            color = MaterialTheme.colorScheme.onErrorContainer,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier
              .fillMaxWidth()
              .padding(12.dp),
          )
        }
      }

      OutlinedButton(
        onClick = {
          scanFeedback = null
          galleryQrPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        },
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
          .fillMaxWidth()
          .height(50.dp)
          .testTag("scan_qr_gallery_button"),
      ) {
        Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text("Scan Saved QR Image from Gallery")
      }

      if (availableTables.isNotEmpty()) {
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
          shape = RoundedCornerShape(16.dp),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Icon(Icons.Default.QrCode2, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
              Text("Or Tap Your Table Number to Visit Menu", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            }
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              availableTables.forEach { tbl ->
                FilterChip(
                  selected = false,
                  onClick = { onQuickSelectTable(tbl) },
                  leadingIcon = { Icon(Icons.Default.RestaurantMenu, contentDescription = null, modifier = Modifier.size(16.dp)) },
                  label = { Text("${tbl.tableNumber} • ${tbl.name}") },
                )
              }
            }
          }
        }
      }

      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
        shape = RoundedCornerShape(16.dp),
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text("Enter Table Code or QR Link", style = MaterialTheme.typography.titleMedium)
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            OutlinedTextField(
              value = manualQrInput,
              onValueChange = { manualQrInput = it },
              placeholder = { Text("e.g. T1 or elvora://menu?...") },
              singleLine = true,
              modifier = Modifier
                .weight(1f)
                .testTag("manual_qr_code_input"),
            )
            Button(
              enabled = manualQrInput.isNotBlank(),
              onClick = { onQrDecoded(manualQrInput.trim()) },
              modifier = Modifier
                .height(52.dp)
                .testTag("manual_qr_open_button"),
            ) {
              Text("Open")
            }
          }
        }
      }
    }
  }
}

@Composable
private fun CameraQrPreview(
  onQrDetected: (String) -> Unit,
  onCameraBound: (Camera) -> Unit,
  onError: (String) -> Unit,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
  val lastScannedCode = remember { AtomicReference<String?>(null) }
  val lastScannedAtMs = remember { AtomicLong(0L) }
  val boundCamera = remember { AtomicReference<Camera?>(null) }

  val previewView = remember {
    PreviewView(context).apply {
      scaleType = PreviewView.ScaleType.FILL_CENTER
      setOnTouchListener { view, event ->
        if (event.action == MotionEvent.ACTION_UP) {
          val cam = boundCamera.get()
          if (cam != null) {
            val point = meteringPointFactory.createPoint(event.x, event.y)
            val action = FocusMeteringAction.Builder(point)
              .setAutoCancelDuration(3, TimeUnit.SECONDS)
              .build()
            cam.cameraControl.startFocusAndMetering(action)
          }
          view.performClick()
        }
        true
      }
    }
  }

  DisposableEffect(lifecycleOwner) {
    val providerFuture = ProcessCameraProvider.getInstance(context)
    val mainExecutor = ContextCompat.getMainExecutor(context)
    var boundProvider: ProcessCameraProvider? = null

    providerFuture.addListener(
      {
        runCatching {
          val cameraProvider = providerFuture.get()
          boundProvider = cameraProvider

          val preview = Preview.Builder().build().also {
            it.surfaceProvider = previewView.surfaceProvider
          }

          val resolutionSelector = ResolutionSelector.Builder()
            .setResolutionStrategy(
              ResolutionStrategy(
                Size(1280, 720),
                ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER,
              )
            )
            .build()

          val imageAnalysis = ImageAnalysis.Builder()
            .setResolutionSelector(resolutionSelector)
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .build()
            .also { analysis ->
              analysis.setAnalyzer(analysisExecutor) { imageProxy ->
                val decoded = decodeQrFromImageProxy(imageProxy)
                imageProxy.close()
                if (!decoded.isNullOrBlank()) {
                  val now = System.currentTimeMillis()
                  val prevCode = lastScannedCode.get()
                  val prevTime = lastScannedAtMs.get()
                  if (decoded != prevCode || (now - prevTime) > 1800L) {
                    lastScannedCode.set(decoded)
                    lastScannedAtMs.set(now)
                    mainExecutor.execute { onQrDetected(decoded) }
                  }
                }
              }
            }

          cameraProvider.unbindAll()
          val camera = cameraProvider.bindToLifecycle(
            lifecycleOwner,
            CameraSelector.DEFAULT_BACK_CAMERA,
            preview,
            imageAnalysis,
          )
          boundCamera.set(camera)
          onCameraBound(camera)
        }.onFailure { err ->
          onError(err.message ?: "Unable to start camera preview on this device.")
        }
      },
      mainExecutor,
    )

    onDispose {
      boundCamera.set(null)
      runCatching { boundProvider?.unbindAll() }
      analysisExecutor.shutdown()
    }
  }

  AndroidView(
    factory = { previewView },
    modifier = Modifier
      .fillMaxSize()
      .clip(RoundedCornerShape(22.dp))
      .background(Color.Black),
  )
}

private fun decodeQrFromImageProxy(image: ImageProxy): String? {
  val plane = image.planes.firstOrNull() ?: return null
  val width = image.width
  val height = image.height
  val rowStride = plane.rowStride
  val pixelStride = plane.pixelStride
  val buffer = plane.buffer
  val yBytes = ByteArray(width * height)

  buffer.rewind()
  if (pixelStride == 1 && rowStride == width) {
    buffer.get(yBytes, 0, yBytes.size)
  } else {
    val rowBuffer = ByteArray(rowStride)
    for (row in 0 until height) {
      val remaining = buffer.remaining()
      if (remaining <= 0) break
      val toRead = minOf(rowStride, remaining)
      buffer.get(rowBuffer, 0, toRead)
      if (pixelStride == 1) {
        System.arraycopy(rowBuffer, 0, yBytes, row * width, minOf(width, toRead))
      } else {
        for (col in 0 until width) {
          val idx = col * pixelStride
          if (idx < toRead) {
            yBytes[row * width + col] = rowBuffer[idx]
          }
        }
      }
    }
  }
  return ElvoraQrDecoder.decodeYuvLumaPlane(yBytes, width, height)
}
