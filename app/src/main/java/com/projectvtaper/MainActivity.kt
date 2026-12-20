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
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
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
    ExerciseArt(e.name,Modifier.size(84.dp))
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
    Spacer(Modifier.height(10.dp))
    ExerciseArt(e.name,Modifier.fillMaxWidth().height(200.dp))
    Spacer(Modifier.height(10.dp))
    Text(e.tip,color=Muted,fontSize=13.sp)
    if(e.rest>0) TextButton(onClick=onTimer){Icon(Icons.Default.Timer,null);Spacer(Modifier.width(5.dp));Text("Start ${e.rest}s rest timer")}
   }
  }
 }
}

// ---- Exercise pictures -------------------------------------------------------------------
// Each exercise has a short animated figure (start -> finish -> start). Poses are stored as
// plain text: "front boxX boxY boxW boxH frameCount" followed by 17 joints (x y) per frame,
// all in thousandths of the picture size. Joint order: head, neck, pelvis, shoulderL/R,
// elbowL/R, wristL/R, hipL/R, kneeL/R, ankleL/R, toeL/R.
private class Pose(val front:Boolean,val box:FloatArray?,val frames:Array<FloatArray>)
private val poseCache=HashMap<String,Pose>()
private val POSES=mapOf(
 "Standard push-ups" to "0 -1 -1 -1 -1 7 819 592 726 626 476 715 726 626 726 626 726 768 726 768 726 900 726 900 476 715 476 715 298 779 298 779 120 843 120 843 153 900 153 900 823 597 729 630 479 718 729 630 729 630 703 770 703 770 726 900 726 900 479 718 479 718 301 780 301 780 122 843 122 843 155 900 155 900 827 613 733 644 481 726 733 644 733 644 680 776 680 776 726 900 726 900 481 726 481 726 301 784 301 784 121 843 121 843 154 900 154 900 831 638 736 666 481 738 736 666 736 666 660 785 660 785 726 900 726 900 481 738 481 738 299 791 299 791 117 843 117 843 150 900 150 900 835 673 738 695 480 756 738 695 738 695 641 799 641 799 726 900 726 900 480 756 480 756 296 799 296 799 112 843 112 843 145 900 145 900 837 715 739 732 478 777 739 732 739 732 624 815 624 815 726 900 726 900 478 777 478 777 292 810 292 810 106 843 106 843 139 900 139 900 838 763 740 774 476 802 740 774 740 774 611 834 611 834 726 900 726 900 476 802 476 802 288 822 288 822 100 843 100 843 133 900 133 900",
 "Wide-grip push-ups" to "0 -1 -1 -1 -1 7 760 613 672 644 436 727 672 644 672 644 691 776 691 776 708 900 708 900 436 727 436 727 268 786 268 786 100 846 100 846 131 900 131 900 779 615 691 646 455 728 691 646 691 646 677 779 677 779 708 900 708 900 455 728 455 728 287 787 287 787 118 846 118 846 150 900 150 900 799 628 710 657 472 735 710 657 710 657 665 783 665 783 708 900 708 900 472 735 472 735 303 790 303 790 133 846 133 846 164 900 164 900 816 650 726 677 486 746 726 677 726 677 652 788 652 788 708 900 708 900 486 746 486 746 315 796 315 796 144 846 144 846 175 900 175 900 830 682 739 704 496 763 739 704 739 704 641 795 641 795 708 900 708 900 496 763 496 763 323 804 323 804 149 846 149 846 180 900 180 900 839 722 747 738 501 783 747 738 747 738 630 803 630 803 708 900 708 900 501 783 501 783 325 814 325 814 150 846 150 846 181 900 181 900 842 766 749 777 501 805 749 777 749 777 620 812 620 812 708 900 708 900 501 805 501 805 323 826 323 826 146 846 146 846 177 900 177 900",
 "Close-grip push-ups" to "0 -1 -1 -1 -1 7 830 582 733 617 475 709 733 617 733 617 733 763 733 763 733 900 733 900 475 709 475 709 291 775 291 775 107 841 107 841 142 900 142 900 831 583 734 618 476 710 734 618 734 618 721 764 721 764 733 900 733 900 476 710 476 710 292 775 292 775 108 841 108 841 142 900 142 900 832 587 735 621 477 711 735 621 735 621 709 765 709 765 733 900 733 900 477 711 477 711 292 776 292 776 108 841 108 841 142 900 142 900 833 593 736 626 477 715 736 626 736 626 698 768 698 768 733 900 733 900 477 715 477 715 292 778 292 778 107 841 107 841 141 900 141 900 834 602 736 634 476 719 736 634 736 634 686 771 686 771 733 900 733 900 476 719 476 719 291 780 291 780 105 841 105 841 139 900 139 900 835 613 737 643 476 725 737 643 737 643 675 776 675 776 733 900 733 900 476 725 476 725 289 783 289 783 103 841 103 841 137 900 137 900 836 626 738 655 475 731 738 655 738 655 665 782 665 782 733 900 733 900 475 731 475 731 288 786 288 786 100 841 100 841 134 900 134 900",
 "Feet-elevated push-ups" to "0 100 750 150 150 7 834 654 747 658 513 668 747 658 747 658 747 783 747 783 747 900 747 900 513 668 513 668 346 675 346 675 179 682 179 682 209 733 209 733 838 659 750 662 516 670 750 662 750 662 726 785 726 785 747 900 747 900 516 670 516 670 349 676 349 676 182 682 182 682 212 733 212 733 841 672 753 674 519 677 753 674 753 674 707 790 707 790 747 900 747 900 519 677 519 677 352 680 352 680 185 682 185 682 214 733 214 733 843 695 756 693 522 689 756 693 756 693 688 799 688 799 747 900 747 900 522 689 522 689 355 686 355 686 188 682 188 682 217 733 217 733 845 725 757 719 524 704 757 719 757 719 672 810 672 810 747 900 747 900 524 704 524 704 357 693 357 693 191 682 191 682 220 733 220 733 846 762 759 752 527 723 759 752 759 752 657 825 657 825 747 900 747 900 527 723 527 723 361 703 361 703 195 682 195 682 224 733 224 733 845 805 759 789 529 745 759 789 759 789 645 842 645 842 747 900 747 900 529 745 529 745 365 714 365 714 201 682 201 682 230 733 230 733",
 "Pike push-ups" to "0 -1 -1 -1 -1 7 553 699 447 620 205 362 447 620 447 620 569 765 569 765 682 900 682 900 205 362 205 362 153 609 153 609 100 856 100 856 177 900 177 900 602 657 484 596 219 362 484 596 484 596 567 766 567 766 682 900 682 900 219 362 219 362 167 609 167 609 114 856 114 856 191 900 191 900 651 628 527 582 250 362 527 582 527 582 565 768 565 768 682 900 682 900 250 362 250 362 198 609 198 609 145 856 145 856 222 900 222 900 699 616 571 580 293 362 571 580 571 580 563 770 563 770 682 900 682 900 293 362 293 362 241 609 241 609 188 856 188 856 265 900 265 900 744 621 615 590 345 362 615 590 615 590 561 771 561 771 682 900 682 900 345 362 345 362 293 609 293 609 240 856 240 856 317 900 317 900 785 642 656 611 405 362 656 611 656 611 559 773 559 773 682 900 682 900 405 362 405 362 353 609 353 609 300 856 300 856 377 900 377 900 818 680 691 641 475 362 691 641 691 641 557 775 557 775 682 900 682 900 475 362 475 362 422 609 422 609 370 856 370 856 446 900 446 900",
 "Lateral raises" to "1 -1 -1 -1 -1 7 500 161 500 260 500 524 425 274 575 274 410 415 590 415 396 546 604 546 453 524 547 524 440 712 560 712 427 900 573 900 493 900 639 900 500 161 500 260 500 524 425 274 575 274 379 408 621 408 338 533 662 533 453 524 547 524 440 712 560 712 427 900 573 900 493 900 639 900 500 161 500 260 500 524 425 274 575 274 351 395 649 395 284 509 716 509 453 524 547 524 440 712 560 712 427 900 573 900 493 900 639 900 500 161 500 260 500 524 425 274 575 274 326 376 674 376 236 472 764 472 453 524 547 524 440 712 560 712 427 900 573 900 493 900 639 900 500 161 500 260 500 524 425 274 575 274 307 352 693 352 198 427 802 427 453 524 547 524 440 712 560 712 427 900 573 900 493 900 639 900 500 161 500 260 500 524 425 274 575 274 292 324 708 324 170 374 830 374 453 524 547 524 440 712 560 712 427 900 573 900 493 900 639 900 500 161 500 260 500 524 425 274 575 274 285 294 715 294 155 317 845 317 453 524 547 524 440 712 560 712 427 900 573 900 493 900 639 900",
 "Gentle stretching" to "1 -1 -1 -1 -1 7 500 241 500 329 500 565 433 342 567 342 420 467 580 467 407 584 593 584 458 565 542 565 449 732 551 732 440 900 560 900 499 900 618 900 500 241 500 329 500 565 433 342 567 342 363 447 637 447 297 544 703 544 458 565 542 565 449 732 551 732 440 900 560 900 499 900 618 900 500 241 500 329 500 565 433 342 567 342 322 402 678 402 218 456 782 456 458 565 542 565 449 732 551 732 440 900 560 900 499 900 618 900 500 241 500 329 500 565 433 342 567 342 307 344 693 344 189 342 811 342 458 565 542 565 449 732 551 732 440 900 560 900 499 900 618 900 500 241 500 329 500 565 433 342 567 342 320 285 680 285 218 228 782 228 458 565 542 565 449 732 551 732 440 900 560 900 499 900 618 900 500 241 500 329 500 565 433 342 567 342 359 240 641 240 296 140 704 140 458 565 542 565 449 732 551 732 440 900 560 900 499 900 618 900 500 241 500 329 500 565 433 342 567 342 415 217 585 217 407 100 593 100 458 565 542 565 449 732 551 732 440 900 560 900 499 900 618 900",
 "Biceps curls" to "0 -1 -1 -1 -1 7 447 161 447 260 447 524 447 260 447 260 454 401 439 401 461 533 433 533 447 524 447 524 447 712 463 711 447 900 480 899 513 900 546 899 447 161 447 260 447 524 447 260 447 260 462 400 447 401 523 517 496 524 447 524 447 524 447 712 463 711 447 900 480 899 513 900 546 899 447 161 447 260 447 524 447 260 447 260 470 399 455 401 574 480 550 492 447 524 447 524 447 712 463 711 447 900 480 899 513 900 546 899 447 161 447 260 447 524 447 260 447 260 477 398 463 400 606 429 587 443 447 524 447 524 447 712 463 711 447 900 480 899 513 900 546 899 447 161 447 260 447 524 447 260 447 260 485 396 471 399 614 371 602 386 447 524 447 524 447 712 463 711 447 900 480 899 513 900 546 899 447 161 447 260 447 524 447 260 447 260 492 394 478 398 600 317 592 331 447 524 447 524 447 712 463 711 447 900 480 899 513 900 546 899 447 161 447 260 447 524 447 260 447 260 500 391 486 396 566 277 561 288 447 524 447 524 447 712 463 711 447 900 480 899 513 900 546 899",
 "Hammer curls" to "0 -1 -1 -1 -1 7 447 161 447 260 447 524 447 260 447 260 500 391 454 401 566 277 461 533 447 524 447 524 447 712 463 711 447 900 480 899 513 900 546 899 447 161 447 260 447 524 447 260 447 260 492 394 462 400 600 317 523 517 447 524 447 524 447 712 463 711 447 900 480 899 513 900 546 899 447 161 447 260 447 524 447 260 447 260 485 396 470 399 614 371 574 480 447 524 447 524 447 712 463 711 447 900 480 899 513 900 546 899 447 161 447 260 447 524 447 260 447 260 477 398 477 398 606 429 606 429 447 524 447 524 447 712 463 711 447 900 480 899 513 900 546 899 447 161 447 260 447 524 447 260 447 260 470 399 485 396 574 480 614 371 447 524 447 524 447 712 463 711 447 900 480 899 513 900 546 899 447 161 447 260 447 524 447 260 447 260 462 400 492 394 523 517 600 317 447 524 447 524 447 712 463 711 447 900 480 899 513 900 546 899 447 161 447 260 447 524 447 260 447 260 454 401 500 391 461 533 566 277 447 524 447 524 447 712 463 711 447 900 480 899 513 900 546 899",
 "Calf raises" to "0 -1 -1 -1 -1 7 477 246 477 333 477 567 477 333 477 333 477 458 483 458 477 575 489 575 477 567 477 567 477 733 485 733 477 900 494 900 535 900 552 900 473 230 473 317 473 551 473 317 473 317 473 442 480 442 473 559 486 559 473 551 473 551 473 718 482 717 473 884 490 884 535 900 552 900 474 213 474 300 474 534 474 300 474 300 474 425 480 425 474 542 486 542 474 534 474 534 474 700 483 700 474 867 491 867 535 900 552 900 480 195 480 282 480 516 480 282 480 282 480 407 486 407 480 524 492 524 480 516 480 516 480 683 488 682 480 849 497 849 535 900 552 900 491 178 491 266 491 499 491 266 491 266 491 391 497 391 491 508 503 507 491 499 491 499 491 666 499 666 491 833 508 832 535 900 552 900 507 164 507 252 507 485 507 252 507 252 507 377 513 377 507 493 519 493 507 485 507 485 507 652 515 652 507 819 524 818 535 900 552 900 527 154 527 242 527 475 527 242 527 242 527 367 534 367 527 484 540 483 527 475 527 475 527 642 536 642 527 809 544 808 535 900 552 900",
 "Single-arm rows" to "0 452 727 286 173 7 705 330 569 325 210 388 569 325 569 325 569 520 582 520 569 702 595 701 210 388 210 388 264 643 308 629 228 900 308 889 319 900 399 889 705 330 569 325 210 388 569 325 569 325 502 508 582 520 494 690 595 701 210 388 210 388 264 643 308 629 228 900 308 889 319 900 399 889 705 330 569 325 210 388 569 325 569 325 443 474 582 520 428 656 595 701 210 388 210 388 264 643 308 629 228 900 308 889 319 900 399 889 705 330 569 325 210 388 569 325 569 325 400 423 582 520 376 603 595 701 210 388 210 388 264 643 308 629 228 900 308 889 319 900 399 889 705 330 569 325 210 388 569 325 569 325 377 359 582 520 345 538 595 701 210 388 210 388 264 643 308 629 228 900 308 889 319 900 399 889 705 330 569 325 210 388 569 325 569 325 377 291 582 520 337 469 595 701 210 388 210 388 264 643 308 629 228 900 308 889 319 900 399 889 705 330 569 325 210 388 569 325 569 325 400 228 582 520 353 403 595 701 210 388 210 388 264 643 308 629 228 900 308 889 319 900 399 889",
 "Bent-over rows" to "0 -1 -1 -1 -1 7 631 175 522 226 294 454 522 226 522 226 522 399 522 399 522 560 522 560 294 454 294 454 365 673 380 668 325 900 356 897 406 900 437 897 631 175 522 226 294 454 522 226 522 226 470 391 472 392 467 552 472 553 294 454 294 454 365 673 380 668 325 900 356 897 406 900 437 897 631 175 522 226 294 454 522 226 522 226 423 368 427 370 418 529 427 532 294 454 294 454 365 673 380 668 325 900 356 897 406 900 437 897 631 175 522 226 294 454 522 226 522 226 385 331 389 337 378 492 389 498 294 454 294 454 365 673 380 668 325 900 356 897 406 900 437 897 631 175 522 226 294 454 522 226 522 226 359 285 363 294 350 446 363 456 294 454 294 454 365 673 380 668 325 900 356 897 406 900 437 897 631 175 522 226 294 454 522 226 522 226 349 234 350 246 337 394 350 407 294 454 294 454 365 673 380 668 325 900 356 897 406 900 437 897 631 175 522 226 294 454 522 226 522 226 355 181 352 196 341 342 352 357 294 454 294 454 365 673 380 668 325 900 356 897 406 900 437 897",
 "Romanian deadlifts" to "0 -1 -1 -1 -1 7 335 161 335 260 335 524 335 260 335 260 335 401 350 400 335 533 363 532 335 524 335 524 345 712 355 711 345 900 364 899 411 900 430 899 416 172 392 268 330 524 392 268 392 268 392 409 407 409 392 541 420 540 330 524 330 524 348 712 358 710 345 900 365 899 411 900 431 899 492 203 446 291 325 525 446 291 446 291 446 432 460 432 446 564 473 563 325 525 325 525 351 712 362 710 345 900 365 898 411 900 431 898 558 253 493 328 320 527 493 328 493 328 493 469 507 468 493 601 519 600 320 527 320 527 355 712 366 710 345 900 366 898 411 900 432 898 611 319 531 376 315 529 531 376 531 376 531 517 544 517 531 649 556 648 315 529 315 529 358 712 369 709 345 900 366 897 411 900 432 897 648 397 556 434 311 531 556 434 556 434 556 575 569 574 556 707 580 706 311 531 311 531 361 712 373 709 345 900 367 897 411 900 432 897 665 483 567 497 306 534 567 497 567 497 567 638 580 638 567 770 591 769 306 534 306 534 364 713 377 708 345 900 367 896 411 900 433 896",
 "Bodyweight squats" to "0 -1 -1 -1 -1 7 385 161 385 260 385 524 385 260 385 260 409 399 419 397 432 529 451 525 385 524 385 524 385 712 395 712 385 900 404 899 451 900 470 899 391 169 386 267 355 529 386 267 386 267 441 397 450 393 494 518 509 511 355 529 355 529 398 712 408 710 385 900 405 898 451 900 470 898 400 191 388 289 327 546 388 289 388 289 473 402 479 397 551 508 564 498 327 546 327 546 412 714 422 709 385 900 404 896 451 900 470 896 412 227 395 324 304 572 395 324 395 324 503 415 507 409 604 500 613 489 304 572 304 572 425 716 434 709 385 900 403 894 451 900 469 894 429 276 406 372 288 607 406 372 406 372 532 435 535 429 650 494 655 483 288 607 288 607 439 720 446 710 385 900 401 893 451 900 467 893 452 335 424 429 279 650 424 429 424 429 561 462 562 456 689 492 692 481 279 650 279 650 452 724 456 712 385 900 399 892 451 900 464 892 482 402 448 495 279 697 448 495 448 495 589 495 589 490 721 495 721 485 279 697 279 697 464 729 466 716 385 900 396 891 451 900 461 891",
 "Reverse lunges" to "0 -1 -1 -1 -1 7 656 161 656 260 656 524 656 260 656 260 656 401 666 401 656 533 675 532 656 524 656 524 656 712 656 712 656 900 656 900 722 900 722 900 621 162 621 260 621 524 621 260 621 260 621 402 631 401 621 533 640 533 621 524 621 524 659 708 616 712 656 896 562 892 722 896 627 900 587 177 587 275 587 539 587 275 587 275 587 417 597 416 587 548 606 548 587 539 587 539 662 712 576 727 656 900 473 884 722 900 537 899 557 195 557 294 557 558 557 294 557 294 557 435 566 435 557 567 576 566 557 558 557 558 665 712 540 745 656 900 396 866 722 900 458 889 530 221 530 319 530 583 530 319 530 319 530 461 540 460 530 592 549 592 530 583 530 583 667 712 509 770 656 900 336 844 722 900 395 874 510 251 510 350 510 613 510 350 510 350 510 491 520 491 510 623 529 622 510 613 510 613 670 712 483 800 656 900 296 822 722 900 351 858 496 286 496 385 496 648 496 385 496 385 496 526 506 525 496 658 515 657 496 648 496 648 673 712 463 833 656 900 278 801 722 900 328 843",
 "Lying leg raises" to "0 -1 -1 -1 -1 7 157 870 248 870 491 870 248 870 248 870 376 847 376 847 498 843 498 843 491 870 491 870 665 871 665 871 839 873 839 873 900 873 900 873 157 870 248 870 491 870 248 870 248 870 376 847 376 847 498 843 498 843 491 870 491 870 660 826 660 826 828 782 828 782 889 782 889 782 157 870 248 870 491 870 248 870 248 870 376 847 376 847 498 843 498 843 491 870 491 870 642 783 642 783 794 697 794 697 854 697 854 697 157 870 248 870 491 870 248 870 248 870 376 847 376 847 498 843 498 843 491 870 491 870 615 747 615 747 738 625 738 625 799 625 799 625 157 870 248 870 491 870 248 870 248 870 376 847 376 847 498 843 498 843 491 870 491 870 579 719 579 719 666 569 666 569 727 569 727 569 157 870 248 870 491 870 248 870 248 870 376 847 376 847 498 843 498 843 491 870 491 870 537 702 537 702 582 534 582 534 643 534 643 534 157 870 248 870 491 870 248 870 248 870 376 847 376 847 498 843 498 843 491 870 491 870 491 696 491 696 491 522 491 522 552 522 552 522",
 "Leg raises" to "0 -1 -1 -1 -1 7 157 870 248 870 491 870 248 870 248 870 376 847 376 847 498 843 498 843 491 870 491 870 665 871 665 871 839 873 839 873 900 873 900 873 157 870 248 870 491 870 248 870 248 870 376 847 376 847 498 843 498 843 491 870 491 870 660 826 660 826 828 782 828 782 889 782 889 782 157 870 248 870 491 870 248 870 248 870 376 847 376 847 498 843 498 843 491 870 491 870 642 783 642 783 794 697 794 697 854 697 854 697 157 870 248 870 491 870 248 870 248 870 376 847 376 847 498 843 498 843 491 870 491 870 615 747 615 747 738 625 738 625 799 625 799 625 157 870 248 870 491 870 248 870 248 870 376 847 376 847 498 843 498 843 491 870 491 870 579 719 579 719 666 569 666 569 727 569 727 569 157 870 248 870 491 870 248 870 248 870 376 847 376 847 498 843 498 843 491 870 491 870 537 702 537 702 582 534 582 534 643 534 643 534 157 870 248 870 491 870 248 870 248 870 376 847 376 847 498 843 498 843 491 870 491 870 491 696 491 696 491 522 491 522 552 522 552 522",
 "Reverse snow angels" to "0 -1 -1 -1 -1 7 240 873 321 877 537 889 321 877 321 877 435 857 435 857 542 838 542 838 537 889 537 889 691 883 691 883 846 878 846 878 900 878 900 878 240 873 321 877 537 889 321 877 321 877 414 808 414 808 501 743 501 743 537 889 537 889 691 883 691 883 846 878 846 878 900 878 900 878 240 873 321 877 537 889 321 877 321 877 373 774 373 774 421 677 421 677 537 889 537 889 691 883 691 883 846 878 846 878 900 878 900 878 240 873 321 877 537 889 321 877 321 877 321 761 321 761 321 653 321 653 537 889 537 889 691 883 691 883 846 878 846 878 900 878 900 878 240 873 321 877 537 889 321 877 321 877 269 774 269 774 220 677 220 677 537 889 537 889 691 883 691 883 846 878 846 878 900 878 900 878 240 873 321 877 537 889 321 877 321 877 228 808 228 808 141 743 141 743 537 889 537 889 691 883 691 883 846 878 846 878 900 878 900 878 240 873 321 877 537 889 321 877 321 877 207 857 207 857 100 838 100 838 537 889 537 889 691 883 691 883 846 878 846 878 900 878 900 878",
 "Bicycle crunches" to "0 -1 -1 -1 -1 7 201 716 288 766 520 900 288 766 288 766 216 642 216 642 100 709 100 709 520 900 520 900 454 720 676 790 643 687 833 681 710 687 900 681 201 716 288 766 520 900 288 766 288 766 216 642 216 642 100 709 100 709 520 900 520 900 495 710 649 759 680 664 813 661 747 664 880 661 201 716 288 766 520 900 288 766 288 766 216 642 216 642 100 709 100 709 520 900 520 900 536 709 615 734 718 649 786 648 785 649 853 648 201 716 288 766 520 900 288 766 288 766 216 642 216 642 100 709 100 709 520 900 520 900 577 718 577 718 754 644 754 644 821 644 821 644 201 716 288 766 520 900 288 766 288 766 216 642 216 642 100 709 100 709 520 900 520 900 615 734 536 709 786 648 718 649 853 648 785 649 201 716 288 766 520 900 288 766 288 766 216 642 216 642 100 709 100 709 520 900 520 900 649 759 495 710 813 661 680 664 880 661 747 664 201 716 288 766 520 900 288 766 288 766 216 642 216 642 100 709 100 709 520 900 520 900 676 790 454 720 833 681 643 687 900 681 710 687",
 "Reverse crunches" to "0 -1 -1 -1 -1 7 173 861 290 861 602 861 290 861 290 861 455 832 455 832 611 826 611 826 602 861 602 861 602 638 602 638 822 599 822 599 900 599 900 599 173 861 290 865 602 876 290 865 290 865 455 836 455 836 611 831 611 831 602 876 602 876 586 653 586 653 801 596 801 596 879 596 879 596 173 861 290 869 601 891 290 869 290 869 455 840 455 840 611 835 611 835 601 891 601 891 569 670 569 670 779 594 779 594 857 594 857 594 173 855 290 867 600 900 290 867 290 867 455 838 455 838 611 833 611 833 600 900 600 900 552 682 552 682 754 588 754 588 832 588 832 588 174 840 290 857 599 900 290 857 290 857 455 827 455 827 611 822 611 822 599 900 599 900 535 686 535 686 728 575 728 575 806 575 806 575 174 825 290 846 597 900 290 846 290 846 455 817 455 817 611 811 611 811 597 900 597 900 518 691 518 691 701 563 701 563 779 563 779 563 175 811 290 835 595 900 290 835 290 835 455 806 455 806 611 801 611 801 595 900 595 900 501 698 501 698 672 554 672 554 750 554 750 554",
 "Plank" to "0 -1 -1 -1 -1 1 838 745 740 758 476 793 740 758 740 758 740 900 740 900 872 900 872 900 476 793 476 793 288 818 288 818 100 842 100 842 133 900 133 900",
 "Mountain climbers" to "0 -1 -1 -1 -1 7 835 601 731 611 452 635 731 611 731 611 731 760 731 760 731 900 731 900 452 635 452 635 640 703 276 729 605 900 100 823 675 900 135 883 834 628 731 611 455 565 731 611 731 611 731 760 731 760 731 900 731 900 455 565 455 565 603 699 327 718 539 888 167 837 608 900 212 891 830 645 731 611 467 519 731 611 731 611 731 760 731 760 731 900 731 900 467 519 467 519 554 699 405 709 462 876 265 851 528 900 318 896 828 650 731 611 472 505 731 611 731 611 731 760 731 760 731 900 731 900 472 505 472 505 486 704 486 704 369 865 369 865 429 900 429 900 830 645 731 611 467 519 731 611 731 611 731 760 731 760 731 900 731 900 467 519 467 519 405 709 554 699 265 851 462 876 318 896 528 900 834 628 731 611 455 565 731 611 731 611 731 760 731 760 731 900 731 900 455 565 455 565 327 718 603 699 167 837 539 888 212 891 608 900 835 601 731 611 452 635 731 611 731 611 731 760 731 760 731 900 731 900 452 635 452 635 276 729 640 703 100 823 605 900 135 883 675 900",
 "Brisk walk or easy jog" to "0 -1 -1 -1 -1 7 552 177 538 277 501 543 538 277 538 277 445 387 630 387 513 503 747 320 501 543 501 543 596 709 419 717 613 900 253 813 680 900 320 813 552 164 538 264 501 530 538 264 538 264 473 392 603 392 568 487 732 358 501 530 501 530 569 709 448 714 549 900 303 840 616 900 370 840 552 162 538 262 501 528 538 262 538 262 505 402 571 402 621 469 705 402 501 528 501 528 539 716 478 719 484 900 359 869 551 900 426 869 552 172 538 272 501 538 538 272 538 272 538 416 538 416 668 451 668 451 501 538 501 538 509 730 509 730 420 900 420 900 487 900 487 900 552 162 538 262 501 528 538 262 538 262 571 402 505 402 705 402 621 469 501 528 501 528 478 719 539 716 359 869 484 900 426 869 551 900 552 164 538 264 501 530 538 264 538 264 603 392 473 392 732 358 568 487 501 530 501 530 448 714 569 709 303 840 549 900 370 840 616 900 552 177 538 277 501 543 538 277 538 277 630 387 445 387 747 320 513 503 501 543 501 543 419 717 596 709 253 813 613 900 320 813 680 900",
 "Complete rest" to "0 -1 -1 -1 -1 1 157 870 248 870 491 870 248 870 248 870 376 847 376 847 498 843 498 843 491 870 491 870 665 870 665 863 839 870 839 857 900 870 900 857"
)
// pairs of joints to join with a line; third number 1 = far side of the body (drawn dimmer)
private val FIGURE_LINES=arrayOf(
 intArrayOf(1,2,0),intArrayOf(1,3,0),intArrayOf(3,5,0),intArrayOf(5,7,0),
 intArrayOf(1,4,1),intArrayOf(4,6,1),intArrayOf(6,8,1),
 intArrayOf(2,9,0),intArrayOf(9,11,0),intArrayOf(11,13,0),intArrayOf(13,15,0),
 intArrayOf(2,10,1),intArrayOf(10,12,1),intArrayOf(12,14,1),intArrayOf(14,16,1)
)
private fun poseFor(name:String):Pose{
 val cached=poseCache[name]
 if(cached!=null) return cached
 val raw=POSES[name] ?: POSES.getValue("Gentle stretching")
 val t=raw.trim().split(" ")
 val box=if(t[1]=="-1") null else floatArrayOf(t[1].toInt()/1000f,t[2].toInt()/1000f,t[3].toInt()/1000f,t[4].toInt()/1000f)
 val n=t[5].toInt()
 val frames=Array(n){ f -> FloatArray(34){ j -> t[6+f*34+j].toInt()/1000f } }
 val pose=Pose(t[0]=="1",box,frames)
 poseCache[name]=pose
 return pose
}

