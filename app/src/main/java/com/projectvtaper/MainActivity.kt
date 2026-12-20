package com.projectvtaper

import android.app.*
import android.content.*
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.delay
import java.util.Calendar

private val Green = Color(0xFF35D07F)
private val Bg = Color(0xFF101212)
private val Panel = Color(0xFF1B2020)
private val Muted = Color(0xFF9AA5A0)

data class Exercise(val name:String, val sets:Int, val reps:String, val rest:Int, val tip:String)
data class DayPlan(val day:String, val title:String, val exercises:List<Exercise>)

private fun ex(n:String,s:Int,r:String,t:String="Keep the movement controlled.",rest:Int=60)=Exercise(n,s,r,rest,t)
private val plans = listOf(
 DayPlan("Monday","Chest • Shoulders • Triceps", listOf(
  ex("Standard push-ups",3,"10–15","Keep your body in a straight line."),
  ex("Wide-grip push-ups",3,"10–12","Hands slightly wider than shoulders."),
  ex("Pike push-ups",3,"8–12","Hips high, head travels forward and down."),
  ex("Lateral raises",3,"12–15","Use light, controlled resistance."),
  ex("Close-grip push-ups",2,"8–12","Keep elbows relatively close."))),
 DayPlan("Tuesday","Back • Biceps • Abs", listOf(
  ex("Single-arm rows",3,"10–12 each","Brace your torso; pull elbow toward hip."),
  ex("Bent-over rows",3,"10–12","Keep your back neutral."),
  ex("Biceps curls",3,"10–15","Avoid swinging your body."),
  ex("Hammer curls",2,"10–12","Keep palms facing inward."),
  ex("Lying leg raises",3,"12–15","Keep lower back controlled."),
  ex("Plank",3,"30–45 sec","Brace your core and breathe."))),
 DayPlan("Wednesday","Cardio • Recovery", listOf(
  ex("Brisk walk or easy jog",1,"30–40 min","Keep a pace you can sustain.",0),
  ex("Gentle stretching",1,"5–10 min","Move gently; no bouncing.",0))),
 DayPlan("Thursday","Chest • Shoulders • Abs", listOf(
  ex("Feet-elevated push-ups",3,"8–12","Use a stable, low surface."),
  ex("Standard push-ups",3,"12–15","Control each repetition."),
  ex("Pike push-ups",3,"8–12","Stop if shoulder discomfort occurs."),
  ex("Lateral raises",3,"12–15","Avoid shrugging."),
  ex("Reverse snow angels",2,"12–15","Squeeze shoulder blades gently."),
  ex("Bicycle crunches",3,"20 total","Rotate through the torso."),
  ex("Plank",3,"40 sec","Keep hips level."))),
 DayPlan("Friday","Legs • Back • Arms", listOf(
  ex("Bodyweight squats",3,"15","Knees track in line with toes."),
  ex("Romanian deadlifts",3,"10–12","Only use secure, inspected weights."),
  ex("Reverse lunges",3,"10 each","Use support if balance is uncertain."),
  ex("Single-arm rows",3,"12 each","Keep your torso stable."),
  ex("Biceps curls",2,"12","No momentum."),
  ex("Calf raises",3,"20","Pause briefly at the top."))),
 DayPlan("Saturday","Cardio • Core", listOf(
  ex("Brisk walk or easy jog",1,"25–40 min","Choose a sustainable pace.",0),
  ex("Reverse crunches",3,"15","Curl pelvis gently upward."),
  ex("Leg raises",3,"12","Modify by bending knees if needed."),
  ex("Plank",3,"45 sec","Brace without holding your breath."),
  ex("Mountain climbers",3,"30 total","Keep hips steady."))),
 DayPlan("Sunday","Rest • Recovery", listOf(
  ex("Complete rest",1,"Recovery day","Recover; no workout required.",0)))
)

class MainActivity:ComponentActivity(){
 override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState)
  if(android.os.Build.VERSION.SDK_INT>=33) requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS),10)
  createChannel(this)
  setContent { App(this) }
 }
}

