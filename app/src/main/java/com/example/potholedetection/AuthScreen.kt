
package com.example.potholedetection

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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val AuthBackground = Color(0xFF071426)
private val AuthCard = Color(0xFF10243B)
private val AuthCyan = Color(0xFF00D5FF)
private val AuthText = Color(0xFFEAF4FF)
private val AuthMuted = Color(0xFF9BB0C8)

@Composable
fun AuthScreen(
    onAuthenticated: () -> Unit
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var isSignUp by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var passwordVisible by remember { mutableStateOf(false) }

    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AuthBackground)
            .safeDrawingPadding()
            .imePadding()
            .verticalScroll(scrollState)
            .padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "ROADVISION",
            color = AuthText,
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 2.sp
        )

        Text(
            text = "AI  •  SMART CIVIC SYSTEM",
            color = AuthCyan,
            fontSize = 12.sp,
            letterSpacing = 2.sp
        )

        Spacer(modifier = Modifier.height(32.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = AuthCard
            )
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {

                Text(
                    text = if (isSignUp)
                        "Create Account"
                    else
                        "Welcome Back",
                    color = AuthText,
                    fontSize = 25.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = if (isSignUp)
                        "Join ROADVISION AI today"
                    else
                        "Login to access your dashboard",
                    color = AuthMuted,
                    fontSize = 13.sp
                )

                Spacer(modifier = Modifier.height(28.dp))

                OutlinedTextField(
                    value = email,
                    onValueChange = {
                        email = it
                        message = ""
                    },
                    label = { Text("Email address") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = authTextFieldColors()
                )

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = password,
                    onValueChange = {
                        password = it
                        message = ""
                    },
                    label = { Text("Password") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    visualTransformation = if (passwordVisible)
                        VisualTransformation.None
                    else
                        PasswordVisualTransformation(),
                    trailingIcon = {
                        TextButton(
                            onClick = {
                                passwordVisible = !passwordVisible
                            }
                        ) {
                            Text(
                                if (passwordVisible) "Hide" else "Show",
                                color = AuthCyan
                            )
                        }
                    },
                    colors = authTextFieldColors()
                )

                Spacer(modifier = Modifier.height(22.dp))

                Button(
                    onClick = {
                        loading = true
                        message = ""

                        val callback: (Boolean, String?) -> Unit =
                            { success, error ->
                                loading = false

                                if (success) {
                                    onAuthenticated()
                                } else {
                                    message = error ?: "Authentication failed"
                                }
                            }

                        if (isSignUp) {
                            FirebaseAuthManager.signUp(
                                email.trim(),
                                password,
                                callback
                            )
                        } else {
                            FirebaseAuthManager.signIn(
                                email.trim(),
                                password,
                                callback
                            )
                        }
                    },
                    enabled = !loading &&
                            email.isNotBlank() &&
                            password.length >= 6,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AuthCyan,
                        contentColor = AuthBackground
                    )
                ) {
                    Text(
                        text = if (loading) "Please wait..."
                        else if (isSignUp) "CREATE ACCOUNT"
                        else "LOGIN",
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                }

                if (message.isNotBlank()) {
                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = message,
                        color = Color(0xFFFF7777),
                        fontSize = 13.sp
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                TextButton(
                    onClick = {
                        isSignUp = !isSignUp
                        message = ""
                        passwordVisible = false
                    }
                ) {
                    Text(
                        text = if (isSignUp)
                            "Already have an account? Login"
                        else
                            "New user? Create an account",
                        color = AuthCyan
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "AI POWERED ROAD MONITORING",
            color = AuthMuted,
            fontSize = 11.sp,
            letterSpacing = 1.5.sp
        )

        Spacer(modifier = Modifier.height(20.dp))
    }
}

@Composable
private fun authTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = AuthText,
    unfocusedTextColor = AuthText,
    focusedBorderColor = AuthCyan,
    unfocusedBorderColor = Color(0xFF456078),
    focusedLabelColor = AuthCyan,
    unfocusedLabelColor = AuthMuted,
    cursorColor = AuthCyan,
    focusedContainerColor = Color(0xFF0B1B2D),
    unfocusedContainerColor = Color(0xFF0B1B2D)
)
