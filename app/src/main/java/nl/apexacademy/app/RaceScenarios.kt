package nl.apexacademy.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import kotlinx.coroutines.ensureActive

internal data class RaceFrame(val lap:Int,val order:List<Int>,val gaps:List<Double>,val tyres:List<String>,val flag:String,val en:String,val nl:String)
internal data class RaceScenario(val en:String,val nl:String,val frames:List<RaceFrame>)
private fun frame(lap:Int,order:List<Int>,gaps:List<Double>,tyres:List<String>,flag:String,en:String,nl:String)=RaceFrame(lap,order,gaps,tyres,flag,en,nl)
private val slick=listOf("S","S","S")
private val scenarios=listOf(
 RaceScenario("Rain at Spa","Regen op Spa",listOf(
 frame(18,listOf(0,1,2),listOf(0.0,1.8,4.2),listOf("S","S","W"),"GREEN","Light rain in sector two. Rossi has already fitted wets.","Lichte regen in sector twee. Rossi rijdt al op regenbanden."),
 frame(19,listOf(0,1,2),listOf(0.0,1.5,2.1),listOf("S","S","W"),"GREEN","Rain intensifies. Rossi closes on Weber.","De regen neemt toe. Rossi nadert Weber."),
 frame(20,listOf(0,2,1),listOf(0.0,0.8,3.4),listOf("S","S","W"),"GREEN","Rossi passes Weber on track.","Rossi haalt Weber in op de baan."),
 frame(21,listOf(2,1,0),listOf(0.0,8.0,21.0),listOf("W","S","W"),"GREEN","Morgan pits for wets. Rossi takes the lead.","Morgan stopt voor regenbanden. Rossi neemt de leiding."),
 frame(22,listOf(2,0,1),listOf(0.0,12.0,16.0),listOf("W","S","W"),"GREEN","Morgan passes Weber. The race remains open.","Morgan haalt Weber in. De race blijft open.")
 )),
 RaceScenario("Safety car restart","Herstart na safety car",listOf(
 frame(8,listOf(0,1,2),listOf(0.0,3.0,6.0),slick,"GREEN","Morgan leads comfortably.","Morgan leidt comfortabel."),
 frame(9,listOf(0,1,2),listOf(0.0,3.1,6.4),slick,"YELLOW","A stopped car triggers local yellow flags.","Een stilstaande auto veroorzaakt lokale gele vlaggen."),
 frame(10,listOf(0,1,2),listOf(0.0,0.7,1.4),slick,"SC","Safety car deployed. The field closes up.","Safety car ingezet. Het veld sluit aan."),
 frame(11,listOf(0,1,2),listOf(0.0,0.6,1.2),slick,"SC","Safety car will return to the pits this lap.","De safety car gaat deze ronde naar de pits."),
 frame(12,listOf(1,0,2),listOf(0.0,0.4,1.1),slick,"GREEN","Green flag. Weber passes Morgan after the restart.","Groene vlag. Weber haalt Morgan in na de herstart.")
 )),
 RaceScenario("Final lap duel","Duel in de laatste ronde",listOf(
 frame(23,listOf(0,1,2),listOf(0.0,0.9,5.0),slick,"GREEN","Two laps remain after this lap. Weber is closing.","Na deze ronde volgen nog twee ronden. Weber komt dichterbij."),
 frame(24,listOf(0,1,2),listOf(0.0,0.3,4.8),slick,"GREEN","Weber attacks but Morgan holds the lead.","Weber valt aan maar Morgan behoudt de leiding."),
 frame(25,listOf(1,0,2),listOf(0.0,0.2,4.5),slick,"GREEN","Weber takes the lead into the final sector.","Weber neemt de leiding in de laatste sector."),
 frame(25,listOf(1,0,2),listOf(0.0,0.1,4.6),slick,"FINISH","Weber crosses the line first. Classification is provisional.","Weber komt als eerste over de finish. De uitslag is voorlopig.")
 ))
)
@Composable
internal fun RaceScenarios(dutch:Boolean,initialMode:Int=0,onTelemetry:((org.json.JSONObject)->Unit)?=null) {
 fun tr(en:String,nl:String)=if(dutch) nl else en
 var mode by rememberSaveable { mutableStateOf(initialMode) }
 var lab by rememberSaveable { mutableStateOf(false) }
 if(lab){TextButton(onClick={lab=false}){Text(tr("Return to race","Terug naar race"))};SimulationLab(dutch);return}
 Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
 FilterChip(selected=mode==0,onClick={mode=0},label={Text(tr("Live Race","Live race"))})
 FilterChip(selected=mode==1,onClick={mode=1},label={Text(tr("Custom GP","Eigen GP"))})
 FilterChip(selected=mode==2,onClick={mode=2},label={Text(tr("Training","Training"))})
 }
 if(mode==1)TextButton(onClick={lab=true}){Text(tr("Engineering • Simulation Lab","Engineering • Simulatielab"))}
 var legacy by rememberSaveable { mutableStateOf(false) }
 if(mode==2) {
  TextButton(onClick={legacy=!legacy}){Text(if(legacy)tr("Physics training","Fysicatraining")else tr("Classic exercises","Klassieke oefeningen"))}
 }
 if(mode!=2 || !legacy){key(mode){PhysicsRace(dutch,mode,onTelemetry)};return}
 var choice by rememberSaveable { mutableStateOf(0) }
 var step by rememberSaveable { mutableStateOf(0) }
 var playing by remember { mutableStateOf(false) }
 val scenario=scenarios[choice]
 val current=scenario.frames[step]
 LaunchedEffect(choice,step,onTelemetry!=null){onTelemetry?.invoke(org.json.JSONObject().apply{put("scenario",scenario.en);put("step",step);put("lap",current.lap);put("flag",current.flag);put("en",current.en);put("nl",current.nl)})}
 val names=listOf("Morgan","Weber","Rossi")
 val accent=Color(0xFFFF4055)
 LaunchedEffect(playing,choice,step) {
  if(playing) { delay(12000); if(step<scenario.frames.lastIndex) step++ else playing=false }
 }
 Text(tr("Race Scenario Lab","Racescenariolab"),style=MaterialTheme.typography.headlineMedium)
 Text(tr("Fictional race feed • Offline training","Fictieve racefeed • Offline training"))
 scenarios.forEachIndexed { i,s ->
  FilterChip(selected=choice==i,onClick={playing=false;choice=i;step=0},label={Text(if(dutch)s.nl else s.en)})
 }
 Card(Modifier.fillMaxWidth()) {
  Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
   Text(if(dutch)scenario.nl else scenario.en,style=MaterialTheme.typography.titleLarge)
   Text(tr("Lap ","Ronde ")+current.lap+" / 25")
   Text(current.flag,color=when(current.flag){"GREEN"->Color(0xFF55D98B);"YELLOW","SC"->Color(0xFFFFC447);else->MaterialTheme.colorScheme.onSurface})
   LinearProgressIndicator(progress={(step+1f)/scenario.frames.size},modifier=Modifier.fillMaxWidth(),color=accent)
   Text(tr("Timing tower","Tijdwaarneming"),style=MaterialTheme.typography.titleMedium)
   Row(Modifier.fillMaxWidth()) {
    Text("POS",Modifier.weight(0.6f));Text(tr("Driver","Coureur"),Modifier.weight(1.5f));Text(tr("Tyre","Band"),Modifier.weight(0.7f));Text(tr("Gap","Gat"),Modifier.weight(1f))
   }
   current.order.forEachIndexed { pos,id ->
    HorizontalDivider()
    Row(Modifier.fillMaxWidth()) {
     Text("P"+(pos+1),Modifier.weight(0.6f));Text(names[id],Modifier.weight(1.5f));Text(current.tyres[id],Modifier.weight(0.7f));Text(if(pos==0) "P1" else "+%.1fs".format(current.gaps[pos]),Modifier.weight(1f))
    }
   }
   Text(tr("S = slick • W = wet","S = slick • W = regenband"))
   Text(tr("Race control / event feed","Wedstrijdleiding / gebeurtenissen"),style=MaterialTheme.typography.titleMedium)
   Text(if(dutch)current.nl else current.en)
   Text(tr("Your assignment: explain what changed, who is affected and why it matters. Separate facts from predictions.","Jouw opdracht: leg uit wat veranderde, wie betrokken is en waarom het belangrijk is. Scheid feiten van voorspellingen."))
   Row(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
    OutlinedButton(onClick={playing=false;step=0}) { Text(tr("Reset","Opnieuw")) }
    Button(onClick={playing=!playing},enabled=step<scenario.frames.lastIndex) { Text(if(playing)tr("Pause","Pauze") else tr("Play","Start")) }
    OutlinedButton(onClick={playing=false;step++},enabled=step<scenario.frames.lastIndex) { Text(tr("Next","Verder")) }
   }
   if(step==scenario.frames.lastIndex) Text(tr("Scenario complete. Summarise the race developments.","Scenario voltooid. Vat de raceontwikkelingen samen."))
  }
 }
}

