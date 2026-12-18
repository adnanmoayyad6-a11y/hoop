package com.hooop.fitness

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Ink = Color(0xFF101014)
private val Panel = Color(0xFF1C1C23)
private val Orange = Color(0xFFFF7438)
private val Cream = Color(0xFFF4F0E8)
private val Muted = Color(0xFFAAA8B2)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { HoopApp() }
    }
}

@Composable
fun HoopApp() {
    var tab by remember { mutableStateOf("Home") }
    var done by remember { mutableIntStateOf(0) }
    var water by remember { mutableIntStateOf(0) }
    MaterialTheme(colorScheme = darkColorScheme(primary = Orange, background = Ink, surface = Panel, onBackground = Cream, onSurface = Cream)) {
        Scaffold(
            containerColor = Ink,
            bottomBar = {
                NavigationBar(containerColor = Panel) {
                    listOf("Home", "Train", "Food", "Progress").forEach { item ->
                        NavigationBarItem(
                            selected = tab == item,
                            onClick = { tab = item },
                            icon = { Text(when (item) { "Home" -> "⌂"; "Train" -> "◈"; "Food" -> "◉"; else -> "↗" }, fontSize = 20.sp) },
                            label = { Text(item) },
                            colors = NavigationBarItemDefaults.colors(selectedIconColor = Orange, selectedTextColor = Orange, indicatorColor = Orange.copy(alpha = .12f), unselectedTextColor = Muted)
                        )
                    }
                }
            }
        ) { pad ->
            Column(Modifier.fillMaxSize().padding(pad).padding(horizontal = 20.dp)) {
                Row(Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 22.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("HOOOOP", fontSize = 27.sp, fontWeight = FontWeight.Black, color = Orange)
                    Spacer(Modifier.weight(1f))
                    Text("YOUR NEXT LEVEL", fontSize = 10.sp, color = Muted, letterSpacing = 2.sp)
                }
                when (tab) {
                    "Home" -> {
                        Text("BUILD YOUR\nBEST SELF.", fontSize = 34.sp, lineHeight = 38.sp, fontWeight = FontWeight.Black, color = Cream)
                        Text("Small steps. Relentless progress.", color = Muted, modifier = Modifier.padding(top = 8.dp, bottom = 20.dp))
                        CardBlock("TODAY'S FOCUS", "Full body strength • 35 min", "Start workout") { tab = "Train" }
                        Spacer(Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Metric("WATER", "$water / 8", "glasses", Modifier.weight(1f))
                            Metric("SESSIONS", "$done", "completed", Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(16.dp))
                        Text("QUICK ACTIONS", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            SmallAction("+ Water", Modifier.weight(1f)) { water = (water + 1).coerceAtMost(8) }
                            SmallAction("Log workout", Modifier.weight(1f)) { done++ }
                        }
                    }
                    "Train" -> {
                        Title("TRAINING", "Choose your session")
                        val workouts = listOf("Full body strength" to "35 min • Beginner", "Upper body" to "30 min • Dumbbells", "Lower body" to "25 min • Bodyweight", "Core & mobility" to "15 min • Recovery", "Calisthenics basics" to "20 min • Skill")
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(workouts) { w -> CardBlock(w.first, w.second, "Complete session") { done++ } }
                        }
                    }
                    "Food" -> {
                        Title("NUTRITION", "Fuel your progress")
                        CardBlock("DAILY WATER", "$water of 8 glasses", "Add a glass") { water = (water + 1).coerceAtMost(8) }
                        Spacer(Modifier.height(14.dp))
                        Text("MOROCCAN FOOD IDEAS", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        listOf("Eggs, khobz and fruit", "Chicken tagine + vegetables", "Lentils (l3dess) + salad", "Sardines + potatoes", "Greek yogurt + banana").forEach {
                            Text("•  $it", color = Cream, modifier = Modifier.padding(vertical = 10.dp))
                        }
                        Text("Nutrition targets should be personalized to your age, activity and goals.", color = Muted, fontSize = 12.sp)
                    }
                    else -> {
                        Title("PROGRESS", "Consistency beats perfection")
                        Metric("WORKOUTS COMPLETED", "$done", "this device", Modifier.fillMaxWidth())
                        Spacer(Modifier.height(12.dp))
                        Metric("WATER TRACKER", "$water / 8", "glasses today", Modifier.fillMaxWidth())
                        Spacer(Modifier.height(20.dp))
                        Text("Your activity is currently saved on this device. Account sync and cloud backup are not connected in this build.", color = Muted, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun Title(k: String, t: String) {
    Text(k, color = Orange, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
    Text(t, color = Cream, fontSize = 25.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 5.dp, bottom = 20.dp))
}

@Composable
fun CardBlock(title: String, sub: String, action: String, onClick: () -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp)) {
            Text(title, color = Cream, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text(sub, color = Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp, bottom = 15.dp))
            Button(onClick = onClick, colors = ButtonDefaults.buttonColors(containerColor = Orange, contentColor = Ink), shape = RoundedCornerShape(12.dp)) {
                Text(action, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun Metric(label: String, value: String, unit: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier, colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.padding(16.dp)) {
            Text(label, color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Text(value, color = Cream, fontSize = 25.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 6.dp))
            Text(unit, color = Muted, fontSize = 11.sp)
        }
    }
}

@Composable
fun SmallAction(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(modifier.background(Panel, RoundedCornerShape(14.dp)).clickable { onClick() }.padding(16.dp), contentAlignment = Alignment.Center) {
        Text(label, color = Orange, fontWeight = FontWeight.Bold)
    }
}
