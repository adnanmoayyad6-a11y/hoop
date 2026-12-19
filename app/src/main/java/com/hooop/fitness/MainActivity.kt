package com.hooop.fitness

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import java.util.UUID

private val Ink=Color(0xFF0C0D10); private val Panel=Color(0xFF171A20); private val Panel2=Color(0xFF242832)
private val Orange=Color(0xFFFF7545); private val Cream=Color(0xFFF5F1EA); private val Muted=Color(0xFF9A9DA7); private val Green=Color(0xFFB5E48C)
private const val SB_URL="https://xgjxnpzrbicbvvgmvpxk.supabase.co"
private const val SB_KEY="sb_publishable_p0XDyFBA6Mhfxz52n9c02g_LJBpAbgM"

class MainActivity:ComponentActivity(){ override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);HooopSyncScheduler.schedule(this);setContent{HoopApp()}} }

internal data class Profile(
 val name:String="",val age:String="",val height:String="",val weight:String="",val waist:String="",val chest:String="",val hips:String="",val arm:String="",val thigh:String="",
 val goal:String="build_muscle",val level:String="beginner",val place:String="home",val equipment:String="dumbbells,bodyweight",val days:String="3",val minutes:String="35",val limits:String="",val food:String="balanced",val allergies:String=""
)
private data class Exercise(val name:String,val emoji:String,val muscles:String,val gear:String,val sets:String,val tip:String,val video:String)
private val library=listOf(
 Exercise("Push-ups","🤸","Chest · shoulders · triceps","Bodyweight","3 × 8–12","Keep a straight body line and lower with control.","push up proper form beginner"),
 Exercise("Dumbbell row","🏋️","Back · biceps","Dumbbells","3 × 10 each side","Brace your torso and pull your elbow toward your hip.","one arm dumbbell row proper form"),
 Exercise("Goblet squat","🦵","Quads · glutes · core","Dumbbell","3 × 10–12","Keep your foot grounded and use a comfortable range.","goblet squat proper form"),
 Exercise("Shoulder press","💪","Shoulders · triceps","Dumbbells","3 × 8–10","Avoid arching your lower back; use a pain-free range.","dumbbell shoulder press form"),
 Exercise("Romanian deadlift","🏋️","Hamstrings · glutes","Dumbbells","3 × 10","Hinge at the hips with a neutral spine.","dumbbell romanian deadlift form"),
 Exercise("Plank","🧘","Core","Bodyweight","3 × 20–40 sec","Breathe steadily; stop before your lower back sags.","forearm plank proper form"),
 Exercise("Reverse lunge","🚶","Legs · glutes","Bodyweight","2 × 8 each leg","Take a comfortable step back and keep balance.","reverse lunge exercise form"),
 Exercise("Dead bug","🐞","Deep core","Bodyweight","3 × 8 each side","Keep your lower back gently supported against the floor.","dead bug core exercise tutorial"),
 Exercise("Glute bridge","🌉","Glutes · hamstrings","Bodyweight","3 × 12–15","Pause at the top without overextending your back.","glute bridge proper form")
)