private data class SimDriver(val name:String,val pace:Int,val consistency:Int,val wet:Int,val car:Int,val number:Int)
private val grid=listOf(
 SimDriver("Max Verstappen",98,97,99,94,3),SimDriver("Lando Norris",96,91,94,96,1),
 SimDriver("Oscar Piastri",95,94,91,96,81),SimDriver("Charles Leclerc",97,93,92,94,16),
 SimDriver("Lewis Hamilton",95,96,98,94,44),SimDriver("George Russell",95,93,94,93,63),
 SimDriver("Fernando Alonso",94,96,96,88,14),SimDriver("Carlos Sainz",93,94,91,87,55),
 SimDriver("Alex Albon",90,91,90,87,23),SimDriver("Pierre Gasly",90,90,91,86,10),
 SimDriver("Esteban Ocon",89,90,90,85,31),SimDriver("Nico Hülkenberg",90,92,88,84,27),
 SimDriver("Arvid Lindblad",86,85,87,85,41),SimDriver("Lance Stroll",86,85,91,88,18),
 SimDriver("Oliver Bearman",87,85,86,85,87),SimDriver("Kimi Antonelli",90,85,90,93,12),
 SimDriver("Isack Hadjar",88,86,88,85,6),SimDriver("Liam Lawson",87,85,88,85,30),
 SimDriver("Gabriel Bortoleto",86,86,85,84,5),SimDriver("Franco Colapinto",87,85,87,86,43),
 SimDriver("Sergio Perez",91,91,90,81,11),SimDriver("Valtteri Bottas",90,93,89,81,77)
)
private data class SimEntry(val id:Int,val time:Double,val tyre:String="M",val age:Int=0,val retired:Boolean=false,val damage:Double=0.0,val stops:Int=0)
private data class SimLap(val lap:Int,val entries:List<SimEntry>,val rain:Boolean,val sc:Int,val events:List<Pair<String,String>>)
private fun simulate(seed:Int,total:Int,storm:Boolean):List<SimLap> {
 val rng=kotlin.random.Random(seed)
 val start=grid.indices.sortedByDescending { grid[it].pace+grid[it].car+rng.nextInt(-12,13) }
 var entries=start.mapIndexed { pos,id -> SimEntry(id,pos*0.45) }
 var rain=false; var sc=0
 val frames=mutableListOf(SimLap(0,entries,false,0,listOf("Grid ready" to "Startopstelling gereed")))
 for(lap in 1..total) {
  val events=mutableListOf<Pair<String,String>>()
  fun event(en:String,nl:String){events.add(en to nl)}
  if((storm && lap==4)||(!rain && rng.nextDouble()<0.035)){rain=true;event("Rain begins","Regen begint")}
  else if(rain && rng.nextDouble()<0.12){rain=false;event("Rain stops; track drying","Regen stopt; baan droogt")}
  if(sc>0){sc--;if(sc==0)event("Green flag: restart","Groene vlag: herstart")}
  val old=entries.filter{!it.retired}.map{it.id}
  val neutral=sc>0
  entries=entries.map { e ->
   if(e.retired) e else {
    val d=grid[e.id]
    if(!neutral && rng.nextDouble()<0.0025) {
     event(d.name+" retires with a mechanical issue",d.name+" valt uit met een technisch probleem");sc=2;e.copy(retired=true)
    } else {
     var tyre=e.tyre;var age=e.age+1;var stops=e.stops;var loss=0.0;var damage=e.damage
     if((rain && tyre!="I" && rng.nextDouble()<0.75)||(!rain && tyre=="I" && rng.nextDouble()<0.65)||(!rain && age>9 && lap<total-2 && rng.nextDouble()<0.35)) {
      tyre=if(rain)"I" else if(tyre=="M")"H" else "M";age=0;stops++;loss=if(neutral)12.0 else 21.0
      if(rng.nextDouble()<0.06){loss+=4;event(d.name+" has a slow pit stop",d.name+" heeft een trage pitstop")}
      else event(d.name+" pits for "+tyre,d.name+" stopt voor "+tyre)
     }
     if(!neutral && rng.nextDouble()<(100-d.consistency)*0.0015){loss+=rng.nextDouble(1.0,5.0);event(d.name+" makes a mistake",d.name+" maakt een fout")}
     if(!neutral && rng.nextDouble()<0.003){damage+=0.7;loss+=5;sc=2;event(d.name+" has contact; safety car called",d.name+" heeft contact; safety car ingezet")}
     val pace=90.0-(d.pace-85)*0.08-(d.car-85)*0.07+age*0.075+damage+rng.nextDouble(-0.45,0.45)+(if(rain && tyre!="I") 5.0 else if(!rain && tyre=="I") 3.0 else 0.0)+(if(rain)(100-d.wet)*0.035 else 0.0)
     e.copy(time=e.time+(if(neutral)120.0 else pace)+loss,tyre=tyre,age=age,stops=stops,damage=damage)
    }
   }
  }.sortedWith(compareBy<SimEntry>{it.retired}.thenBy{it.time})
  if(sc>0) {
   val leader=entries.firstOrNull{!it.retired}?.time ?: 0.0
   entries=entries.mapIndexed { i,e -> if(e.retired)e else e.copy(time=leader+i*0.65) }
   if(!neutral)event("Safety car deployed","Safety car ingezet")
  } else {
   val now=entries.filter{!it.retired}
   now.take(5).forEachIndexed { pos,e -> if(old.indexOf(e.id)>pos)event(grid[e.id].name+" moves up to P"+(pos+1),grid[e.id].name+" stijgt naar P"+(pos+1)) }
  }
  if(events.isEmpty())event("Race continues; watch the gaps","Race gaat verder; let op de gaten")
  if(lap==total)event("Chequered flag","Geblokte vlag")
  frames.add(SimLap(lap,entries,rain,sc,events))
 }
 return frames
}
@Composable
private fun DynamicRace(dutch:Boolean) {
 fun tr(en:String,nl:String)=if(dutch)nl else en
 var seed by rememberSaveable { mutableStateOf(42) }
 var total by rememberSaveable { mutableStateOf(12) }
 var storm by rememberSaveable { mutableStateOf(true) }
 var index by rememberSaveable { mutableStateOf(0) }
 var running by remember { mutableStateOf(false) }
 var fast by rememberSaveable { mutableStateOf(false) }
 var phase by rememberSaveable { mutableStateOf(0f) }
 var profiles by rememberSaveable { mutableStateOf(false) }
 var setup by rememberSaveable { mutableStateOf(false) }
 var feedExpanded by rememberSaveable { mutableStateOf(false) }
 val frames=remember(seed,total,storm){simulate(seed,total,storm)}
 val current=frames[index.coerceIn(0,total)]
 LaunchedEffect(running,index,fast,seed,total,storm){
 if(running && index<total){
  var last=SystemClock.elapsedRealtime()
  while(phase<1f){
   delay(33)
   val now=SystemClock.elapsedRealtime()
   phase=(phase+(now-last).toFloat()/(if(fast)2000f else 60000f)).coerceAtMost(1f)
   last=now
  }
  phase=0f;index++;if(index>=total)running=false
 }
}
 val panel=Color(0xFF151922)
 val accent=Color(0xFFFF4055)
 val muted=Color(0xFFABB5C4)
 val progress by animateFloatAsState((index+phase)/total,label="raceProgress")
 val previous=frames[(index-1).coerceAtLeast(0)].entries
 val leader=current.entries.firstOrNull{!it.retired}?.time ?: 0.0
 Card(Modifier.fillMaxWidth(),colors=CardDefaults.cardColors(containerColor=panel,contentColor=Color.White)) {
  Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
   Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
    Text("APEX LIVE",color=accent,fontWeight=FontWeight.Black,fontSize=22.sp,modifier=Modifier.weight(1f))
    Text(tr("SIMULATION","SIMULATIE"),color=muted,fontSize=11.sp)
   }
   Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
    Text(tr("LAP","RONDE")+" "+current.lap+" / "+total,fontWeight=FontWeight.Bold,fontSize=24.sp,modifier=Modifier.weight(1f))
    Text(if(current.rain)tr("WET","NAT")else tr("DRY","DROOG"),color=if(current.rain)Color(0xFF65B9FF)else muted)
   }
   val flag=if(index==total)tr("FINISH","FINISH")else if(index==0)tr("GRID","STARTGRID")else if(current.sc>0)"SAFETY CAR" else "GREEN FLAG"
   val flagColor=if(current.sc>0 && index<total)Color(0xFFFFC447)else if(index==total||index==0)Color.White else Color(0xFF55D98B)
   Text(flag,color=flagColor,fontWeight=FontWeight.Bold)
   LinearProgressIndicator(progress={progress},modifier=Modifier.fillMaxWidth().height(4.dp),color=accent,trackColor=Color(0xFF343B49))
   Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp),verticalAlignment=Alignment.CenterVertically){
    Button(onClick={running=!running},enabled=index<total,colors=ButtonDefaults.buttonColors(containerColor=accent,contentColor=Color.White),modifier=Modifier.weight(1f),contentPadding=PaddingValues(6.dp)){Text(if(running)tr("Pause","Pauze")else tr("Play","Start"))}
    OutlinedButton(onClick={running=false;phase=0f;index++},enabled=index<total,modifier=Modifier.weight(1f),contentPadding=PaddingValues(6.dp)){Text(tr("Next lap","Volgende"))}
    TextButton(onClick={setup=!setup},contentPadding=PaddingValues(4.dp)){Text(tr("Setup","Instellen"),color=Color.White)}
   }
  }
 }
 if(setup) {
  Card(Modifier.fillMaxWidth()){Column(Modifier.padding(10.dp)){
   Text("Seed: "+seed)
   Text(tr("Fictional 2025-inspired roster; estimated ratings.","Fictieve op 2025 geïnspireerde grid; geschatte ratings."))
   Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){
    OutlinedButton(onClick={running=false;phase=0f;index=0}){Text(tr("Replay","Herhaal"))}
    Button(onClick={running=false;phase=0f;index=0;seed=kotlin.random.Random.nextInt(1,Int.MAX_VALUE)}){Text(tr("New race","Nieuwe race"))}
   }
   Row(horizontalArrangement=Arrangement.spacedBy(4.dp)){
    FilterChip(selected=total==12,onClick={running=false;phase=0f;index=0;total=12},label={Text("12 laps")})
    FilterChip(selected=total==25,onClick={running=false;phase=0f;index=0;total=25},label={Text("25 laps")})
    FilterChip(selected=storm,onClick={running=false;phase=0f;index=0;storm=!storm},label={Text(tr("Rain test","Regentest"))})
   }
   FilterChip(selected=fast,onClick={fast=!fast},label={Text(if(fast)"2s/lap" else "60s/lap")})
   TextButton(onClick={profiles=!profiles}){Text(tr("Driver simulation ratings","Simulatieratings coureurs"))}
   if(profiles)grid.forEach{d->Text(d.name+" • Pace "+d.pace+" • Consistency "+d.consistency+" • Wet "+d.wet+" • Car "+d.car)}
  }}
 }
 Card(Modifier.fillMaxWidth(),colors=CardDefaults.cardColors(containerColor=panel,contentColor=Color.White)){
  Column(Modifier.padding(10.dp)){
   Text(tr("LIVE CIRCUIT • Training layout","LIVE CIRCUIT • Trainingsbaan"),color=muted,fontSize=12.sp,fontWeight=FontWeight.Bold)
   LiveCircuit(current,frames[(index+1).coerceAtMost(total)],phase)
   Text(tr("Illustrative positions • not GPS telemetry","Illustratieve posities • geen GPS-telemetrie"),color=muted,fontSize=10.sp)
   Text(tr("Sector ","Sector ")+(if(index==total)3 else (phase*3).toInt().coerceIn(0,2)+1),fontWeight=FontWeight.Bold)
  }
 }
 BoxWithConstraints(Modifier.fillMaxWidth()) {
  val wide=maxWidth>=650.dp
  val tower:@Composable ()->Unit={
   Card(Modifier.fillMaxWidth(),colors=CardDefaults.cardColors(containerColor=panel,contentColor=Color.White)){
    Column(Modifier.padding(8.dp)){
     Text(tr("TIMING TOWER","TIJDWAARNEMING"),color=muted,fontSize=12.sp,fontWeight=FontWeight.Bold)
     Row(Modifier.fillMaxWidth().padding(vertical=6.dp)){
      Text("POS",Modifier.weight(0.65f),fontSize=10.sp,color=muted)
      Text(tr("DRIVER","COUREUR"),Modifier.weight(1.7f),fontSize=10.sp,color=muted)
      Text("GAP",Modifier.weight(0.9f),fontSize=10.sp,color=muted)
      Text(tr("TYRE","BAND"),Modifier.weight(0.65f),fontSize=10.sp,color=muted)
     }
     current.entries.forEachIndexed { pos,e ->
      key(e.id){
       val delta=previous.indexOfFirst{it.id==e.id}-pos
       val tyreColor=when(e.tyre){"M"->Color(0xFFFFD54F);"H"->Color.White;"I"->Color(0xFF55D98B);else->Color(0xFFFF4055)}
       Row(Modifier.fillMaxWidth().background(if(pos%2==0)Color(0xFF202630)else panel).padding(vertical=5.dp,horizontal=3.dp),verticalAlignment=Alignment.CenterVertically){
        Text(if(e.retired)"OUT" else (pos+1).toString(),Modifier.weight(0.38f),fontSize=12.sp,fontWeight=FontWeight.Bold)
        Text(if(e.retired||delta==0)"·" else if(delta>0)"▲" else "▼",Modifier.weight(0.27f),fontSize=10.sp,color=if(delta>0)Color(0xFF55D98B)else if(delta<0)accent else muted)
        Text(grid[e.id].name.substringAfterLast(" "),Modifier.weight(1.7f),fontSize=13.sp,maxLines=1,fontWeight=if(pos==0)FontWeight.Bold else FontWeight.Normal)
        Text(if(e.retired)"DNF" else if(pos==0)"LEAD" else "+%.1f".format(e.time-leader),Modifier.weight(0.9f),fontSize=12.sp)
        Row(Modifier.weight(0.65f),verticalAlignment=Alignment.CenterVertically){
         Box(Modifier.size(20.dp).background(tyreColor,RoundedCornerShape(50)),contentAlignment=Alignment.Center){Text(e.tyre,color=Color.Black,fontSize=11.sp,fontWeight=FontWeight.Bold)}
         Text(" "+e.age,fontSize=10.sp,color=muted)
        }
       }
      }
     }
    }
   }
  }
  val feed:@Composable ()->Unit={
   Card(Modifier.fillMaxWidth(),colors=CardDefaults.cardColors(containerColor=panel,contentColor=Color.White)){
    Column(Modifier.padding(10.dp),verticalArrangement=Arrangement.spacedBy(5.dp)){
     Text(tr("RACE CONTROL / LIVE FEED","WEDSTRIJDLEIDING / LIVEFEED"),color=accent,fontWeight=FontWeight.Bold,fontSize=12.sp)
     val shown=current.events.take(if(index==total)current.events.size else (1+(phase*current.events.size).toInt()).coerceAtMost(current.events.size))
     shown.takeLast(3).forEach{Text(if(dutch)it.second else it.first,fontSize=13.sp)}
     if(current.events.size>3)Text(tr("Events this lap: ","Gebeurtenissen deze ronde: ")+shown.size+" / "+current.events.size,color=muted,fontSize=11.sp)
     val history=frames.take(index).asReversed().flatMap{lap->lap.events.map{lap.lap to it}}.filter{it.second.first!="Race continues; watch the gaps"}
     history.take(if(feedExpanded)30 else 3).forEach{(lap,event)->Text("L"+lap+"  "+if(dutch)event.second else event.first,color=muted,fontSize=11.sp)}
     if(history.size>3)TextButton(onClick={feedExpanded=!feedExpanded}){Text(if(feedExpanded)tr("Less","Minder")else tr("Event history","Gebeurtenissen"))}
     HorizontalDivider(color=Color(0xFF343B49))
     Text(tr("COMMENTARY CUE","COMMENTAARTIP"),color=muted,fontSize=11.sp)
     Text(tr("Describe the key change and its consequences.","Beschrijf de belangrijkste verandering en gevolgen."),fontSize=13.sp)
    }
   }
  }
  if(wide)Row(horizontalArrangement=Arrangement.spacedBy(10.dp)){Column(Modifier.weight(1f)){tower()};Column(Modifier.weight(1f)){feed()}}
  else Column(verticalArrangement=Arrangement.spacedBy(8.dp)){feed();tower()}
 }
}

@Composable
private fun LiveCircuit(current:SimLap,next:SimLap,phase:Float){
 val palette=listOf(Color(0xFF488AFF),Color(0xFFFF922E),Color(0xFFFF922E),Color(0xFFFF4055),Color(0xFFFF4055),Color(0xFF56DCCB),Color(0xFF56C68C),Color(0xFF80BFFF))
 Canvas(Modifier.fillMaxWidth().height(220.dp)){
  val w=size.width;val h=size.height
  val track=Path().apply{
   moveTo(w*.18f,h*.77f)
   lineTo(w*.70f,h*.77f)
   cubicTo(w*.92f,h*.77f,w*.96f,h*.55f,w*.82f,h*.46f)
   lineTo(w*.63f,h*.35f)
   cubicTo(w*.55f,h*.28f,w*.73f,h*.12f,w*.56f,h*.12f)
   lineTo(w*.26f,h*.12f)
   cubicTo(w*.08f,h*.12f,w*.08f,h*.30f,w*.23f,h*.38f)
   lineTo(w*.39f,h*.48f)
   cubicTo(w*.48f,h*.58f,w*.32f,h*.63f,w*.18f,h*.60f)
   cubicTo(w*.04f,h*.57f,w*.04f,h*.77f,w*.18f,h*.77f)
   close()
  }
  drawPath(track,Color(0xFF080B10),style=Stroke(16.dp.toPx(),cap=StrokeCap.Round,join=StrokeJoin.Round))
  drawPath(track,Color(0xFF657181),style=Stroke(9.dp.toPx(),cap=StrokeCap.Round,join=StrokeJoin.Round))
  val measure=PathMeasure();measure.setPath(track,true)
  val lead=current.entries.firstOrNull{!it.retired}?.time?:0.0
  val nextLead=next.entries.firstOrNull{!it.retired}?.time?:lead
  current.entries.filter{!it.retired}.asReversed().forEach{e->
   val target=next.entries.firstOrNull{it.id==e.id}?:e
   val gap=e.time-lead
   val endGap=if(target.retired)gap else target.time-nextLead
   val fraction=phase-((gap+(endGap-gap)*phase)/90.0).toFloat()
   val distance=((fraction%1f+1f)%1f)*measure.length
   val pos=measure.getPosition(distance)
   drawCircle(Color(0xFF080B10),6.dp.toPx(),pos)
   drawCircle(palette[e.id%palette.size],4.dp.toPx(),pos)
  }
  val start=measure.getPosition(0f)
  drawLine(Color.White,start-Offset(0f,9.dp.toPx()),start+Offset(0f,9.dp.toPx()),2.dp.toPx())
 }
}

