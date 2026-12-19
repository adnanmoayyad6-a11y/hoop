package com.hooop.fitness

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate

private val photoPanel=Color(0xFF171A20)
private val photoAccent=Color(0xFFFF7545)
private val photoText=Color(0xFFF5F1EA)
private val photoMuted=Color(0xFF9A9DA7)

@Composable
internal fun ProgressPhotoPanel(cloud:Cloud){
 val context= LocalContext.current
 val scope= rememberCoroutineScope()
 val prefs= remember{context.getSharedPreferences("hooop_local",0)}
 var path by remember{mutableStateOf(prefs.getString("latest_progress_photo","")?: "")}
 var note by remember{mutableStateOf("")}
 var message by remember{mutableStateOf("")}
 var busy by remember{mutableStateOf(false)}
 val picker= rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()){uri->
  if(uri!=null){busy=true;scope.launch{runCatching{cloud.saveProgressPhoto(uri,note)}.onSuccess{saved->path=saved;prefs.edit().putString("latest_progress_photo",saved).apply();message=if(cloud.signed)"Saved privately and queued/synced to your account." else "Saved on this device. Sign in later to sync it."}.onFailure{message="Could not save this photo: "+(it.message?: "unknown error")};busy=false}}
 }
 Column(Modifier.fillMaxWidth().background(photoPanel,RoundedCornerShape(18.dp)).padding(15.dp),verticalArrangement=Arrangement.spacedBy(9.dp)){
  Text("PROGRESS PHOTOS",color=photoAccent,fontSize=10.sp,fontWeight=FontWeight.Bold,letterSpacing=1.5.sp)
  Text("Compare your progress over time.",color=photoText,fontWeight=FontWeight.Bold,fontSize=17.sp)
  Text("Photos stay private in your account. Take them in similar lighting and avoid sharing anything you do not want stored.",color=photoMuted,fontSize=10.sp)
  if(path.isNotBlank()&&File(path).exists())AsyncImage(model=File(path),contentDescription="Latest progress photo",modifier=Modifier.fillMaxWidth().height(210.dp).background(Color(0xFF242832),RoundedCornerShape(12.dp)))
  OutlinedTextField(note,{note=it},modifier=Modifier.fillMaxWidth(),label={Text("Optional note (e.g. front, relaxed)")},singleLine=true,colors=OutlinedTextFieldDefaults.colors(focusedTextColor=photoText,unfocusedTextColor=photoText,focusedBorderColor=photoAccent,unfocusedBorderColor=Color(0xFF242832)))
  Button(onClick={picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))},enabled=!busy,modifier=Modifier.fillMaxWidth(),colors=ButtonDefaults.buttonColors(containerColor=photoAccent,contentColor=Color(0xFF0C0D10)),shape=RoundedCornerShape(12.dp)){Text(if(busy)"SAVING PHOTO…" else "＋  ADD PROGRESS PHOTO",fontWeight=FontWeight.Bold)}
  if(message.isNotBlank())Text(message,color=photoMuted,fontSize=10.sp)
 }
}

@Composable
internal fun ProgressInsights(sessions:Int,water:Int,meals:Int){
 val context=LocalContext.current
 val prefs= remember{context.getSharedPreferences("hooop_local",0)}
 val dates=prefs.getStringSet("session_dates",emptySet())?:emptySet()
 val today=LocalDate.now()
 val values=(6 downTo 0).map{i->val d=today.minusDays(i.toLong()).toString();if(dates.contains(d))1f else 0f}
 val labels=(6 downTo 0).map{i->today.minusDays(i.toLong()).dayOfWeek.name.take(3)}
 Column(Modifier.fillMaxWidth().background(photoPanel,RoundedCornerShape(18.dp)).padding(15.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
  Text("WEEKLY ACTIVITY",color=photoAccent,fontSize=10.sp,fontWeight=FontWeight.Bold,letterSpacing=1.5.sp)
  Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
   InsightNumber("$sessions","Workouts",Modifier.weight(1f))
   InsightNumber("$water ml","Water logged",Modifier.weight(1f))
   InsightNumber("$meals","Meals",Modifier.weight(1f))
  }
  Canvas(Modifier.fillMaxWidth().height(118.dp)){
   val chartHeight=size.height-24f;val gap=size.width/7f;val barWidth=gap*.38f
   drawLine(Color(0xFF353A45),Offset(0f,chartHeight),Offset(size.width,chartHeight),2f)
   values.forEachIndexed{i,v->
    val h=if(v>0)chartHeight*.78f else 5f
    drawRoundRect(color=photoAccent,topLeft=Offset(gap*i+(gap-barWidth)/2,chartHeight-h),size=androidx.compose.ui.geometry.Size(barWidth,h),cornerRadius=androidx.compose.ui.geometry.CornerRadius(9f,9f))
   }
  }
  Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){labels.forEach{Text(it,color=photoMuted,fontSize=9.sp)}}
  Text("Workout bars show days with a completed session, based on this device's saved activity.",color=photoMuted,fontSize=9.sp)
 }
}