internal class Cloud(context:Context){
 private val appContext=context.applicationContext
 private val prefs=context.getSharedPreferences("hooop_session",Context.MODE_PRIVATE)
 private val queuePrefs=context.getSharedPreferences("hooop_sync_queue",Context.MODE_PRIVATE)
 private val queueLock=Any();private val syncMutex=Mutex()
 private val client=OkHttpClient.Builder().connectTimeout(15,TimeUnit.SECONDS).readTimeout(20,TimeUnit.SECONDS).build()
 private val media="application/json; charset=utf-8".toMediaType()
 var token:String?=prefs.getString("token",null); private set
 var userId:String?=prefs.getString("uid",null); private set
 val signed get()=!token.isNullOrBlank()&&!userId.isNullOrBlank()
 private suspend fun request(path:String,method:String="GET",data:JSONObject?=null,auth:Boolean=true,prefer:String?=null)=withContext(Dispatchers.IO){
  val b=Request.Builder().url(SB_URL+path).addHeader("apikey",SB_KEY).addHeader("Accept","application/json")
  b.addHeader("Authorization","Bearer "+if(auth&&!token.isNullOrBlank()) token else SB_KEY)
  if(prefer!=null)b.addHeader("Prefer",prefer)
  val body=data?.toString()?.toRequestBody(media)
  when(method){"POST"->b.post(body?: "{}".toRequestBody(media));"PATCH"->b.patch(body?: "{}".toRequestBody(media));else->b.get()}
  client.newCall(b.build()).execute().use{r->val s=r.body?.string().orEmpty();if(!r.isSuccessful)throw IllegalStateException("Server "+r.code+": "+s);s}
 }
 private fun save(o:JSONObject){token=o.optString("access_token");userId=o.optJSONObject("user")?.optString("id");prefs.edit().putString("token",token).putString("uid",userId).apply()}
 suspend fun signIn(email:String,password:String){save(JSONObject(request("/auth/v1/token?grant_type=password","POST",JSONObject().put("email",email).put("password",password),false)))}
 suspend fun signUp(email:String,password:String,name:String){val o=JSONObject(request("/auth/v1/signup","POST",JSONObject().put("email",email).put("password",password).put("data",JSONObject().put("display_name",name)),false));if(o.has("access_token"))save(o)else throw IllegalStateException("Account created. Confirm your email, then sign in.")}
 fun signOut(){token=null;userId=null;prefs.edit().clear().apply()}
 private fun queue(path:String,data:JSONObject){synchronized(queueLock){val a=JSONArray(queuePrefs.getString("pending","[]"));a.put(JSONObject().put("event_id",UUID.randomUUID().toString()).put("path",path).put("data",data));queuePrefs.edit().putString("pending",a.toString()).apply()}}
 suspend fun saveProgressPhoto(uri:Uri,notes:String=""):String{val savedPath=withContext(Dispatchers.IO){val dir=java.io.File(appContext.filesDir,"progress_photos");dir.mkdirs();val fileName=UUID.randomUUID().toString()+".jpg";val file=java.io.File(dir,fileName);appContext.contentResolver.openInputStream(uri).use{input->requireNotNull(input){"Cannot read selected image"}.use{stream->file.outputStream().use{output->stream.copyTo(output)}}};val mime=appContext.contentResolver.getType(uri)?: "image/jpeg";synchronized(queueLock){val a=JSONArray(queuePrefs.getString("pending_photos","[]"));a.put(JSONObject().put("id",UUID.randomUUID().toString()).put("file_name",fileName).put("local_path",file.absolutePath).put("mime",mime).put("notes",notes));queuePrefs.edit().putString("pending_photos",a.toString()).apply()};file.absolutePath};syncPending();return savedPath}
 private suspend fun syncPhotoQueue(){if(!signed)return;val snapshot=synchronized(queueLock){JSONArray(queuePrefs.getString("pending_photos","[]"))};val completed=mutableSetOf<String>();for(i in 0 until snapshot.length()){val item=snapshot.getJSONObject(i);try{val file=java.io.File(item.getString("local_path"));if(!file.exists())throw IllegalStateException("Photo file missing");val mime=item.optString("mime","image/jpeg").toMediaType();val path=userId+"/"+item.getString("file_name");val req=Request.Builder().url(SB_URL+"/storage/v1/object/progress-photos/"+path).addHeader("apikey",SB_KEY).addHeader("Authorization","Bearer "+token).addHeader("Content-Type",mime.toString()).addHeader("x-upsert","true").post(file.readBytes().toRequestBody(mime)).build();client.newCall(req).execute().use{r->if(!r.isSuccessful)throw IllegalStateException("Photo upload failed: "+r.code)};val meta=JSONObject().put("id",item.getString("id")).put("user_id",userId).put("storage_path",path).put("notes",item.optString("notes"));request("/rest/v1/progress_photos?on_conflict=id","POST",meta,true,"resolution=merge-duplicates,return=minimal");file.delete();completed.add(item.getString("id"))}catch(e:Exception){break}};synchronized(queueLock){val current=JSONArray(queuePrefs.getString("pending_photos","[]"));val remaining=JSONArray();for(i in 0 until current.length()){val item=current.getJSONObject(i);if(!completed.contains(item.optString("id")))remaining.put(item)};queuePrefs.edit().putString("pending_photos",remaining.toString()).apply()}}
 suspend fun syncPending():Int=withContext(Dispatchers.IO){syncMutex.withLock{if(!signed)return@withLock 0;syncPhotoQueue();val snapshot=synchronized(queueLock){JSONArray(queuePrefs.getString("pending","[]"))};val completed=mutableSetOf<String>();var done=0;for(i in 0 until snapshot.length()){val item=snapshot.getJSONObject(i);try{val payload=item.getJSONObject("data");if(!payload.has("user_id")||payload.optString("user_id").isBlank())payload.put("user_id",userId);request(item.getString("path"),"POST",payload,true,"resolution=merge-duplicates,return=minimal");completed.add(item.getString("event_id"));done++}catch(e:Exception){break}};synchronized(queueLock){val current=JSONArray(queuePrefs.getString("pending","[]"));val remaining=JSONArray();for(i in 0 until current.length()){val item=current.getJSONObject(i);if(!completed.contains(item.optString("event_id")))remaining.put(item)};queuePrefs.edit().putString("pending",remaining.toString()).apply()};done}}
 private suspend fun queueWrite(path:String,data:JSONObject){queue(path,data);syncPending()}
 suspend fun saveProfile(p:Profile){
  val id=userId?:return
  val j=JSONObject().put("id",id).put("display_name",p.name).put("age_years",p.age.toIntOrNull()).put("height_cm",p.height.toDoubleOrNull()).put("weight_kg",p.weight.toDoubleOrNull()).put("goal",p.goal).put("experience",p.level).put("training_location",p.place).put("equipment",JSONArray(p.equipment.split(",").map{it.trim()}.filter{it.isNotBlank()})).put("training_days",JSONArray((1..(p.days.toIntOrNull()?:3).coerceIn(1,7)).toList())).put("session_minutes",p.minutes.toIntOrNull()).put("limitations",p.limits).put("food_preferences",JSONArray(listOf(p.food))).put("allergies",JSONArray(p.allergies.split(",").map{it.trim()}.filter{it.isNotBlank()})).put("onboarding_completed",true)
  queueWrite("/rest/v1/profiles?on_conflict=id",j)
  val m=JSONObject().put("id",UUID.randomUUID().toString()).put("user_id",id)
  p.weight.toDoubleOrNull()?.let{m.put("weight_kg",it)};p.waist.toDoubleOrNull()?.let{m.put("waist_cm",it)};p.chest.toDoubleOrNull()?.let{m.put("chest_cm",it)};p.hips.toDoubleOrNull()?.let{m.put("hips_cm",it)};p.arm.toDoubleOrNull()?.let{m.put("arm_cm",it)};p.thigh.toDoubleOrNull()?.let{m.put("thigh_cm",it)}
  if(m.length()>2)queueWrite("/rest/v1/body_measurements?on_conflict=id",m)
  unlockAchievement("profile-complete")
 }
 suspend fun unlockAchievement(slug:String){if(!signed)return;val rows=JSONArray(request("/rest/v1/achievements?slug=eq."+slug+"&select=id"));if(rows.length()==0)return;val d=JSONObject().put("user_id",userId).put("achievement_id",rows.getJSONObject(0).getString("id"));queueWrite("/rest/v1/user_achievements?on_conflict=user_id,achievement_id",d)}
 suspend fun logWorkoutSets(title:String,mins:Int,sets:List<WorkoutSetRecord>){
  val sessionId=UUID.randomUUID().toString()
  val session=JSONObject().put("id",sessionId).put("title",title).put("duration_minutes",mins).put("completed",true).put("xp_earned",50)
  userId?.let{session.put("user_id",it)}
  queueWrite("/rest/v1/workout_sessions?on_conflict=id",session)
  sets.forEachIndexed{index,s->
   val row=JSONObject().put("id",UUID.randomUUID().toString()).put("session_id",sessionId).put("exercise_name",s.exercise).put("set_number",s.setNumber).put("reps",s.reps)
   if(s.weight>0)row.put("weight_kg",s.weight)
   userId?.let{row.put("user_id",it)}
   queueWrite("/rest/v1/workout_sets?on_conflict=id",row)
  }
 }
 suspend fun workout(title:String,mins:Int){val d=JSONObject().put("id",UUID.randomUUID().toString()).put("title",title).put("duration_minutes",mins).put("completed",true).put("xp_earned",50);userId?.let{d.put("user_id",it)};queueWrite("/rest/v1/workout_sessions?on_conflict=id",d)}
 suspend fun water(ml:Int){val d=JSONObject().put("id",UUID.randomUUID().toString()).put("amount_ml",ml);userId?.let{d.put("user_id",it)};queueWrite("/rest/v1/water_logs?on_conflict=id",d);unlockAchievement("hydration-starter")}
 suspend fun meal(name:String,cal:Int,protein:Int,carbs:Int=0,fat:Int=0){val d=JSONObject().put("id",UUID.randomUUID().toString()).put("meal_name",name).put("calories",cal).put("protein_g",protein).put("carbs_g",carbs).put("fat_g",fat);userId?.let{d.put("user_id",it)};queueWrite("/rest/v1/meal_logs?on_conflict=id",d);unlockAchievement("meal-logger")}
 suspend fun wellness(sleep:Double,energy:Int){val d=JSONObject().put("id",UUID.randomUUID().toString()).put("sleep_hours",sleep).put("energy_level",energy);userId?.let{d.put("user_id",it)};queueWrite("/rest/v1/wellness_logs?on_conflict=id",d)}
}

