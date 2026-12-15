package dev.kichess

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(primary = Color(0xFF9BCB8D))) {
                KiChessHome()
            }
        }
    }
}

@Composable
private fun KiChessHome() {
    Surface(Modifier.fillMaxSize(), color = Color(0xFF101512)) {
        Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("KiChess", fontSize = 28.sp, color = Color(0xFFF0F3EF))
                    Text("CHESS ANALYSIS", fontSize = 11.sp, color = Color(0xFF91A096), letterSpacing = 2.sp)
                }
                Text("STOCKFISH 19", fontSize = 11.sp, color = Color(0xFFB8D6AA))
            }
            Column(Modifier.fillMaxWidth().background(Color(0xFF1A211D), RoundedCornerShape(18.dp)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Analysis board", color = Color.White, fontSize = 18.sp)
                Column(Modifier.fillMaxWidth().background(Color(0xFF536B59), RoundedCornerShape(8.dp)).padding(3.dp)) {
                    repeat(8) { rank ->
                        Row {
                            repeat(8) { file ->
                                val square = if ((rank + file) % 2 == 0) Color(0xFFB8C9B5) else Color(0xFF536B59)
                                Box(Modifier.weight(1f).aspectRatio(1f).background(square))
                            }
                        }
                    }
                }
                Text("Interactive board is the next implementation step.", color = Color(0xFF9AA79E), fontSize = 12.sp)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                InfoCard("EVALUATION", "—", Modifier.weight(1f))
                InfoCard("DEPTH", "—", Modifier.weight(1f))
                InfoCard("ENGINE", "Not loaded", Modifier.weight(1f))
            }
            Column(Modifier.fillMaxWidth().background(Color(0xFF1A211D), RoundedCornerShape(16.dp)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Best move", color = Color.White)
                Text("Waiting for engine", color = Color(0xFF9AA79E), fontSize = 13.sp)
                Text("Threats and move review will appear here.", color = Color(0xFF9AA79E), fontSize = 12.sp)
            }
            Spacer(Modifier.weight(1f))
            Button(onClick = {}, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) { Text("Analyze position") }
        }
    }
}

@Composable
private fun InfoCard(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier.background(Color(0xFF1A211D), RoundedCornerShape(14.dp)).padding(11.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, fontSize = 9.sp, color = Color(0xFF91A096), letterSpacing = 1.sp)
        Text(value, fontSize = 12.sp, color = Color(0xFFE8EEE8))
    }
}