private enum class RaceTyre(val grip:Double,val wearRate:Double,val label:String){
 SOFT(1.06,0.00065,"S"),MEDIUM(1.0,0.00040,"M"),HARD(.96,0.00024,"H"),INTERMEDIATE(.91,.00038,"I"),WET(.84,.00032,"W");
 fun surface(w:Double):Double=when(this){
  SOFT,MEDIUM,HARD->grip*(1-.78*w)
  INTERMEDIATE->grip*(1-.65*kotlin.math.abs(w-.43))
  WET->grip*(1-.65*kotlin.math.abs(w-.85))
 }
 fun degradation(w:Double)=wearRate*(if(this==INTERMEDIATE || this==WET)1+3*(1-w) else 1.0)
}
private fun lapTime(seconds:Double):String{
 if(!seconds.isFinite() || seconds<=0)return "—"
 val ms=(seconds*1000).toLong()
 return "%d:%02d.%03d".format(java.util.Locale.US,ms/60000,(ms/1000)%60,ms%1000)
}
private fun pitTeam(id:Int):Int=when(grid[id].number){1,81->0;3,6->1;16,44->2;63,12->3;14,18->4;55,23->5;10,43->6;31,87->7;27,5->8;30,41->9;else->10}
private fun pitGarage(id:Int)=.25+pitTeam(id)*.05
private data class Agent(val id:Int,val distance:Double,val speed:Double,val lane:Double,val target:Double,val action:String,val wear:Double=0.0,val tyre:RaceTyre=RaceTyre.MEDIUM,val stops:Int=0,val pitRemaining:Double=0.0,val pitLap:Int=-1,val damage:Double=0.0,val recovery:Double=0.0,val retired:Boolean=false,val overload:Double=0.0,val finishRank:Int=0,val pitDuration:Double=0.0,val pitProgress:Double=0.0,val pitService:Double=0.0,val pitServiceTotal:Double=0.0)
/* Circuit data: https://github.com/bacinger/f1-circuits
Copyright (c) 2019-2025 Tomislav Bacinger

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.

*/
private data class CircuitSpec(val name:String,val length:Double,val points:FloatArray)
private val circuits=listOf(
 CircuitSpec("Monza",5793.0,floatArrayOf(0.018861f,0.635138f,0.035678f,0.437404f,0.043315f,0.354506f,0.044140f,0.351123f,0.046507f,0.349175f,0.049447f,0.348713f,0.053068f,0.349175f,0.056475f,0.349431f,0.059630f,0.349175f,0.061782f,0.347483f,0.063467f,0.345073f,0.063897f,0.342920f,0.063897f,0.340511f,0.051993f,0.295294f,0.050307f,0.282990f,0.049662f,0.271865f,0.050523f,0.259766f,0.054969f,0.200810f,0.056690f,0.191172f,0.058805f,0.182200f,0.061997f,0.172562f,0.066228f,0.162155f,0.071104f,0.152005f,0.078312f,0.140623f,0.085734f,0.131242f,0.095738f,0.120578f,0.106567f,0.111145f,0.118651f,0.102481f,0.131595f,0.094996f,0.146225f,0.087717f,0.160890f,0.082641f,0.177026f,0.078079f,0.195277f,0.074900f,0.213959f,0.073208f,0.286748f,0.066954f,0.375889f,0.061622f,0.381196f,0.061161f,0.383957f,0.059674f,0.386287f,0.057264f,0.389228f,0.046857f,0.390519f,0.043986f,0.392634f,0.042038f,0.396256f,0.040859f,0.408340f,0.038655f,0.421499f,0.035784f,0.440181f,0.029734f,0.523584f,0.001692f,0.530791f,0.000000f,0.537604f,0.000000f,0.544166f,0.001230f,0.548827f,0.003127f,0.553309f,0.005793f,0.557541f,0.008715f,0.562847f,0.014508f,0.565823f,0.019071f,0.567939f,0.024659f,0.569015f,0.030914f,0.572600f,0.070542f,0.579413f,0.138214f,0.579198f,0.144263f,0.578122f,0.148160f,0.576437f,0.151543f,0.573676f,0.153953f,0.568584f,0.157336f,0.514046f,0.186814f,0.469691f,0.211678f,0.442081f,0.226905f,0.428706f,0.234646f,0.413646f,0.245258f,0.402818f,0.253512f,0.393495f,0.261714f,0.345088f,0.303291f,0.310737f,0.334461f,0.238126f,0.398236f,0.194417f,0.436686f,0.188464f,0.442736f,0.186134f,0.446581f,0.185703f,0.450426f,0.185703f,0.455039f,0.187209f,0.465190f,0.187640f,0.470727f,0.187640f,0.478724f,0.186994f,0.483082f,0.185273f,0.488619f,0.182727f,0.495130f,0.178496f,0.501692f,0.172759f,0.508459f,0.166197f,0.513996f,0.160890f,0.518097f,0.158129f,0.521276f,0.156014f,0.525582f,0.154078f,0.533579f,0.149631f,0.570081f,0.144970f,0.608992f,0.108898f,0.957910f,0.107392f,0.970471f,0.105922f,0.976315f,0.102945f,0.982313f,0.098894f,0.987183f,0.094232f,0.991541f,0.087670f,0.995847f,0.080463f,0.998513f,0.072180f,1.000000f,0.065152f,0.999487f,0.058590f,0.998052f,0.050953f,0.995130f,0.043530f,0.991746f,0.038008f,0.987901f,0.031411f,0.982826f,0.023988f,0.974828f,0.018897f,0.967600f,0.014450f,0.959859f,0.010614f,0.950682f,0.007028f,0.940531f,0.004267f,0.930124f,0.002976f,0.921204f,0.001506f,0.907669f,0.001291f,0.894135f,0.001076f,0.881319f,0.000430f,0.855942f,0.000000f,0.833692f,0.000430f,0.809546f,0.003191f,0.777914f,0.013590f,0.677843f,0.018861f,0.635138f)),
 CircuitSpec("Spa-Francorchamps",7004.0,floatArrayOf(0.186112f,0.106047f,0.131117f,0.009925f,0.130533f,0.005610f,0.132972f,0.001780f,0.138056f,0.000000f,0.143724f,0.001564f,0.161826f,0.010680f,0.205761f,0.031771f,0.226887f,0.044770f,0.248871f,0.061060f,0.268589f,0.077566f,0.284218f,0.094611f,0.368206f,0.194779f,0.374114f,0.200388f,0.384248f,0.206699f,0.402350f,0.218404f,0.410285f,0.226280f,0.416984f,0.236960f,0.421278f,0.246669f,0.424129f,0.257565f,0.426568f,0.277685f,0.427976f,0.284805f,0.430415f,0.291386f,0.435087f,0.300016f,0.476582f,0.366417f,0.502998f,0.408598f,0.510315f,0.424349f,0.514987f,0.436054f,0.520483f,0.454879f,0.553631f,0.570581f,0.604470f,0.746265f,0.616253f,0.788500f,0.616871f,0.795350f,0.615634f,0.802956f,0.611581f,0.809051f,0.605673f,0.814176f,0.598150f,0.818221f,0.593684f,0.822536f,0.590627f,0.827607f,0.588188f,0.835266f,0.588600f,0.842872f,0.598768f,0.888397f,0.598562f,0.896273f,0.596947f,0.903393f,0.591451f,0.911268f,0.584925f,0.916608f,0.469060f,0.996710f,0.461743f,0.999784f,0.454426f,1.000000f,0.446697f,0.997735f,0.440377f,0.993150f,0.435911f,0.986569f,0.434091f,0.979934f,0.433678f,0.972814f,0.435911f,0.966179f,0.439965f,0.959329f,0.445873f,0.954528f,0.496506f,0.923243f,0.502002f,0.917633f,0.505025f,0.912023f,0.506261f,0.905443f,0.505643f,0.897298f,0.484689f,0.835752f,0.478197f,0.810615f,0.463357f,0.733049f,0.456041f,0.688548f,0.454426f,0.680943f,0.450751f,0.672798f,0.445873f,0.666163f,0.438556f,0.659043f,0.430415f,0.653703f,0.421484f,0.650143f,0.412106f,0.648633f,0.381809f,0.646583f,0.370232f,0.647877f,0.359652f,0.650898f,0.348901f,0.655483f,0.340141f,0.661363f,0.329973f,0.670748f,0.323481f,0.680134f,0.316370f,0.693619f,0.287688f,0.765360f,0.262062f,0.829171f,0.256566f,0.839096f,0.250074f,0.845946f,0.241142f,0.851017f,0.232177f,0.853552f,0.223864f,0.853822f,0.215517f,0.852042f,0.208406f,0.848751f,0.196589f,0.841092f,0.188860f,0.837801f,0.179517f,0.836291f,0.170174f,0.837316f,0.161620f,0.840067f,0.154304f,0.845191f,0.149632f,0.851017f,0.143930f,0.858892f,0.096972f,0.932629f,0.092300f,0.936944f,0.086598f,0.940018f,0.079694f,0.941529f,0.071965f,0.941043f,0.065266f,0.937969f,0.033526f,0.914828f,0.014840f,0.901127f,0.010168f,0.895032f,0.005290f,0.887642f,0.002439f,0.880522f,0.000412f,0.872107f,0.000000f,0.863477f,0.001408f,0.853067f,0.004672f,0.844166f,0.008931f,0.832731f,0.015252f,0.815416f,0.026210f,0.795836f,0.038232f,0.778791f,0.056507f,0.758239f,0.087010f,0.728464f,0.104907f,0.714494f,0.120159f,0.705594f,0.198650f,0.664653f,0.210021f,0.657533f,0.220807f,0.649118f,0.230768f,0.639732f,0.239287f,0.629538f,0.247222f,0.618858f,0.257802f,0.599331f,0.266356f,0.580506f,0.285867f,0.537030f,0.289302f,0.527590f,0.291363f,0.517450f,0.291741f,0.504720f,0.289714f,0.493284f,0.278138f,0.463509f,0.265531f,0.430714f,0.250280f,0.389773f,0.246398f,0.374562f,0.242757f,0.356492f,0.240524f,0.339716f,0.239081f,0.325476f,0.234616f,0.259615f,0.235440f,0.255300f,0.238085f,0.252225f,0.242138f,0.251200f,0.249043f,0.252225f,0.256188f,0.252225f,0.261066f,0.251200f,0.264295f,0.247640f,0.265119f,0.243595f,0.263092f,0.238254f,0.238085f,0.197314f,0.186112f,0.106047f)),
 CircuitSpec("Silverstone",5891.0,floatArrayOf(0.356122f,0.009466f,0.464868f,0.000000f,0.484194f,0.001167f,0.499058f,0.006095f,0.508741f,0.012514f,0.520297f,0.025935f,0.527589f,0.041237f,0.533486f,0.060494f,0.541775f,0.093173f,0.550262f,0.125267f,0.555204f,0.160734f,0.557316f,0.183038f,0.560145f,0.237113f,0.561340f,0.283278f,0.563213f,0.301303f,0.570067f,0.318161f,0.583018f,0.341697f,0.588477f,0.355119f,0.588238f,0.365234f,0.585847f,0.377099f,0.567477f,0.425728f,0.566281f,0.445309f,0.569111f,0.459314f,0.575725f,0.471244f,0.593896f,0.496596f,0.598120f,0.508267f,0.598598f,0.522013f,0.595530f,0.534526f,0.584452f,0.548272f,0.570306f,0.558387f,0.550940f,0.569669f,0.535877f,0.578552f,0.525238f,0.588926f,0.513004f,0.609415f,0.488936f,0.654607f,0.356601f,0.898204f,0.313206f,0.965765f,0.300933f,0.982299f,0.291051f,0.991117f,0.279495f,0.996953f,0.267460f,1.000000f,0.256383f,0.999092f,0.244109f,0.996304f,0.233749f,0.991766f,0.224544f,0.984439f,0.216734f,0.972768f,0.214383f,0.968229f,0.202588f,0.942553f,0.189398f,0.919601f,0.175252f,0.900668f,0.165569f,0.889062f,0.154730f,0.877132f,0.135603f,0.857550f,0.092926f,0.806523f,0.088662f,0.803800f,0.082765f,0.803151f,0.076907f,0.805939f,0.058975f,0.822149f,0.052839f,0.824288f,0.046702f,0.823640f,0.041522f,0.821500f,0.034190f,0.814498f,0.026419f,0.806523f,0.016736f,0.793685f,0.009683f,0.779939f,0.004702f,0.765869f,0.000478f,0.749984f,0.000000f,0.743565f,0.001195f,0.737146f,0.004702f,0.731051f,0.013190f,0.717565f,0.143413f,0.547689f,0.172662f,0.510082f,0.178759f,0.503015f,0.189398f,0.496012f,0.202110f,0.492965f,0.212510f,0.492641f,0.226895f,0.493873f,0.266982f,0.499968f,0.280212f,0.501524f,0.293880f,0.502107f,0.309460f,0.499968f,0.323606f,0.496337f,0.336318f,0.489269f,0.419361f,0.423264f,0.424781f,0.419633f,0.431396f,0.416261f,0.438210f,0.415613f,0.443390f,0.417493f,0.448132f,0.421773f,0.450961f,0.426636f,0.465107f,0.476172f,0.469371f,0.483174f,0.475228f,0.487454f,0.482082f,0.487778f,0.489653f,0.484406f,0.494356f,0.478312f,0.497424f,0.471893f,0.503321f,0.455683f,0.508023f,0.441937f,0.511570f,0.428451f,0.513443f,0.415354f,0.514638f,0.401543f,0.513682f,0.387214f,0.510853f,0.380795f,0.503560f,0.372560f,0.234426f,0.126824f,0.227134f,0.122220f,0.216973f,0.117033f,0.204500f,0.115218f,0.191510f,0.116709f,0.178320f,0.123128f,0.173578f,0.128963f,0.170271f,0.137522f,0.164852f,0.182131f,0.161783f,0.191273f,0.155208f,0.198664f,0.145286f,0.203527f,0.134447f,0.205083f,0.122413f,0.201971f,0.113926f,0.196200f,0.108745f,0.189457f,0.104721f,0.181547f,0.104004f,0.172988f,0.105677f,0.163781f,0.112252f,0.148804f,0.146920f,0.080075f,0.158038f,0.066913f,0.168876f,0.055891f,0.184457f,0.042469f,0.197168f,0.033586f,0.213227f,0.026843f,0.227134f,0.022304f,0.256622f,0.018609f,0.356122f,0.009466f)),
 CircuitSpec("Suzuka",5807.0,floatArrayOf(0.853959f,0.285139f,0.915651f,0.359400f,0.987811f,0.447833f,0.994417f,0.457187f,0.998092f,0.466937f,1.000000f,0.475724f,0.999860f,0.484340f,0.998790f,0.490973f,0.990369f,0.516992f,0.986368f,0.523795f,0.980553f,0.528953f,0.975668f,0.531731f,0.966874f,0.533885f,0.958872f,0.533602f,0.950079f,0.530654f,0.941891f,0.524192f,0.933563f,0.511607f,0.890993f,0.446246f,0.882944f,0.439387f,0.876012f,0.437176f,0.865544f,0.435362f,0.843538f,0.435192f,0.832465f,0.432017f,0.824649f,0.426519f,0.818740f,0.419319f,0.815949f,0.412290f,0.806039f,0.374649f,0.801898f,0.365012f,0.795292f,0.356736f,0.787615f,0.351124f,0.777938f,0.346589f,0.768028f,0.344718f,0.742440f,0.344321f,0.730622f,0.342054f,0.722527f,0.338199f,0.714153f,0.331737f,0.708012f,0.322723f,0.704243f,0.313540f,0.702522f,0.304867f,0.702615f,0.296590f,0.704197f,0.289561f,0.716758f,0.255208f,0.718666f,0.248236f,0.718991f,0.239052f,0.717642f,0.232987f,0.714339f,0.224200f,0.709407f,0.216717f,0.699963f,0.210028f,0.688471f,0.203792f,0.674839f,0.196933f,0.662836f,0.192115f,0.653903f,0.189621f,0.641342f,0.187523f,0.627105f,0.187296f,0.615893f,0.187750f,0.606541f,0.190244f,0.598958f,0.193475f,0.587141f,0.198520f,0.574719f,0.205493f,0.560435f,0.217171f,0.549270f,0.229019f,0.502326f,0.285933f,0.499907f,0.289221f,0.492416f,0.290978f,0.423839f,0.297157f,0.419419f,0.296590f,0.414720f,0.293416f,0.412813f,0.288030f,0.411975f,0.283495f,0.401554f,0.240639f,0.387643f,0.160143f,0.384991f,0.145347f,0.384340f,0.137865f,0.385084f,0.130155f,0.386573f,0.122162f,0.389737f,0.113886f,0.393319f,0.105666f,0.404392f,0.080270f,0.405555f,0.076358f,0.404718f,0.072787f,0.402624f,0.069499f,0.399042f,0.067062f,0.394901f,0.065758f,0.390900f,0.066041f,0.386340f,0.069102f,0.382572f,0.074544f,0.366428f,0.102435f,0.353308f,0.123466f,0.344747f,0.135937f,0.337676f,0.144157f,0.331581f,0.149372f,0.321113f,0.157649f,0.310087f,0.163544f,0.298548f,0.167002f,0.278450f,0.169950f,0.259421f,0.170743f,0.245092f,0.169666f,0.228017f,0.165925f,0.209314f,0.160653f,0.188378f,0.152830f,0.175165f,0.146708f,0.163581f,0.139735f,0.152880f,0.131742f,0.141574f,0.121595f,0.129897f,0.108670f,0.122174f,0.097390f,0.115241f,0.085032f,0.098120f,0.039455f,0.088955f,0.019501f,0.084303f,0.011508f,0.077975f,0.005612f,0.069694f,0.001871f,0.059784f,0.000000f,0.047920f,0.000283f,0.036941f,0.001871f,0.026193f,0.004252f,0.015725f,0.008560f,0.007165f,0.015079f,0.002001f,0.023355f,0.000000f,0.031462f,0.000605f,0.041665f,0.002931f,0.049262f,0.006327f,0.056914f,0.012143f,0.063320f,0.023635f,0.074091f,0.038011f,0.086052f,0.052061f,0.098353f,0.069880f,0.111845f,0.090258f,0.125733f,0.111101f,0.138772f,0.134410f,0.149882f,0.155253f,0.160540f,0.176654f,0.168703f,0.211408f,0.180721f,0.249651f,0.195629f,0.295943f,0.211842f,0.341863f,0.226354f,0.373639f,0.237352f,0.414720f,0.253054f,0.424118f,0.255435f,0.433470f,0.255718f,0.443380f,0.253848f,0.453010f,0.251183f,0.470364f,0.244494f,0.486322f,0.236501f,0.499721f,0.228225f,0.513585f,0.217454f,0.539499f,0.193192f,0.574998f,0.160086f,0.584861f,0.151923f,0.591886f,0.146991f,0.598307f,0.142740f,0.602866f,0.140019f,0.605332f,0.139792f,0.608588f,0.141152f,0.616591f,0.148295f,0.622360f,0.153114f,0.627059f,0.154474f,0.631479f,0.153624f,0.636689f,0.150166f,0.645250f,0.142400f,0.654880f,0.135484f,0.665628f,0.130949f,0.678748f,0.129815f,0.690984f,0.130495f,0.703917f,0.133160f,0.716851f,0.138205f,0.727831f,0.143477f,0.741602f,0.152830f,0.753978f,0.164338f,0.766679f,0.178510f,0.853959f,0.285139f)),
 CircuitSpec("Monaco",3337.0,floatArrayOf(0.493246f,0.195384f,0.491595f,0.185101f,0.493906f,0.175846f,0.499850f,0.163163f,0.505464f,0.154250f,0.522965f,0.132084f,0.611873f,0.011312f,0.618064f,0.002628f,0.627227f,0.000000f,0.638372f,0.003199f,0.646132f,0.009598f,0.651745f,0.019653f,0.652901f,0.030964f,0.653148f,0.040334f,0.654057f,0.047989f,0.658679f,0.057130f,0.664045f,0.064100f,0.674034f,0.078154f,0.680803f,0.090608f,0.683445f,0.098149f,0.686830f,0.102605f,0.692195f,0.104090f,0.698387f,0.102262f,0.703010f,0.097463f,0.704413f,0.090608f,0.701359f,0.084781f,0.693516f,0.079068f,0.670319f,0.049589f,0.667017f,0.042505f,0.666935f,0.035649f,0.668751f,0.030393f,0.671227f,0.025480f,0.682124f,0.019881f,0.698965f,0.015539f,0.708128f,0.012112f,0.717539f,0.008341f,0.730582f,0.003771f,0.744781f,0.002742f,0.752293f,0.006513f,0.755100f,0.018167f,0.752458f,0.086266f,0.741974f,0.156307f,0.731077f,0.200868f,0.718942f,0.232633f,0.698139f,0.268967f,0.674199f,0.299703f,0.639527f,0.337523f,0.589914f,0.367916f,0.560360f,0.382427f,0.503400f,0.409049f,0.465096f,0.422303f,0.408548f,0.435672f,0.372143f,0.441385f,0.352826f,0.445041f,0.349524f,0.450640f,0.349276f,0.455553f,0.348120f,0.461266f,0.345644f,0.466865f,0.337471f,0.469721f,0.325914f,0.471664f,0.313118f,0.464351f,0.306101f,0.463894f,0.204233f,0.477262f,0.153629f,0.484575f,0.107069f,0.491888f,0.094191f,0.493830f,0.085606f,0.495315f,0.079415f,0.501714f,0.069674f,0.520910f,0.061418f,0.539534f,0.054814f,0.558158f,0.051925f,0.571412f,0.048871f,0.594493f,0.048623f,0.634027f,0.049036f,0.643853f,0.051925f,0.650594f,0.057704f,0.657107f,0.070499f,0.666476f,0.079084f,0.674360f,0.082799f,0.682815f,0.084285f,0.695041f,0.098814f,0.779136f,0.102529f,0.793876f,0.103685f,0.798560f,0.103355f,0.804845f,0.099640f,0.809872f,0.091467f,0.815585f,0.083295f,0.819584f,0.081396f,0.825297f,0.082964f,0.837294f,0.092293f,0.864602f,0.100796f,0.885169f,0.109463f,0.901394f,0.124323f,0.922646f,0.142979f,0.941499f,0.156683f,0.949383f,0.172038f,0.956581f,0.179715f,0.960009f,0.183595f,0.964351f,0.188053f,0.977719f,0.185906f,0.984803f,0.178972f,0.988917f,0.148180f,0.997029f,0.131009f,0.999771f,0.119700f,1.000000f,0.109629f,0.998515f,0.103272f,0.993716f,0.099392f,0.989717f,0.099227f,0.980347f,0.097741f,0.972806f,0.094769f,0.963551f,0.077433f,0.942185f,0.064720f,0.921732f,0.054814f,0.906421f,0.044330f,0.877399f,0.021133f,0.796618f,0.014777f,0.770567f,0.010319f,0.742687f,0.004540f,0.702011f,0.000000f,0.649109f,0.000000f,0.614602f,0.001486f,0.588208f,0.004375f,0.560786f,0.009493f,0.541705f,0.015272f,0.524566f,0.018079f,0.514054f,0.019482f,0.504799f,0.018822f,0.490745f,0.018574f,0.482061f,0.021381f,0.476920f,0.028563f,0.473492f,0.046064f,0.469264f,0.061666f,0.468579f,0.083047f,0.465951f,0.112848f,0.462180f,0.139265f,0.457495f,0.206462f,0.437729f,0.244023f,0.427445f,0.278447f,0.421846f,0.302056f,0.419904f,0.320465f,0.413277f,0.373711f,0.388026f,0.397073f,0.378428f,0.431167f,0.370772f,0.459647f,0.366773f,0.486807f,0.362203f,0.502079f,0.356833f,0.520653f,0.345178f,0.536751f,0.328382f,0.545831f,0.314214f,0.549876f,0.299360f,0.549216f,0.283821f,0.546574f,0.269196f,0.540796f,0.253085f,0.533118f,0.237774f,0.521066f,0.228405f,0.509509f,0.217550f,0.503895f,0.212637f,0.498694f,0.207381f,0.493246f,0.195384f)),
 CircuitSpec("Zandvoort",4259.0,floatArrayOf(0.122145f,0.389405f,0.234234f,0.118435f,0.276835f,0.018995f,0.286473f,0.008010f,0.299532f,0.001831f,0.313779f,0.000000f,0.326978f,0.002746f,0.339409f,0.011214f,0.348069f,0.021856f,0.352678f,0.035130f,0.353027f,0.049891f,0.340666f,0.078613f,0.305119f,0.165123f,0.293666f,0.205402f,0.289056f,0.247398f,0.291501f,0.286762f,0.287799f,0.302782f,0.279070f,0.313538f,0.261610f,0.327728f,0.242824f,0.335166f,0.190935f,0.355420f,0.177596f,0.365490f,0.173965f,0.380365f,0.173476f,0.393754f,0.178853f,0.407371f,0.188910f,0.417098f,0.201481f,0.422247f,0.220756f,0.421789f,0.315804f,0.391465f,0.359941f,0.383226f,0.398003f,0.381967f,0.431664f,0.384485f,0.463510f,0.389863f,0.486207f,0.396843f,0.523361f,0.404739f,0.557651f,0.407714f,0.581954f,0.402679f,0.611216f,0.395013f,0.646414f,0.377276f,0.687758f,0.350270f,0.715762f,0.336996f,0.740694f,0.329787f,0.773588f,0.326126f,0.799497f,0.326698f,0.907535f,0.333335f,0.932467f,0.339056f,0.955583f,0.350614f,0.971995f,0.364689f,0.982541f,0.379679f,0.992807f,0.396843f,0.998254f,0.416640f,1.000000f,0.437580f,0.998045f,0.458063f,0.992039f,0.478890f,0.979049f,0.501547f,0.929395f,0.569289f,0.911097f,0.599385f,0.869614f,0.688983f,0.849710f,0.695964f,0.825127f,0.698824f,0.801592f,0.697680f,0.773867f,0.692988f,0.745094f,0.683147f,0.714296f,0.668386f,0.683777f,0.646644f,0.664921f,0.625703f,0.661499f,0.612887f,0.664502f,0.599385f,0.676234f,0.582449f,0.692995f,0.571693f,0.717648f,0.562653f,0.759760f,0.556016f,0.800335f,0.545831f,0.837349f,0.531642f,0.857811f,0.517224f,0.865563f,0.499945f,0.866611f,0.481064f,0.859976f,0.462297f,0.842866f,0.445247f,0.827502f,0.439869f,0.747678f,0.430143f,0.667295f,0.430371f,0.581884f,0.440670f,0.509672f,0.458864f,0.464977f,0.472939f,0.415671f,0.491248f,0.368531f,0.511273f,0.330121f,0.534045f,0.316014f,0.540110f,0.305957f,0.538164f,0.296529f,0.525119f,0.286473f,0.506124f,0.272645f,0.497542f,0.254906f,0.496855f,0.237586f,0.504980f,0.228368f,0.517453f,0.224108f,0.530841f,0.228368f,0.558075f,0.267058f,0.783960f,0.267896f,0.799065f,0.263636f,0.814513f,0.256792f,0.827558f,0.250157f,0.835911f,0.233745f,0.847011f,0.216216f,0.851016f,0.141909f,0.852275f,0.126755f,0.851474f,0.104686f,0.848041f,0.081849f,0.840603f,0.063063f,0.832021f,0.038061f,0.812339f,0.021789f,0.790597f,0.010685f,0.771945f,0.002584f,0.746770f,0.000000f,0.724685f,0.002305f,0.688640f,0.009149f,0.663008f,0.116349f,0.402908f,0.122145f,0.389405f))
)
private fun physicsTrack(w:Float,h:Float,circuit:CircuitSpec):Path {
 val p=circuit.points
 val side=minOf(w,h)*.82f
 val maxX=p.indices.filter{it%2==0}.maxOf{p[it]}
 val maxY=p.indices.filter{it%2==1}.maxOf{p[it]}
 val ox=(w-maxX*side)/2;val oy=(h-maxY*side)/2
 return Path().apply{
  moveTo(ox+p[0]*side,oy+p[1]*side)
  for(i in 2 until p.size step 2)lineTo(ox+p[i]*side,oy+p[i+1]*side)
  close()
 }
}
// Hand-tuned schematic pit profiles; not surveyed circuit coordinates.
private data class PitProfile(val entry:Double,val exit:Double,val side:Float,val offset:Float,val limit:Double)
private fun pitProfile(c:CircuitSpec)=when(c.name){
 "Monza"->PitProfile(.925,.065,1f,.027f,80.0)
 "Spa-Francorchamps"->PitProfile(.955,.055,-1f,.032f,80.0)
 "Silverstone"->PitProfile(.94,.07,1f,.031f,80.0)
 "Suzuka"->PitProfile(.94,.065,-1f,.028f,80.0)
 "Monaco"->PitProfile(.94,.085,1f,.032f,60.0)
 else->PitProfile(.94,.055,1f,.03f,80.0)
}
private fun pitGeometry(m:PathMeasure,c:CircuitSpec,scale:Float):Path{
 val profile=pitProfile(c)
 val span=1-profile.entry+profile.exit
 return Path().apply{
  for(i in 0..96){
   val t=i/96.0
   val d=((profile.entry+span*t)%1.0).toFloat()*m.length
   val pos=m.getPosition(d)
   val tangent=m.getTangent(d)
   val ramp=minOf(t/.23,(1-t)/.23,1.0).coerceIn(0.0,1.0)
   val smooth=(ramp*ramp*(3-2*ramp)).toFloat()
   val point=pos+Offset(-tangent.y,tangent.x)*(profile.side*profile.offset*scale*smooth)
   if(i==0)moveTo(point.x,point.y)else lineTo(point.x,point.y)
  }
 }
}
private class TrackGeometry(val length:Double,circuit:CircuitSpec) {
 private val count=1024
 private val curvature=DoubleArray(count)
 init {
  val m=PathMeasure();m.setPath(physicsTrack(1000f,1000f,circuit),true)
  val step=m.length/count
  for(i in 0 until count){
   val a=m.getTangent(((i-2+count)%count)*step)
   val b=m.getTangent(((i+2)%count)*step)
   val angle=kotlin.math.atan2((a.x*b.y-a.y*b.x).toDouble(),(a.x*b.x+a.y*b.y).toDouble())
   curvature[i]=angle/(4*length/count)
  }
  val raw=curvature.copyOf()
  for(i in 0 until count){
   var sum=0.0;var weights=0.0
   for(j in -4..4){val w=(5-kotlin.math.abs(j)).toDouble();sum+=raw[(i+j+count)%count]*w;weights+=w}
   curvature[i]=sum/weights
  }
 }
 fun bend(d:Double):Double {
  val p=((d%length+length)%length)/length*count
  val i=p.toInt()%count
  return curvature[i]+(curvature[(i+1)%count]-curvature[i])*(p-p.toInt())
 }
 fun scale(d:Double,lane:Double)= (1.0-bend(d)*lane).coerceIn(.65,1.35)
 fun speedLimit(d:Double,lane:Double,grip:Double):Double {
  val k=kotlin.math.abs(bend(d))
  return if(k<.00001)83.0 else minOf(83.0,kotlin.math.sqrt(19.0*grip*scale(d,lane)/k))
 }
}