@Composable fun App(ctx:Context){
 val prefs=remember { ctx.getSharedPreferences("vtaper",Context.MODE_PRIVATE) }
 val weekStart=remember { java.time.LocalDate.now().with(java.time.DayOfWeek.MONDAY).toString() }
 var selected by remember { mutableIntStateOf((java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_WEEK)+5)%7) }
 var tab by remember { mutableIntStateOf(0) }
 var reminder by remember { mutableStateOf(prefs.getString("reminder","Not set") ?: "Not set") }
 var reminderOn by remember { mutableStateOf(prefs.getBoolean("reminderOn",false)) }
 var refresh by remember { mutableIntStateOf(0) }
 val plan=plans[selected]
 val done=remember(selected,refresh){ prefs.getStringSet("done_${weekStart}_$selected", emptySet())?.toMutableSet() ?: mutableSetOf() }
 var timer by remember { mutableIntStateOf(0) }
 var timerRunning by remember { mutableStateOf(false) }
 LaunchedEffect(timerRunning,timer){ if(timerRunning && timer>0){delay(1000);timer--; if(timer==0) timerRunning=false} }
 val total=plan.exercises.size
 val completed=done.size
 MaterialTheme(colorScheme=darkColorScheme(primary=Green,background=Bg,surface=Panel,onBackground=Color.White,onSurface=Color.White)){
  Scaffold(containerColor=Bg,bottomBar={ NavigationBar(containerColor=Panel){
   NavigationBarItem(selected=tab==0,onClick={tab=0},icon={Icon(Icons.Default.FitnessCenter,null)},label={Text("Workout")})
   NavigationBarItem(selected=tab==1,onClick={tab=1},icon={Icon(Icons.Default.EmojiEvents,null)},label={Text("Progress")})
   NavigationBarItem(selected=tab==2,onClick={tab=2},icon={Icon(Icons.Default.Notifications,null)},label={Text("Reminders")})
  }}){ pad ->
   Column(Modifier.fillMaxSize().padding(pad).padding(horizontal=18.dp)){
    Spacer(Modifier.height(16.dp))
    Row(verticalAlignment=Alignment.CenterVertically){
     Column(Modifier.weight(1f)){
      Text("PROJECT",color=Muted,fontSize=12.sp,fontWeight=FontWeight.Bold,letterSpacing=3.sp)
      Text("V-TAPER",fontSize=30.sp,fontWeight=FontWeight.Black,color=Green)
     }
     Surface(color=Panel,shape=RoundedCornerShape(14.dp)){ Text("LVL 01",Modifier.padding(12.dp),color=Green,fontWeight=FontWeight.Bold) }
    }
    Spacer(Modifier.height(14.dp))
    when(tab){
     0 -> {
      Text("YOUR WEEK",color=Muted,fontSize=11.sp,fontWeight=FontWeight.Bold)
      Spacer(Modifier.height(8.dp))
      LazyRow(horizontalArrangement=Arrangement.spacedBy(8.dp)){itemsIndexed(plans){i,p->
       FilterChip(selected=selected==i,onClick={selected=i},label={Text(p.day.take(3))})
      }}
      Spacer(Modifier.height(12.dp))
      Row(verticalAlignment=Alignment.CenterVertically){
       Column(Modifier.weight(1f)){
        Text(plan.day.uppercase(),color=Green,fontSize=12.sp,fontWeight=FontWeight.Bold)
        Text(plan.title,fontSize=21.sp,fontWeight=FontWeight.Bold)
       }
       Text("$completed/$total",color=Green,fontSize=20.sp,fontWeight=FontWeight.Bold)
      }
      LinearProgressIndicator(progress={if(total==0)0f else completed.toFloat()/total},modifier=Modifier.fillMaxWidth().padding(vertical=10.dp),color=Green,trackColor=Panel)
      LazyColumn(verticalArrangement=Arrangement.spacedBy(10.dp),contentPadding=PaddingValues(bottom=18.dp)){
       itemsIndexed(plan.exercises){i,e->
        ExerciseCard(e,done.contains(i.toString()),{ checked ->
         val s=prefs.getStringSet("done_${weekStart}_$selected",emptySet())?.toMutableSet() ?: mutableSetOf()
         if(checked)s.add(i.toString()) else s.remove(i.toString())
         prefs.edit().putStringSet("done_${weekStart}_$selected",s).apply();refresh++
        },{timer=e.rest;timerRunning=false})
       }
       item {
        if(timer>0 || timerRunning) Card(colors=CardDefaults.cardColors(containerColor=Panel)){
         Column(Modifier.fillMaxWidth().padding(14.dp)){
          Text("REST TIMER",color=Green,fontWeight=FontWeight.Bold)
          Text("%02d:%02d".format(timer/60,timer%60),fontSize=32.sp,fontWeight=FontWeight.Bold)
          Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
           Button(onClick={timerRunning=!timerRunning},enabled=timer>0){Text(if(timerRunning)"Pause" else "Start")}
           OutlinedButton(onClick={timer=60;timerRunning=false}){Text("Reset 60s")}
           TextButton(onClick={timer=0;timerRunning=false}){Text("Close")}
          }
         }
        }
       }
      }
     }
     1 -> {
      Text("YOUR PROGRESS",color=Green,fontWeight=FontWeight.Bold)
      Text("Small wins stack up.",fontSize=24.sp,fontWeight=FontWeight.Bold)
      Spacer(Modifier.height(14.dp))
      val allDone=(0..6).sumOf { prefs.getStringSet("done_${weekStart}_$it",emptySet())?.size ?: 0 }
      StatCard("Exercises checked off this week",allDone.toString(),"Resets every Monday • stored on this phone")
      Spacer(Modifier.height(10.dp))
      StatCard("Training plan","7 days","4 strength days • 2 conditioning days • 1 rest day")
      Spacer(Modifier.height(10.dp))
      StatCard("Consistency tip","Track weekly","Take progress photos and measure your waist every two weeks.")
      Spacer(Modifier.height(10.dp))
      Text("Your checklists are saved on this device. Untick an exercise if you need to correct a check.",color=Muted)
     }
     else -> {
      Text("DAILY REMINDERS",color=Green,fontWeight=FontWeight.Bold)
      Text("Choose when your training nudge arrives.",fontSize=23.sp,fontWeight=FontWeight.Bold)
      Spacer(Modifier.height(18.dp))
      StatCard("Current reminder",if(reminderOn)reminder else "Off","A daily notification on your phone")
      Spacer(Modifier.height(12.dp))
      Button(onClick={
       val c=Calendar.getInstance()
       TimePickerDialog(ctx,{_,h,m->
        reminder="%02d:%02d".format(h,m); reminderOn=true
        prefs.edit().putString("reminder",reminder).putBoolean("reminderOn",true).apply()
        scheduleReminder(ctx,h,m)
       },c.get(Calendar.HOUR_OF_DAY),c.get(Calendar.MINUTE),false).show()
      },modifier=Modifier.fillMaxWidth()){Text("Set reminder time")}
      OutlinedButton(onClick={reminderOn=false;prefs.edit().putBoolean("reminderOn",false).apply();cancelReminder(ctx)},modifier=Modifier.fillMaxWidth()){Text("Turn reminders off")}
      Spacer(Modifier.height(10.dp))
      Text("Notifications require permission. On some Android versions, battery settings may affect delivery time.",color=Muted,fontSize=12.sp)
     }
    }
   }
  }
 }
}