@Composable fun HoopApp(){
 val ctx= LocalContext.current;val cloud=remember{Cloud(ctx)};val local=remember{ctx.getSharedPreferences("hooop_local",Context.MODE_PRIVATE)};val scope= rememberCoroutineScope()
 var profile by remember{mutableStateOf(Profile(name=local.getString("name","")?:"",age=local.getString("age","")?:"",height=local.getString("height","")?:"",weight=local.getString("weight","")?:"",waist=local.getString("waist","")?:"",chest=local.getString("chest","")?:"",hips=local.getString("hips","")?:"",arm=local.getString("arm","")?:"",thigh=local.getString("thigh","")?:"",goal=local.getString("goal","build_muscle")?:"build_muscle",level=local.getString("level","beginner")?:"beginner",place=local.getString("place","home")?:"home",equipment=local.getString("equipment","dumbbells,bodyweight")?:"dumbbells,bodyweight",days=local.getString("days","3")?:"3",minutes=local.getString("minutes","35")?:"35",limits=local.getString("limits","")?:"",food=local.getString("food","balanced")?:"balanced",allergies=local.getString("allergies","")?:""))}
 var tab by remember{mutableStateOf("Home")};var water by remember{mutableIntStateOf(local.getInt("water",0))};var sessions by remember{mutableIntStateOf(local.getInt("sessions",0))};var mealCount by remember{mutableIntStateOf(local.getInt("meals",0))}
 var onboarded by remember{mutableStateOf(local.getBoolean("onboarded",false))};var auth by remember{mutableStateOf(false)};var busy by remember{mutableStateOf(false)}
 var notice by remember{mutableStateOf("")};var exercise by remember{mutableStateOf<Exercise?>(null)}
 DisposableEffect(cloud){val cm=ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager;val callback=object:ConnectivityManager.NetworkCallback(){override fun onAvailable(network:Network){scope.launch{runCatching{cloud.syncPending()}}}};runCatching{cm.registerDefaultNetworkCallback(callback)};onDispose{runCatching{cm.unregisterNetworkCallback(callback)}}}
 LaunchedEffect(cloud.signed){if(cloud.signed)runCatching{cloud.syncPending()}}
 var mealName by remember{mutableStateOf("")};var calories by remember{mutableStateOf("")};var protein by remember{mutableStateOf("")};var carbs by remember{mutableStateOf("")};var fat by remember{mutableStateOf("")};var sleep by remember{mutableStateOf("8")};var energy by remember{mutableIntStateOf(3)}
 fun persist(value:Profile=profile){local.edit().putString("name",value.name).putString("age",value.age).putString("height",value.height).putString("weight",value.weight).putString("waist",value.waist).putString("chest",value.chest).putString("hips",value.hips).putString("arm",value.arm).putString("thigh",value.thigh).putString("goal",value.goal).putString("level",value.level).putString("place",value.place).putString("equipment",value.equipment).putString("days",value.days).putString("minutes",value.minutes).putString("limits",value.limits).putString("food",value.food).putString("allergies",value.allergies).putInt("water",water).putInt("sessions",sessions).putInt("meals",mealCount).apply()}
 fun saveWorkout(){sessions++;persist();scope.launch{runCatching{cloud.workout("Personalized training session",profile.minutes.toIntOrNull()?:35)}.onFailure{notice="Session saved on this device."}};notice="Workout complete · +50 XP"}
 MaterialTheme(colorScheme=darkColorScheme(primary=Orange,background=Ink,surface=Panel,onSurface=Cream)){
  Scaffold(containerColor=Ink,bottomBar={NavigationBar(containerColor=Panel){listOf("Home" to "⌂","Train" to "⚡","Food" to "🥗","Progress" to "↗","Profile" to "◉").forEach{item->NavigationBarItem(selected=tab==item.first,onClick={tab=item.first},icon={Text(item.second,fontSize=19.sp)},label={Text(item.first,fontSize=10.sp)},colors=NavigationBarItemDefaults.colors(selectedIconColor=Orange,selectedTextColor=Orange,indicatorColor=Orange.copy(alpha=.13f),unselectedTextColor=Muted))}}}){pad->
   Column(Modifier.fillMaxSize().padding(pad)){
    Row(Modifier.fillMaxWidth().padding(horizontal=20.dp,vertical=13.dp),verticalAlignment=Alignment.CenterVertically){Text("HOOOOP",fontSize=25.sp,fontWeight=FontWeight.Black,color=Orange,letterSpacing=1.sp);Spacer(Modifier.weight(1f));Text(if(cloud.signed)"CLOUD SYNC ON" else "OFFLINE MODE",color=Muted,fontSize=9.sp,letterSpacing=1.sp);Spacer(Modifier.width(8.dp));Box(Modifier.size(8.dp).background(if(cloud.signed)Green else Orange,CircleShape))}
    when(tab){
     "Home"->Home(profile,water,sessions,{tab="Train"},{tab="Profile"},{water+=250;persist();scope.launch{runCatching{cloud.water(250)}}})
     "Train"->TrainingStudio(profile){title,mins,sets->sessions++;persist();val savedDates=local.getStringSet("session_dates",emptySet())?.toMutableSet()?:mutableSetOf();savedDates.add(java.time.LocalDate.now().toString());val history=JSONArray(local.getString("workout_history","[]"));history.put(JSONObject().put("title",title).put("minutes",mins).put("sets",sets.size).put("date",java.time.LocalDate.now().toString()));local.edit().putStringSet("session_dates",savedDates).putString("workout_history",history.toString()).apply();scope.launch{runCatching{cloud.logWorkoutSets(title,mins,sets);cloud.unlockAchievement("first-session");if(sessions>=3)cloud.unlockAchievement("three-sessions");if(sessions>=5)cloud.unlockAchievement("five-sessions");if(sessions>=10)cloud.unlockAchievement("ten-sessions");notice="Workout saved · +50 XP"}.onFailure{notice="Workout saved locally; cloud sync pending."}}}
     "Food"->Nutrition(water,mealName,{mealName=it},calories,{calories=it},protein,{protein=it},carbs,{carbs=it},fat,{fat=it},{water+=250;persist();scope.launch{runCatching{cloud.water(250)}}},{if(mealName.isBlank())notice="Enter a meal name." else {mealCount++;persist();scope.launch{runCatching{cloud.meal(mealName,calories.toIntOrNull()?:0,protein.toIntOrNull()?:0,carbs.toIntOrNull()?:0,fat.toIntOrNull()?:0)}};mealName="";calories="";protein="";carbs="";fat="";notice="Meal logged."}})
     "Progress"->Progress(sessions,water,mealCount,sleep,{sleep=it},energy,{energy=it},cloud,{scope.launch{runCatching{cloud.wellness(sleep.toDoubleOrNull()?:8.0,energy)}.onSuccess{notice="Wellness check-in synced."}.onFailure{notice="Check-in could not sync yet."}}})
     else->ProfilePage(profile,{profile=it;persist()},cloud.signed,{onboarded=false},{auth=true},{cloud.signOut();auth=true;notice="Signed out."})
    }
   }
  }
  if(!onboarded)Onboarding(profile){p->profile=p;onboarded=true;local.edit().putBoolean("onboarded",true).apply();persist(p);if(cloud.signed)scope.launch{runCatching{cloud.saveProfile(p)}.onFailure{notice="Profile saved locally; cloud sync failed."}}}
  if(auth)Auth(busy,{busy=it},{email,pass,name,signup->busy=true;scope.launch{runCatching{if(signup)cloud.signUp(email,pass,name)else cloud.signIn(email,pass)}.onSuccess{auth=false;notice="Account connected. Cloud sync is active.";HooopSyncScheduler.enqueueNow(ctx);runCatching{cloud.syncPending()};if(onboarded)runCatching{cloud.saveProfile(profile)}}.onFailure{notice=it.message?:"Authentication failed."};busy=false}},{auth=false;notice="Continuing offline."})
  exercise?.let{ExerciseInfo(it,{exercise=null}){q->ctx.startActivity(Intent(Intent.ACTION_VIEW,Uri.parse("https://www.youtube.com/results?search_query="+Uri.encode(q))))}}
  if(notice.isNotBlank())AlertDialog(onDismissRequest={notice=""},containerColor=Panel,title={Text("HOOOOP",color=Orange)},text={Text(notice,color=Cream)},confirmButton={TextButton2("OK"){notice=""}})
 }
}

