package com.example.myapplication.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.*
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.LibraryViewModel
import com.example.myapplication.Member
import com.example.myapplication.UserRole
import com.example.myapplication.ui.theme.*
import kotlinx.coroutines.launch
import android.content.Intent

// Colors from HTML
private val Forest = Color(0xFF1C2B20)
private val ErrorColor = Color(0xFFE0725A)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupScreen(
    viewModel: LibraryViewModel,
    onNavigateBack: () -> Unit
) {
    val members by viewModel.members.collectAsState()
    val pendingMembers by viewModel.pendingMembers.collectAsState()
    val currentGroup by viewModel.currentGroup.collectAsState()
    val userRole by viewModel.userRole.collectAsState()
    var selectedTab by remember { mutableStateOf(if (userRole == UserRole.LEADER) "create" else "join") }
    val scrollState = rememberScrollState()
    val clipboardManager = LocalClipboardManager.current
    val context = LocalContext.current

    Scaffold(
        containerColor = Cream,
        modifier = Modifier.imePadding(),
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Cream),
                title = { Text("👥 Library Group", style = MaterialTheme.typography.titleLarge, color = Forest) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Forest)
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (currentGroup != null) {
                // Prominent Group Info Header
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp),
                    colors = CardDefaults.cardColors(containerColor = Sage),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(20.dp).fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = currentGroup!!.name.uppercase(),
                                color = Color.White.copy(alpha = 0.8f),
                                style = MaterialTheme.typography.labelSmall,
                                letterSpacing = 2.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = currentGroup!!.code,
                                color = Color.White,
                                style = MaterialTheme.typography.headlineLarge,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 4.sp,
                                modifier = Modifier.combinedClickable(
                                    onClick = {},
                                    onLongClick = {
                                        clipboardManager.setText(AnnotatedString(currentGroup!!.code))
                                    }
                                )
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Surface(
                                color = Color.White.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = "LONG PRESS TO COPY",
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.sp
                                )
                            }
                        }

                        IconButton(
                            onClick = {
                                val sendIntent: Intent = Intent().apply {
                                    action = Intent.ACTION_SEND
                                    putExtra(Intent.EXTRA_TEXT, "Join my eLibrary group '${currentGroup!!.name}' using code: ${currentGroup!!.code}\n\nLink: elibrary://join?code=${currentGroup!!.code}")
                                    type = "text/plain"
                                }
                                val shareIntent = Intent.createChooser(sendIntent, null)
                                context.startActivity(shareIntent)
                            },
                            modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = "Share", tint = Color.White)
                        }
                    }
                }
            }

            // Tab Switcher for Join/Create (only if needed for Leaders)
            if (currentGroup == null && userRole == UserRole.LEADER) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .background(Forest.copy(alpha = 0.05f))
                        .padding(4.dp)
                ) {
                    TabItem(
                        text = "Join",
                        isSelected = selectedTab == "join",
                        modifier = Modifier.weight(1f),
                        onClick = { selectedTab = "join" }
                    )
                    TabItem(
                        text = "Create",
                        isSelected = selectedTab == "create",
                        modifier = Modifier.weight(1f),
                        onClick = { selectedTab = "create" }
                    )
                }
                
                Spacer(modifier = Modifier.height(24.dp))
            }

            // Action Panels (Join/Create)
            if (currentGroup == null) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = CreamLight,
                    border = androidx.compose.foundation.BorderStroke(1.dp, BorderColor)
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        if (userRole == UserRole.STUDENT || selectedTab == "join") {
                            JoinPanel(viewModel)
                        } else if (userRole == UserRole.LEADER && selectedTab == "create") {
                            CreatePanel(viewModel)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Pending Requests Section (for Leaders)
            if (userRole == UserRole.LEADER && pendingMembers.isNotEmpty()) {
                Text(
                    "PENDING REQUESTS (${pendingMembers.size})",
                    color = GreyMeta,
                    style = MaterialTheme.typography.labelSmall,
                    letterSpacing = 1.2.sp,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    pendingMembers.forEach { member ->
                        PendingMemberItem(
                            member = member,
                            onAccept = { viewModel.acceptMember(member) },
                            onReject = { viewModel.rejectMember(member) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }

            // Group Members Section
            if (members.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "MEMBERS (${members.size})",
                        color = GreyMeta,
                        style = MaterialTheme.typography.labelSmall,
                        letterSpacing = 1.2.sp
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    members.forEach { member ->
                        MemberItem(
                            member = member, 
                            userRole = userRole ?: UserRole.STUDENT,
                            onRemove = { viewModel.removeMember(it.id) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
fun PendingMemberItem(member: Member, onAccept: () -> Unit, onReject: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, BorderColor, RoundedCornerShape(8.dp))
            .background(CreamLight, RoundedCornerShape(8.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(Sage.copy(alpha = 0.1f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = member.name.take(1).uppercase(),
                color = Sage,
                fontWeight = FontWeight.Bold
            )
        }
        
        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(member.name, fontWeight = FontWeight.Bold, color = Forest)
            Text("Wants to join", color = GreyMeta, style = MaterialTheme.typography.labelSmall)
        }

        Row {
            IconButton(onClick = onReject) {
                Icon(Icons.Default.Clear, contentDescription = "Reject", tint = ErrorColor)
            }
            IconButton(onClick = onAccept) {
                Icon(Icons.Default.Check, contentDescription = "Accept", tint = Sage)
            }
        }
    }
}

@Composable
fun TabItem(text: String, isSelected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(if (isSelected) Sage else Color.Transparent)
            .clickable { onClick() }
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text.uppercase(),
            color = if (isSelected) Color.White else Forest,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
            fontSize = 13.sp,
            letterSpacing = 1.sp
        )
    }
}

@Composable
fun JoinPanel(viewModel: LibraryViewModel) {
    val deepLinkCode by viewModel.deepLinkCode.collectAsState()
    var code by remember { mutableStateOf(deepLinkCode ?: "") }
    var userName by remember { mutableStateOf("") }
    var statusMessage by remember { mutableStateOf("") }
    var isSuccess by remember { mutableStateOf(false) }
    var isJoining by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(deepLinkCode) {
        if (deepLinkCode != null) {
            code = deepLinkCode!!
            viewModel.setDeepLinkCode(null)
        }
    }

    Text("Join a group", color = Forest, style = MaterialTheme.typography.titleMedium)
    Text(
        "Enter the 6-character code your group owner shared with you. You'll need approval to join.",
        color = GreyMeta,
        style = MaterialTheme.typography.bodySmall,
        lineHeight = 18.sp,
        modifier = Modifier.padding(vertical = 8.dp)
    )

    Spacer(modifier = Modifier.height(16.dp))

    CodeInput(initialCode = code, onCodeChanged = { code = it })

    Spacer(modifier = Modifier.height(16.dp))

    OutlinedTextField(
        value = userName,
        onValueChange = { userName = it },
        label = { Text("Your Name") },
        modifier = Modifier.fillMaxWidth(),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Sage,
            unfocusedBorderColor = BorderColor
        ),
        shape = RoundedCornerShape(8.dp)
    )

    Spacer(modifier = Modifier.height(18.dp))

    Button(
        onClick = {
            isJoining = true
            scope.launch {
                val success = viewModel.joinGroup(code, userName, null)
                if (success) {
                    statusMessage = "Joined group successfully!"
                    isSuccess = true
                } else {
                    statusMessage = "Invalid code. Please try again."
                    isSuccess = false
                }
                isJoining = false
            }
        },
        modifier = Modifier.fillMaxWidth(),
        enabled = code.length == 6 && userName.isNotBlank() && !isJoining,
        colors = ButtonDefaults.buttonColors(
            containerColor = Sage,
            contentColor = Color.White
        ),
        shape = RoundedCornerShape(8.dp)
    ) {
        if (isJoining) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = Color.White,
                strokeWidth = 2.dp
            )
        } else {
            Text("JOIN GROUP", fontWeight = FontWeight.Bold)
        }
    }

    if (statusMessage.isNotBlank()) {
        Text(
            text = statusMessage,
            color = if (isSuccess) Color(0xFF8EC9A1) else ErrorColor,
            fontSize = 13.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 14.dp)
        )
    }
}

@Composable
fun CreatePanel(viewModel: LibraryViewModel) {
    var groupName by remember { mutableStateOf("") }
    var ownerName by remember { mutableStateOf("") }
    var isCreating by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    Text("Create a group", color = Forest, style = MaterialTheme.typography.titleMedium)
    Text(
        "Name your group, then share the code with classmates so they can join.",
        color = GreyMeta,
        style = MaterialTheme.typography.bodySmall,
        lineHeight = 18.sp,
        modifier = Modifier.padding(vertical = 8.dp)
    )

    Spacer(modifier = Modifier.height(16.dp))

    Text("GROUP NAME", color = GreyMeta, fontSize = 12.sp, letterSpacing = 1.sp)
    OutlinedTextField(
        value = groupName,
        onValueChange = { groupName = it },
        placeholder = { Text("e.g. CS201 Study Group", color = GreyMeta.copy(alpha = 0.5f)) },
        modifier = Modifier.fillMaxWidth(),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Sage,
            unfocusedBorderColor = BorderColor
        ),
        shape = RoundedCornerShape(8.dp)
    )

    Spacer(modifier = Modifier.height(12.dp))

    Text("YOUR NAME", color = GreyMeta, fontSize = 12.sp, letterSpacing = 1.sp)
    OutlinedTextField(
        value = ownerName,
        onValueChange = { ownerName = it },
        modifier = Modifier.fillMaxWidth(),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Sage,
            unfocusedBorderColor = BorderColor
        ),
        shape = RoundedCornerShape(8.dp)
    )

    Spacer(modifier = Modifier.height(20.dp))

    Button(
        onClick = {
            isCreating = true
            errorMessage = ""
            scope.launch {
                val result = viewModel.createGroup(groupName, ownerName)
                if (result == null || result.startsWith("ERROR_")) {
                    errorMessage = when (result) {
                        "ERROR_PERMISSION_DENIED" -> "Permission Denied: Ensure Firestore is set up correctly."
                        "ERROR_TIMEOUT" -> "Connection Timeout. Check your internet."
                        else -> "Error: $result"
                    }
                }
                isCreating = false
            }
        },
        modifier = Modifier.fillMaxWidth(),
        enabled = groupName.isNotBlank() && ownerName.isNotBlank() && !isCreating,
        colors = ButtonDefaults.buttonColors(
            containerColor = Sage,
            contentColor = Color.White
        ),
        shape = RoundedCornerShape(8.dp)
    ) {
        if (isCreating) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = Color.White,
                strokeWidth = 2.dp
            )
        } else {
            Text("CREATE GROUP", fontWeight = FontWeight.Bold)
        }
    }

    if (errorMessage.isNotBlank()) {
        Text(
            text = errorMessage,
            color = ErrorColor,
            fontSize = 13.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 10.dp)
        )
    }
}

