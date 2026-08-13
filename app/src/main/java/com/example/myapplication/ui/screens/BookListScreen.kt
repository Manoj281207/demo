package com.example.myapplication.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.myapplication.Book
import com.example.myapplication.BookStatus
import com.example.myapplication.LibraryViewModel
import com.example.myapplication.UserRole
import com.example.myapplication.R
import com.example.myapplication.getEffectiveStatus
import com.example.myapplication.ui.components.AddBookDialog
import com.example.myapplication.ui.components.BorrowBookDialog
import com.example.myapplication.ui.components.OnLoanDialog
import com.example.myapplication.ui.theme.*
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookListScreen(
    viewModel: LibraryViewModel,
    onNavigateToGroup: () -> Unit,
    capturedUri: android.net.Uri? = null,
    scannedBarcode: String? = null,
    onTakePhoto: () -> Unit,
    onScanBarcode: () -> Unit,
    onPhotoUsed: () -> Unit,
    onBarcodeUsed: () -> Unit
) {
    val books by viewModel.filteredBooks.collectAsState(initial = emptyList())
    val totalBooks by viewModel.books.collectAsState()
    val members by viewModel.members.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val currentFilter by viewModel.currentFilter.collectAsState()
    val onLoanBooks by viewModel.onLoanBooks.collectAsState()
    val userRole by viewModel.userRole.collectAsState()
    val currentGroup by viewModel.currentGroup.collectAsState()
    val userProfile by viewModel.userProfile.collectAsState()
    val uploadProgress by viewModel.uploadProgress.collectAsState()
    val uploadError by viewModel.uploadError.collectAsState()
    val isSaving by viewModel.isSaving.collectAsState()

    val today = remember { LocalDate.now() }

    var showAddDialog by remember { mutableStateOf(false) }
    var showOnLoanDialog by remember { mutableStateOf(false) }
    var showProfileDialog by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    var pendingBorrowBook by remember { mutableStateOf<Book?>(null) }
    var selectedBookForDetail by remember { mutableStateOf<Book?>(null) }
    val sheetState = rememberModalBottomSheetState()
    
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        viewModel.statusMessage.collect { message ->
            android.widget.Toast.makeText(context, message, android.widget.Toast.LENGTH_LONG).show()
        }
    }

    LaunchedEffect(capturedUri, scannedBarcode) {
        if ((capturedUri != null) || (scannedBarcode != null)) {
            showAddDialog = true
        }
    }

    Scaffold(
        containerColor = Cream,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Cream),
                title = { 
                    Column {
                        Text("📚 eLibrary", style = MaterialTheme.typography.headlineMedium)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (userRole == UserRole.LEADER) "Leader Mode" else "Student Mode",
                                style = MaterialTheme.typography.labelSmall,
                                color = Orange
                            )
                            currentGroup?.let { group ->
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(
                                    color = Sage.copy(alpha = 0.15f),
                                    shape = RoundedCornerShape(4.dp),
                                    modifier = Modifier.clickable { onNavigateToGroup() }
                                ) {
                                    Text(
                                        text = "GROUP: ${group.code}",
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Forest
                                    )
                                }
                            }
                        }
                    }
                },
                actions = {
                    IconButton(onClick = onTakePhoto) {
                        Icon(Icons.Default.CameraAlt, contentDescription = "Quick Photo", tint = Forest)
                    }
                    IconButton(onClick = onNavigateToGroup) {
                        BadgedBox(badge = { if (members.isNotEmpty()) Badge(containerColor = Brick) { Text(members.size.toString()) } }) {
                            Icon(Icons.Default.People, contentDescription = "Group", tint = Forest)
                        }
                    }
                    if (userRole == UserRole.LEADER) {
                        IconButton(onClick = { showOnLoanDialog = true }) {
                            BadgedBox(badge = { if (onLoanBooks.isNotEmpty()) Badge(containerColor = Brick) { Text(onLoanBooks.size.toString()) } }) {
                                Icon(Icons.Default.Notifications, contentDescription = "Notifications", tint = Forest)
                            }
                        }
                    }
                    
                    Box {
                        IconButton(onClick = { showMenu = true }) {
                            Icon(Icons.Default.AccountCircle, contentDescription = "Profile", tint = Forest)
                        }
                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false },
                            modifier = Modifier.background(CreamLight)
                        ) {
                            DropdownMenuItem(
                                text = { Text("Profile", color = Forest) },
                                onClick = {
                                    showMenu = false
                                    showProfileDialog = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Logout", color = Color.Red) },
                                onClick = {
                                    showMenu = false
                                    viewModel.logout()
                                }
                            )
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            if (currentGroup != null) {
                FloatingActionButton(
                    onClick = { showAddDialog = true },
                    containerColor = Sage,
                    contentColor = Color.White,
                    shape = CircleShape
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add Book")
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(horizontal = 24.dp)
        ) {
            Text(
                text = "Your college library, at a glance.",
                style = MaterialTheme.typography.bodySmall,
                color = GreyMeta
            )

            Spacer(modifier = Modifier.height(18.dp))

            if (uploadProgress != null) {
                LinearProgressIndicator(
                    progress = { uploadProgress!! },
                    modifier = Modifier.fillMaxWidth().height(4.dp),
                    color = Sage,
                    trackColor = Sage.copy(alpha = 0.2f)
                )
                Text(
                    text = "Uploading book photo... ${(uploadProgress!! * 100).toInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = Sage,
                    modifier = Modifier.padding(top = 4.dp)
                )
                Spacer(modifier = Modifier.height(14.dp))
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { viewModel.setSearchQuery(it) },
                placeholder = { Text("Search title, author, or borrower…", color = GreyMeta) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = GreyMeta) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(4.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = CreamLight,
                    unfocusedContainerColor = CreamLight,
                    focusedBorderColor = Orange,
                    unfocusedBorderColor = BorderColor
                )
            )

            Spacer(modifier = Modifier.height(24.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("all", "available", "borrowed", "overdue").forEach { filter ->
                    FilterChip(
                        selected = currentFilter == filter,
                        onClick = { viewModel.setFilter(filter) },
                        label = { Text(filter.replaceFirstChar { it.uppercase() }) },
                        shape = RoundedCornerShape(999.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Sage,
                            selectedLabelColor = Color.White
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            borderColor = BorderColor,
                            selectedBorderColor = Sage,
                            enabled = true,
                            selected = currentFilter == filter
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            if (currentGroup == null) {
                Box(modifier = Modifier.fillMaxSize().padding(bottom = 100.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("👋", fontSize = 24.sp)
                        Text(
                            text = if (userRole == UserRole.LEADER) {
                                "Create or join a group first to start managing your library."
                            } else {
                                "You haven't joined a group yet. Go to the Groups section to join one."
                            },
                            style = MaterialTheme.typography.bodyLarge,
                            color = GreyMeta,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 32.dp)
                        )
                        Spacer(modifier = Modifier.height(24.dp))
                        Button(
                            onClick = onNavigateToGroup,
                            colors = ButtonDefaults.buttonColors(containerColor = Sage)
                        ) {
                            Text(if (userRole == UserRole.LEADER) "GO TO GROUPS" else "JOIN A GROUP")
                        }
                    }
                }
            } else if (totalBooks.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize().padding(bottom = 100.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("📖", fontSize = 24.sp)
                        Text(
                            text = "Your shelf is empty — add your first book to get started.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = GreyMeta,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 32.dp)
                        )
                    }
                }
            } else if (books.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize().padding(bottom = 100.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("🔍", fontSize = 24.sp)
                        Text(
                            text = "No books match your current search or filter.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = GreyMeta,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 32.dp)
                        )
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 100.dp)
                ) {
                    items(books, key = { it.id }) { book ->
                        BookCard(
                            book = book,
                            today = today,
                            userRole = userRole ?: UserRole.STUDENT,
                            isInGroup = currentGroup != null,
                            onBorrow = { pendingBorrowBook = it },
                            onReturn = { viewModel.returnBook(it.id) },
                            onDelete = { viewModel.deleteBook(it.id) },
                            onClick = { selectedBookForDetail = book }
                        )
                    }
                }
            }
        }
    }

    selectedBookForDetail?.let { book ->
        ModalBottomSheet(
            onDismissRequest = { selectedBookForDetail = null },
            sheetState = sheetState,
            containerColor = CreamLight,
            dragHandle = { BottomSheetDefaults.DragHandle(color = GreyMeta) }
        ) {
            BookDetailContent(
                book = book,
                today = today,
                onClose = { selectedBookForDetail = null }
            )
        }
    }

    if (showAddDialog) {
        AddBookDialog(
            userRole = userRole ?: UserRole.STUDENT,
            capturedUri = capturedUri,
            scannedBarcode = scannedBarcode,
            studentName = if (userRole == UserRole.STUDENT) userProfile.studentName else null,
            studentClass = if (userRole == UserRole.STUDENT) userProfile.studentClass else null,
            onTakePhoto = onTakePhoto,
            onScanBarcode = onScanBarcode,
            isUploading = isSaving,
            uploadProgress = uploadProgress,
            uploadError = uploadError,
            onDismiss = { 
                showAddDialog = false
                onPhotoUsed()
                onBarcodeUsed()
            },
            onConfirm = { title, author, barcode, coverUri, _, _ ->
                val sName = if (userRole == UserRole.STUDENT) userProfile.studentName else null
                val sClass = if (userRole == UserRole.STUDENT) userProfile.studentClass else null
                
                viewModel.addBook(title, author, barcode, coverUri, sName, sClass)
            }
        )
    }


    
    // Explicit success monitor to close dialog
    LaunchedEffect(Unit) {
        viewModel.addBookSuccess.collect { success ->
            if (success && showAddDialog) {
                showAddDialog = false
                onPhotoUsed()
                onBarcodeUsed()
            }
        }
    }

    if (showOnLoanDialog) {
        OnLoanDialog(
            loanBooks = onLoanBooks,
            onDismiss = { showOnLoanDialog = false }
        )
    }

    if (showProfileDialog) {
        ProfileDialog(
            profile = userProfile,
            userRole = userRole ?: UserRole.STUDENT,
            onDismiss = { showProfileDialog = false },
            onSave = { incharge, mobile, institution, sName, sClass, sId ->
                viewModel.updateProfile(incharge, mobile, institution, sName, sClass, sId)
            }
        )
    }

    pendingBorrowBook?.let { book ->
        BorrowBookDialog(
            bookTitle = book.title,
            userProfile = userProfile,
            userRole = userRole ?: UserRole.STUDENT,
            onDismiss = { pendingBorrowBook = null },
            onConfirm = { name, studentClass, id, days ->
                viewModel.borrowBook(book.id, name, studentClass, id, days)
                pendingBorrowBook = null
            }
        )
    }
}

@Composable
fun BookCard(
    book: Book,
    today: LocalDate,
    userRole: UserRole,
    isInGroup: Boolean,
    onBorrow: (Book) -> Unit,
    onReturn: (Book) -> Unit,
    onDelete: (Book) -> Unit,
    onClick: () -> Unit
) {
    val status = remember(book, today) { getEffectiveStatus(book, today) }
    val (statusColor, statusBg, _) = when (status) {
        BookStatus.AVAILABLE -> Triple(Sage, SageLight, BorderColor)
        BookStatus.BORROWED -> Triple(Color(0xFF8A4A1F), OrangeSoft, Color(0xFFB4732A))
        BookStatus.OVERDUE -> Triple(Brick, BrickLight, Brick)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .border(1.dp, BorderColor, RoundedCornerShape(4.dp)),
        colors = CardDefaults.cardColors(containerColor = CreamLight),
        shape = RoundedCornerShape(4.dp)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Status bar indicator
            Box(modifier = Modifier.width(4.dp).fillMaxHeight().align(Alignment.CenterStart).background(statusColor))
            
            Row(
                modifier = Modifier
                    .padding(12.dp)
                    .padding(start = 4.dp)
                    .fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!book.coverUri.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .size(85.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Cream)
                            .border(1.dp, BorderColor, RoundedCornerShape(8.dp))
                    ) {
                        SubcomposeAsyncImage(
                            model = ImageRequest.Builder(LocalContext.current)
                                .data(book.coverUri)
                                .crossfade(true)
                                .diskCachePolicy(coil.request.CachePolicy.ENABLED)
                                .build(),
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop,
                            loading = {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(24.dp),
                                        strokeWidth = 2.dp,
                                        color = Sage.copy(alpha = 0.5f)
                                    )
                                }
                            },
                            error = {
                                Icon(
                                    imageVector = Icons.Default.AccountCircle,
                                    contentDescription = null,
                                    tint = GreyMeta.copy(alpha = 0.3f),
                                    modifier = Modifier.padding(20.dp)
                                )
                            }
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(85.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Sage.copy(alpha = 0.05f))
                            .border(1.dp, BorderColor, RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("📖", fontSize = 32.sp)
                    }
                }
                Spacer(modifier = Modifier.width(16.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = book.title, 
                        style = MaterialTheme.typography.titleMedium, 
                        color = Forest,
                        fontWeight = FontWeight.Bold
                    )
                    
                    if (book.barcode.isNotBlank()) {
                        Surface(
                            color = Orange.copy(alpha = 0.1f),
                            shape = RoundedCornerShape(4.dp),
                            modifier = Modifier.padding(vertical = 2.dp)
                        ) {
                            Text(
                                text = "ID: ${book.barcode}",
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFB4732A),
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                    
                    Text(book.author, style = MaterialTheme.typography.bodySmall, color = GreyMeta)
                    
                    if (status != BookStatus.AVAILABLE && book.studentName != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            color = statusColor.copy(alpha = 0.1f),
                            shape = RoundedCornerShape(4.dp),
                            border = androidx.compose.foundation.BorderStroke(0.5.dp, statusColor.copy(alpha = 0.5f))
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
                                Text(
                                    text = "STUDENT: ${book.studentName}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = statusColor,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                if (!book.studentId.isNullOrBlank()) {
                                    Text(
                                        text = "REG NO: ${book.studentId}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                        color = statusColor.copy(alpha = 0.8f),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Surface(
                        color = statusBg,
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = if (status == BookStatus.BORROWED) "DUE ${book.dueDate}" else if (status == BookStatus.OVERDUE) "OVERDUE" else "AVAILABLE",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = statusColor,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (status == BookStatus.AVAILABLE && (userRole == UserRole.LEADER || isInGroup)) {
                            TextButton(onClick = { onBorrow(book) }, colors = ButtonDefaults.textButtonColors(contentColor = Sage)) { 
                                Text("Check out", fontWeight = FontWeight.Bold, fontSize = 12.sp) 
                            }
                        } else if (userRole == UserRole.LEADER) {
                            TextButton(onClick = { onReturn(book) }, colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFF8A4A1F))) { 
                                Text("Return", fontWeight = FontWeight.Bold, fontSize = 12.sp) 
                            }
                        }
                        
                        if (userRole == UserRole.LEADER) {
                            IconButton(onClick = { onDelete(book) }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Default.Delete, contentDescription = "Remove", tint = Orange, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}



@Composable
fun BookDetailContent(
    book: Book,
    today: LocalDate,
    onClose: () -> Unit
) {
    val status = remember(book, today) { getEffectiveStatus(book, today) }
    val statusColor = when (status) {
        BookStatus.AVAILABLE -> Sage
        BookStatus.BORROWED -> Color(0xFF8A4A1F)
        BookStatus.OVERDUE -> Brick
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp)
            .padding(bottom = 32.dp)
    ) {
        Row(verticalAlignment = Alignment.Top) {
            if (!book.coverUri.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .size(120.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Cream)
                        .border(1.dp, BorderColor, RoundedCornerShape(12.dp))
                ) {
                    SubcomposeAsyncImage(
                        model = ImageRequest.Builder(LocalContext.current)
                            .data(book.coverUri)
                            .crossfade(true)
                            .build(),
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                        loading = {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = Sage)
                            }
                        },
                        error = {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text("⚠️", fontSize = 32.sp)
                            }
                        }
                    )
                }
                Spacer(modifier = Modifier.width(20.dp))
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = book.title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = Forest,
                    fontWeight = FontWeight.Bold,
                    fontSize = 24.sp,
                    lineHeight = 30.sp
                )
                Text(
                    text = "by ${book.author}",
                    style = MaterialTheme.typography.titleMedium,
                    color = GreyMeta,
                    fontSize = 18.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        HorizontalDivider(color = BorderColor.copy(alpha = 0.5f))

        Spacer(modifier = Modifier.height(24.dp))

        BookDetailRow(
            label = "STATUS",
            value = status.name,
            valueColor = statusColor
        )

        if (book.barcode.isNotBlank()) {
            Spacer(modifier = Modifier.height(20.dp))
            BookDetailRow(
                label = "BARCODE / ISBN",
                value = book.barcode
            )
        }

        if (book.dueDate != null) {
            Spacer(modifier = Modifier.height(20.dp))
            BookDetailRow(
                label = "DUE DATE",
                value = book.dueDate
            )
        }

        if (book.studentName != null) {
            Spacer(modifier = Modifier.height(20.dp))
            BookDetailRow(
                label = "BORROWED BY",
                value = book.studentName
            )
        }

        if (book.studentClass != null) {
            Spacer(modifier = Modifier.height(20.dp))
            BookDetailRow(
                label = "CLASS",
                value = book.studentClass
            )
        }

        if (book.studentId != null) {
            Spacer(modifier = Modifier.height(20.dp))
            BookDetailRow(
                label = "STUDENT ID",
                value = book.studentId
            )
        }

        Spacer(modifier = Modifier.height(40.dp))

        Button(
            onClick = onClose,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Sage),
            shape = RoundedCornerShape(8.dp)
        ) {
            Text("Close Details", fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun ProfileDialog(
    profile: com.example.myapplication.UserProfile,
    userRole: UserRole,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String) -> Unit
) {
    var isEditing by remember { mutableStateOf(false) }
    var inchargeName by remember { mutableStateOf(profile.inchargeName) }
    var mobileNumber by remember { mutableStateOf(profile.mobileNumber) }
    var institutionName by remember { mutableStateOf(profile.institutionName) }
    var studentName by remember { mutableStateOf(profile.studentName) }
    var studentClass by remember { mutableStateOf(profile.studentClass) }
    var studentId by remember { mutableStateOf(profile.studentId) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CreamLight,
        title = { 
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("User Profile", fontWeight = FontWeight.Bold, color = Forest)
                if (!isEditing) {
                    TextButton(onClick = { isEditing = true }) {
                        Text("Edit", color = Orange)
                    }
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                if (userRole == UserRole.LEADER) {
                    EditableProfileItem(
                        label = "INCHARGE NAME",
                        value = inchargeName,
                        isEditing = isEditing,
                        onValueChange = { inchargeName = it }
                    )
                    EditableProfileItem(
                        label = "MOBILE NUMBER",
                        value = mobileNumber,
                        isEditing = isEditing,
                        onValueChange = { mobileNumber = it }
                    )
                } else {
                    EditableProfileItem(
                        label = "NAME",
                        value = studentName,
                        isEditing = isEditing,
                        onValueChange = { studentName = it }
                    )
                    EditableProfileItem(
                        label = "CLASS",
                        value = studentClass,
                        isEditing = isEditing,
                        onValueChange = { studentClass = it }
                    )
                    EditableProfileItem(
                        label = "STUDENT ID",
                        value = studentId,
                        isEditing = isEditing,
                        onValueChange = { studentId = it }
                    )
                }
                EditableProfileItem(
                    label = "SCHOOL / COLLEGE",
                    value = institutionName,
                    isEditing = isEditing,
                    onValueChange = { institutionName = it }
                )
            }
        },
        confirmButton = {
            if (isEditing) {
                Row {
                    TextButton(onClick = { isEditing = false }) {
                        Text("CANCEL", color = Brick)
                    }
                    TextButton(onClick = {
                        onSave(inchargeName, mobileNumber, institutionName, studentName, studentClass, studentId)
                        isEditing = false
                    }) {
                        Text("SAVE", color = Sage, fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                TextButton(onClick = onDismiss) {
                    Text("CLOSE", color = Sage, fontWeight = FontWeight.Bold)
                }
            }
        },
        shape = RoundedCornerShape(12.dp)
    )
}

@Composable
fun EditableProfileItem(
    label: String,
    value: String,
    isEditing: Boolean,
    onValueChange: (String) -> Unit
) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = GreyMeta,
            letterSpacing = 1.2.sp
        )
        if (isEditing) {
            OutlinedTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                textStyle = MaterialTheme.typography.titleMedium.copy(color = Forest),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Sage,
                    unfocusedBorderColor = BorderColor
                ),
                singleLine = true
            )
        } else {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = Forest,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun BookDetailRow(label: String, value: String, valueColor: Color = Forest) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = GreyMeta,
            letterSpacing = 1.5.sp,
            fontSize = 12.sp
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            color = valueColor,
            fontWeight = FontWeight.SemiBold,
            fontSize = 20.sp
        )
    }
}