private enum class PhysicsProfile(val current:Double,val entry:Double,val reserve:Double,val reaction:Double){
 BASELINE(.96,.94,.72,.18),
 CAUTIOUS(.93,.90,.60,.25),
 BALANCED(.97,.95,.82,.16)
}
private class RaceEngine(seed:Int,private val training:Int=0,private val totalLaps:Int=3,private val weatherMode:Int=0,val circuit:CircuitSpec=circuits[0],private val profile:PhysicsProfile=PhysicsProfile.BASELINE) {
 val length=circuit.length
 private val pit=pitProfile(circuit)
 private val pitLength:Double=run{val m=PathMeasure();m.setPath(physicsTrack(1000f,1000f,circuit),true);val pm=PathMeasure();pm.setPath(pitGeometry(m,circuit,1000f),false);length*pm.length/m.length}
 private val geometry=TrackGeometry(length,circuit)
 private val random=kotlin.random.Random(seed)
 var cars=grid.indices.map{it to (driverDNA.getValue(grid[it].number).qualifying+grid[it].car+random.nextDouble(-8.0,8.0))}.sortedByDescending{it.second}.map{it.first}.mapIndexed { i,id -> Agent(id,-12.0-i*8.0,0.0,if(i%2==0)-3.0 else 3.0,if(i%2==0)-3.0 else 3.0,"GRID") }
 init { cars=cars.map{it.copy(tyre=RaceTyre.values()[random.nextInt(3)])}; if(training==1) cars=cars.mapIndexed{i,a->a.copy(distance=length*.45-i*10.0,speed=42.0,lane=if(i==1)3.0 else -3.0,target=if(i==1)3.0 else -3.0)}; if(training==2) cars=cars.mapIndexed{i,a->a.copy(distance=length*.85-i*12.0,speed=48.0)} }
 private var finishCount=0
 val complete get()=cars.all{it.retired || it.finishRank>0}
 var time=0.0
 var assistance=0
 var rain=0.0
 val wetness=DoubleArray(3)
 private var weatherBand=0
 private val rainStart=45.0+(seed.toLong().let{kotlin.math.abs(it)}%55)
 private fun water(d:Double)=wetness[(wrap(d)/length*3).toInt().coerceIn(0,2)]
 private fun updateWeather(dt:Double){
  rain=when(weatherMode){1->if(time in rainStart..(rainStart+180)) .65+.25*kotlin.math.sin(time/40) else 0.0;2->.9;else->0.0}
  for(i in wetness.indices){
   val target=(rain*(.85+i*.075)).coerceIn(0.0,1.0)
   wetness[i]=(wetness[i]+(target-wetness[i])*dt/(if(target>wetness[i])35 else 100)).coerceIn(0.0,1.0)
  }
  val mean=wetness.average()
  val band=when{mean>=.65->3;mean>=.35->2;mean>=.12->1;else->0}
  if(band!=weatherBand){
   weatherBand=band
   val en=listOf("Dry","Damp","Wet","Very wet")[band]
   val nl=listOf("Droog","Vochtig","Nat","Zeer nat")[band]
   offer("weather"+band+"-"+time.toInt(),"TRACK CONDITIONS","BAANCONDITIES","Track is now "+en.lowercase()+".","Baan is nu "+nl.lowercase()+".","Watch tyre choices and braking.","Let op bandenkeuze en remmen.",95)
  }
 }
 private fun preferredTyre(a:Agent):RaceTyre {
  val w=wetness.average()
  val bias=(90-driverDNA.getValue(grid[a.id].number).strategy)*.003
  return when {
   w>=.67+bias->RaceTyre.WET
   w>=.23+bias->RaceTyre.INTERMEDIATE
   w<.12+bias->if(totalLaps-a.distance/length>8)RaceTyre.HARD else RaceTyre.MEDIUM
   else->a.tyre
  }
 }
 private fun weatherMismatch(a:Agent):Boolean {
  val next=preferredTyre(a)
  return next!=a.tyre && (next.ordinal>=3 || a.tyre.ordinal>=3) && next.surface(wetness.average())-a.tyre.surface(wetness.average())>.10
 }
 var yellowUntil=0.0
 private var safetyUntil=0.0
 private var redUntil=0.0
 val controlFlag:String get()=when{time<redUntil->"RED";time<safetyUntil->"VSC";time<yellowUntil->"YELLOW";else->"GREEN"}
 private var previousControl="GREEN"
 var totalIncidents=0
  private set
 var cornerIncidents=0
  private set
 val incidentLog=mutableListOf<String>()
 val diagnosticEvents=mutableListOf<org.json.JSONObject>()
 var diagnosticsEnabled=false
 private fun incident(a:Agent,reason:String,nl:String,severity:Double):Agent {
  val damage=(a.damage+severity).coerceAtMost(1.0)
  val retired=damage>=.8
  val name=grid[a.id].name
  val message=name+": "+reason+if(retired) " • retired" else " • recovering"
  if(diagnosticsEnabled)diagnosticEvents.add(org.json.JSONObject().apply{
   put("time",time);put("driver",grid[a.id].number);put("reason",reason);put("severity",severity)
   put("distance",wrap(a.distance));put("lap",kotlin.math.floor(a.distance/length).toInt()+1)
   put("speedKmh",a.speed*3.6);put("curvature",geometry.bend(a.distance));put("lane",a.lane)
   put("tyre",a.tyre.name);put("wear",a.wear);put("water",water(a.distance));put("flag",controlFlag)
   put("nominalLimitKmh",limit(a.distance,a.lane,a.tyre.surface(water(a.distance))*(1-a.wear*.35))*3.6)
  })
  totalIncidents++
  if(message.contains("cornering"))cornerIncidents++
  incidentLog.add("${time.toInt()}s • $message • severity ${severity}")
  while(incidentLog.size>40)incidentLog.removeAt(0)
  yellowUntil=maxOf(yellowUntil,time+if(retired)25.0 else 8.0)
  if(retired || severity>=.55)safetyUntil=maxOf(safetyUntil,time+35.0)
  if(severity>=.85)redUntil=maxOf(redUntil,time+15.0)
  offer("incident${a.id}-${time.toInt()}","INCIDENT","INCIDENT",message,name+": "+nl+if(retired) " • uitgevallen" else " • herstelt","Report the observed incident without assigning blame.","Beschrijf het incident zonder schuld toe te wijzen.",100)
  return a.copy(speed=0.0,damage=damage,recovery=if(retired)0.0 else 3.0+severity*12,retired=retired,overload=0.0,action=if(retired)"DNF" else "INCIDENT")
 }
 data class Broadcast(val key:String,val title:String,val titleNl:String,val en:String,val nl:String,val tipEn:String,val tipNl:String,val at:Double,val score:Int)
 val broadcast=mutableListOf<Broadcast>()
 private val initialRanks=cars.sortedByDescending{it.distance}.mapIndexed{i,a->a.id to i+1}.toMap()
 private data class Snapshot(val time:Double,val ranks:Map<Int,Int>,val gaps:Map<Pair<Int,Int>,Double>)
 private val history=mutableListOf<Snapshot>()
 private val pending=mutableMapOf<String,Broadcast>()
 private val reported=mutableMapOf<String,Double>()
 private val battleState=mutableMapOf<Pair<Int,Int>,Int>()
 private val closeSince=mutableMapOf<Pair<Int,Int>,Double>()
 private val crossing=grid.indices.associateWith{mutableMapOf<Int,Double>()}
 data class Timing(val sectors:DoubleArray=DoubleArray(3),val best:DoubleArray=DoubleArray(3){Double.POSITIVE_INFINITY},val colors:IntArray=IntArray(3){-1},var lastLap:Double=0.0,var bestLap:Double=Double.POSITIVE_INFINITY,var lapStart:Double?=null,var sectorStart:Double?=null,var valid:Boolean=true)
 val timing=grid.indices.associateWith{Timing()}
 val bestSectors=DoubleArray(3){Double.POSITIVE_INFINITY}
 var fastestLap=Double.POSITIVE_INFINITY
 var fastestDriver:Int?=null
 fun interval(a:Agent,b:Agent):String{
  if(a.id==b.id)return "LEADER"
  if(a.retired)return "DNF"
  val laps=kotlin.math.floor((b.distance-a.distance)/length).toInt()
  if(laps>=1)return "+${laps}L"
  val marker=kotlin.math.floor(a.distance/50).toInt()
  val ta=crossing.getValue(a.id)[marker]?:return "—"
  val tb=crossing.getValue(b.id)[marker]?:return "—"
  return if(ta>=tb)"+%.3f".format(java.util.Locale.US,ta-tb) else "—"
 }
 private fun updateTiming(a:Agent,prior:Agent,dt:Double,control:String){
  val t=timing.getValue(a.id)
  if(a.retired || prior.finishRank>0)return
  if(control!="GREEN" || a.pitRemaining>0 || prior.pitRemaining>0 || a.recovery>0)t.valid=false
  if(a.distance<=prior.distance)return
  val step=length/3
  val first=kotlin.math.floor(prior.distance/step).toInt()+1
  val last=kotlin.math.floor(a.distance/step).toInt()
  for(k in first..last){
   if(k<0)continue
   val at=time-dt+dt*((k*step-prior.distance)/(a.distance-prior.distance)).coerceIn(0.0,1.0)
   val sector=((k+2)%3)
   val start=t.sectorStart
   if(start!=null && k>0){
    val elapsed=at-start
    t.sectors[sector]=elapsed
    t.colors[sector]=if(!t.valid)-1 else if(elapsed<bestSectors[sector])2 else if(elapsed<t.best[sector])1 else 0
    if(t.valid){t.best[sector]=minOf(t.best[sector],elapsed);bestSectors[sector]=minOf(bestSectors[sector],elapsed)}
   }
   t.sectorStart=at
   if(k%3==0){
    val lapStart=t.lapStart
    if(lapStart!=null){
     val elapsed=at-lapStart
     t.lastLap=elapsed
     if(t.valid){
      val recent=strategy.getValue(a.id).pace
      recent.add(elapsed);if(recent.size>5)recent.removeAt(0)
      t.bestLap=minOf(t.bestLap,elapsed)
      if(elapsed<fastestLap){
       fastestLap=elapsed;fastestDriver=a.id
       offer("fastlap-"+a.id+"-"+k,"FASTEST LAP","SNELSTE RONDE",grid[a.id].name+" sets the fastest lap: "+lapTime(elapsed),grid[a.id].name+" rijdt de snelste ronde: "+lapTime(elapsed),"Compare the pace with rivals.","Vergelijk het tempo met rivalen.",80)
      }
     }
    }
    t.lapStart=at;t.valid=control=="GREEN" && a.pitRemaining<=0 && prior.pitRemaining<=0 && a.recovery<=0
   }
  }
 }