@Composable
private fun InsightNumber(value:String,label:String,modifier:Modifier=Modifier){
 Column(modifier.background(Color(0xFF242832),RoundedCornerShape(11.dp)).padding(9.dp)){
  Text(value,color=photoText,fontWeight=FontWeight.Bold,fontSize=15.sp)
  Text(label,color=photoMuted,fontSize=9.sp)
 }
}

private data class AchievementUi(val emoji:String,val title:String,val description:String,val unlocked:Boolean)

@Composable
internal fun AchievementsPanel(sessions:Int,water:Int,meals:Int){
 val achievements=listOf(
  AchievementUi("🏁","First Rep","Complete your first workout.",sessions>=1),
  AchievementUi("💧","Hydration Habit","Log water for the first time.",water>0),
  AchievementUi("📋","Know Your Baseline","Complete your athlete profile.",true),
  AchievementUi("🔥","Building Momentum","Complete three workouts.",sessions>=3),
  AchievementUi("🏆","Consistency Wins","Complete five workouts.",sessions>=5),
  AchievementUi("💪","Double Digits","Complete ten workouts.",sessions>=10),
  AchievementUi("🥗","Fuel the Work","Log your first meal.",meals>0)
 )
 Column(Modifier.fillMaxWidth().background(photoPanel,RoundedCornerShape(18.dp)).padding(15.dp),verticalArrangement=Arrangement.spacedBy(9.dp)){
  Text("ACHIEVEMENTS",color=photoAccent,fontSize=10.sp,fontWeight=FontWeight.Bold,letterSpacing=1.5.sp)
  achievements.forEach{item->
   Row(verticalAlignment=Alignment.CenterVertically){
    Text(item.emoji,fontSize=23.sp,modifier=Modifier.padding(end=10.dp))
    Column(Modifier.weight(1f)){Text(item.title,color=photoText,fontWeight=FontWeight.Bold,fontSize=12.sp);Text(item.description,color=photoMuted,fontSize=9.sp)}
    Text(if(item.unlocked)"UNLOCKED" else "LOCKED",color=if(item.unlocked)photoAccent else photoMuted,fontSize=8.sp,fontWeight=FontWeight.Bold)
   }
  }
 }
}
@Composable
internal fun WorkoutHistoryPanel(){
 val context=LocalContext.current
 val prefs= remember{context.getSharedPreferences("hooop_local",0)}
 val raw=prefs.getString("workout_history","[]")?:"[]"
 val history=remember(raw){runCatching{val a=org.json.JSONArray(raw);(0 until a.length()).map{a.getJSONObject(it)}}.getOrDefault(emptyList())}
 Column(Modifier.fillMaxWidth().background(photoPanel,RoundedCornerShape(18.dp)).padding(15.dp),verticalArrangement=Arrangement.spacedBy(9.dp)){
  Text("WORKOUT HISTORY",color=photoAccent,fontSize=10.sp,fontWeight=FontWeight.Bold,letterSpacing=1.5.sp)
  if(history.isEmpty())Text("Your completed sessions will appear here.",color=photoMuted,fontSize=11.sp)
  history.takeLast(8).reversed().forEach{item->
   Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
    Column(Modifier.weight(1f)){Text(item.optString("title","Training session"),color=photoText,fontSize=12.sp,fontWeight=FontWeight.Bold);Text(item.optString("date","")+" · "+item.optInt("sets",0)+" sets",color=photoMuted,fontSize=9.sp)}
    Text(item.optInt("minutes",0).toString()+" min",color=photoAccent,fontSize=11.sp,fontWeight=FontWeight.Bold)
   }
  }
 }
}