@Composable
fun CodeInput(initialCode: String = "", onCodeChanged: (String) -> Unit) {
    val code = remember { 
        val list = mutableStateListOf("", "", "", "", "", "")
        initialCode.take(6).forEachIndexed { index, c -> list[index] = c.toString() }
        list
    }
    val focusRequesters = remember { List(6) { FocusRequester() } }
    val focusManager = LocalFocusManager.current

    LaunchedEffect(initialCode) {
        if (initialCode.length == 6) {
            initialCode.forEachIndexed { index, c -> code[index] = c.toString() }
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        for (i in 0 until 6) {
            OutlinedTextField(
                value = code[i],
                onValueChange = { newValue ->
                    if (newValue.length <= 1) {
                        val char = newValue.uppercase().filter { it.isLetterOrDigit() }
                        code[i] = char
                        onCodeChanged(code.joinToString(""))
                        if (char.isNotEmpty() && i < 5) {
                            focusRequesters[i + 1].requestFocus()
                        }
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .focusRequester(focusRequesters[i])
                    .onKeyEvent { keyEvent ->
                        if (keyEvent.type == KeyEventType.KeyDown && keyEvent.key == Key.Backspace && code[i].isEmpty() && i > 0) {
                            focusRequesters[i - 1].requestFocus()
                            true
                        } else {
                            false
                        }
                    },
                textStyle = LocalTextStyle.current.copy(
                    textAlign = TextAlign.Center,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Cream
                ),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Characters,
                    keyboardType = KeyboardType.Ascii
                ),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Orange,
                    unfocusedBorderColor = Cream.copy(alpha = 0.18f),
                    focusedContainerColor = Color.Black.copy(alpha = 0.3f),
                    unfocusedContainerColor = Color.Black.copy(alpha = 0.3f),
                    cursorColor = Orange
                ),
                shape = RoundedCornerShape(10.dp)
            )
        }
    }

    LaunchedEffect(Unit) {
        focusRequesters[0].requestFocus()
    }
}

@Composable
fun MemberItem(member: Member, userRole: UserRole, onRemove: (Member) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, BorderColor, RoundedCornerShape(8.dp))
            .background(CreamLight, RoundedCornerShape(8.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(Sage.copy(alpha = 0.1f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = member.name.take(1).uppercase(),
                color = Sage,
                fontWeight = FontWeight.Bold
            )
        }
        
        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(member.name, fontWeight = FontWeight.Bold, color = Forest)
            if (member.studentId != null) {
                Text(member.studentId, color = GreyMeta, style = MaterialTheme.typography.labelSmall)
            }
        }
        if (userRole == UserRole.LEADER) {
            IconButton(onClick = { onRemove(member) }) {
                Icon(Icons.Default.Close, contentDescription = "Remove", tint = ErrorColor)
            }
        }
    }
}