@Composable fun ExerciseArt(name:String,modifier:Modifier=Modifier){
 val pose=remember(name){ poseFor(name) }
 val anim=rememberInfiniteTransition()
 val tState=anim.animateFloat(0f,1f,infiniteRepeatable(tween(1300,easing=FastOutSlowInEasing),RepeatMode.Reverse))
 Canvas(modifier.clip(RoundedCornerShape(12.dp)).background(Color(0xFF27312D))){
  val t=tState.value
  val s=minOf(size.width,size.height)
  val ox=(size.width-s)/2f
  val oy=(size.height-s)/2f
  val n=pose.frames.size
  val fi=t*(n-1)
  val i0=minOf(fi.toInt(),n-1)
  val i1=minOf(i0+1,n-1)
  val f=fi-i0
  val a=pose.frames[i0]
  val b=pose.frames[i1]
  fun pt(i:Int):Offset=Offset(ox+(a[2*i]+(b[2*i]-a[2*i])*f)*s, oy+(a[2*i+1]+(b[2*i+1]-a[2*i+1])*f)*s)
  val floorColor=Color(0xFF3B4A44)
  drawLine(floorColor,Offset(ox+0.06f*s,oy+0.925f*s),Offset(ox+0.94f*s,oy+0.925f*s),strokeWidth=s*0.018f,cap=StrokeCap.Round)
  val bx=pose.box
  if(bx!=null) drawRect(floorColor,topLeft=Offset(ox+bx[0]*s,oy+bx[1]*s),size=Size(bx[2]*s,bx[3]*s))
  val nearColor=Color.White
  val farColor=if(pose.front) Color.White else Color(0xFF7E8A85)
  val sw=s*0.045f
  for(pass in 0..1){
   for(l in FIGURE_LINES){
    val isFar=l[2]==1
    if((pass==0)==isFar){
     drawLine(if(isFar) farColor else nearColor,pt(l[0]),pt(l[1]),strokeWidth=sw,cap=StrokeCap.Round)
    }
   }
  }
  drawCircle(Green,radius=s*0.032f,center=pt(7))
  drawCircle(Green,radius=s*0.032f,center=pt(8))
  drawCircle(Green,radius=s*0.065f,center=pt(0))
 }
}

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