@Composable private fun Header(k:String,t:String,s:String?=null){Text(k.uppercase(),color=Orange,fontSize=10.sp,fontWeight=FontWeight.Bold,letterSpacing=2.sp);Text(t,color=Cream,fontSize=27.sp,fontWeight=FontWeight.Black,lineHeight=31.sp,modifier=Modifier.padding(top=5.dp));if(s!=null)Text(s,color=Muted,fontSize=12.sp,modifier=Modifier.padding(top=5.dp,bottom=15.dp))else Spacer(Modifier.height(15.dp))}
@Composable private fun CardBox(modifier:Modifier=Modifier,content:@Composable ColumnScope.()->Unit){Card(modifier,colors=CardDefaults.cardColors(containerColor=Panel),shape=RoundedCornerShape(20.dp)){Column(Modifier.padding(16.dp),content=content)}}
@Composable private fun Btn(label:String,onClick:()->Unit,modifier:Modifier=Modifier){Button(onClick,modifier,colors=ButtonDefaults.buttonColors(containerColor=Orange,contentColor=Ink),shape=RoundedCornerShape(13.dp)){Text(label,fontWeight=FontWeight.Bold)}}
@Composable private fun Metric(emoji:String,label:String,value:String,unit:String,modifier:Modifier=Modifier){CardBox(modifier){Text(emoji,fontSize=21.sp);Text(value,color=Cream,fontSize=24.sp,fontWeight=FontWeight.Bold,modifier=Modifier.padding(top=6.dp));Text(label.uppercase(),color=Muted,fontSize=9.sp,fontWeight=FontWeight.Bold);Text(unit,color=Muted,fontSize=10.sp)}}
@Composable private fun Home(p:Profile,w:Int,s:Int,train:()->Unit,edit:()->Unit,addWater:()->Unit){
 LazyColumn(contentPadding=PaddingValues(horizontal=20.dp,vertical=8.dp),verticalArrangement=Arrangement.spacedBy(14.dp)){
  item{Text("YOUR NEXT LEVEL.",color=Cream,fontSize=31.sp,fontWeight=FontWeight.Black);Text("A plan built around your body, your gear and your life.",color=Muted,fontSize=12.sp,modifier=Modifier.padding(top=5.dp))}
  item{CardBox(Modifier.fillMaxWidth()){Row(verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){Text("TODAY'S MISSION",color=Orange,fontSize=10.sp,fontWeight=FontWeight.Bold);Text(if(p.goal=="lose_fat")"Move with purpose" else "Build strength",color=Cream,fontSize=21.sp,fontWeight=FontWeight.Bold);Text(p.minutes+" min · "+p.level+" · "+p.place,color=Muted,fontSize=11.sp)};Text("⚡",fontSize=44.sp)};Btn("START SESSION  →",train,Modifier.fillMaxWidth().padding(top=12.dp))}}
  item{Row(horizontalArrangement=Arrangement.spacedBy(9.dp)){Metric("💧","Water","$w","ml today",Modifier.weight(1f));Metric("🏆","Sessions","$s","completed",Modifier.weight(1f));Metric("📏","Height",p.height.ifBlank{"—"},"cm",Modifier.weight(1f))}}
  item{CardBox(Modifier.fillMaxWidth()){Text("HYDRATION",color=Cream,fontWeight=FontWeight.Bold);LinearProgressIndicator(progress=(w/2500f).coerceIn(0f,1f),modifier=Modifier.fillMaxWidth().padding(vertical=12.dp),color=Green,trackColor=Panel2);Btn("+ 250 ml",addWater)}}
  item{CardBox(Modifier.fillMaxWidth()){Text("YOUR PROFILE",color=Orange,fontSize=10.sp,fontWeight=FontWeight.Bold);Text(if(p.name.isBlank())"Set your starting point" else "Hey, "+p.name+" — keep showing up.",color=Cream,fontSize=18.sp,fontWeight=FontWeight.Bold,modifier=Modifier.padding(vertical=6.dp));Text("Your measurements and goals shape your training plan.",color=Muted,fontSize=11.sp);TextButton2("EDIT BODY & GOALS",edit)}}
 }
}
@Composable private fun Training(p:Profile,onExercise:(Exercise)->Unit,onDone:()->Unit){
 val plan=remember(p.goal,p.equipment,p.place,p.minutes,p.level){val base=if(p.place=="home"&&!p.equipment.contains("dumbbells"))library.filter{it.gear=="Bodyweight"}else if(p.goal=="lose_fat")library.filter{it.name in listOf("Goblet squat","Push-ups","Reverse lunge","Plank","Dumbbell row")}else library.take(7);base.take(when{(p.minutes.toIntOrNull()?:35)<=20->3;(p.minutes.toIntOrNull()?:35)<=40->5;else->7})}
 LazyColumn(contentPadding=PaddingValues(horizontal=20.dp,vertical=8.dp),verticalArrangement=Arrangement.spacedBy(11.dp)){
  item{Header("TRAINING STUDIO","Train with a plan","Selected from your goal and available equipment.")}
  item{CardBox(Modifier.fillMaxWidth()){Text("YOUR SETUP",color=Orange,fontSize=10.sp,fontWeight=FontWeight.Bold);Text(p.place+" · "+p.equipment,color=Cream,fontWeight=FontWeight.Bold,modifier=Modifier.padding(top=5.dp));Text(p.days+" days/week · "+p.minutes+" min/session",color=Muted,fontSize=11.sp)}}
  if(p.limits.isNotBlank())item{CardBox(Modifier.fillMaxWidth()){Text("⚠️  TRAINING LIMITATIONS",color=Orange,fontWeight=FontWeight.Bold);Text(p.limits,color=Cream,fontSize=12.sp,modifier=Modifier.padding(top=5.dp));Text("Choose pain-free alternatives and get qualified medical guidance when needed.",color=Muted,fontSize=10.sp,modifier=Modifier.padding(top=5.dp))}}
  item{Text("RECOMMENDED EXERCISES",color=Muted,fontSize=10.sp,fontWeight=FontWeight.Bold,letterSpacing=1.sp)}
  items(plan){e->Row(Modifier.fillMaxWidth().background(Panel,RoundedCornerShape(17.dp)).clickable{onExercise(e)}.padding(13.dp),verticalAlignment=Alignment.CenterVertically){Box(Modifier.size(54.dp).background(Panel2,RoundedCornerShape(14.dp)),contentAlignment=Alignment.Center){Text(e.emoji,fontSize=28.sp)};Column(Modifier.weight(1f).padding(horizontal=12.dp)){Text(e.name,color=Cream,fontWeight=FontWeight.Bold);Text(e.muscles,color=Muted,fontSize=10.sp);Text(e.sets,color=Orange,fontSize=10.sp,fontWeight=FontWeight.Bold)};Text("›",color=Orange,fontSize=26.sp)}}
  item{Btn("MARK SESSION COMPLETE  +50 XP",onDone,Modifier.fillMaxWidth());Text("Use controlled reps and a load you can manage. Stop if you feel pain or unusual discomfort.",color=Muted,fontSize=10.sp,modifier=Modifier.padding(bottom=20.dp))}
 }
}
@Composable private fun ExerciseInfo(e:Exercise,close:()->Unit,video:(String)->Unit){AlertDialog(onDismissRequest=close,containerColor=Panel,title={Row(verticalAlignment=Alignment.CenterVertically){Text(e.emoji,fontSize=28.sp);Spacer(Modifier.width(10.dp));Text(e.name,color=Cream,fontWeight=FontWeight.Bold)}},text={Column{Text(e.muscles,color=Orange,fontSize=12.sp,fontWeight=FontWeight.Bold);Text("SETS & REPS  ·  "+e.sets,color=Cream,modifier=Modifier.padding(top=13.dp));Text("HOW TO DO IT",color=Muted,fontSize=10.sp,modifier=Modifier.padding(top=13.dp));Text(e.tip,color=Cream,fontSize=13.sp);Text("EQUIPMENT · "+e.gear,color=Muted,fontSize=11.sp,modifier=Modifier.padding(top=12.dp))}},confirmButton={TextButton2("WATCH VIDEO  ▶"){video(e.video)}},dismissButton={TextButton2("CLOSE",close)})}
@Composable private fun Nutrition(w:Int,name:String,setName:(String)->Unit,cal:String,setCal:(String)->Unit,protein:String,setProtein:(String)->Unit,carbs:String,setCarbs:(String)->Unit,fat:String,setFat:(String)->Unit,addWater:()->Unit,log:()->Unit){
 LazyColumn(contentPadding=PaddingValues(horizontal=20.dp,vertical=8.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
  item{Header("NUTRITION","Eat to support your goal","Simple Moroccan staples — no complicated meal plan.")}
  item{CardBox(Modifier.fillMaxWidth()){Row(verticalAlignment=Alignment.CenterVertically){Text("💧",fontSize=26.sp);Column(Modifier.weight(1f).padding(start=10.dp)){Text("WATER TRACKER",color=Cream,fontWeight=FontWeight.Bold);Text("$w ml logged",color=Muted,fontSize=11.sp)};Btn("+250 ml",addWater)}}}
  item{Text("MOROCCAN FOOD IDEAS",color=Orange,fontSize=10.sp,fontWeight=FontWeight.Bold)}
  items(listOf("🥚  Eggs + khobz + fruit" to "Protein · carbs · fibre","🍗  Chicken tagine + vegetables" to "Balanced main meal","🐟  Sardines + potatoes + salad" to "Protein · omega-3 · carbs","🥣  L3dess (lentils) + salad" to "Plant protein · fibre","🥛  Raib / yogurt + banana" to "Easy snack")){row->CardBox(Modifier.fillMaxWidth()){Text(row.first,color=Cream,fontWeight=FontWeight.Bold);Text(row.second,color=Muted,fontSize=10.sp,modifier=Modifier.padding(top=4.dp))}}
  item{CardBox(Modifier.fillMaxWidth()){Text("LOG A MEAL",color=Cream,fontWeight=FontWeight.Bold);Field("🍽️ Meal name",name,setName);Row(horizontalArrangement=Arrangement.spacedBy(7.dp)){Field("🔥 Calories",cal,setCal,Modifier.weight(1f),true);Field("💪 Protein (g)",protein,setProtein,Modifier.weight(1f),true)};Row(horizontalArrangement=Arrangement.spacedBy(7.dp)){Field("🍚 Carbs (g)",carbs,setCarbs,Modifier.weight(1f),true);Field("🥑 Fat (g)",fat,setFat,Modifier.weight(1f),true)};Btn("SAVE MEAL",log,Modifier.fillMaxWidth())}}
  item{Text("Calorie estimates are optional. Food needs vary by age, activity and health; avoid aggressive restriction.",color=Muted,fontSize=10.sp,modifier=Modifier.padding(bottom=18.dp))}
 }
}
@Composable private fun Progress(s:Int,w:Int,m:Int,sleep:String,setSleep:(String)->Unit,energy:Int,setEnergy:(Int)->Unit,cloud:Cloud,save:()->Unit){
 LazyColumn(contentPadding=PaddingValues(horizontal=20.dp,vertical=8.dp),verticalArrangement=Arrangement.spacedBy(13.dp)){
  item{Header("YOUR JOURNEY","Progress, not perfection","Track the habits that build long-term results.")}
  item{Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){Metric("🏋️","Workouts","$s","logged",Modifier.weight(1f));Metric("💧","Water","$w","ml",Modifier.weight(1f));Metric("🍽️","Meals","$m","logged",Modifier.weight(1f))}}
  item{CardBox(Modifier.fillMaxWidth()){Text("DAILY WELLNESS CHECK-IN",color=Cream,fontWeight=FontWeight.Bold);Field("😴 Hours of sleep",sleep,setSleep,keyboardNumber=true);Text("⚡ Energy level",color=Muted,fontSize=12.sp);Row(horizontalArrangement=Arrangement.spacedBy(7.dp)){(1..5).forEach{n->FilterChip(selected=energy==n,onClick={setEnergy(n)},label={Text("$n")})}};Btn("SAVE CHECK-IN",save,Modifier.fillMaxWidth())}}
  item{WorkoutHistoryPanel()}
  item{ProgressInsights(s,w,m)}
  item{ProgressPhotoPanel(cloud)}
  item{AchievementsPanel(s,w,m)}
  item{CardBox(Modifier.fillMaxWidth()){Text("BODY MEASUREMENTS",color=Orange,fontSize=10.sp,fontWeight=FontWeight.Bold);Text("Weight · waist · chest · hips · arms · thighs",color=Cream,fontWeight=FontWeight.Bold,modifier=Modifier.padding(top=6.dp));Text("Measure under similar conditions. Weekly or monthly trends matter more than daily fluctuations.",color=Muted,fontSize=11.sp,modifier=Modifier.padding(top=5.dp))}}
 }
}
@Composable private fun ProfilePage(p:Profile,change:(Profile)->Unit,signed:Boolean,edit:()->Unit,signIn:()->Unit,signOut:()->Unit){
 LazyColumn(contentPadding=PaddingValues(horizontal=20.dp,vertical=8.dp),verticalArrangement=Arrangement.spacedBy(13.dp)){
  item{Header("YOUR PROFILE","Your starting point","Your plan adapts to your goals, measurements and equipment.")}
  item{CardBox(Modifier.fillMaxWidth()){Text("👤  "+p.name.ifBlank{"Athlete"},color=Cream,fontSize=20.sp,fontWeight=FontWeight.Bold);Text((p.age.ifBlank{"—"})+" years · "+p.height.ifBlank{"—"}+" cm · "+p.weight.ifBlank{"—"}+" kg",color=Muted,fontSize=12.sp,modifier=Modifier.padding(top=5.dp));Text("GOAL · "+p.goal.replace("_"," ").uppercase(),color=Orange,fontSize=10.sp,fontWeight=FontWeight.Bold,modifier=Modifier.padding(top=10.dp));Btn("EDIT BODY & TRAINING PROFILE",edit,Modifier.fillMaxWidth().padding(top=12.dp))}}
  item{CardBox(Modifier.fillMaxWidth()){Text("ACCOUNT & CLOUD SYNC",color=Cream,fontWeight=FontWeight.Bold);Text(if(signed)"Signed in. Your entries sync to your private Supabase account." else "Offline-first mode. Entries are saved on this device; sign in later to sync them.",color=Muted,fontSize=11.sp,modifier=Modifier.padding(vertical=8.dp));if(signed)TextButton2("SIGN OUT",signOut)else TextButton2("SIGN IN / CREATE ACCOUNT",signIn)}}
  item{Text("Offline-first storage is enabled. Pending entries sync automatically when internet returns and you are signed in.",color=Muted,fontSize=10.sp,modifier=Modifier.padding(bottom=20.dp))}
 }
}
@Composable private fun Onboarding(initial:Profile,save:(Profile)->Unit){
 var p by remember{mutableStateOf(initial)}
 AlertDialog(onDismissRequest={},containerColor=Panel,title={Column{Text("LET'S BUILD YOUR PLAN",color=Orange,fontSize=10.sp,fontWeight=FontWeight.Bold);Text("Start with your body.",color=Cream,fontSize=22.sp,fontWeight=FontWeight.Black)}},text={LazyColumn(Modifier.heightIn(max=480.dp),verticalArrangement=Arrangement.spacedBy(7.dp)){
  item{Text("These details help personalize exercise selection and starting volume.",color=Muted,fontSize=11.sp)}
  item{Field("👤 Name",p.name,{p=p.copy(name=it)})}
  item{Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){Field("🎂 Age",p.age,{p=p.copy(age=it)},Modifier.weight(1f),true);Field("📏 Height cm",p.height,{p=p.copy(height=it)},Modifier.weight(1f),true);Field("⚖️ Weight kg",p.weight,{p=p.copy(weight=it)},Modifier.weight(1f),true)}}
  item{Text("🎯 MAIN GOAL",color=Muted,fontSize=10.sp);Choice(listOf("Build muscle" to "build_muscle","Lose fat" to "lose_fat","Get fitter" to "fitness"),p.goal){p=p.copy(goal=it)}}
  item{Text("📈 EXPERIENCE",color=Muted,fontSize=10.sp);Choice(listOf("Beginner" to "beginner","Intermediate" to "intermediate","Advanced" to "advanced"),p.level){p=p.copy(level=it)}}
  item{Text("🏠 TRAINING PLACE",color=Muted,fontSize=10.sp);Choice(listOf("Home" to "home","Gym" to "gym","Outdoors" to "outdoors"),p.place){p=p.copy(place=it)}}
  item{Field("🏋️ Equipment (comma separated)",p.equipment,{p=p.copy(equipment=it)})}
  item{Row(horizontalArrangement=Arrangement.spacedBy(7.dp)){Field("📅 Days/week",p.days,{p=p.copy(days=it)},Modifier.weight(1f),true);Field("⏱️ Minutes/session",p.minutes,{p=p.copy(minutes=it)},Modifier.weight(1f),true)}}
  item{Text("📏 BODY MEASUREMENTS (OPTIONAL)",color=Orange,fontSize=10.sp,fontWeight=FontWeight.Bold)}
  item{Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){Field("📐 Waist cm",p.waist,{p=p.copy(waist=it)},Modifier.weight(1f),true);Field("🫁 Chest cm",p.chest,{p=p.copy(chest=it)},Modifier.weight(1f),true)}}
  item{Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){Field("📏 Hips cm",p.hips,{p=p.copy(hips=it)},Modifier.weight(1f),true);Field("💪 Arm cm",p.arm,{p=p.copy(arm=it)},Modifier.weight(1f),true);Field("🦵 Thigh cm",p.thigh,{p=p.copy(thigh=it)},Modifier.weight(1f),true)}}
  item{Field("🩹 Limitations / injuries (optional)",p.limits,{p=p.copy(limits=it)})};item{Field("🥗 Food preferences",p.food,{p=p.copy(food=it)})};item{Field("⚠️ Allergies",p.allergies,{p=p.copy(allergies=it)})}
 }},confirmButton={TextButton2("SAVE MY PROFILE"){save(p)}},dismissButton={TextButton2("LATER"){save(p)}})
}
@Composable private fun Auth(busy:Boolean,setBusy:(Boolean)->Unit,submit:(String,String,String,Boolean)->Unit,guest:()->Unit){
 var email by remember{mutableStateOf("")};var pass by remember{mutableStateOf("")};var name by remember{mutableStateOf("")};var signup by remember{mutableStateOf(false)}
 AlertDialog(onDismissRequest=guest,containerColor=Panel,title={Column{Text("HOOOOP ACCOUNT",color=Orange,fontSize=10.sp,fontWeight=FontWeight.Bold);Text(if(signup)"Create your account" else "Welcome back",color=Cream,fontSize=22.sp,fontWeight=FontWeight.Bold)}},text={Column(verticalArrangement=Arrangement.spacedBy(8.dp)){Text("Sign in to keep your profile and activity linked to your private account.",color=Muted,fontSize=11.sp);if(signup)Field("Your name",name,{name=it});Field("Email",email,{email=it});OutlinedTextField(pass,{pass=it},label={Text("Password")},singleLine=true,visualTransformation=PasswordVisualTransformation(),modifier=Modifier.fillMaxWidth(),colors=fieldColors());TextButton2(if(signup)"Already registered? Sign in" else "New here? Create account"){signup=!signup}}},confirmButton={Button(onClick={submit(email.trim(),pass,name,signup)},enabled=!busy&&email.contains("@")&&pass.length>=6&&(!signup||name.isNotBlank()),colors=ButtonDefaults.buttonColors(containerColor=Orange,contentColor=Ink)){Text(if(busy)"PLEASE WAIT…" else if(signup)"CREATE ACCOUNT" else "SIGN IN")}},dismissButton={TextButton2("CONTINUE OFFLINE",guest)})
}
@Composable private fun Field(label:String,value:String,onChange:(String)->Unit,modifier:Modifier=Modifier,number:Boolean=false,keyboardNumber:Boolean=number){OutlinedTextField(value,onChange,modifier=modifier.fillMaxWidth(),label={Text(label,fontSize=11.sp)},singleLine=true,keyboardOptions=KeyboardOptions(keyboardType=if(keyboardNumber)KeyboardType.Decimal else KeyboardType.Text),colors=fieldColors())}
@Composable private fun fieldColors()=OutlinedTextFieldDefaults.colors(focusedTextColor=Cream,unfocusedTextColor=Cream,focusedBorderColor=Orange,unfocusedBorderColor=Panel2,focusedLabelColor=Orange,unfocusedLabelColor=Muted,cursorColor=Orange)
@Composable private fun Choice(items:List<Pair<String,String>>,selected:String,onSelect:(String)->Unit){Column{items.forEach{(label,value)->Row(Modifier.fillMaxWidth().background(if(selected==value)Orange.copy(alpha=.12f)else Panel2,RoundedCornerShape(10.dp)).clickable{onSelect(value)}.padding(7.dp),verticalAlignment=Alignment.CenterVertically){RadioButton(selected==value,{onSelect(value)},colors=RadioButtonDefaults.colors(selectedColor=Orange,unselectedColor=Muted));Text(label,color=Cream,fontSize=12.sp)}}}}
@Composable private fun TextButton2(label:String,onClick:()->Unit){TextButton(onClick,colors=ButtonDefaults.textButtonColors(contentColor=Orange)){Text(label,fontSize=11.sp,fontWeight=FontWeight.Bold)}}
