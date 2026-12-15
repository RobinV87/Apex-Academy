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
internal fun RaceScenarios(dutch:Boolean) {
 fun tr(en:String,nl:String)=if(dutch) nl else en
 var mode by rememberSaveable { mutableStateOf(0) }
 Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
 FilterChip(selected=mode==0,onClick={mode=0},label={Text(tr("Live Race","Live race"))})
 FilterChip(selected=mode==1,onClick={mode=1},label={Text(tr("Custom GP","Eigen GP"))})
 FilterChip(selected=mode==2,onClick={mode=2},label={Text(tr("Training","Training"))})
 }
 var legacy by rememberSaveable { mutableStateOf(false) }
 if(mode==2) {
  TextButton(onClick={legacy=!legacy}){Text(if(legacy)tr("Physics training","Fysicatraining")else tr("Classic exercises","Klassieke oefeningen"))}
 }
 if(mode!=2 || !legacy){key(mode){PhysicsRace(dutch,mode)};return}
 var choice by rememberSaveable { mutableStateOf(0) }
 var step by rememberSaveable { mutableStateOf(0) }
 var playing by remember { mutableStateOf(false) }
 val scenario=scenarios[choice]
 val current=scenario.frames[step]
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

private data class Agent(val id:Int,val distance:Double,val speed:Double,val lane:Double,val target:Double,val action:String,val wear:Double=0.0)
private fun physicsTrack(w:Float,h:Float):Path {
 return Path().apply{
     moveTo(w*.18f,h*.77f);lineTo(w*.70f,h*.77f)
     cubicTo(w*.92f,h*.77f,w*.96f,h*.55f,w*.82f,h*.46f)
     lineTo(w*.63f,h*.35f);cubicTo(w*.55f,h*.28f,w*.73f,h*.12f,w*.56f,h*.12f)
     lineTo(w*.26f,h*.12f);cubicTo(w*.08f,h*.12f,w*.08f,h*.30f,w*.23f,h*.38f)
     lineTo(w*.39f,h*.48f);cubicTo(w*.48f,h*.58f,w*.32f,h*.63f,w*.18f,h*.60f)
     cubicTo(w*.04f,h*.57f,w*.04f,h*.77f,w*.18f,h*.77f);close()
    }
}
private class TrackGeometry(val length:Double) {
 private val count=1024
 private val curvature=DoubleArray(count)
 init {
  val m=PathMeasure();m.setPath(physicsTrack(1000f,1000f),true)
  val step=m.length/count
  for(i in 0 until count){
   val a=m.getTangent(((i-2+count)%count)*step)
   val b=m.getTangent(((i+2)%count)*step)
   val angle=kotlin.math.atan2((a.x*b.y-a.y*b.x).toDouble(),(a.x*b.x+a.y*b.y).toDouble())
   curvature[i]=angle/(4*length/count)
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

private class RaceEngine(seed:Int,private val training:Int=0) {
 val length=3200.0
 private val geometry=TrackGeometry(length)
 private val random=kotlin.random.Random(seed)
 var cars=grid.indices.shuffled(random).mapIndexed { i,id -> Agent(id,-i/2*9.0,0.0,if(i%2==0)-3.0 else 3.0,if(i%2==0)-3.0 else 3.0,"GRID") }
 init { if(training==1) cars=cars.mapIndexed{i,a->a.copy(distance=length*.45-i*10.0,speed=42.0,lane=if(i==1)3.0 else -3.0,target=if(i==1)3.0 else -3.0)}; if(training==2) cars=cars.mapIndexed{i,a->a.copy(distance=length*.85-i*12.0,speed=48.0)} }
 var time=0.0
 data class Broadcast(val title:String,val en:String,val nl:String,val tipEn:String,val tipNl:String,val at:Double)
 val broadcast=mutableListOf<Broadcast>()
 private val initialRanks=cars.sortedByDescending{it.distance}.mapIndexed{i,a->a.id to i+1}.toMap()
 private data class Snapshot(val time:Double,val ranks:Map<Int,Int>,val gaps:Map<Pair<Int,Int>,Double>)
 private val history=mutableListOf<Snapshot>()
 private val broadcastCooldown=mutableMapOf<String,Double>()
 private var nextSample=1.0
 private fun publish(key:String,title:String,en:String,nl:String,tipEn:String,tipNl:String){
  if(time-(broadcastCooldown[key]?:-100.0)<20.0)return
  broadcastCooldown[key]=time
  broadcast.add(Broadcast(title,en,nl,tipEn,tipNl,time))
  while(broadcast.size>12)broadcast.removeAt(0)
 }
 private fun analyse(){
  if(time<nextSample)return
  nextSample=time+1.0
  val ranks=cars.mapIndexed{i,a->a.id to i+1}.toMap()
  val gaps=mutableMapOf<Pair<Int,Int>,Double>()
  for(i in 1 until cars.size){
   val a=cars[i];val b=cars[i-1]
   if(a.speed>10 && b.speed>10 && b.distance-a.distance<length){
    gaps[a.id to b.id]=(b.distance-a.distance)/b.speed
   }
  }
  val previous=history.firstOrNull{time-it.time in 19.0..22.0}
  val mover=cars.maxByOrNull{a->(initialRanks[a.id]?:1)-(ranks[a.id]?:1)}
  if(mover!=null){
   val from=initialRanks.getValue(mover.id);val to=ranks.getValue(mover.id);val gain=from-to
   if(gain>=2 && time>5)publish("grid"+mover.id+"-"+gain,"POSITION GAIN",grid[mover.id].name+" has gained "+gain+" positions: P"+from+" to P"+to+" since the start.",grid[mover.id].name+" heeft "+gain+" plaatsen gewonnen: P"+from+" naar P"+to+".","Explain how this changes their race.","Leg uit wat dit betekent voor de race.")
  }
  if(previous!=null){
   val closing=gaps.entries.mapNotNull{e->previous.gaps[e.key]?.let{old->Triple(e.key,old-e.value,e.value)}}.filter{it.second>=.5}.maxByOrNull{it.second}
   if(closing!=null){
    val (pair,gain,current)=closing
    val a=grid[pair.first].name;val b=grid[pair.second].name
    val amount=String.format(java.util.Locale.US,"%.1f",gain)
    val gapNow=String.format(java.util.Locale.US,"%.1f",current)
    publish("closing"+pair,"CLOSING GAP",a+" has gained approximately "+amount+"s on "+b+" in the last 20s. Estimated gap: "+gapNow+"s.",a+" heeft ongeveer "+amount+"s gewonnen op "+b+" in de laatste 20s. Geschat verschil: "+gapNow+"s.","Describe the pressure and possible next move.","Beschrijf de druk en mogelijke volgende actie.")
   }
  }
  val battle=gaps.entries.filter{it.value in 0.0..0.8}.minByOrNull{ranks[it.key.first]?:99}
  if(battle!=null && time>5){
   val a=grid[battle.key.first].name;val b=grid[battle.key.second].name
   val pos=ranks.getValue(battle.key.second)
   publish("duel"+battle.key,"CLOSE BATTLE",a+" is within an estimated 0.8s of "+b+" for P"+pos+".",a+" zit op naar schatting minder dan 0,8s van "+b+" voor P"+pos+".","Watch their lines into the next corner.","Let op hun lijnen in de volgende bocht.")
  }
  history.add(Snapshot(time,ranks,gaps))
  while(history.isNotEmpty() && time-history.first().time>23)history.removeAt(0)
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
  time+=dt
  val old=cars
  val proposed=old.map { a ->
   val d=grid[a.id]
   val ahead=old.filter{it.id!=a.id && kotlin.math.abs(it.lane-a.lane)<2.4 && gap(a,it)>0.01}.minByOrNull{gap(a,it)}
   val g=ahead?.let{gap(a,it)}?:length
   val grip=1.0-a.wear*.22
   val base=limit(a.distance,a.lane,grip)*(0.88+(d.pace+d.car-170)*.004)
   var desired=base
   for(k in 1..8){
    val look=k*20.0
    val corner=limit(a.distance+look,a.lane,grip)
    desired=minOf(desired,kotlin.math.sqrt(corner*corner+2*10.0*grip*look*geometry.scale(a.distance+look/2,a.lane)))
   }
   if(ahead!=null && g in 9.0..45.0){
    desired*=if(limit(a.distance)>65)1.035 else .96
   }
   var target=a.target
   var action=if(ahead!=null && g in 9.0..45.0 && limit(a.distance)>65)"SLIPSTREAM" else "RACE"
   val aggression=(100-d.consistency)*.025+.75
   val behind=old.filter{it.id!=a.id && gap(it,a) in 7.0..22.0 && it.speed>a.speed+1.5}.minByOrNull{gap(it,a)}
   if(behind!=null && limit(a.distance)<65 && kotlin.math.abs(behind.lane-a.lane)>2.4 && gap(behind,a)>14){
    val defend=behind.lane.coerceIn(-3.8,3.8)
    if(old.none{b->b.id!=a.id && kotlin.math.abs(b.lane-defend)<2.5 && minOf(gap(a,b),gap(b,a))<15}){
     target=defend;action="DEFEND"
    }
   }
   if(ahead!=null && g<maxOf(14.0,a.speed*aggression) && desired>ahead.speed+0.4) {
    val alternate=if(a.lane<0)3.8 else -3.8
    val clear=old.none{b->b.id!=a.id && kotlin.math.abs(b.lane-alternate)<2.5 && (gap(a,b)<18 || gap(b,a)<12)}
    if(clear){target=alternate;action="ATTACK"}else{action="FOLLOW"}
   }
   val lane=a.lane+(target-a.lane).coerceIn(-dt*2.8,dt*2.8)
   if(ahead!=null && g<maxOf(9.0,a.speed*.65) && kotlin.math.abs(ahead.lane-lane)<2.4){
    desired=minOf(desired,maxOf(0.0,ahead.speed+(g-7.0)*.7));if(action!="ATTACK")action="FOLLOW"
   }
   val speed=(a.speed+(desired-a.speed).coerceIn(-12*dt,(5.5+(d.car-85)*.12)*dt)).coerceAtLeast(0.0)
   a.copy(distance=advance(a,speed,lane,dt),speed=speed,lane=lane,target=target,action=action,wear=(a.wear+dt*(.00035+speed*.000003)).coerceAtMost(1.0))
  }
  // Reject moves into occupied space, including simultaneous lane changes.
  val accepted=mutableListOf<Agent>()
  proposed.sortedByDescending{it.distance}.forEach { p ->
   val a=old.first{it.id==p.id}
   fun occupied(c:Agent)= (accepted+old.filter{b->b.id!=c.id && accepted.none{it.id==b.id}}).any{b->b.id!=c.id && kotlin.math.abs(b.lane-c.lane)<2.3 && minOf(gap(c,b),gap(b,c))<6.0}
   var candidate=p
   if(occupied(candidate))candidate=p.copy(distance=advance(a,p.speed,a.lane,dt),lane=a.lane,target=a.lane)
   if(occupied(candidate))candidate=a.copy(speed=(a.speed-15*dt).coerceAtLeast(0.0),action="BLOCKED")
   accepted.add(candidate)
  }
  val before=old.sortedByDescending{it.distance}
  cars=accepted.sortedByDescending{it.distance}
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
  analyse()
  while(events.size>30)events.removeAt(0)
 }
}
@Composable
private fun PhysicsRace(dutch:Boolean,mode:Int=0){
 fun tr(en:String,nl:String)=if(dutch)nl else en
 var seed by rememberSaveable{mutableStateOf(42)}
 var reset by remember{mutableStateOf(0)}
 var laps by rememberSaveable{mutableStateOf(3)}
 var training by rememberSaveable{mutableStateOf(1)}
 val total=if(mode==2)1 else laps
 val engine=remember(seed,reset,mode,training,laps){RaceEngine(seed,if(mode==2)training else 0)}
 var running by remember{mutableStateOf(false)}
 var fast by remember{mutableStateOf(false)}
 var revision by remember{mutableStateOf(0)}
 LaunchedEffect(running,fast,engine){
  while(running){
   delay(33)
   repeat(if(fast)4 else 1){engine.tick(1.0/30)}
   revision++
   if(engine.cars.first().distance>=engine.length*total)running=false
  }
 }
 val refresh=revision
 val cars=engine.cars
 val leader=cars.first()
 val done=leader.distance>=engine.length*total
 val palette=grid.map{d->when(d.number){
  3,6->Color(0xFF488AFF);1,81->Color(0xFFFF922E);16,44->Color(0xFFFF4055);63,12->Color(0xFF56DCCB);14,18->Color(0xFF56C68C);55,23->Color(0xFF80BFFF);10,43->Color(0xFFFF91C8);31,87->Color(0xFFD8D8D8);27,5->Color(0xFFEF8D86);30,41->Color(0xFFB4B8FF);else->Color(0xFFE6C875)
 }}
 Text(if(mode==1)"APEX / CUSTOM GP" else if(mode==2)"APEX / TRAINING" else "APEX LIVE",color=Color(0xFFFF4055),fontWeight=FontWeight.Bold)
 Text(tr("Lap ","Ronde ")+((leader.distance/engine.length).toInt()+1).coerceIn(1,total)+" / "+total+"  •  "+if(done) "FINISH" else if(running)"GREEN" else "PAUSED")
 if(mode==1) Row(horizontalArrangement=Arrangement.spacedBy(4.dp)){
  listOf(3,12,25).forEach{n->FilterChip(selected=laps==n,onClick={running=false;laps=n},label={Text("$n L")})}
 }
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
 Card(Modifier.fillMaxWidth(),colors=CardDefaults.cardColors(containerColor=Color(0xFF151922),contentColor=Color.White)){
  Column(Modifier.padding(8.dp)){
   Canvas(Modifier.fillMaxWidth().height(320.dp)){
    val w=size.width;val h=size.height
    val side=minOf(w,h)
    val track=physicsTrack(side,side).apply{translate(Offset((w-side)/2,(h-side)/2))}
    drawPath(track,Color(0xFF080B10),style=Stroke(39.dp.toPx(),cap=StrokeCap.Round,join=StrokeJoin.Round))
    drawPath(track,Color(0xFF657181),style=Stroke(35.dp.toPx(),cap=StrokeCap.Round,join=StrokeJoin.Round))
    val m=PathMeasure();m.setPath(track,true)
    cars.asReversed().forEach{a->
     val dist=(((a.distance%engine.length+engine.length)%engine.length)/engine.length).toFloat()*m.length
     val pos=m.getPosition(dist);val tangent=m.getTangent(dist)
     val lateral=Offset(-tangent.y,tangent.x)*(a.lane.toFloat()*2.5.dp.toPx())
     val center=pos+lateral
     val angle=kotlin.math.atan2(tangent.y,tangent.x)*180f/kotlin.math.PI.toFloat()
     val raceNumber=grid[a.id].number
     drawCircle(Color(0xFF080B10),7.5.dp.toPx(),center)
     drawCircle(palette[a.id%palette.size],6.5.dp.toPx(),center)
     drawContext.canvas.nativeCanvas.drawText(raceNumber.toString(),center.x,center.y+3.dp.toPx(),android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply{color=android.graphics.Color.BLACK;textSize=9.sp.toPx();textAlign=android.graphics.Paint.Align.CENTER;isFakeBoldText=true})

    }
   }
   Text(tr("2026 race numbers • simulated race","Startnummers 2026 • gesimuleerde race"),fontSize=12.sp)
  }
 }
 Card(Modifier.fillMaxWidth(),colors=CardDefaults.cardColors(containerColor=Color(0xFF151922),contentColor=Color.White)){
  Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
   Text(tr("COMMENTARY DESK","COMMENTAARDESK"),color=Color(0xFFFF4055),fontWeight=FontWeight.Bold)
   if(engine.broadcast.isEmpty())Text(tr("Introduce the grid, race leader and opening battles.","Introduceer de startopstelling, leider en eerste duels."),fontSize=13.sp)
   engine.broadcast.takeLast(3).asReversed().forEach{hint->
    Text(if(!dutch)hint.title else when(hint.title){"POSITION GAIN"->"PLAATSEN GEWONNEN";"CLOSING GAP"->"GAT WORDT KLEINER";else->"SPANNEND DUEL"},color=Color(0xFF65B9FF),fontWeight=FontWeight.Bold,fontSize=11.sp)
    Text(if(dutch)hint.nl else hint.en,fontSize=14.sp)
    Text(if(dutch)hint.tipNl else hint.tipEn,color=Color(0xFFABB5C4),fontSize=12.sp)
    Text(tr("Race time ","Racetijd ")+hint.at.toInt()+"s",color=Color(0xFFABB5C4),fontSize=10.sp)
   }
  }
 }
 Text(tr("LIVE EVENTS","LIVE GEBEURTENISSEN"),color=Color(0xFFFF4055),fontWeight=FontWeight.Bold)
 engine.events.takeLast(3).asReversed().forEach{Text(it,fontSize=13.sp)}
 if(engine.events.isEmpty())Text(tr("Watch the start and developing battles.","Bekijk de start en de duels."))
 cars.forEachIndexed{i,a->
  Row(Modifier.fillMaxWidth().background(if(i%2==0)Color(0xFF202630)else Color(0xFF151922)).padding(5.dp),verticalAlignment=Alignment.CenterVertically){
   Text("P"+(i+1),Modifier.width(30.dp),color=Color.White,fontSize=11.sp)
   Box(Modifier.size(24.dp).background(palette[a.id%palette.size],androidx.compose.foundation.shape.CircleShape),contentAlignment=Alignment.Center){Text(grid[a.id].number.toString(),color=Color.Black,fontSize=12.sp,fontWeight=FontWeight.Bold)}
   Spacer(Modifier.width(6.dp))
   Text(grid[a.id].name.substringAfterLast(" "),Modifier.weight(1.6f),color=Color.White,fontSize=13.sp)
   Text((a.speed*3.6).toInt().toString()+" km/h",Modifier.weight(1f),color=Color.White,fontSize=11.sp)
   Text(a.action,Modifier.weight(1.1f),color=if(a.action=="ATTACK")Color(0xFF55D98B)else Color(0xFFABB5C4),fontSize=9.sp)
  }
 }
 Text(tr("Prototype: simplified dry-track physics, not real telemetry.","Prototype: vereenvoudigde fysica op droge baan, geen echte telemetrie."),fontSize=11.sp)
}
