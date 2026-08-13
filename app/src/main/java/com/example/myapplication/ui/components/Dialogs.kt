package com.example.myapplication.ui.components

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.Icons
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.myapplication.Book
import com.example.myapplication.BookStatus
import com.example.myapplication.Member
import com.example.myapplication.UserRole
import com.example.myapplication.ui.theme.BorderColor
import com.example.myapplication.ui.theme.Brick
import com.example.myapplication.ui.theme.BrickLight
import com.example.myapplication.ui.theme.Cream
import com.example.myapplication.ui.theme.CreamLight
import com.example.myapplication.ui.theme.Forest
import com.example.myapplication.ui.theme.GreyMeta
import com.example.myapplication.ui.theme.OrangeSoft
import com.example.myapplication.ui.theme.Sage

@Composable
fun AddBookDialog(
    userRole: UserRole,
    capturedUri: Uri? = null,
    scannedBarcode: String? = null,
    studentName: String? = null,
    studentClass: String? = null,
    onTakePhoto: () -> Unit,
    onScanBarcode: () -> Unit,
    onDismiss: () -> Unit,
    isUploading: Boolean = false,
    uploadProgress: Float? = null,
    uploadError: String? = null,
    onConfirm: (title: String, author: String, barcode: String, coverUri: String?, studentName: String?, studentClass: String?) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var author by remember { mutableStateOf("") }
    var barcode by remember { mutableStateOf("") }

    // Sync external scanned barcode to internal state
    LaunchedEffect(scannedBarcode) {
        if (scannedBarcode != null) {
            barcode = scannedBarcode
        }
    }

    AlertDialog(
        onDismissRequest = { if (!isUploading) onDismiss() },
        containerColor = CreamLight,
        title = { 
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(if (userRole == UserRole.LEADER) "Add a book to Shelf" else "Borrow a new book", style = MaterialTheme.typography.titleLarge)
                if (isUploading) {
                    Spacer(modifier = Modifier.width(12.dp))
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = Sage)
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (isUploading) {
                    LinearProgressIndicator(
                        progress = { uploadProgress ?: 0f },
                        modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
                        color = Sage,
                        trackColor = Sage.copy(alpha = 0.2f)
                    )
                    Text(
                        text = "UPLOADING PHOTO... ${( (uploadProgress ?: 0f) * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = Sage,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }

                if (userRole == UserRole.STUDENT && studentName != null) {
                    Surface(
                        color = Sage.copy(alpha = 0.1f),
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "👤 Borrowing as: $studentName${studentClass?.let { " ($it)" } ?: ""}",
                            modifier = Modifier.padding(8.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = Forest,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                }

                Text(
                    text = "A photo and barcode are REQUIRED to verify the book.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Sage,
                    fontWeight = FontWeight.Bold
                )

                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("BOOK TITLE", style = MaterialTheme.typography.labelSmall) }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(4.dp))
                OutlinedTextField(value = author, onValueChange = { author = it }, label = { Text("AUTHOR", style = MaterialTheme.typography.labelSmall) }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(4.dp))
                OutlinedTextField(
                    value = barcode, 
                    onValueChange = { barcode = it }, 
                    label = { Text("BARCODE / ISBN *", style = MaterialTheme.typography.labelSmall) }, 
                    modifier = Modifier.fillMaxWidth(), 
                    shape = RoundedCornerShape(4.dp),
                    trailingIcon = {
                        IconButton(onClick = onScanBarcode, enabled = !isUploading) {
                            Icon(Icons.Default.QrCodeScanner, contentDescription = "Scan", tint = Sage)
                        }
                    },
                    placeholder = { Text("Scan or enter barcode number", fontSize = 12.sp) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Sage,
                        unfocusedBorderColor = if (barcode.isBlank()) Brick.copy(alpha = 0.5f) else BorderColor
                    ),
                    enabled = !isUploading
                )

                if (uploadError != null) {
                    Surface(
                        color = Brick.copy(alpha = 0.1f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Brick)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "UPLOAD FAILED",
                                color = Brick,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = uploadError,
                                color = Brick,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Check your connection and try saving again.",
                                color = Brick.copy(alpha = 0.7f),
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }

                if (barcode.isNotBlank()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        color = Sage.copy(alpha = 0.05f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, Sage, RoundedCornerShape(8.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.QrCode, contentDescription = null, tint = Sage, modifier = Modifier.size(28.dp))
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("BARCODE IDENTIFIED ✅", style = MaterialTheme.typography.labelSmall, color = Sage, fontWeight = FontWeight.Bold)
                                Text(barcode, style = MaterialTheme.typography.titleLarge, color = Forest, fontWeight = FontWeight.ExtraBold, letterSpacing = 2.sp)
                            }
                        }
                    }
                }

                if (capturedUri != null) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("PHOTO PREVIEW ✅", style = MaterialTheme.typography.labelSmall, color = Sage, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .border(2.dp, Sage, RoundedCornerShape(8.dp))
                            .background(Cream),
                        contentAlignment = Alignment.Center
                    ) {
                        AsyncImage(
                            model = ImageRequest.Builder(LocalContext.current)
                                .data(capturedUri)
                                .crossfade(true)
                                .build(),
                            contentDescription = "Book Photo",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("NO PHOTO CAPTURED ⚠️", style = MaterialTheme.typography.labelSmall, color = Brick)
                }

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = onTakePhoto,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isUploading,
                    colors = ButtonDefaults.buttonColors(containerColor = if (capturedUri == null) Brick.copy(alpha = 0.1f) else Sage.copy(alpha = 0.1f), contentColor = Forest),
                    border = androidx.compose.foundation.BorderStroke(1.dp, if (capturedUri == null) Brick else Sage),
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text(if (capturedUri == null) "📷 TAKE REQUIRED PHOTO" else "↻ RETAKE PHOTO")
                }
            }
        },
        confirmButton = {
            val isReady = title.isNotBlank() && barcode.isNotBlank() && capturedUri != null && !isUploading
            Button(
                onClick = { 
                    onConfirm(
                        title, 
                        author, 
                        barcode,
                        capturedUri?.toString(), 
                        null,
                        null
                    ) 
                }, 
                enabled = isReady,
                colors = ButtonDefaults.buttonColors(containerColor = Sage, disabledContainerColor = Sage.copy(alpha = 0.3f)),
                shape = RoundedCornerShape(4.dp)
            ) {
                if (isUploading) {
                    Text("Uploading...")
                } else {
                    Text(if (userRole == UserRole.LEADER) "Add to shelf" else "Confirm Borrow")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isUploading) { Text("Cancel", color = GreyMeta) }
        }
    )
}

@Composable
fun BorrowBookDialog(
    bookTitle: String,
    userProfile: com.example.myapplication.UserProfile,
    userRole: UserRole,
    onDismiss: () -> Unit,
    onConfirm: (studentName: String, studentClass: String, studentId: String, days: Int) -> Unit
) {
    var studentName by remember { mutableStateOf(if (userRole == UserRole.STUDENT) userProfile.studentName else "") }
    var studentClass by remember { mutableStateOf(if (userRole == UserRole.STUDENT) userProfile.studentClass else "") }
    var studentId by remember { mutableStateOf(if (userRole == UserRole.STUDENT) userProfile.studentId else "") }
    var phoneNumber by remember { mutableStateOf(if (userRole == UserRole.STUDENT) userProfile.mobileNumber else "") }
    var days by remember { mutableStateOf(14) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CreamLight,
        title = { Text("Check out: $bookTitle", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (userRole == UserRole.STUDENT) 
                        "Confirm your details and choose the loan period."
                    else 
                        "Enter the student's details and choose the loan period.",
                    style = MaterialTheme.typography.bodySmall,
                    color = GreyMeta
                )

                OutlinedTextField(
                    value = studentName, 
                    onValueChange = { studentName = it }, 
                    label = { Text("STUDENT NAME", style = MaterialTheme.typography.labelSmall) }, 
                    modifier = Modifier.fillMaxWidth(), 
                    shape = RoundedCornerShape(4.dp),
                    readOnly = userRole == UserRole.STUDENT
                )
                OutlinedTextField(
                    value = studentClass, 
                    onValueChange = { studentClass = it }, 
                    label = { Text("CLASS / GRADE", style = MaterialTheme.typography.labelSmall) }, 
                    modifier = Modifier.fillMaxWidth(), 
                    shape = RoundedCornerShape(4.dp),
                    readOnly = userRole == UserRole.STUDENT
                )
                OutlinedTextField(
                    value = studentId, 
                    onValueChange = { studentId = it }, 
                    label = { Text("REGISTER NUMBER", style = MaterialTheme.typography.labelSmall) }, 
                    modifier = Modifier.fillMaxWidth(), 
                    shape = RoundedCornerShape(4.dp)
                )
                OutlinedTextField(
                    value = phoneNumber, 
                    onValueChange = { phoneNumber = it }, 
                    label = { Text("PHONE NUMBER", style = MaterialTheme.typography.labelSmall) }, 
                    modifier = Modifier.fillMaxWidth(), 
                    shape = RoundedCornerShape(4.dp),
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                        keyboardType = androidx.compose.ui.text.input.KeyboardType.Phone
                    )
                )
                
                Text("LOAN PERIOD", style = MaterialTheme.typography.labelSmall, color = GreyMeta)
                
                var isCustomDays by remember { mutableStateOf(false) }
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(3, 7, 14).forEach { d ->
                        FilterChip(
                            selected = !isCustomDays && days == d,
                            onClick = { 
                                days = d
                                isCustomDays = false
                            },
                            label = { Text("$d days") },
                            shape = RoundedCornerShape(4.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Sage,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                    
                    FilterChip(
                        selected = isCustomDays,
                        onClick = { isCustomDays = true },
                        label = { Text("Custom") },
                        shape = RoundedCornerShape(4.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Sage,
                            selectedLabelColor = Color.White
                        )
                    )
                }

                if (isCustomDays) {
                    OutlinedTextField(
                        value = if (days == 0) "" else days.toString(),
                        onValueChange = { 
                            days = it.filter { char -> char.isDigit() }.toIntOrNull() ?: 0
                        },
                        label = { Text("ENTER DAYS (Manual)", style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(4.dp),
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                            keyboardType = androidx.compose.ui.text.input.KeyboardType.Number
                        ),
                        placeholder = { Text("e.g. 5", fontSize = 12.sp) }
                    )
                    
                    if (days > 0) {
                        Text(
                            text = "Loan will be due in $days days.",
                            style = MaterialTheme.typography.labelSmall,
                            color = Sage,
                            modifier = Modifier.padding(start = 4.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(studentName, studentClass, studentId, days) }, 
                enabled = studentName.isNotBlank() && studentClass.isNotBlank() && days > 0,
                colors = ButtonDefaults.buttonColors(containerColor = Sage),
                shape = RoundedCornerShape(4.dp)
            ) {
                Text("Confirm checkout")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = GreyMeta) }
        }
    )
}

@Composable
fun OnLoanDialog(
    loanBooks: List<Book>,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CreamLight,
        title = { Text("📋 Books on loan", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(modifier = Modifier.heightIn(max = 400.dp)) {
                Text(
                    "Every student currently holding a book from the shelf.",
                    style = MaterialTheme.typography.bodySmall,
                    color = GreyMeta,
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                if (loanBooks.isEmpty()) {
                    Text("No books are currently checked out.", color = GreyMeta, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp))
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(loanBooks) { book ->
                            val isOverdue = book.dueDate != null && java.time.LocalDate.parse(book.dueDate).isBefore(java.time.LocalDate.now())
                            LoanItem(book, isOverdue)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                Text("Close", color = Sage, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
fun LoanItem(book: Book, isOverdue: Boolean) {
    val borderColor = if (isOverdue) Brick else BorderColor
    val bgColor = if (isOverdue) BrickLight else Color.Transparent

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, borderColor, RoundedCornerShape(4.dp))
            .background(bgColor, RoundedCornerShape(4.dp))
            .padding(12.dp)
    ) {
        Text(book.title, style = MaterialTheme.typography.titleSmall, color = Forest)
        Text("👤 ${book.studentName ?: "Unknown"} · ${book.studentId ?: ""}", style = MaterialTheme.typography.bodySmall, color = Sage, fontWeight = FontWeight.Medium)
        Text(
            text = if (isOverdue) "OVERDUE · was due ${book.dueDate}" else "Due ${book.dueDate}",
            style = MaterialTheme.typography.labelSmall,
            color = if (isOverdue) Brick else GreyMeta
        )
    }
}
