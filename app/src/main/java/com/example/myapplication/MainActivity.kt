package com.example.myapplication

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.core.net.toUri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.myapplication.ui.screens.BookListScreen
import com.example.myapplication.ui.screens.GroupScreen
import com.example.myapplication.ui.screens.LoginScreen
import com.example.myapplication.ui.screens.LeaderRegistrationScreen
import com.example.myapplication.ui.screens.SplashScreen
import com.example.myapplication.ui.screens.StudentRegistrationScreen
import com.example.myapplication.ui.theme.MyApplicationTheme
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.barcode.common.Barcode
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

class MainActivity : ComponentActivity() {
    // Current photo URI that should be shown in the UI
    private var photoUri by mutableStateOf<Uri?>(null)
    // Temporary URI to hold the location while camera is active
    private var pendingCameraUri by mutableStateOf<Uri?>(null)
    
    // Scanned barcode state
    private var scannedBarcode by mutableStateOf<String?>(null)

    private val takePictureLauncher = registerForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        if (success) {
            // Only update the public photoUri when we know for sure it was captured
            photoUri = pendingCameraUri
            Toast.makeText(this, "Photo captured!", Toast.LENGTH_SHORT).show()
        } else {
            // Don't clear photoUri if it already had a previous photo (e.g. from a previous successful capture)
            // unless we want to reset it on cancel. 
            // In this case, pendingCameraUri was just a potential new photo.
            pendingCameraUri = null
            Toast.makeText(this, "Photo capture cancelled", Toast.LENGTH_SHORT).show()
        }
    }

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { isGranted: Boolean ->
        if (isGranted) {
            launchCameraInternal()
        } else {
            Toast.makeText(this, "Camera permission is required to take photos", Toast.LENGTH_LONG).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Restore states
        savedInstanceState?.getString("saved_photo_uri")?.let {
            photoUri = it.toUri()
        }
        savedInstanceState?.getString("pending_camera_uri")?.let {
            pendingCameraUri = it.toUri()
        }
        savedInstanceState?.getString("saved_barcode")?.let {
            scannedBarcode = it
        }

        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                val viewModel: LibraryViewModel = viewModel()
                
                // Handle initial deep link
                handleIntent(intent, viewModel)

                val isLoggedIn by viewModel.isLoggedIn.collectAsState()
                val userRole by viewModel.userRole.collectAsState()
                val isProfileComplete by viewModel.isProfileComplete.collectAsState()
                
                // Only show branding animation on first activity creation (not recreation)
                var showSplashAnimation by rememberSaveable { 
                    mutableStateOf(savedInstanceState == null) 
                }

                LaunchedEffect(showSplashAnimation) {
                    if (showSplashAnimation) {
                        delay(2500.milliseconds)
                        showSplashAnimation = false
                    }
                }

                // Selection logic:
                // 1. If no role is selected, show Splash with Role Selection (built-in 2.5s animation)
                // 2. If role is known, show a 2.5s branding splash then proceed
                if (userRole == null) {
                    SplashScreen(
                        onRoleSelected = { role ->
                            viewModel.setUserRole(role)
                        },
                    )
                } else if (showSplashAnimation) {
                    SplashScreen(onRoleSelected = {}, showOnlyAnimation = true)
                } else if (userRole == UserRole.LEADER && !isLoggedIn) {
                    LoginScreen(viewModel = viewModel)
                } else if (!isProfileComplete) {
                    if (userRole == UserRole.STUDENT) {
                        StudentRegistrationScreen(viewModel = viewModel)
                    } else {
                        LeaderRegistrationScreen(viewModel = viewModel)
                    }
                } else {
                    LibraryApp(
                        viewModel = viewModel,
                        capturedUri = photoUri,
                        scannedBarcode = scannedBarcode,
                        onTakePhoto = { checkPermissionAndLaunchCamera() },
                        onScanBarcode = { launchBarcodeScanner() },
                        onPhotoUsed = { photoUri = null },
                        onBarcodeUsed = { scannedBarcode = null },
                    )
                }
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        photoUri?.let { outState.putString("saved_photo_uri", it.toString()) }
        pendingCameraUri?.let { outState.putString("pending_camera_uri", it.toString()) }
        scannedBarcode?.let { outState.putString("saved_barcode", it) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        val viewModel = androidx.lifecycle.ViewModelProvider(this)[LibraryViewModel::class.java]
        handleIntent(intent, viewModel)
    }

    private fun handleIntent(intent: Intent?, viewModel: LibraryViewModel) {
        val data: Uri? = intent?.data
        if (data != null && data.scheme == "elibrary" && data.host == "join") {
            data.getQueryParameter("code")?.let { code ->
                viewModel.setDeepLinkCode(code)
            }
        }
    }

    private fun checkPermissionAndLaunchCamera() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            launchCameraInternal()
        } else {
            requestPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    private fun launchCameraInternal() {
        try {
            val photoFile = createImageFile()
            val uri = FileProvider.getUriForFile(
                this,
                "com.example.myapplication.fileprovider",
                photoFile
            )
            pendingCameraUri = uri
            takePictureLauncher.launch(uri)
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "Error starting camera: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun createImageFile(): File {
        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        // Using externalCacheDir to ensure external camera apps can reliably write to it
        val storageDir = File(externalCacheDir, "photos")
        if (!storageDir.exists()) storageDir.mkdirs()
        return File.createTempFile("PHOTO_${timeStamp}_", ".jpg", storageDir)
    }

    private fun launchBarcodeScanner() {
        val options = GmsBarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_ALL_FORMATS)
            .enableAutoZoom()
            .build()

        val scanner = GmsBarcodeScanning.getClient(this, options)

        scanner.startScan()
            .addOnSuccessListener { barcode ->
                scannedBarcode = barcode.rawValue
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Scanning failed: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }
}

@Composable
fun LibraryApp(
    viewModel: LibraryViewModel,
    capturedUri: Uri?,
    scannedBarcode: String?,
    onTakePhoto: () -> Unit,
    onScanBarcode: () -> Unit,
    onPhotoUsed: () -> Unit,
    onBarcodeUsed: () -> Unit
) {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = "book_list") {
        composable("book_list") {
            BookListScreen(
                viewModel = viewModel,
                onNavigateToGroup = { navController.navigate("group") },
                capturedUri = capturedUri,
                scannedBarcode = scannedBarcode,
                onTakePhoto = onTakePhoto,
                onScanBarcode = onScanBarcode,
                onPhotoUsed = onPhotoUsed,
                onBarcodeUsed = onBarcodeUsed
            )
        }
        composable("group") {
            GroupScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }
}
