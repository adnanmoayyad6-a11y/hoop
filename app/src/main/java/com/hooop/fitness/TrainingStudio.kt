package com.hooop.fitness

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

internal data class WorkoutSetRecord(val exercise:String,val setNumber:Int,val reps:Int,val weight:Double)
private data class StudioExercise(
 val id:String,val name:String,val bodyPart:String,val target:String,val equipment:String,
 val difficulty:String,val image:String,val video:String,val steps:List<String>,
 val cues:List<String>,val mistakes:List<String>
)
private val studioBg=Color(0xFF0C0D10)
private val studioCard=Color(0xFF171A20)
private val studioSoft=Color(0xFF242832)
private val studioAccent=Color(0xFFFF7545)
private val studioText=Color(0xFFF5F1EA)
private val studioMuted=Color(0xFF9A9DA7)

@Composable
internal fun TrainingStudio(profile:Profile,onComplete:(String,Int,List<WorkoutSetRecord>)->Unit){
 val context= LocalContext.current
 var exercises by remember{mutableStateOf<List<StudioExercise>>(emptyList())}
 var loading by remember{mutableStateOf(true)}
 var error by remember{mutableStateOf(false)}
 var search by remember{mutableStateOf("")}
 var filter by remember{mutableStateOf("All")}
 var selected by remember{mutableStateOf<StudioExercise?>(null)}
 var logged by remember{mutableStateOf<List<WorkoutSetRecord>>(emptyList())}
 var elapsed by remember{mutableIntStateOf(profile.minutes.toIntOrNull()?:35)}
 LaunchedEffect(Unit){
  val result=withContext(Dispatchers.IO){
   runCatching{
    val client=OkHttpClient.Builder().callTimeout(35,TimeUnit.SECONDS).build()
    val req=Request.Builder().url("https://exercise-database.zenithfits.com/api/v1/exercises?limit=317&offset=0").build()
    client.newCall(req).execute().use{response->
     check(response.isSuccessful){"Exercise catalog unavailable"}
     val root=JSONObject(response.body?.string().orEmpty())
     val data=root.optJSONArray("data")?:org.json.JSONArray()
     buildList{
      for(i in 0 until data.length()){
       val o=data.getJSONObject(i);val videos=o.optJSONObject("videos");val thumbs=o.optJSONObject("thumbnails")
       fun arr(key:String)=buildList{val a=o.optJSONArray(key)?:org.json.JSONArray();for(j in 0 until a.length())add(a.optString(j))}
       add(StudioExercise(o.optString("id"),o.optString("name"),o.optString("bodyPart"),o.optString("target"),o.optString("equipment"),o.optString("difficulty"),thumbs?.optString("male").orEmpty().ifBlank{thumbs?.optString("female").orEmpty()},videos?.optString("male").orEmpty().ifBlank{videos?.optString("female").orEmpty()},arr("steps"),arr("formCues"),arr("commonMistakes")))
      }
     }
    }
   }.getOrNull()
  }
  if(result.isNullOrEmpty()){error=true;exercises=fallbackExercises()}else exercises=result
  loading=false
 }
 val parts=listOf("All","chest","back","shoulders","upper arms","lower arms","waist","upper legs","lower legs","cardio")
 val visible=exercises.filter{(search.isBlank()||it.name.contains(search,true)||it.target.contains(search,true)||it.bodyPart.contains(search,true))&&(filter=="All"||it.bodyPart.equals(filter,true))}.take(120)
 LazyColumn(Modifier.fillMaxSize().background(studioBg),contentPadding=PaddingValues(horizontal=18.dp,vertical=8.dp),verticalArrangement=Arrangement.spacedBy(11.dp)){
  item{
   Text("TRAINING STUDIO",color=studioAccent,fontSize=10.sp,fontWeight=FontWeight.Bold,letterSpacing=2.sp)
   Text("Build your session.",color=studioText,fontSize=28.sp,fontWeight=FontWeight.Black)
   Text("A searchable exercise library with real demo videos, form cues and workout logging.",color=studioMuted,fontSize=11.sp,modifier=Modifier.padding(top=4.dp,bottom=10.dp))
   Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.CenterVertically){
    Text("317+ MOVEMENTS",color=studioText,fontSize=10.sp,fontWeight=FontWeight.Bold)
    Spacer(Modifier.weight(1f));Text("${logged.size} SETS LOGGED",color=studioAccent,fontSize=10.sp,fontWeight=FontWeight.Bold)
   }
   OutlinedTextField(search,{search=it},modifier=Modifier.fillMaxWidth().padding(top=8.dp),singleLine=true,placeholder={Text("Search exercise or muscle…",color=studioMuted)},colors=OutlinedTextFieldDefaults.colors(focusedTextColor=studioText,unfocusedTextColor=studioText,focusedBorderColor=studioAccent,unfocusedBorderColor=studioSoft,cursorColor=studioAccent))
   Row(horizontalArrangement=Arrangement.spacedBy(6.dp),modifier=Modifier.padding(top=8.dp)){
    parts.take(5).forEach{p->FilterChip(selected=filter==p,onClick={filter=p},label={Text(p.replaceFirstChar{it.uppercase()})})}
   }
   Row(horizontalArrangement=Arrangement.spacedBy(6.dp),modifier=Modifier.padding(top=3.dp)){
    parts.drop(5).forEach{p->FilterChip(selected=filter==p,onClick={filter=p},label={Text(p.replaceFirstChar{it.uppercase()})})}
   }
   if(error)Text("Showing offline starter library. Connect to internet to load the full video catalog.",color=studioAccent,fontSize=10.sp,modifier=Modifier.padding(top=6.dp))
  }
  if(loading)item{LinearProgressIndicator(Modifier.fillMaxWidth(),color=studioAccent)}
  items(visible,key={it.id}){e->
   Row(Modifier.fillMaxWidth().background(studioCard,RoundedCornerShape(17.dp)).clickable{selected=e}.padding(10.dp),verticalAlignment=Alignment.CenterVertically){
    if(e.image.isNotBlank())AsyncImage(model=e.image,contentDescription=e.name,modifier=Modifier.size(88.dp).background(studioSoft,RoundedCornerShape(12.dp)))else Box(Modifier.size(88.dp).background(studioSoft,RoundedCornerShape(12.dp)),contentAlignment=Alignment.Center){Text("💪",fontSize=30.sp)}
    Column(Modifier.weight(1f).padding(horizontal=11.dp)){
     Text(e.name,color=studioText,fontWeight=FontWeight.Bold,fontSize=13.sp)
     Text("${e.bodyPart} · ${e.target}",color=studioMuted,fontSize=10.sp,modifier=Modifier.padding(top=3.dp))
     Text(e.equipment,color=studioAccent,fontSize=10.sp,fontWeight=FontWeight.Bold,modifier=Modifier.padding(top=4.dp))
     Text(e.difficulty.uppercase(),color=studioMuted,fontSize=9.sp,modifier=Modifier.padding(top=3.dp))
    }
    Text("›",color=studioAccent,fontSize=25.sp)
   }
  }
  if(visible.isEmpty()&&!loading)item{Text("No exercises match this search.",color=studioMuted)}
  item{
   Column(Modifier.fillMaxWidth().background(studioCard,RoundedCornerShape(18.dp)).padding(14.dp)){
    Text("SESSION SUMMARY",color=studioAccent,fontSize=10.sp,fontWeight=FontWeight.Bold)
    Text("${logged.size} working sets recorded",color=studioText,fontWeight=FontWeight.Bold,modifier=Modifier.padding(top=5.dp))
    Text("Log sets by opening an exercise. Finish the session to save the full history.",color=studioMuted,fontSize=10.sp,modifier=Modifier.padding(top=3.dp))
    Button(onClick={if(logged.isNotEmpty())onComplete("Training session",elapsed,logged)},enabled=logged.isNotEmpty(),modifier=Modifier.fillMaxWidth().padding(top=10.dp),colors=ButtonDefaults.buttonColors(containerColor=studioAccent,contentColor=studioBg)){Text("FINISH & SAVE WORKOUT  ·  +50 XP",fontWeight=FontWeight.Bold)}
   }
  }
 }
 selected?.let{e->
  var reps by remember(e.id){mutableStateOf("10")}
  var weight by remember(e.id){mutableStateOf("0")}
  var sets by remember(e.id){mutableIntStateOf(3)}
  AlertDialog(onDismissRequest={selected=null},containerColor=studioCard,title={Text(e.name,color=studioText,fontWeight=FontWeight.Bold)},text={
   Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
    if(e.image.isNotBlank())AsyncImage(model=e.image,contentDescription=e.name,modifier=Modifier.fillMaxWidth().height(150.dp).background(studioSoft,RoundedCornerShape(12.dp)))
    Text("${e.bodyPart} · ${e.target} · ${e.equipment}",color=studioAccent,fontSize=11.sp)
    Text("HOW TO PERFORM",color=studioMuted,fontSize=10.sp,fontWeight=FontWeight.Bold)
    (e.steps.ifEmpty{listOf("Use a controlled range of motion.","Keep the movement smooth and stable.")}).take(4).forEachIndexed{index,step->Text("${index+1}. $step",color=studioText,fontSize=11.sp)}
    if(e.cues.isNotEmpty())Text("FORM CUES: "+e.cues.take(3).joinToString(" · "),color=studioMuted,fontSize=10.sp)
    if(e.mistakes.isNotEmpty())Text("AVOID: "+e.mistakes.take(2).joinToString(" · "),color=studioAccent,fontSize=10.sp)
    Text("LOG SETS",color=studioAccent,fontSize=10.sp,fontWeight=FontWeight.Bold)
    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){OutlinedTextField(sets.toString(),{sets=(it.toIntOrNull()?:3).coerceIn(1,10)},modifier=Modifier.weight(1f),label={Text("Sets")},singleLine=true,keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number));OutlinedTextField(reps,{reps=it},modifier=Modifier.weight(1f),label={Text("Reps")},singleLine=true,keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number));}
    OutlinedTextField(weight,{weight=it},modifier=Modifier.fillMaxWidth(),label={Text("Weight (kg) — 0 for bodyweight")},singleLine=true,keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal))
   }
  },confirmButton={TextButton(onClick={
   val r=(reps.toIntOrNull()?:10).coerceIn(1,200);val kg=(weight.toDoubleOrNull()?:0.0).coerceIn(0.0,500.0)
   logged=logged+ (1..sets).map{WorkoutSetRecord(e.name,it,r,kg)}
   selected=null
  }){Text("LOG ${sets} SETS",color=studioAccent,fontWeight=FontWeight.Bold)}},dismissButton={Row{if(e.video.isNotBlank())TextButton(onClick={context.startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(e.video)))}){Text("WATCH VIDEO ▶",color=studioAccent)};TextButton(onClick={selected=null}){Text("CLOSE",color=studioMuted)}}})
 }
}

private fun fallbackExercises():List<StudioExercise>{
 val names=listOf("Push-up","Bodyweight Squat","Dumbbell Row","Shoulder Press","Romanian Deadlift","Plank","Reverse Lunge","Glute Bridge","Dead Bug","Dumbbell Curl")
 return names.mapIndexed{i,n->StudioExercise("offline-$i",n,"full body","multiple","bodyweight","beginner","","",listOf("Move with control.","Use a comfortable pain-free range."),listOf("Keep your torso stable."),listOf("Avoid rushing the movement."))}
}
