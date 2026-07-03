package com.example.myapplication

import android.Manifest
import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.location.Location
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.myapplication.ui.theme.MyApplicationTheme as MiAppTheme
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.rememberMultiplePermissionsState
import com.google.android.gms.location.*
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

class PhotoLocationActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MiAppTheme {
                PhotoLocationScreen()
            }
        }
    }
}

@OptIn(ExperimentalPermissionsApi::class, ExperimentalMaterial3Api::class)
@Composable
fun PhotoLocationScreen() {
    val context = LocalContext.current
    var imageUri by remember { mutableStateOf<Uri?>(null) }
    var capturedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var locationAtCapture by remember { mutableStateOf<Location?>(null) }
    var isProcessing by remember { mutableStateOf(false) }

    // Estado de permisos combinados
    val permissionsState = rememberMultiplePermissionsState(
        permissions = listOf(
            Manifest.permission.CAMERA,
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
    )

    val fusedLocationClient = remember { LocationServices.getFusedLocationProviderClient(context) }

    // Launcher para la cámara
    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) {
            imageUri?.let { uri ->
                capturedBitmap = try {
                    context.contentResolver.openInputStream(uri)?.use {
                        android.graphics.BitmapFactory.decodeStream(it)
                    }
                } catch (e: Exception) { null }
            }
        }
        isProcessing = false
    }

    // Función para capturar ubicación y luego cámara
    @SuppressLint("MissingPermission")
    fun capturePhotoWithLocation() {
        isProcessing = true
        // Primero intentamos obtener la última ubicación conocida
        fusedLocationClient.lastLocation.addOnSuccessListener { location ->
            locationAtCapture = location
            // Luego lanzamos la cámara
            val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val storageDir = context.getExternalFilesDir(null)
            val imageFile = File.createTempFile("PHOTO_${timeStamp}_", ".jpg", storageDir)
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", imageFile)
            imageUri = uri
            takePictureLauncher.launch(uri)
        }.addOnFailureListener {
            isProcessing = false
        }
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Reto: Foto con GPS") }) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Área de visualización
            Card(
                modifier = Modifier.fillMaxWidth().height(400.dp),
                elevation = CardDefaults.cardElevation(4.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    capturedBitmap?.let {
                        Image(bitmap = it.asImageBitmap(), contentDescription = null, modifier = Modifier.fillMaxSize())
                        
                        // Overlay de ubicación sobre la foto
                        locationAtCapture?.let { loc ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                                modifier = Modifier.align(Alignment.BottomStart).padding(8.dp)
                            ) {
                                Text(
                                    " Lat: ${loc.latitude}\n Lon: ${loc.longitude}",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(4.dp)
                                )
                            }
                        }
                    } ?: Text("Esperando captura...")
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            if (permissionsState.allPermissionsGranted) {
                Button(
                    onClick = { capturePhotoWithLocation() },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isProcessing
                ) {
                    Text(if (isProcessing) "Procesando..." else "Capturar Foto con GPS")
                }
            } else {
                Button(onClick = { permissionsState.launchMultiplePermissionRequest() }) {
                    Text("Conceder Permisos (Cámara + GPS)")
                }
            }
        }
    }
}