@Composable fun ExerciseCard(e:Exercise,checked:Boolean,onCheck:(Boolean)->Unit,onTimer:()->Unit){
 var expanded by remember { mutableStateOf(false) }
 Card(colors=CardDefaults.cardColors(containerColor=Panel),shape=RoundedCornerShape(16.dp)){
  Column(Modifier.fillMaxWidth().clickable{expanded=!expanded}.padding(12.dp)){
   Row(verticalAlignment=Alignment.CenterVertically){
    ExerciseArt(e.name,Modifier.size(76.dp))
    Spacer(Modifier.width(12.dp))
    Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)){
     Text(e.name,fontWeight=FontWeight.Bold,fontSize=16.sp)
     Text("${e.sets} sets  •  ${e.reps}",color=Green,fontSize=13.sp)
     Text(if(e.rest==0)"Recovery" else "Rest ${e.rest}s between sets",color=Muted,fontSize=11.sp)
    }
    Checkbox(checked=checked,onCheckedChange=onCheck,colors=CheckboxDefaults.colors(checkedColor=Green))
   }
   if(expanded){
    Divider(color=Color.DarkGray)
    Spacer(Modifier.height(8.dp))
    Text(e.tip,color=Muted,fontSize=13.sp)
    if(e.rest>0) TextButton(onClick=onTimer){Icon(Icons.Default.Timer,null);Spacer(Modifier.width(5.dp));Text("Start ${e.rest}s rest timer")}
   }
  }
 }
}