 private var nextSample=1.0
 private var lastPublish=-100.0
 private fun offer(key:String,title:String,titleNl:String,en:String,nl:String,tipEn:String,tipNl:String,score:Int){
  if(time-(reported[key]?:-100.0)<45)return
  pending[key]=Broadcast(key,title,titleNl,en,nl,tipEn,tipNl,time,score.coerceIn(0,100))
 }
 data class Strategy(var tyreStart:Double=0.0,var pitStart:Double?=null,var entryRank:Int=0,var pitTime:Double=0.0,var lostPositions:Int=0,var lastStopLap:Int=-1,var predictedRank:Int=0,val pace:MutableList<Double> = mutableListOf())
 val strategy=grid.indices.associateWith{Strategy()}
 private var nextStrategy=0.0
 private fun strategicAnalysis(old:List<Agent>){
  for((rank,a) in cars.withIndex()){
   val previous=old.first{it.id==a.id}
   val st=strategy.getValue(a.id)
   if(previous.pitRemaining<=0 && a.pitRemaining>0){
    st.pitStart=time;st.entryRank=old.indexOfFirst{it.id==a.id}+1
   }
   if(previous.pitRemaining>0 && a.pitRemaining<=0){
    st.pitTime=time-(st.pitStart?:time);st.pitStart=null
    st.tyreStart=a.distance;st.lostPositions=rank+1-st.entryRank;st.lastStopLap=(a.distance/length).toInt()
    val msg=grid[a.id].name+" • pit lane "+fmt(st.pitTime)+"s • positions lost "+st.lostPositions
    offer("pitstats-"+a.id+"-"+a.stops,"PIT WALL","PITMUUR",msg,grid[a.id].name+" • pitstraat "+fmt(st.pitTime)+"s • verloren plaatsen "+st.lostPositions,"Compare the pit loss with rivals.","Vergelijk het tijdverlies met rivalen.",78)
   }
  }
  if(time<nextStrategy)return
  nextStrategy=time+10
  if(controlFlag!="GREEN" || finishCount>0)return
  for((rank,a) in cars.withIndex()){
   if(a.retired || a.finishRank>0 || a.pitRemaining>0)continue
   val st=strategy.getValue(a.id)
   val pace=st.pace.takeLast(3).average()
   if(!pace.isFinite())continue
   val loss=pitLength/(pit.limit/3.6)+2.8-(1-pit.entry+pit.exit)*pace
   val projected=a.distance-loss.coerceAtLeast(0.0)*length/pace
   st.predictedRank=1+cars.count{it.id!=a.id && !it.retired && it.distance>projected}
   val lap=(a.distance/length).toInt()
   if(a.wear>.45 && lap>0)offer("window-"+a.id+"-"+lap,"PIT WINDOW","PITVENSTER",grid[a.id].name+" could rejoin near P"+st.predictedRank+" after a stop.",grid[a.id].name+" kan na een stop rond P"+st.predictedRank+" terugkeren.","This is a projection, not a confirmed result.","Dit is een voorspelling, geen bevestigde uitslag.",62)
   if(rank==0)continue
   val b=cars[rank-1];val bs=strategy.getValue(b.id)
   if(b.retired || b.pitRemaining>0 || b.finishRank>0)continue
   val rivalPace=bs.pace.takeLast(3).average()
   if(!rivalPace.isFinite() || st.pace.size<2 || bs.pace.size<2)continue
   val gain=rivalPace-pace
   val gapSeconds=interval(a,b).removePrefix("+").toDoubleOrNull()?:continue
   if(gain>.25 && gapSeconds in .5..12.0){
    val catchLaps=kotlin.math.ceil(gapSeconds/gain).toInt()
    if(catchLaps<=6)offer("catch-"+a.id+"-"+b.id+"-"+lap,"CLOSING GAP","GAT WORDT KLEINER",grid[a.id].name+" gains "+fmt(gain)+"s/lap on "+grid[b.id].name+"; possible catch in "+catchLaps+" laps.",grid[a.id].name+" wint "+fmt(gain)+"s/ronde op "+grid[b.id].name+"; mogelijk binnen "+catchLaps+" ronden.","Compare recent pace; traffic may change the outcome.","Vergelijk het tempo; verkeer kan de uitkomst veranderen.",70)
    if(st.lastStopLap>=0 && lap-st.lastStopLap<=3 && a.stops>b.stops && gapSeconds<loss)offer("undercut-"+a.id+"-"+b.id+"-"+a.stops,"UNDERCUT THREAT","UNDERCUT DREIGING",grid[a.id].name+" is gaining on fresher tyres; "+grid[b.id].name+" may lose position after boxing.",grid[a.id].name+" wint tijd op versere banden; "+grid[b.id].name+" kan een positie verliezen na de pitstop.","Watch the rival's pit exit.","Let op de pituitgang van de rivaal.",82)
   }
  }
 }
 private fun fmt(value:Double)="%.1f".format(java.util.Locale.US,value)
 private fun analyse(){
  if(time<nextSample)return
  nextSample=time+1.0
  val ranks=cars.mapIndexed{i,a->a.id to i+1}.toMap()
  val gaps=mutableMapOf<Pair<Int,Int>,Double>()
  val previous=history.lastOrNull()
  val old20=history.minByOrNull{kotlin.math.abs(time-it.time-20)}?.takeIf{time-it.time in 18.0..22.0}
  val old30=history.minByOrNull{kotlin.math.abs(time-it.time-30)}?.takeIf{time-it.time in 28.0..32.0}
  for(i in 1 until cars.size){
   val a=cars[i];val b=cars[i-1];if(a.retired || b.retired || a.recovery>0 || b.recovery>0 || a.pitRemaining>0 || b.pitRemaining>0)continue;val pair=a.id to b.id
   val marker=kotlin.math.floor(a.distance/50).toInt()
   val ta=crossing.getValue(a.id)[marker];val tb=crossing.getValue(b.id)[marker]
   if(ta!=null && tb!=null && ta>=tb)gaps[pair]=ta-tb
   val gap=gaps[pair]?:continue
   val bonus=if(i==1)25 else if(i<=3)15 else 0
   val an=grid[a.id].name;val bn=grid[b.id].name
   val since=if(gap<=1.0)closeSince.getOrPut(pair){time}else{closeSince.remove(pair);time}
   val stage=if(kotlin.math.abs(a.distance-b.distance)<7 && kotlin.math.abs(a.lane-b.lane)>2.3)3 else if(gap<=1 && time-since>=3)2 else if(gap<=2)1 else 0
   val prior=battleState[pair]?:0
   if(stage>=2 && stage>prior && time>5)offer("battle"+pair+stage,if(stage==3)"SIDE BY SIDE" else "CLOSE BATTLE",if(stage==3)"ZIJ AAN ZIJ" else "DUEL",an+" challenges "+bn+" for P"+i+".",an+" daagt "+bn+" uit voor P"+i+".","Watch the next corner.","Let op de volgende bocht.",if(stage==3)70+bonus else 45+bonus)
   battleState[pair]=stage
   val gain=old20?.gaps?.get(pair)?.minus(gap)
   if(gain!=null && gain>=.5){
    val amount=String.format(java.util.Locale.US,"%.1f",gain)
    val now=String.format(java.util.Locale.US,"%.1f",gap)
    offer("closing"+pair,"CLOSING GAP","GAT WORDT KLEINER",an+" gained "+amount+"s on "+bn+" in about 20s. Gap: "+now+"s.",an+" won "+amount+"s op "+bn+" in circa 20s. Verschil: "+now+"s.","Describe the pressure.","Beschrijf de druk.",(45+bonus+minOf(25,(gain*12).toInt())))
   }
  }
  closeSince.keys.retainAll(gaps.keys);battleState.keys.retainAll(gaps.keys)
  for(a in cars){
   val to=ranks.getValue(a.id);val from=initialRanks.getValue(a.id)
   val recent=(old30?.ranks?.get(a.id)?:from)-to
   val gain=from-to;val name=grid[a.id].name
   if(time>5 && (gain>=5 || recent>=3)){
    val base=if(recent>=3)to+recent else from
    offer("gain"+a.id+"-"+to,"POSITION GAIN","PLAATSEN GEWONNEN",name+" gained "+(base-to)+" places: P"+base+" to P"+to+".",name+" won "+(base-to)+" plaatsen: P"+base+" naar P"+to+".","Explain the recovery.","Leg de opmars uit.",60+minOf(20,(base-to)*3))
   }
   val prior=previous?.ranks?.get(a.id)
   if(prior!=null && prior>to && time>3 && to<=3){
    offer("pass"+a.id+"-"+to,"POSITION CHANGE","POSITIEWISSEL",name+" moves into P"+to+".",name+" stijgt naar P"+to+".","Describe the change at the front.","Beschrijf de wissel vooraan.",if(to==1)100 else 85)
   }
  }
  history.add(Snapshot(time,ranks,gaps))
  while(history.isNotEmpty() && time-history.first().time>32)history.removeAt(0)
  pending.entries.removeAll{time-it.value.at>8}
  val threshold=when(assistance){0->45;1->60;else->80}
  val interval=when(assistance){0->10.0;1->20.0;else->30.0}
  val best=pending.values.filter{it.score>=threshold && (it.score>=90 || time-lastPublish>=interval)}.maxByOrNull{it.score}
  if(best!=null){
   broadcast.add(best);reported[best.key]=time;lastPublish=time;pending.remove(best.key)
   while(broadcast.size>12)broadcast.removeAt(0)
  }
 }
 val events=mutableListOf<String>()
 private val lastAlert=mutableMapOf<String,Double>()
 private fun alert(key:String,message:String){if(time-(lastAlert[key]?:-100.0)>8){events.add(message);lastAlert[key]=time}}
 private fun wrap(d:Double)=((d%length)+length)%length
 private fun gap(a:Agent,b:Agent)=wrap(b.distance-a.distance)
 private fun limit(d:Double,lane:Double=0.0,grip:Double=1.0)=geometry.speedLimit(d,lane,grip)
 private fun advance(a:Agent,speed:Double,lane:Double,dt:Double):Double {
  val lateral=(lane-a.lane)/dt
  val forward=kotlin.math.sqrt((speed*speed-lateral*lateral).coerceAtLeast(0.0))
  return a.distance+forward*dt/geometry.scale(a.distance,(a.lane+lane)/2)
 }
 fun tick(dt:Double) {
  if(complete)return
  time+=dt
  updateWeather(dt)
  val control=controlFlag
  if(control!=previousControl){
   val en=when(control){"RED"->"Race suspended";"VSC"->"Virtual safety car deployed";"YELLOW"->"Yellow flag";else->"Green flag: racing resumes"}
   val nl=when(control){"RED"->"Race onderbroken";"VSC"->"Virtuele safetycar ingezet";"YELLOW"->"Gele vlag";else->"Groene vlag: race hervat"}
   offer("control-"+time.toInt(),control,control,en,nl,"Explain the race control decision.","Leg de beslissing van de wedstrijdleiding uit.",100)
   previousControl=control
  }
  val old=cars
  val proposed=old.map { a ->
   val d=grid[a.id]
   val dna=driverDNA.getValue(d.number)
   val machine=carDNA.getValue(d.number)
   if(a.retired || a.finishRank>0)return@map a
   if(a.recovery>0)return@map a.copy(recovery=(a.recovery-dt).coerceAtLeast(0.0),speed=0.0,action="RECOVER")
   if(a.pitRemaining>0){
    val garage=pitGarage(a.id)
    val speedLimit=pit.limit/3.6
    val teammate=old.firstOrNull{it.id!=a.id && pitTeam(it.id)==pitTeam(a.id) && it.pitRemaining>0 && it.pitProgress>=garage-.0001 && it.pitService>0}
    if(control=="RED")return@map a.copy(speed=0.0,action="PIT HOLD")
    if(a.pitProgress>=garage-.0001 && a.pitService>0){
     if(teammate!=null && (teammate.pitService<teammate.pitServiceTotal || (a.pitService==a.pitServiceTotal && teammate.id<a.id)))return@map a.copy(speed=0.0,action="STACK")
     return@map a.copy(pitService=(a.pitService-dt).coerceAtLeast(0.0),speed=0.0,action="SERVICE")
    }
    val next=(a.pitProgress+speedLimit*dt/pitLength).coerceAtMost(if(a.pitService>0)garage else 1.0)
    val blocked=old.any{it.id!=a.id && it.pitRemaining>0 && it.pitProgress>a.pitProgress && (it.pitProgress-next)*pitLength<6.0}
    if(blocked)return@map a.copy(speed=0.0,action="PIT QUEUE")
    val exitDistance=a.pitLap*length+length*pit.exit
    if(next>=1.0 && old.any{it.id!=a.id && !it.retired && it.finishRank==0 && it.pitRemaining<=0 && kotlin.math.abs(wrap(it.distance-exitDistance+length/2)-length/2)<18.0})return@map a.copy(speed=0.0,action="EXIT HOLD")
    return@map a.copy(pitProgress=next,pitRemaining=if(next>=1.0)0.0 else 1.0,distance=exitDistance-length*(1-pit.entry+pit.exit)*(1-next),speed=speedLimit,action=if(next<garage)"PIT IN" else "PIT OUT")
   }
   val ahead=old.filter{it.id!=a.id && !it.retired && it.finishRank==0 && it.pitRemaining<=0 && kotlin.math.abs(it.lane-a.lane)<2.4 && gap(a,it)>0.01}.minByOrNull{gap(a,it)}
   val g=ahead?.let{gap(a,it)}?:length
   val moisture=water(a.distance)
   val wetSkill=1.0+moisture*(d.wet-90)*.004
   val grip=a.tyre.surface(moisture)*(1.0-a.wear*.35)*machine.grip*wetSkill
   val base=limit(a.distance,a.lane,grip)*(0.94+(d.pace-90)*.002)*machine.straight*(1-a.damage*.45)
   val braking=12.0*grip.coerceIn(.25,1.0)
   var safe=limit(a.distance,a.lane,grip)*profile.current
   var tight=false
   // Sample at finer than the curvature grid; reserve braking capacity for traffic and lateral load.
   for(k in 1..80){
    val look=k*5.0
    val futureGrip=a.tyre.surface(water(a.distance+look))*(1-a.wear*.35)*machine.grip*wetSkill
    val corner=minOf(limit(a.distance+look,a.lane,futureGrip),limit(a.distance+look,a.target,futureGrip))*profile.entry
    val effectiveLook=(look-a.speed*profile.reaction).coerceAtLeast(0.0)
    safe=minOf(safe,kotlin.math.sqrt(corner*corner+2*braking*profile.reserve*effectiveLook*.65))
    if(look<maxOf(45.0,a.speed*1.5) && corner<45.0)tight=true
   }
   var desired=minOf(base,safe)
   if(ahead!=null && g in 9.0..45.0){
    desired*=if(limit(a.distance)>65)1.035 else .96
   }
   var target=a.target
   var action=if(ahead!=null && g in 9.0..45.0 && limit(a.distance)>65)"SLIPSTREAM" else "RACE"
   val aggression=.65+(dna.aggression-80)*.025
   val behind=old.filter{it.id!=a.id && !it.retired && it.finishRank==0 && it.pitRemaining<=0 && gap(it,a) in 7.0..(16.0+(dna.defence-80)*.4) && it.speed>a.speed+1.5}.minByOrNull{gap(it,a)}
   if(!tight && behind!=null && limit(a.distance)<65 && kotlin.math.abs(behind.lane-a.lane)>2.4 && gap(behind,a)>14){
    val defend=behind.lane.coerceIn(-3.8,3.8)
    if(old.none{b->b.id!=a.id && b.finishRank==0 && b.pitRemaining<=0 && kotlin.math.abs(b.lane-defend)<2.5 && minOf(gap(a,b),gap(b,a))<15}){
     target=defend;action="DEFEND"
    }
   }
   if(!tight && ahead!=null && g<maxOf(14.0,a.speed*aggression) && desired>ahead.speed+(1.2-(dna.aggression-80)*.035)) {
    val alternate=if(a.lane<0)3.8 else -3.8
    val clear=old.none{b->b.id!=a.id && b.finishRank==0 && kotlin.math.abs(b.lane-alternate)<2.5 && (gap(a,b)<18 || gap(b,a)<12)}
    if(clear){target=alternate;action="ATTACK"}else{action="FOLLOW"}
   }
   if(tight){target=a.lane;action="CORNER"}
   if(control!="GREEN"){target=a.lane;action=control}
   val lane=a.lane+(target-a.lane).coerceIn(-dt*2.8,dt*2.8)
   if(ahead!=null && g<maxOf(9.0,a.speed*.65) && kotlin.math.abs(ahead.lane-lane)<2.4){
    desired=minOf(desired,maxOf(0.0,ahead.speed+(g-7.0)*.7));if(action!="ATTACK")action="FOLLOW"
   }
   desired=minOf(desired,safe)
   if(ahead!=null && kotlin.math.abs(ahead.lane-lane)<2.4){
    val available=(g-8.0-a.speed*.15).coerceAtLeast(0.0)
    desired=minOf(desired,kotlin.math.sqrt(ahead.speed*ahead.speed+2*braking*.65*available))
   }
   if(control!="GREEN"){
    desired=minOf(desired,when(control){"RED"->0.0;"VSC"->45.0;else->35.0})
    action=control
   }
   val speed=(a.speed+(desired-a.speed).coerceIn(-braking*dt,(5.5*machine.acceleration*(if(time<5) .9+(dna.launch-80)*.008 else 1.0))*dt)).coerceAtLeast(0.0)
   val ratio=speed/limit(a.distance,a.lane,grip).coerceAtLeast(1.0)
   val aquaplane=moisture>.65 && a.tyre.ordinal<3 && speed>55
   val overload=if(aquaplane || (kotlin.math.abs(geometry.bend(a.distance))>.001 && ratio>1.30)) a.overload+dt else (a.overload-dt*2).coerceAtLeast(0.0)
   if(time>5 && overload>(if(aquaplane).45 else .95)+(d.consistency-80).coerceAtLeast(0)*.025){return@map incident(a,if(aquaplane)"lost control on slicks in standing water" else "lost control after sustained cornering overload",if(aquaplane)"controle verloren op slicks in stilstaand water" else "controle verloren door te hoge bochtsnelheid",((ratio-1)*.65).coerceIn(.08,.85))}
   a.copy(overload=overload,distance=advance(a,speed,lane,dt),speed=speed,lane=lane,target=target,action=action,wear=(a.wear+dt*(a.tyre.degradation(moisture)+speed*.000003)*machine.wear*(1.0-(dna.tyreCare-90)*.012)).coerceAtMost(1.0))
  }
  // Reject moves into occupied space, including simultaneous lane changes.
  val accepted=mutableListOf<Agent>()
  proposed.sortedByDescending{it.distance}.forEach { p ->
   val a=old.first{it.id==p.id}
   if(p.finishRank>0 || p.retired || p.recovery>0 || p.pitRemaining>0 || a.pitRemaining>0){accepted.add(p);return@forEach}
   fun occupied(c:Agent)= (accepted+old.filter{b->b.id!=c.id && accepted.none{it.id==b.id}}).any{b->b.id!=c.id && b.pitRemaining<=0 && !b.retired && b.finishRank==0 && kotlin.math.abs(b.lane-c.lane)<2.3 && minOf(gap(c,b),gap(b,c))<6.0}
   var candidate=p
   if(occupied(candidate))candidate=p.copy(distance=advance(a,p.speed,a.lane,dt),lane=a.lane,target=a.lane)
   if(occupied(candidate)){
    val obstacle=(accepted+old.filter{b->accepted.none{it.id==b.id}}).firstOrNull{b->b.id!=a.id && !b.retired && b.finishRank==0 && b.pitRemaining<=0 && kotlin.math.abs(b.lane-candidate.lane)<2.0 && gap(a,b) in 0.01..7.0}
    val closing=if(obstacle==null)0.0 else a.speed-obstacle.speed
    val available=if(obstacle==null)100.0 else (gap(a,obstacle)-5.0).coerceAtLeast(0.0)
    val required=closing.coerceAtLeast(0.0)*.25+closing*closing/24
    candidate=if(time>5 && obstacle!=null && closing>8 && required>available+2 && gap(candidate,obstacle)<5.0)
     incident(a,"contact with "+grid[obstacle.id].name+" after insufficient braking distance","contact met "+grid[obstacle.id].name+" door onvoldoende remweg",(closing/35).coerceIn(.12,.95))
    else a.copy(speed=(a.speed-15*dt).coerceAtLeast(0.0),action="BLOCKED")
   }
   if(control!="GREEN"){
    val front=old.filter{it.id!=a.id && !it.retired && it.finishRank==0 && it.recovery<=0 && it.pitRemaining<=0 && gap(a,it)>0.01}.minByOrNull{gap(a,it)}
    if(front!=null){
     val allowed=(gap(a,front)-.5).coerceAtLeast(0.0)
     if(candidate.distance-a.distance>allowed)candidate=candidate.copy(distance=a.distance+allowed,speed=minOf(candidate.speed,allowed/dt))
    }
   }
   accepted.add(candidate)
  }
  val before=old.sortedByDescending{it.distance}
  cars=accepted.sortedByDescending{p->p.distance}.map{p->
   val prior=old.first{it.id==p.id}
   val lap=kotlin.math.floor(p.distance/length).toInt()
   val crossed=lap>kotlin.math.floor(prior.distance/length).toInt()
   if(p.finishRank>0 || p.retired || p.recovery>0)p
   else if(crossed && prior.pitRemaining<=0 && (lap>=totalLaps || finishCount>0)){
    finishCount++
    offer("finish"+p.id,"CHEQUERED FLAG","GEVLOKTE VLAG",grid[p.id].name+" finishes P"+finishCount,grid[p.id].name+" finisht P"+finishCount,"Confirm the result.","Bevestig de uitslag.",100)
    p.copy(finishRank=finishCount,speed=0.0,action="FINISHED")
   }
   else if(prior.pitRemaining>0 && p.pitRemaining<=0){
    val next=if(wetness.average()>=.12 || p.tyre.ordinal>=3)preferredTyre(p) else if(p.tyre==RaceTyre.HARD)RaceTyre.MEDIUM else if(totalLaps-lap>8)RaceTyre.HARD else RaceTyre.MEDIUM
    offer("exit"+p.id+"-"+p.stops,"PIT EXIT","PIT UIT",grid[p.id].name+" rejoins on fresh "+next.name.lowercase()+" tyres.",grid[p.id].name+" keert terug op nieuwe "+next.label+"-banden.","Watch the gap after the stop.","Let op het verschil na de stop.",75)
    p.copy(tyre=next,wear=0.0,damage=0.0,action="RACE")
   }else if(training==0 && finishCount==0 && control=="GREEN" && lap+1<totalLaps && lap>=0 && prior.distance<(lap+pit.entry)*length && p.distance>=(lap+pit.entry)*length && p.stops<5 && (weatherMismatch(p) || p.damage>.2 || p.wear>=.55+(driverDNA.getValue(grid[p.id].number).strategy-90)*.003 || (p.stops==0 && lap+1>=totalLaps/2 && totalLaps>=6))){
    val service=2.1+random.nextDouble(0.0,1.3)+p.damage*8.0+if(random.nextDouble()<.04)random.nextDouble(2.0,5.0)else 0.0
    offer("pit"+p.id+"-"+lap,"PIT STOP","PITSTOP",grid[p.id].name+" pits after "+lap+" laps on "+p.tyre.name.lowercase()+" tyres.",grid[p.id].name+" maakt een pitstop na "+lap+" ronden op "+p.tyre.label+"-banden.","Follow the positions lost during the stop.","Volg het positieverlies tijdens de stop.",85)
    p.copy(pitRemaining=1.0,pitProgress=0.0,pitService=service,pitServiceTotal=service,stops=p.stops+1,pitLap=lap+1,speed=pit.limit/3.6,action="PIT IN")
   }else p
  }.sortedWith(compareBy<Agent>{if(it.finishRank>0)0 else if(it.retired)2 else 1}.thenBy{if(it.finishRank>0)it.finishRank else 0}.thenByDescending{it.distance})
  cars.take(8).forEachIndexed{i,a->if(before.indexOfFirst{it.id==a.id}>i && time>1){
   alert("pass"+a.id,grid[a.id].name+" → P"+(i+1))
  }}
  cars.take(10).forEachIndexed{i,a->
   if(i>0){
    val b=cars[i-1]
    val g=b.distance-a.distance
    if(g in 0.0..22.0 && a.speed>15 && (a.action=="ATTACK"||kotlin.math.abs(a.lane-b.lane)>2.4)){
     alert("battle"+a.id+"-"+b.id,grid[a.id].name.substringAfterLast(" ")+" / "+grid[b.id].name.substringAfterLast(" ")+" • P"+i+" battle")
    }
   }
  }
  for(a in cars){
   val beforeCar=old.first{it.id==a.id}
   val first=kotlin.math.floor(beforeCar.distance/50).toInt()+1
   val last=kotlin.math.floor(a.distance/50).toInt()
   updateTiming(a,beforeCar,dt,control)
   val marks=crossing.getValue(a.id)
   for(k in first..last){marks[k]=time-dt+dt*((k*50.0-beforeCar.distance)/(a.distance-beforeCar.distance)).coerceIn(0.0,1.0)}
   marks.keys.removeAll{it<last-150}
  }
  strategicAnalysis(old)
  analyse()
  while(events.size>30)events.removeAt(0)
 }
}
@Composable
private fun PhysicsRace(dutch:Boolean,mode:Int=0,onTelemetry:((org.json.JSONObject)->Unit)?=null){
 fun tr(en:String,nl:String)=if(dutch)nl else en
 var seed by rememberSaveable{mutableStateOf(42)}
 var reset by remember{mutableStateOf(0)}
 var laps by rememberSaveable{mutableStateOf(3)}
 var training by rememberSaveable{mutableStateOf(1)}
 var weather by rememberSaveable{mutableStateOf(0)}
 var circuitIndex by rememberSaveable{mutableStateOf(0)}
 val total=if(mode==2)1 else laps
 val engine=remember(seed,reset,mode,training,laps,weather,circuitIndex){RaceEngine(seed,if(mode==2)training else 0,total,if(mode==1)weather else 0,circuits[circuitIndex])}
 var running by remember{mutableStateOf(false)}
 var fast by remember{mutableStateOf(false)}
 var revision by remember{mutableStateOf(0)}
 var assistance by rememberSaveable{mutableStateOf(0)}
 engine.assistance=assistance
 LaunchedEffect(running,fast,engine){
  while(running){
   delay(33)
   repeat(if(fast)4 else 1){engine.tick(1.0/30)}
   revision++
   if(engine.complete)running=false
  }
 }
 val telemetryCallback by rememberUpdatedState(onTelemetry)
 LaunchedEffect(engine){
  while(true){
   telemetryCallback?.invoke(org.json.JSONObject().apply{
    put("circuit",engine.circuit.name);put("seed",seed);put("raceSeconds",engine.time);put("running",running);put("speedMultiplier",if(fast)4 else 1);put("rain",engine.rain);put("yellow",engine.controlFlag=="YELLOW");put("raceControl",engine.controlFlag)
    put("cars",org.json.JSONArray().apply{engine.cars.forEach{a->put(org.json.JSONObject().apply{put("number",grid[a.id].number);put("distance",a.distance);put("lane",a.lane);put("speed",a.speed);put("tyre",a.tyre.label);put("retired",a.retired);put("finishRank",a.finishRank);put("pitRemaining",a.pitRemaining);put("pitProgress",a.pitProgress);put("pitService",a.pitService);val timing=engine.timing.getValue(a.id);put("lastLap",timing.lastLap);put("bestLap",if(timing.bestLap.isFinite())timing.bestLap else org.json.JSONObject.NULL);put("sectors",org.json.JSONArray(timing.sectors.toList()));put("action",a.action)})}})
    put("events",org.json.JSONArray().apply{engine.broadcast.forEach{e->put(org.json.JSONObject().apply{put("key",e.key);put("raceSeconds",e.at);put("en",e.en);put("nl",e.nl)})}})
   })
   delay(500)
  }
 }
 val refresh=revision
 val cars=engine.cars
 val leader=cars.first()
 val done=engine.complete
 val palette=grid.map{d->when(d.number){
  3,6->Color(0xFF488AFF);1,81->Color(0xFFFF922E);16,44->Color(0xFFFF4055);63,12->Color(0xFF56DCCB);14,18->Color(0xFF56C68C);55,23->Color(0xFF80BFFF);10,43->Color(0xFFFF91C8);31,87->Color(0xFFD8D8D8);27,5->Color(0xFFEF8D86);30,41->Color(0xFFB4B8FF);else->Color(0xFFE6C875)
 }}
 Text(if(mode==1)"APEX / CUSTOM GP" else if(mode==2)"APEX / TRAINING" else "APEX LIVE",color=Color(0xFFFF4055),fontWeight=FontWeight.Bold)
 Text(engine.circuit.name+" • "+engine.circuit.length.toInt()+" m",fontWeight=FontWeight.Bold)
 for(row in circuits.indices.chunked(3))Row(horizontalArrangement=Arrangement.spacedBy(4.dp)){
  row.forEach{i->FilterChip(selected=circuitIndex==i,onClick={running=false;circuitIndex=i},label={Text(circuits[i].name,fontSize=10.sp)})}
 }
 Text(tr("Lap ","Ronde ")+((leader.distance/engine.length).toInt()+1).coerceIn(1,total)+" / "+total+"  •  "+if(done) "FINISH" else if(leader.finishRank>0)"CHEQUERED FLAG" else if(engine.time<engine.yellowUntil)"YELLOW" else if(running)"GREEN" else "PAUSED")
 if(mode==1) Row(horizontalArrangement=Arrangement.spacedBy(4.dp)){
  listOf(3,12,25).forEach{n->FilterChip(selected=laps==n,onClick={running=false;laps=n},label={Text("$n L")})}
 }
 if(mode==1) Row(horizontalArrangement=Arrangement.spacedBy(4.dp)){
  listOf(tr("Dry","Droog"),tr("Changing","Wisselend"),tr("Rain","Regen")).forEachIndexed{i,label->FilterChip(selected=weather==i,onClick={running=false;weather=i},label={Text(label)})}
 }
 val flag=when{
  done || leader.finishRank>0->"CHEQUERED"
  engine.controlFlag!="GREEN"->engine.controlFlag
  engine.time==0.0->"GRID"
  else->"GREEN"
 }
 val flagColor=when(flag){"YELLOW","VSC"->Color(0xFFFFD84D);"RED"->Color(0xFFFF4055);"GREEN"->Color(0xFF55D98B);else->Color.White}
 Card(Modifier.fillMaxWidth(),colors=CardDefaults.cardColors(containerColor=Color(0xFF151922),contentColor=Color.White)){
  Row(Modifier.padding(10.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
   Canvas(Modifier.size(64.dp,40.dp)){
    if(flag=="CHEQUERED"){
     for(y in 0..3)for(x in 0..5)drawRect(if((x+y)%2==0)Color.White else Color.Black,topLeft=Offset(x*size.width/6,y*size.height/4),size=androidx.compose.ui.geometry.Size(size.width/6,size.height/4))
    }else if(flag=="GRID"){
     for(x in 0..4)drawCircle(Color(0xFFFF4055),size.width/12,Offset((x+.5f)*size.width/5,size.height/2))
    }else drawRect(flagColor)
   }
   Column{
    Text(when(flag){"CHEQUERED"->tr("CHEQUERED FLAG","GEVLOKTE VLAG");"YELLOW"->tr("YELLOW FLAG","GELE VLAG");"RED"->tr("RED FLAG","RODE VLAG");"VSC"->"VIRTUAL SAFETY CAR";"GRID"->tr("START GRID","STARTOPSTELLING");else->tr("GREEN FLAG","GROENE VLAG")},color=flagColor,fontWeight=FontWeight.Bold)
    Text(when(flag){"CHEQUERED"->tr("Race finish • drivers finish individually","Finish • coureurs finishen individueel");"YELLOW"->tr("Danger • slow down, no overtaking","Gevaar • vertraag, niet inhalen");"RED"->tr("Race suspended","Race onderbroken");"VSC"->tr("Reduced speed • no overtaking","Lagere snelheid • niet inhalen");"GRID"->tr("Ready to start","Klaar voor de start");else->tr("Track clear • racing permitted","Baan vrij • racen toegestaan")},fontSize=12.sp)
   }
  }
 }
 Text(tr("Rain ","Regen ")+(engine.rain*100).toInt()+"% • "+tr("Track water ","Baanwater ")+engine.wetness.joinToString(" / "){(it*100).toInt().toString()+"%"},fontSize=12.sp)
 if(mode==2){
  Row(horizontalArrangement=Arrangement.spacedBy(4.dp)){
   FilterChip(selected=training==1,onClick={running=false;training=1},label={Text(tr("Close battle","Duel"))})
   FilterChip(selected=training==2,onClick={running=false;training=2},label={Text(tr("Final sector","Laatste sector"))})
  }
  Text(tr("Commentate on the developing battle; the outcome is not scripted.","Geef commentaar op het duel; de uitslag ligt niet vast."),fontSize=12.sp)
 }
 Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){
  Button(onClick={running=!running},enabled=!done,colors=ButtonDefaults.buttonColors(containerColor=Color(0xFFFF4055),contentColor=Color.White)){Text(if(running)tr("Pause","Pauze")else tr("Play","Start"))}
  OutlinedButton(onClick={running=false;reset++}){Text(tr("Replay","Herhaal"))}
  TextButton(onClick={running=false;seed=kotlin.random.Random.nextInt(1,Int.MAX_VALUE)}){Text(tr("New","Nieuw"))}
  FilterChip(selected=fast,onClick={fast=!fast},label={Text("4×")})
 }
 val mapPanel:@Composable ()->Unit={
 Card(Modifier.fillMaxWidth(),colors=CardDefaults.cardColors(containerColor=Color(0xFF151922),contentColor=Color.White)){
  Column(Modifier.padding(8.dp)){
   Canvas(Modifier.fillMaxWidth().height(320.dp)){
    val w=size.width;val h=size.height
    val side=minOf(w,h)
    val track=physicsTrack(side,side,engine.circuit).apply{translate(Offset((w-side)/2,(h-side)/2))}
    drawPath(track,Color(0xFF080B10),style=Stroke(9.dp.toPx(),cap=StrokeCap.Round,join=StrokeJoin.Round))
    drawPath(track,if(engine.wetness.average()>.35)Color(0xFF435B70)else Color(0xFF657181),style=Stroke(6.dp.toPx(),cap=StrokeCap.Round,join=StrokeJoin.Round))
    val m=PathMeasure();m.setPath(track,true)
    val start=m.getPosition(0f);val tangent0=m.getTangent(0f)
    val normal=Offset(-tangent0.y,tangent0.x)
    val profile=pitProfile(engine.circuit)
    val pitPath=pitGeometry(m,engine.circuit,side)
    val pitBox=start+normal*(profile.side*profile.offset*side)
    val pm=PathMeasure();pm.setPath(pitPath,false)
    fun pitPoint(t:Float):Offset=pm.getPosition(pm.length*t.coerceIn(0f,1f))
    drawPath(pitPath,Color(0xFF080B10),style=Stroke(7.dp.toPx(),cap=StrokeCap.Round,join=StrokeJoin.Round))
    drawPath(pitPath,Color(0xFF354D60),style=Stroke(4.dp.toPx(),cap=StrokeCap.Round,join=StrokeJoin.Round))
    drawPath(pitPath,Color(0xFF35B6CE),style=Stroke(1.dp.toPx(),cap=StrokeCap.Round,join=StrokeJoin.Round))
    val teamColors=listOf(0xFFFF922E,0xFF488AFF,0xFFFF4055,0xFF56DCCB,0xFF56C68C,0xFF80BFFF,0xFFFF91C8,0xFFD8D8D8,0xFFEF8D86,0xFFB4B8FF,0xFFE6C875)
    for(team in 0..10){
     val t=.25f+team*.05f
     val bay=pitPoint(t)
     val direction=pm.getTangent(pm.length*t)
     val outward=Offset(-direction.y,direction.x).let{if((it.x*normal.x+it.y*normal.y)*profile.side>=0)it else it*-1f}
     val edge=bay+outward*3.dp.toPx()
     val back=bay+outward*8.dp.toPx()
     val half=direction*2.dp.toPx()
     val garage=Path().apply{moveTo((edge-half).x,(edge-half).y);lineTo((edge+half).x,(edge+half).y);lineTo((back+half).x,(back+half).y);lineTo((back-half).x,(back-half).y);close()}
     drawPath(garage,Color(teamColors[team]))
     drawPath(garage,Color(0xFF10151B),style=Stroke(1.dp.toPx()))
    }
    for(i in 0..5){
     val from=start+normal*((i-3)*2.dp.toPx())
     val to=from+normal*2.dp.toPx()
     drawLine(if(i%2==0)Color.White else Color.Black,from,to,strokeWidth=3.dp.toPx())
    }
    val labelPaint=android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply{color=android.graphics.Color.WHITE;textSize=10.sp.toPx();isFakeBoldText=true}
    drawContext.canvas.nativeCanvas.drawText("S/F",start.x+7.dp.toPx(),start.y-7.dp.toPx(),labelPaint)
    drawContext.canvas.nativeCanvas.drawText("PIT LANE",pitBox.x+normal.x*profile.side*12.dp.toPx(),pitBox.y+normal.y*profile.side*12.dp.toPx(),labelPaint)
    cars.asReversed().forEach{a->
     if(a.retired || a.finishRank>0)return@forEach
     val dist=(((a.distance%engine.length+engine.length)%engine.length)/engine.length).toFloat()*m.length
     val pos=m.getPosition(dist);val tangent=m.getTangent(dist)
     val lateral=Offset(-tangent.y,tangent.x)*(a.lane.toFloat()*.65.dp.toPx())
     val center=if(a.pitRemaining<=0)pos+lateral else pitPoint(a.pitProgress.toFloat())
     val angle=kotlin.math.atan2(tangent.y,tangent.x)*180f/kotlin.math.PI.toFloat()
     val raceNumber=grid[a.id].number
     drawCircle(Color(0xFF080B10),5.5.dp.toPx(),center)
     drawCircle(palette[a.id%palette.size],4.5.dp.toPx(),center)
     drawContext.canvas.nativeCanvas.drawText(raceNumber.toString(),center.x,center.y+2.dp.toPx(),android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply{color=android.graphics.Color.BLACK;textSize=6.sp.toPx();textAlign=android.graphics.Paint.Align.CENTER;isFakeBoldText=true})

    }
   }
   Text(tr("2026 race numbers • simulated race","Startnummers 2026 • gesimuleerde race"),fontSize=12.sp)
  }
 }

 }
 val producerPanel:@Composable ()->Unit={
 Card(Modifier.fillMaxWidth(),colors=CardDefaults.cardColors(containerColor=Color(0xFF151922),contentColor=Color.White)){
  Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
   Text(tr("APEX PRODUCER","APEX REGIE"),color=Color(0xFFFF4055),fontWeight=FontWeight.Bold)
   Row(horizontalArrangement=Arrangement.spacedBy(4.dp)){
    listOf("Rookie","Pro","Expert").forEachIndexed{i,label->FilterChip(selected=assistance==i,onClick={assistance=i},label={Text(label)})}
   }
   if(engine.broadcast.isEmpty())Text(tr("Introduce the grid and watch the opening battles.","Introduceer de startopstelling en bekijk de eerste duels."),fontSize=13.sp)
   engine.broadcast.lastOrNull()?.let{hint->
    Text(if(dutch)hint.titleNl else hint.title,color=if(hint.score>=80)Color(0xFFFFB34F)else Color(0xFF65B9FF),fontWeight=FontWeight.Bold,fontSize=11.sp)
    Text(if(dutch)hint.nl else hint.en,fontSize=14.sp)
    if(assistance==0)Text(if(dutch)hint.tipNl else hint.tipEn,color=Color(0xFFABB5C4),fontSize=12.sp)
    Text(tr("Race time ","Racetijd ")+hint.at.toInt()+"s",color=Color(0xFFABB5C4),fontSize=10.sp)
   }
   engine.broadcast.dropLast(1).takeLast(2).asReversed().forEach{hint->
    Text((hint.at.toInt().toString()+"s • ")+(if(dutch)hint.nl else hint.en),color=Color(0xFFABB5C4),fontSize=11.sp)
   }
  }
 }

 Text(tr("LIVE EVENTS","LIVE GEBEURTENISSEN"),color=Color(0xFFFF4055),fontWeight=FontWeight.Bold)
 engine.events.takeLast(3).asReversed().forEach{Text(it,fontSize=13.sp)}
 if(engine.events.isEmpty())Text(tr("Watch the start and developing battles.","Bekijk de start en de duels."))

 }
 val timingPanel:@Composable ()->Unit={
 Text(tr("TIMING TOWER","TIJDWAARNEMING"),color=Color(0xFFFF4055),fontWeight=FontWeight.Bold)
 engine.fastestDriver?.let{Text(tr("FASTEST LAP ","SNELSTE RONDE ")+grid[it].name+" • "+lapTime(engine.fastestLap),color=Color(0xFFC26BFF),fontWeight=FontWeight.Bold,fontSize=12.sp)}
 cars.forEachIndexed{i,a->
  Row(Modifier.fillMaxWidth().background(if(i%2==0)Color(0xFF202630)else Color(0xFF151922)).padding(5.dp),verticalAlignment=Alignment.CenterVertically){
   Text("P"+(i+1),Modifier.width(30.dp),color=Color.White,fontSize=11.sp)
   Box(Modifier.size(24.dp).background(palette[a.id%palette.size],androidx.compose.foundation.shape.CircleShape),contentAlignment=Alignment.Center){Text(grid[a.id].number.toString(),color=Color.Black,fontSize=12.sp,fontWeight=FontWeight.Bold)}
   Spacer(Modifier.width(6.dp))
   Text(grid[a.id].name.substringAfterLast(" "),Modifier.weight(1.6f),color=Color.White,fontSize=13.sp)
   Column(Modifier.weight(1.2f)){
    Text(if(a.finishRank>0)"FIN" else engine.interval(a,cars.first()),color=Color.White,fontSize=10.sp)
    Text(if(i==0)"" else engine.interval(a,cars[i-1]),color=Color(0xFFABB5C4),fontSize=9.sp)
   }
   Box(Modifier.size(19.dp).background(when(a.tyre){RaceTyre.SOFT->Color(0xFFFF4055);RaceTyre.MEDIUM->Color(0xFFFFD84D);RaceTyre.HARD->Color.White;RaceTyre.INTERMEDIATE->Color(0xFF55D98B);RaceTyre.WET->Color(0xFF65B9FF)},androidx.compose.foundation.shape.CircleShape),contentAlignment=Alignment.Center){Text(a.tyre.label,color=Color.Black,fontSize=10.sp,fontWeight=FontWeight.Bold)}
   Text(if(a.finishRank>0)"FIN P"+a.finishRank else if(a.retired)"DNF" else if(a.recovery>0)"INCIDENT" else if(a.pitRemaining>0)a.action+if(a.action=="SERVICE")" "+a.pitService.toInt()+"s" else "" else if(a.damage>0)"DMG "+(a.damage*100).toInt()+"%" else (a.wear*100).toInt().toString()+"% / "+a.stops,Modifier.weight(1.1f),color=if(a.action=="ATTACK")Color(0xFF55D98B)else Color(0xFFABB5C4),fontSize=9.sp)
  }
  val t=engine.timing.getValue(a.id)
  Row(Modifier.fillMaxWidth().padding(start=36.dp,end=5.dp,bottom=3.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(4.dp)){
   for(sector in 0..2){
    val color=when(t.colors[sector]){2->Color(0xFFC26BFF);1->Color(0xFF55D98B);0->Color(0xFFFFD84D);else->Color(0xFF48515E)}
    Box(Modifier.width(20.dp).height(5.dp).background(color))
   }
   Text("L "+lapTime(t.lastLap),color=Color(0xFFABB5C4),fontSize=10.sp)
   Text("PB "+lapTime(t.bestLap),color=Color(0xFFABB5C4),fontSize=10.sp)
   Text("T "+((a.distance-engine.strategy.getValue(a.id).tyreStart)/engine.length).toInt().coerceAtLeast(0)+"L",color=Color(0xFFABB5C4),fontSize=10.sp)
  }
 }

 }
 BoxWithConstraints(Modifier.fillMaxWidth()){
  if(maxWidth>=650.dp){
   Row(horizontalArrangement=Arrangement.spacedBy(12.dp)){
    Column(Modifier.weight(1.4f),verticalArrangement=Arrangement.spacedBy(8.dp)){mapPanel();producerPanel()}
    Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)){timingPanel()}
   }
  }else{
   Column(verticalArrangement=Arrangement.spacedBy(10.dp)){mapPanel();producerPanel();timingPanel()}
  }
 }
 if(engine.incidentLog.isNotEmpty()) { Text(tr("INCIDENT LOG","INCIDENTLOG"),fontWeight=FontWeight.Bold);engine.incidentLog.takeLast(4).forEach{Text(it,fontSize=11.sp)} }
 Text(tr("S/M/H/I/W = tyre compound • wear % / stops. Pit stops use a simplified time-loss model.","S/M/H = bandentype • slijtage % / stops. Pitstops gebruiken een vereenvoudigd tijdverliesmodel."),fontSize=11.sp)
}

