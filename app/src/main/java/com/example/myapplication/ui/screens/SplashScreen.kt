package com.example.myapplication.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.SupervisorAccount
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.UserRole
import com.example.myapplication.ui.components.CrestLogo
import com.example.myapplication.ui.theme.*
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun SplashScreen(
    onRoleSelected: (UserRole) -> Unit,
    showOnlyAnimation: Boolean = false
) {
    var showOptions by remember { mutableStateOf(false) }
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    
    val logoScale by infiniteTransition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "logoScale"
    )

    LaunchedEffect(Unit) {
        if (!showOnlyAnimation) {
            delay(2500.milliseconds)
            showOptions = true
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF1B241A), Color(0xFF232B22))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .scale(if (showOptions) 0.8f else logoScale)
                    .animateContentSize(),
                contentAlignment = Alignment.Center
            ) {
                CrestLogo()
            }
            
            Spacer(modifier = Modifier.height(48.dp))
            
            AnimatedContent(
                targetState = showOptions,
                transitionSpec = {
                    fadeIn(animationSpec = tween(800)) togetherWith fadeOut(animationSpec = tween(800))
                },
                label = "splashState"
            ) { targetShowOptions ->
                if (!targetShowOptions) {
                    LoadingAnimation()
                } else {
                    RoleSelectionContent(onRoleSelected)
                }
            }
        }
    }
}

@Composable
fun LoadingAnimation() {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = "ELIBRARY SYSTEM",
            color = Color(0xFFC9C2AA),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            letterSpacing = 4.sp
        )
        
        Spacer(modifier = Modifier.height(24.dp))
        
        val infiniteTransition = rememberInfiniteTransition(label = "loading")
        val progress by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(1500, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "progress"
        )

        Box(
            modifier = Modifier
                .width(180.dp)
                .height(3.dp)
                .clip(CircleShape)
                .background(Color(0xFFC9C2AA).copy(alpha = 0.1f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress)
                    .fillMaxHeight()
                    .background(
                        brush = Brush.horizontalGradient(
                            colors = listOf(Color(0xFFB4732A).copy(alpha = 0.5f), Color(0xFFB4732A))
                        )
                    )
            )
        }
        
        Spacer(modifier = Modifier.height(12.dp))
        
        Text(
            text = "Initializing library assets...",
            color = Color(0xFFC9C2AA).copy(alpha = 0.6f),
            style = MaterialTheme.typography.labelSmall
        )
    }
}

@Composable
fun RoleSelectionContent(onRoleSelected: (UserRole) -> Unit) {
    Column(
        modifier = Modifier.padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Select your access level",
            color = Color(0xFFC9C2AA),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Medium
        )
        
        Spacer(modifier = Modifier.height(32.dp))
        
        RoleCard(
            title = "Library Leader",
            description = "Manage books, track loans, and manage your group.",
            icon = Icons.Default.SupervisorAccount,
            color = Sage,
            onClick = { onRoleSelected(UserRole.LEADER) }
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        RoleCard(
            title = "Student Member",
            description = "Browse the catalog and track your borrowed books.",
            icon = Icons.Default.School,
            color = Color(0xFF6B705C),
            onClick = { onRoleSelected(UserRole.STUDENT) }
        )
    }
}

@Composable
fun RoleCard(
    title: String,
    description: String,
    icon: ImageVector,
    color: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        color = Color(0xFF2C362B),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, Color(0xFF3E4A3D))
    ) {
        Row(
            modifier = Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(24.dp)
                )
            }
            
            Spacer(modifier = Modifier.width(16.dp))
            
            Column {
                Text(
                    text = title,
                    color = Color.White,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = description,
                    color = Color(0xFFC9C2AA).copy(alpha = 0.7f),
                    style = MaterialTheme.typography.labelSmall,
                    lineHeight = 16.sp
                )
            }
        }
    }
}