@Composable fun ExerciseArt(name:String,modifier:Modifier=Modifier){
 // Original, offline vector-style movement pictogram. The label remains the exercise name.
 androidx.compose.foundation.Canvas(modifier.clip(RoundedCornerShape(12.dp)).background(Color(0xFF27312D)).padding(4.dp)){
  val w=size.width; val h=size.height
  val cx=w*.5f; val head=h*.19f
  drawCircle(Green,radius=w*.075f,center=androidx.compose.ui.geometry.Offset(cx,head))
  val shoulder=androidx.compose.ui.geometry.Offset(cx,h*.36f)
  val hip=androidx.compose.ui.geometry.Offset(cx,h*.66f)
  fun line(a:androidx.compose.ui.geometry.Offset,b:androidx.compose.ui.geometry.Offset,sw:Float=5f){drawLine(Color.White,a,b,strokeWidth=sw)}
  line(shoulder,hip)
  val lower=name.lowercase()
  val arms=when{
   lower.contains("pike")->listOf(androidx.compose.ui.geometry.Offset(w*.18f,h*.64f),androidx.compose.ui.geometry.Offset(w*.82f,h*.64f))
   lower.contains("row") || lower.contains("curl") || lower.contains("raise")->listOf(androidx.compose.ui.geometry.Offset(w*.22f,h*.52f),androidx.compose.ui.geometry.Offset(w*.78f,h*.52f))
   else->listOf(androidx.compose.ui.geometry.Offset(w*.15f,h*.58f),androidx.compose.ui.geometry.Offset(w*.85f,h*.58f))
  }
  line(shoulder,arms[0]);line(shoulder,arms[1])
  line(hip,androidx.compose.ui.geometry.Offset(w*.32f,h*.91f));line(hip,androidx.compose.ui.geometry.Offset(w*.68f,h*.91f))
  drawCircle(Green,radius=3.5f,center=androidsOffset(w*.15f,h*.58f))
 }
}
private fun androidsOffset(x:Float,y:Float)=androidx.compose.ui.geometry.Offset(x,y)

@Composable fun StatCard(title:String,value:String,sub:String){
 Card(colors=CardDefaults.cardColors(containerColor=Panel),shape=RoundedCornerShape(16.dp)){
  Column(Modifier.fillMaxWidth().padding(16.dp)){
   Text(title,color=Muted,fontSize=12.sp);Text(value,color=Green,fontSize=25.sp,fontWeight=FontWeight.Bold);Text(sub,color=Muted,fontSize=12.sp)
  }
 }
}

fun createChannel(ctx:Context){
 if(android.os.Build.VERSION.SDK_INT>=26){
  val nm=ctx.getSystemService(NotificationManager::class.java)
  nm.createNotificationChannel(NotificationChannel("vtaper_daily","V-Taper reminders",NotificationManager.IMPORTANCE_DEFAULT))
 }
}
fun scheduleReminder(ctx:Context,hour:Int,minute:Int){
 val intent=Intent(ctx,ReminderReceiver::class.java)
 val pi=PendingIntent.getBroadcast(ctx,100,intent,PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
 val cal=Calendar.getInstance().apply{set(Calendar.HOUR_OF_DAY,hour);set(Calendar.MINUTE,minute);set(Calendar.SECOND,0);if(timeInMillis<=System.currentTimeMillis())add(Calendar.DAY_OF_YEAR,1)}
 val am=ctx.getSystemService(AlarmManager::class.java)
 am.setRepeating(AlarmManager.RTC_WAKEUP,cal.timeInMillis,AlarmManager.INTERVAL_DAY,pi)
}
fun cancelReminder(ctx:Context){
 val pi=PendingIntent.getBroadcast(ctx,100,Intent(ctx,ReminderReceiver::class.java),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
 ctx.getSystemService(AlarmManager::class.java).cancel(pi)
}
class ReminderReceiver:BroadcastReceiver(){
 override fun onReceive(ctx:Context,intent:Intent?){
  createChannel(ctx)
  val n=if(android.os.Build.VERSION.SDK_INT>=26) Notification.Builder(ctx,"vtaper_daily") else Notification.Builder(ctx)
  n.setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle("PROJECT V-TAPER").setContentText("Your training mission is ready. Show up for yourself today.").setAutoCancel(true)
  ctx.getSystemService(NotificationManager::class.java).notify(101,n.build())
 }
}
class BootReceiver:BroadcastReceiver(){
 override fun onReceive(ctx:Context,intent:Intent?){
  val p=ctx.getSharedPreferences("vtaper",Context.MODE_PRIVATE)
  if(p.getBoolean("reminderOn",false)){
   val time=p.getString("reminder","07:00")!!.split(":")
   scheduleReminder(ctx,time[0].toInt(),time[1].toInt())
  }
 }
}