// Provisional designer estimates, not measured F1 statistics. Calibrate against clean laps and teammate comparisons.
private data class DriverDNA(val qualifying:Int,val aggression:Int,val defence:Int,val tyreCare:Int,val strategy:Int,val launch:Int)
private val driverDNA=mapOf(
3 to DriverDNA(98,97,96,94,96,95),
1 to DriverDNA(97,89,90,92,91,89),
81 to DriverDNA(96,93,92,93,94,92),
16 to DriverDNA(99,92,91,91,93,91),
44 to DriverDNA(96,91,95,99,97,94),
63 to DriverDNA(97,90,94,94,94,93),
14 to DriverDNA(95,94,99,98,99,96),
55 to DriverDNA(94,87,94,96,97,93),
23 to DriverDNA(92,87,95,93,94,91),
10 to DriverDNA(92,88,91,91,92,90),
31 to DriverDNA(91,94,95,90,90,91),
27 to DriverDNA(94,86,92,93,93,90),
41 to DriverDNA(88,90,86,85,85,87),
18 to DriverDNA(87,85,87,88,87,91),
87 to DriverDNA(89,91,88,87,87,88),
12 to DriverDNA(94,92,88,88,89,89),
6 to DriverDNA(91,92,89,89,88,90),
30 to DriverDNA(89,95,92,87,88,89),
5 to DriverDNA(89,87,89,90,90,88),
43 to DriverDNA(89,92,87,86,87,88),
11 to DriverDNA(91,90,94,97,94,92),
77 to DriverDNA(94,84,89,92,94,89)
)
private data class CarDNA(val acceleration:Double,val straight:Double,val grip:Double,val wear:Double)
private val carDNA=mapOf(
1 to CarDNA(1.020,1.010,1.025,0.970),
81 to CarDNA(1.020,1.010,1.025,0.970),
3 to CarDNA(1.010,1.020,1.010,1.010),
6 to CarDNA(1.010,1.020,1.010,1.010),
16 to CarDNA(1.020,1.015,1.005,1.020),
44 to CarDNA(1.020,1.015,1.005,1.020),
63 to CarDNA(1.010,1.010,1.015,1.000),
12 to CarDNA(1.010,1.010,1.015,1.000),
14 to CarDNA(0.980,0.990,0.990,1.020),
18 to CarDNA(0.980,0.990,0.990,1.020),
55 to CarDNA(0.980,1.010,0.980,1.030),
23 to CarDNA(0.980,1.010,0.980,1.030),
10 to CarDNA(0.970,0.990,0.980,1.020),
43 to CarDNA(0.970,0.990,0.980,1.020),
31 to CarDNA(0.980,0.990,0.980,1.010),
87 to CarDNA(0.980,0.990,0.980,1.010),
27 to CarDNA(0.970,0.980,0.980,1.030),
5 to CarDNA(0.970,0.980,0.980,1.030),
30 to CarDNA(0.980,0.990,0.990,1.010),
41 to CarDNA(0.980,0.990,0.990,1.010),
11 to CarDNA(0.960,0.980,0.970,1.040),
77 to CarDNA(0.960,0.980,0.970,1.040)
)

