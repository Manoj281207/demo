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
fun StudentRegistrationScreen(viewModel: LibraryViewModel) {
    var name by remember { mutableStateOf("") }
    var className by remember { mutableStateOf("") }
    var studentId by remember { mutableStateOf("") }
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
                text = "Student Setup",
                style = MaterialTheme.typography.headlineMedium,
                color = Forest,
                fontWeight = FontWeight.Bold
            )
            
            Text(
                text = "Enter your details to get started with the eLibrary.",
                style = MaterialTheme.typography.bodyMedium,
                color = GreyMeta,
                textAlign = TextAlign.Center
            )
            
            Spacer(modifier = Modifier.height(32.dp))
            
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("FULL NAME") },
                placeholder = { Text("e.g. John Doe") },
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
                value = className,
                onValueChange = { className = it },
                label = { Text("CLASS / GRADE") },
                placeholder = { Text("e.g. BE CSE - A") },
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
                value = studentId,
                onValueChange = { studentId = it },
                label = { Text("STUDENT REGISTER NUMBER") },
                placeholder = { Text("e.g. 21CS101") },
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
                label = { Text("PHONE NUMBER") },
                placeholder = { Text("e.g. +91 9876543210") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Sage,
                    unfocusedBorderColor = BorderColor,
                    focusedLabelColor = Sage
                ),
                singleLine = true,
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                    keyboardType = androidx.compose.ui.text.input.KeyboardType.Phone
                )
            )
            
            Spacer(modifier = Modifier.height(48.dp))
            
            Button(
                onClick = {
                    viewModel.completeStudentProfile(name, className, studentId, mobileNumber)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                enabled = name.isNotBlank() && className.isNotBlank() && studentId.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = Sage),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = "COMPLETE SETUP",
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
