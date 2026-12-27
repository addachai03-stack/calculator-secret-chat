package com.calculatorsecretchat

import android.os.Bundle
import android.os.Build
import android.content.pm.PackageManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Ink = Color(0xFF080808)
private val Panel = Color(0xFF171717)
private val White = Color(0xFFF5F5F5)
private val Muted = Color(0xFF9A9A9A)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 901)
        }
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = Ink) {
                    CalculatorGate()
                }
            }
        }
    }
}

@Composable
private fun CalculatorGate() {
    var display by remember { mutableStateOf("0") }
    var pin by remember { mutableStateOf("") }
    var showPin by remember { mutableStateOf(false) }
    var unlocked by remember { mutableStateOf(false) }
    var pinSetup by remember { mutableStateOf(false) }
    var storedPin by remember { mutableStateOf<String?>(null) }
    var notice by remember { mutableStateOf("Calculator") }

    if (unlocked) {
        PrivateHome(onLock = { unlocked = false; pin = ""; notice = "Calculator" })
        return
    }

    Column(
        modifier = Modifier.fillMaxSize().background(Ink).padding(horizontal = 22.dp, vertical = 28.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text("CALCULATOR", color = Muted, fontSize = 12.sp, letterSpacing = 3.sp)
            Spacer(Modifier.height(36.dp))
            Text(display, color = White, fontSize = 48.sp, fontWeight = FontWeight.Light,
                textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(10.dp))
            Text(notice, color = Muted, fontSize = 13.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.End)
        }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            val keys = listOf(
                listOf("AC", "±", "%", "÷"),
                listOf("7", "8", "9", "×"),
                listOf("4", "5", "6", "−"),
                listOf("1", "2", "3", "+"),
                listOf("⌫", "0", ".", "=")
            )
            keys.forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEach { key ->
                        Box(
                            modifier = Modifier.weight(1f).height(66.dp)
                                .background(if (key in listOf("÷", "×", "−", "+", "=")) Color(0xFF3A3A3A) else Panel, RoundedCornerShape(18.dp))
                                .clickable {
                                    when (key) {
                                        "AC" -> display = "0"
                                        "⌫" -> display = display.dropLast(1).ifEmpty { "0" }
                                        "=" -> {
                                            if (display == "2580") {
                                                showPin = true
                                                notice = "Private access"
                                            } else notice = "Calculator mode"
                                        }
                                        else -> display = if (display == "0") key else display + key
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(key, color = White, fontSize = 23.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }
            Text(
                "Private space is protected separately. Set your own PIN on first setup.",
                color = Muted, fontSize = 11.sp, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
            )
        }
    }

    if (showPin) {
        androidx.compose.ui.window.Dialog(onDismissRequest = { showPin = false; pin = "" }) {
            Column(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(22.dp)).padding(22.dp)) {
                Text(if (storedPin == null) "Create private PIN" else "Enter private PIN", color = White, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                Text("This starter currently keeps the PIN flow in memory only. Secure persistent PIN storage is not implemented yet.", color = Muted, fontSize = 12.sp)
                Spacer(Modifier.height(18.dp))
                BasicTextField(
                    value = pin,
                    onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) pin = it },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    textStyle = androidx.compose.ui.text.TextStyle(color = White, fontSize = 22.sp, textAlign = TextAlign.Center),
                    modifier = Modifier.fillMaxWidth().background(Ink, RoundedCornerShape(12.dp)).padding(16.dp)
                )
                Spacer(Modifier.height(18.dp))
                Text(
                    if (storedPin == null) "Save PIN for this session" else "Unlock",
                    color = Ink, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().background(White, RoundedCornerShape(12.dp)).clickable {
                        if (pin.length >= 4) {
                            if (storedPin == null) { storedPin = pin; pinSetup = true; notice = "PIN created for this session"; showPin = false; pin = "" }
                            else if (pin == storedPin) { unlocked = true; showPin = false; pin = "" }
                            else notice = "Incorrect PIN"
                        } else notice = "PIN must be 4–6 digits"
                    }.padding(14.dp)
                )
            }
        }
    }
}

@Composable
private fun PrivateHome(onLock: () -> Unit) {
    Column(
        Modifier.fillMaxSize().background(Ink).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("PRIVATE SPACE", color = White, fontSize = 18.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
            Text("LOCK", color = Muted, modifier = Modifier.clickable { onLock() }.padding(10.dp))
        }
        Text("Your private space", color = Muted, fontSize = 13.sp)
        listOf("Messages", "Photos & videos", "Voice messages", "Audio calls", "Video calls", "Restore Center").forEach {
            Row(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(14.dp)).padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(it, color = White, fontSize = 16.sp)
                Spacer(Modifier.weight(1f))
                Text("NOT CONNECTED", color = Muted, fontSize = 9.sp, letterSpacing = 1.sp)
            }
        }
        Text("Starter UI only — messaging, encryption, sync, and calling services still need implementation.", color = Muted, fontSize = 12.sp)
    }
}