private data class LabResult(val circuit:String,val weather:Int,val seed:Int,val complete:Boolean,val finished:Int,val retired:Int,val incidents:Int,val corners:Int,val fastest:Double,val stops:Int,val violations:Int,val seconds:Double,val events:List<org.json.JSONObject>,val pitWarnings:Int,val bins:List<Double>,val profile:String)
@Composable
private fun SimulationLab(dutch:Boolean){
 fun tr(en:String,nl:String)=if(dutch)nl else en
 val scope=rememberCoroutineScope()
 var job by remember{mutableStateOf<kotlinx.coroutines.Job?>(null)}
 var running by remember{mutableStateOf(false)}
 var allWeather by rememberSaveable{mutableStateOf(false)}
 var seeds by rememberSaveable{mutableStateOf(1)}
 var comparison by rememberSaveable{mutableStateOf(false)}
 var batchTotal by remember{mutableStateOf(0)}
 var results by remember{mutableStateOf(emptyList<LabResult>())}
 var error by remember{mutableStateOf<String?>(null)}
 val context=androidx.compose.ui.platform.LocalContext.current
 val export=androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.CreateDocument("application/json")){uri->
  if(uri!=null){val snapshot=results;scope.launch{try{withContext(Dispatchers.IO){context.contentResolver.openOutputStream(uri)?.use{it.write(labReport(snapshot).toString(2).toByteArray(Charsets.UTF_8))}?:throw java.io.IOException("Cannot open report")}}catch(e:Exception){error=e.message}}}
 }
 val total=circuits.size*seeds*(if(allWeather)3 else 1)*(if(comparison)3 else 1)
 Text("APEX SIM LAB",color=Color(0xFF35B6CE),fontWeight=FontWeight.Bold,fontSize=24.sp)
 FilterChip(selected=comparison,onClick={comparison=!comparison},enabled=!running,label={Text(tr("Compare physics profiles","Vergelijk fysicaprofielen"))})
 if(comparison)Text(tr("Baseline / Cautious / Balanced • identical seeds, experimental profiles only","Baseline / Voorzichtig / Gebalanceerd • gelijke seeds, alleen experimentele profielen"),fontSize=12.sp)
 Text(tr("Deterministic three-lap races • actual race engine • fixed 30 Hz","Reproduceerbare races van drie ronden • echte race-engine • 30 Hz"))
 Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){
  FilterChip(selected=!allWeather,onClick={allWeather=false},enabled=!running,label={Text(tr("Dry","Droog"))})
  FilterChip(selected=allWeather,onClick={allWeather=true},enabled=!running,label={Text(tr("All weather","Alle weersomstandigheden"))})
 }
 Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){
  for(n in listOf(1,3,5))FilterChip(selected=seeds==n,onClick={seeds=n},enabled=!running,label={Text("$n seeds")})
 }
 Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
  Button(enabled=!running,onClick={
   results=emptyList();error=null;running=true;batchTotal=total
   val profiles=if(comparison)PhysicsProfile.values().toList()else listOf(PhysicsProfile.BASELINE)
   val count=seeds;val weather=if(allWeather)listOf(0,1,2)else listOf(0)
   job=scope.launch{
    try{
     for(c in circuits)for(w in weather)for(seed in 1..count)for(profile in profiles){
      val result=withContext(Dispatchers.Default){
       val e=RaceEngine(seed,0,3,w,c,profile)
       e.diagnosticsEnabled=true
       val bins=DoubleArray(100)
       val stalled=mutableMapOf<Int,Int>()
       val warned=mutableSetOf<Int>()
       var pitWarnings=0
       var violations=0
       var ticks=0
       while(!e.complete && e.time<1800 && ticks<54000){
        if(ticks%120==0)ensureActive()
        val previous=e.cars.associateBy{it.id}
        e.tick(1.0/30.0);ticks++
        for(a in e.cars){
         val prior=previous.getValue(a.id)
         if(a.pitRemaining>0 && prior.pitRemaining>0 && kotlin.math.abs(a.pitProgress-prior.pitProgress)<.000001 && e.controlFlag=="GREEN"){
          val n=(stalled[a.id]?:0)+1;stalled[a.id]=n
          if(n>=900 && warned.add(a.id))pitWarnings++
         }else{stalled.remove(a.id);warned.remove(a.id)}
         if(a.pitRemaining<=0 && !a.retired && a.finishRank==0){val b=(((a.distance%e.length+e.length)%e.length)/e.length*100).toInt().coerceIn(0,99);bins[b]=maxOf(bins[b],a.speed*3.6)}
         if(!a.distance.isFinite() || !a.speed.isFinite() || a.speed<0 || a.distance<prior.distance-.1 || a.wear !in 0.0..1.0)violations++
        }
       }
       val ranks=e.cars.map{it.finishRank}.filter{it>0}
       if(ranks.sorted()!=(1..ranks.size).toList())violations++
       LabResult(c.name,w,seed,e.complete,ranks.size,e.cars.count{it.retired},e.totalIncidents,e.cornerIncidents,e.fastestLap,e.cars.sumOf{it.stops},violations,e.time,e.diagnosticEvents.toList(),pitWarnings,bins.toList(),profile.name)
      }
      results=results+result
     }
    }catch(e:kotlinx.coroutines.CancellationException){throw e}
    catch(e:Exception){error=e.message?:e.javaClass.simpleName}
    finally{running=false}
   }
  }){Text(tr("Run batch","Start batch"))}
  OutlinedButton(enabled=running,onClick={job?.cancel()}){Text(tr("Cancel","Annuleren"))}
 }
 LinearProgressIndicator(progress={results.size.toFloat()/(if(batchTotal>0)batchTotal else total).coerceAtLeast(1)},modifier=Modifier.fillMaxWidth())
 Text("${results.size} / ${if(batchTotal>0)batchTotal else total}")
 error?.let{Text(it,color=MaterialTheme.colorScheme.error)}
 if(results.isNotEmpty()){
  OutlinedButton(onClick={export.launch("apex-simulation-report.json")}){Text(tr("Export JSON report","Exporteer JSON-rapport"))}
  Text(tr("Pit stall warnings","Pitstraat blokkades")+": "+results.sumOf{it.pitWarnings})
  Text(tr("Completed races","Voltooide races")+": ${results.count{it.complete}} / ${results.size}")
  Text(tr("Finished drivers","Gefinishte coureurs")+": ${results.sumOf{it.finished}} / ${results.size*grid.size}")
  Text(tr("Incidents","Incidenten")+": ${results.sumOf{it.incidents}} • "+tr("Cornering","Bochten")+": ${results.sumOf{it.corners}}")
  Text(tr("Physics violations","Fysicafouten")+": ${results.sumOf{it.violations}}",color=if(results.any{it.violations>0})Color(0xFFFF4055)else Color(0xFF55D98B))
  val matched=results.groupBy{Triple(it.circuit,it.weather,it.seed)}.values.filter{g->g.map{it.profile}.toSet().size==3}.flatten()
  if(matched.isNotEmpty()){
   Text(tr("Matched comparison","Gepaarde vergelijking"),fontWeight=FontWeight.Bold)
   for((name,group) in matched.groupBy{it.profile}){
    val laps=group.map{it.fastest}.filter{it.isFinite()}
    Text("$name • FIN ${group.sumOf{it.finished}}/${group.size*grid.size} • INC ${group.sumOf{it.incidents}} • COR ${group.sumOf{it.corners}} • PIT WARN ${group.sumOf{it.pitWarnings}} • ERR ${group.sumOf{it.violations}} • TIMEOUT ${group.count{!it.complete}} • FL ${lapTime(laps.average())}",fontSize=12.sp)
   }
   Text(tr("Compare safety and pace together. No profile is automatically promoted.","Vergelijk veiligheid en tempo samen. Geen profiel wordt automatisch geactiveerd."),fontSize=12.sp)
  }
  for(r in results){
   HorizontalDivider()
   Text(r.circuit+" • "+listOf(tr("Dry","Droog"),tr("Changing","Wisselend"),tr("Wet","Nat"))[r.weather]+" • seed "+r.seed+" • "+r.profile,fontWeight=FontWeight.Bold)
   Text("FIN ${r.finished} / DNF ${r.retired} • INC ${r.incidents} • COR ${r.corners} • PIT ${r.stops}",fontSize=12.sp)
   if(r.events.isNotEmpty()){
    val hotspots=r.events.groupingBy{(it.optDouble("distance",0.0)/50).toInt()*50}.eachCount().entries.sortedByDescending{it.value}.take(3)
    Text(tr("Hotspots","Probleemzones")+": "+hotspots.joinToString{ "${it.key}m (${it.value})" },fontSize=12.sp)
   }
   Text("FL "+lapTime(r.fastest)+" • "+(if(r.complete)tr("Complete","Voltooid")else tr("TIMEOUT","TIJDSLIMIET"))+" • ${r.violations} "+tr("violations","fouten"),fontSize=12.sp)
  }
 }
}

