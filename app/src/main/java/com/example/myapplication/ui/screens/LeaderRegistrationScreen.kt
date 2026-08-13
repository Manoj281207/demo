package com.example.myapplication.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.LibraryViewModel
import com.example.myapplication.ui.components.CrestLogo
import com.example.myapplication.ui.theme.*

@Composable
fun LeaderRegistrationScreen(viewModel: LibraryViewModel) {
    var inchargeName by remember { mutableStateOf("") }
    var institutionName by remember { mutableStateOf("") }
    var mobileNumber by remember { mutableStateOf("") }
    val scrollState = rememberScrollState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Cream)
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 32.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Top
        ) {
            Spacer(modifier = Modifier.height(48.dp))
            CrestLogo()
            
            Spacer(modifier = Modifier.height(32.dp))
            
            Text(
                text = "Leader Setup",
                style = MaterialTheme.typography.headlineMedium,
                color = Forest,
                fontWeight = FontWeight.Bold
            )
            
            Text(
                text = "Configure your library details to start managing books and groups.",
                style = MaterialTheme.typography.bodyMedium,
                color = GreyMeta,
                textAlign = TextAlign.Center
            )
            
            Spacer(modifier = Modifier.height(32.dp))
            
            OutlinedTextField(
                value = inchargeName,
                onValueChange = { inchargeName = it },
                label = { Text("INCHARGE NAME") },
                placeholder = { Text("e.g. Dr. Emily Smith") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Sage,
                    unfocusedBorderColor = BorderColor,
                    focusedLabelColor = Sage
                ),
                singleLine = true
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            OutlinedTextField(
                value = institutionName,
                onValueChange = { institutionName = it },
                label = { Text("INSTITUTION NAME") },
                placeholder = { Text("e.g. City Central Library") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Sage,
                    unfocusedBorderColor = BorderColor,
                    focusedLabelColor = Sage
                ),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(16.dp))
            
            OutlinedTextField(
                value = mobileNumber,
                onValueChange = { mobileNumber = it },
                label = { Text("MOBILE NUMBER") },
                placeholder = { Text("e.g. +91 9876543210") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Sage,
                    unfocusedBorderColor = BorderColor,
                    focusedLabelColor = Sage
                ),
                singleLine = true
            )
            
            Spacer(modifier = Modifier.height(48.dp))
            
            Button(
                onClick = {
                    viewModel.completeLeaderProfile(inchargeName, institutionName, mobileNumber)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                enabled = inchargeName.isNotBlank() && institutionName.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = Sage),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = "FINISH SETUP",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    letterSpacing = 1.sp
                )
            }
            
            Spacer(modifier = Modifier.height(24.dp))

            TextButton(onClick = { viewModel.clearUserRole() }) {
                Text("SWITCH ACCESS LEVEL", color = Sage, fontWeight = FontWeight.Bold)
            }
            
            Spacer(modifier = Modifier.height(64.dp))
        }
    }
}