private fun labReport(results:List<LabResult>)=org.json.JSONObject().apply{
 put("schema",2);put("physicsHz",30);put("laps",3)
 put("notes","Distance is measured from the schematic circuit start; nominal corner limit excludes driver and car modifiers. Speed bins are observed maxima, not target speeds. Pit stall warnings are not confirmed deadlocks.")
 put("races",org.json.JSONArray().apply{for(r in results)put(org.json.JSONObject().apply{
  put("profile",r.profile);put("circuit",r.circuit);put("weather",r.weather);put("seed",r.seed);put("complete",r.complete)
  put("finished",r.finished);put("retired",r.retired);put("incidents",r.incidents);put("cornerIncidents",r.corners)
  put("fastestLapSeconds",if(r.fastest.isFinite())r.fastest else org.json.JSONObject.NULL)
  put("stops",r.stops);put("violations",r.violations);put("seconds",r.seconds);put("pitStallWarnings",r.pitWarnings)
  put("incidentEvents",org.json.JSONArray(r.events));put("maxSpeedKmhByTrackPercent",org.json.JSONArray(r.bins))
 })})
}

@Composable
internal fun ReplayCircuit(frame:org.json.JSONObject,next:org.json.JSONObject?,fraction:Float){
 val circuit=circuits.firstOrNull{it.name==frame.optString("circuit")}?:return
 val cars=frame.optJSONArray("cars")?:return
 val future=next?.optJSONArray("cars")
 Canvas(Modifier.fillMaxWidth().height(220.dp)){
  val track=physicsTrack(size.width,size.height,circuit)
  val measure=PathMeasure();measure.setPath(track,true)
  val pit=pitGeometry(measure,circuit,minOf(size.width,size.height)*.82f)
  val pm=PathMeasure();pm.setPath(pit,false)
  drawPath(track,Color(0xFF414858),style=Stroke(9.dp.toPx(),cap=StrokeCap.Round,join=StrokeJoin.Round))
  drawPath(pit,Color(0xFF747C90),style=Stroke(2.dp.toPx()))
  for(i in 0 until cars.length()){
   val a=cars.optJSONObject(i)?:continue
   if(a.optBoolean("retired")||a.optInt("finishRank")>0)continue
   val number=a.optInt("number")
   val b=if(future==null)null else (0 until future.length()).mapNotNull{future.optJSONObject(it)}.firstOrNull{it.optInt("number")==number}
   val d=a.optDouble("distance",0.0)
   val inPit=a.optDouble("pitRemaining",0.0)>0
   val interpolate=b!=null && !b.optBoolean("retired") && (b.optDouble("pitRemaining",0.0)>0)==inPit
   val distance=if(interpolate)d+(b!!.optDouble("distance",d)-d)*fraction else d
   val lane=a.optDouble("lane",0.0)
   val lateral=if(interpolate)lane+(b!!.optDouble("lane",lane)-lane)*fraction else lane
   val pos=if(inPit){
    val progress=a.optDouble("pitProgress",0.0)
    val t=if(interpolate)progress+(b!!.optDouble("pitProgress",progress)-progress)*fraction else progress
    pm.getPosition((t.coerceIn(0.0,1.0)*pm.length).toFloat())
   }else{
    val at=(((distance%circuit.length+circuit.length)%circuit.length)/circuit.length*measure.length).toFloat()
    val tangent=measure.getTangent(at)
    measure.getPosition(at)+Offset(-tangent.y,tangent.x)*(lateral.toFloat()*.65f.dp.toPx())
   }
   val color=when(number){3,6->Color(0xFF488AFF);1,81->Color(0xFFFF922E);16,44->Color(0xFFFF4055);63,12->Color(0xFF56DCCB);14,18->Color(0xFF56C68C);else->Color(0xFFD8B4FE)}
   drawCircle(Color(0xFF151126),5.dp.toPx(),pos)
   drawCircle(color,3.8.dp.toPx(),pos)
  }
 }
}
