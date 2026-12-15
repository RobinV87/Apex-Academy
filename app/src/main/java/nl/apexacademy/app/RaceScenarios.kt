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

private enum class RaceTyre(val grip:Double,val wearRate:Double,val label:String){
 SOFT(1.06,0.00065,"S"),MEDIUM(1.0,0.00040,"M"),HARD(.96,0.00024,"H"),INTERMEDIATE(.91,.00038,"I"),WET(.84,.00032,"W");
 fun surface(w:Double):Double=when(this){
  SOFT,MEDIUM,HARD->grip*(1-.78*w)
  INTERMEDIATE->grip*(1-.65*kotlin.math.abs(w-.43))
  WET->grip*(1-.65*kotlin.math.abs(w-.85))
 }
 fun degradation(w:Double)=wearRate*(if(this==INTERMEDIATE || this==WET)1+3*(1-w) else 1.0)
}
private data class Agent(val id:Int,val distance:Double,val speed:Double,val lane:Double,val target:Double,val action:String,val wear:Double=0.0,val tyre:RaceTyre=RaceTyre.MEDIUM,val stops:Int=0,val pitRemaining:Double=0.0,val pitLap:Int=-1,val damage:Double=0.0,val recovery:Double=0.0,val retired:Boolean=false,val overload:Double=0.0)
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

private class RaceEngine(seed:Int,private val training:Int=0,private val totalLaps:Int=3,private val weatherMode:Int=0) {
 val length=3200.0
 private val geometry=TrackGeometry(length)
 private val random=kotlin.random.Random(seed)
 var cars=grid.indices.shuffled(random).mapIndexed { i,id -> Agent(id,-i/2*9.0,0.0,if(i%2==0)-3.0 else 3.0,if(i%2==0)-3.0 else 3.0,"GRID") }
 init { cars=cars.map{it.copy(tyre=RaceTyre.values()[random.nextInt(3)])}; if(training==1) cars=cars.mapIndexed{i,a->a.copy(distance=length*.45-i*10.0,speed=42.0,lane=if(i==1)3.0 else -3.0,target=if(i==1)3.0 else -3.0)}; if(training==2) cars=cars.mapIndexed{i,a->a.copy(distance=length*.85-i*12.0,speed=48.0)} }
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
  val bias=(grid[a.id].consistency-85)*.004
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
 val incidentLog=mutableListOf<String>()
 private fun incident(a:Agent,reason:String,nl:String,severity:Double):Agent {
  val damage=(a.damage+severity).coerceAtMost(1.0)
  val retired=damage>=.8
  val name=grid[a.id].name
  val message=name+": "+reason+if(retired) " • retired" else " • recovering"
  incidentLog.add("${time.toInt()}s • $message • severity ${severity}")
  while(incidentLog.size>40)incidentLog.removeAt(0)
  yellowUntil=maxOf(yellowUntil,time+if(retired)25.0 else 8.0)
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
 private var nextSample=1.0
 private var lastPublish=-100.0
 private fun offer(key:String,title:String,titleNl:String,en:String,nl:String,tipEn:String,tipNl:String,score:Int){
  if(time-(reported[key]?:-100.0)<45)return
  pending[key]=Broadcast(key,title,titleNl,en,nl,tipEn,tipNl,time,score.coerceIn(0,100))
 }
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
  time+=dt
  updateWeather(dt)
  val old=cars
  val proposed=old.map { a ->
   val d=grid[a.id]
   if(a.retired)return@map a
   if(a.recovery>0)return@map a.copy(recovery=(a.recovery-dt).coerceAtLeast(0.0),speed=0.0,action="RECOVER")
   if(a.pitRemaining>0) return@map a.copy(pitRemaining=(a.pitRemaining-dt).coerceAtLeast(0.0),speed=0.0,action="PIT")
   val ahead=old.filter{it.id!=a.id && it.pitRemaining<=0 && kotlin.math.abs(it.lane-a.lane)<2.4 && gap(a,it)>0.01}.minByOrNull{gap(a,it)}
   val g=ahead?.let{gap(a,it)}?:length
   val moisture=water(a.distance)
   val grip=a.tyre.surface(moisture)*(1.0-a.wear*.35)
   val base=limit(a.distance,a.lane,grip)*(0.88+(d.pace+d.car-170)*.004)*(1-a.damage*.45)
   var desired=base
   for(k in 1..8){
    val look=k*20.0
    val corner=limit(a.distance+look,a.lane,a.tyre.surface(water(a.distance+look))*(1-a.wear*.35))
    desired=minOf(desired,kotlin.math.sqrt(corner*corner+2*10.0*grip*look*geometry.scale(a.distance+look/2,a.lane)))
   }
   if(ahead!=null && g in 9.0..45.0){
    desired*=if(limit(a.distance)>65)1.035 else .96
   }
   var target=a.target
   var action=if(ahead!=null && g in 9.0..45.0 && limit(a.distance)>65)"SLIPSTREAM" else "RACE"
   val aggression=(100-d.consistency)*.025+.75
   val behind=old.filter{it.id!=a.id && it.pitRemaining<=0 && gap(it,a) in 7.0..22.0 && it.speed>a.speed+1.5}.minByOrNull{gap(it,a)}
   if(behind!=null && limit(a.distance)<65 && kotlin.math.abs(behind.lane-a.lane)>2.4 && gap(behind,a)>14){
    val defend=behind.lane.coerceIn(-3.8,3.8)
    if(old.none{b->b.id!=a.id && b.pitRemaining<=0 && kotlin.math.abs(b.lane-defend)<2.5 && minOf(gap(a,b),gap(b,a))<15}){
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
   if(time<yellowUntil){desired=minOf(desired,35.0);target=a.lane;action="YELLOW"}
   val speed=(a.speed+(desired-a.speed).coerceIn(-12*grip.coerceIn(.25,1.0)*dt,(5.5+(d.car-85)*.12)*dt)).coerceAtLeast(0.0)
   val ratio=speed/limit(a.distance,a.lane,grip).coerceAtLeast(1.0)
   val aquaplane=moisture>.65 && a.tyre.ordinal<3 && speed>55
   val overload=if(aquaplane || (kotlin.math.abs(geometry.bend(a.distance))>.001 && ratio>1.18)) a.overload+dt else (a.overload-dt*2).coerceAtLeast(0.0)
   if(time>5 && overload>0.45+(d.consistency-80).coerceAtLeast(0)*.025){return@map incident(a,if(aquaplane)"lost control on slicks in standing water" else "lost control after sustained cornering overload",if(aquaplane)"controle verloren op slicks in stilstaand water" else "controle verloren door te hoge bochtsnelheid",((ratio-1)*.65).coerceIn(.08,.85))}
   a.copy(overload=overload,distance=advance(a,speed,lane,dt),speed=speed,lane=lane,target=target,action=action,wear=(a.wear+dt*(a.tyre.degradation(moisture)+speed*.000003)).coerceAtMost(1.0))
  }
  // Reject moves into occupied space, including simultaneous lane changes.
  val accepted=mutableListOf<Agent>()
  proposed.sortedByDescending{it.distance}.forEach { p ->
   val a=old.first{it.id==p.id}
   if(p.retired || p.recovery>0 || p.pitRemaining>0 || a.pitRemaining>0){accepted.add(p);return@forEach}
   fun occupied(c:Agent)= (accepted+old.filter{b->b.id!=c.id && accepted.none{it.id==b.id}}).any{b->b.id!=c.id && b.pitRemaining<=0 && !b.retired && kotlin.math.abs(b.lane-c.lane)<2.3 && minOf(gap(c,b),gap(b,c))<6.0}
   var candidate=p
   if(occupied(candidate))candidate=p.copy(distance=advance(a,p.speed,a.lane,dt),lane=a.lane,target=a.lane)
   if(occupied(candidate)){
    val obstacle=(accepted+old.filter{b->accepted.none{it.id==b.id}}).firstOrNull{b->b.id!=a.id && !b.retired && b.pitRemaining<=0 && kotlin.math.abs(b.lane-candidate.lane)<2.0 && gap(a,b) in 0.01..7.0}
    val closing=if(obstacle==null)0.0 else a.speed-obstacle.speed
    val available=if(obstacle==null)100.0 else (gap(a,obstacle)-5.0).coerceAtLeast(0.0)
    val required=closing.coerceAtLeast(0.0)*.25+closing*closing/24
    candidate=if(time>5 && obstacle!=null && closing>8 && required>available+2 && gap(candidate,obstacle)<5.0)
     incident(a,"contact with "+grid[obstacle.id].name+" after insufficient braking distance","contact met "+grid[obstacle.id].name+" door onvoldoende remweg",(closing/35).coerceIn(.12,.95))
    else a.copy(speed=(a.speed-15*dt).coerceAtLeast(0.0),action="BLOCKED")
   }
   accepted.add(candidate)
  }
  val before=old.sortedByDescending{it.distance}
  cars=accepted.map{p->
   val prior=old.first{it.id==p.id}
   val lap=kotlin.math.floor(p.distance/length).toInt()
   val crossed=lap>kotlin.math.floor(prior.distance/length).toInt()
   if(p.retired || p.recovery>0)p
   else if(prior.pitRemaining>0 && p.pitRemaining<=0){
    val next=if(wetness.average()>=.12 || p.tyre.ordinal>=3)preferredTyre(p) else if(p.tyre==RaceTyre.HARD)RaceTyre.MEDIUM else if(totalLaps-lap>8)RaceTyre.HARD else RaceTyre.MEDIUM
    offer("exit"+p.id+"-"+p.stops,"PIT EXIT","PIT UIT",grid[p.id].name+" rejoins on fresh "+next.name.lowercase()+" tyres.",grid[p.id].name+" keert terug op nieuwe "+next.label+"-banden.","Watch the gap after the stop.","Let op het verschil na de stop.",75)
    p.copy(tyre=next,wear=0.0,damage=0.0,action="RACE")
   }else if(training==0 && crossed && lap>=1 && lap<totalLaps && p.stops<5 && (weatherMismatch(p) || p.damage>.2 || p.wear>=.55 || (p.stops==0 && lap>=totalLaps/2 && totalLaps>=6))){
    val delay=18.0+random.nextDouble(2.0,4.0)
    offer("pit"+p.id+"-"+lap,"PIT STOP","PITSTOP",grid[p.id].name+" pits after "+lap+" laps on "+p.tyre.name.lowercase()+" tyres.",grid[p.id].name+" maakt een pitstop na "+lap+" ronden op "+p.tyre.label+"-banden.","Follow the positions lost during the stop.","Volg het positieverlies tijdens de stop.",85)
    p.copy(pitRemaining=delay,stops=p.stops+1,pitLap=lap,speed=0.0,action="PIT")
   }else p
  }.sortedWith(compareBy<Agent>{it.retired}.thenByDescending{it.distance})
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
   val marks=crossing.getValue(a.id)
   for(k in first..last){marks[k]=time-dt+dt*((k*50.0-beforeCar.distance)/(a.distance-beforeCar.distance)).coerceIn(0.0,1.0)}
   marks.keys.removeAll{it<last-150}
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
 var weather by rememberSaveable{mutableStateOf(0)}
 val total=if(mode==2)1 else laps
 val engine=remember(seed,reset,mode,training,laps,weather){RaceEngine(seed,if(mode==2)training else 0,total,if(mode==1)weather else 0)}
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
   if((engine.cars.all{it.retired} || engine.cars.first().distance>=engine.length*total))running=false
  }
 }
 val refresh=revision
 val cars=engine.cars
 val leader=cars.first()
 val done=cars.all{it.retired} || leader.distance>=engine.length*total
 val palette=grid.map{d->when(d.number){
  3,6->Color(0xFF488AFF);1,81->Color(0xFFFF922E);16,44->Color(0xFFFF4055);63,12->Color(0xFF56DCCB);14,18->Color(0xFF56C68C);55,23->Color(0xFF80BFFF);10,43->Color(0xFFFF91C8);31,87->Color(0xFFD8D8D8);27,5->Color(0xFFEF8D86);30,41->Color(0xFFB4B8FF);else->Color(0xFFE6C875)
 }}
 Text(if(mode==1)"APEX / CUSTOM GP" else if(mode==2)"APEX / TRAINING" else "APEX LIVE",color=Color(0xFFFF4055),fontWeight=FontWeight.Bold)
 Text(tr("Lap ","Ronde ")+((leader.distance/engine.length).toInt()+1).coerceIn(1,total)+" / "+total+"  •  "+if(done) "FINISH" else if(engine.time<engine.yellowUntil)"YELLOW" else if(running)"GREEN" else "PAUSED")
 if(mode==1) Row(horizontalArrangement=Arrangement.spacedBy(4.dp)){
  listOf(3,12,25).forEach{n->FilterChip(selected=laps==n,onClick={running=false;laps=n},label={Text("$n L")})}
 }
 if(mode==1) Row(horizontalArrangement=Arrangement.spacedBy(4.dp)){
  listOf(tr("Dry","Droog"),tr("Changing","Wisselend"),tr("Rain","Regen")).forEachIndexed{i,label->FilterChip(selected=weather==i,onClick={running=false;weather=i},label={Text(label)})}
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
 Card(Modifier.fillMaxWidth(),colors=CardDefaults.cardColors(containerColor=Color(0xFF151922),contentColor=Color.White)){
  Column(Modifier.padding(8.dp)){
   Canvas(Modifier.fillMaxWidth().height(320.dp)){
    val w=size.width;val h=size.height
    val side=minOf(w,h)
    val track=physicsTrack(side,side).apply{translate(Offset((w-side)/2,(h-side)/2))}
    drawPath(track,Color(0xFF080B10),style=Stroke(39.dp.toPx(),cap=StrokeCap.Round,join=StrokeJoin.Round))
    drawPath(track,if(engine.wetness.average()>.35)Color(0xFF435B70)else Color(0xFF657181),style=Stroke(35.dp.toPx(),cap=StrokeCap.Round,join=StrokeJoin.Round))
    val m=PathMeasure();m.setPath(track,true)
    cars.asReversed().forEach{a->
     if(a.retired)return@forEach
     val dist=(((a.distance%engine.length+engine.length)%engine.length)/engine.length).toFloat()*m.length
     val pos=m.getPosition(dist);val tangent=m.getTangent(dist)
     val lateral=Offset(-tangent.y,tangent.x)*(a.lane.toFloat()*2.5.dp.toPx())
     val center=pos+lateral+if(a.pitRemaining>0)Offset(0f,22.dp.toPx())else Offset.Zero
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
 cars.forEachIndexed{i,a->
  Row(Modifier.fillMaxWidth().background(if(i%2==0)Color(0xFF202630)else Color(0xFF151922)).padding(5.dp),verticalAlignment=Alignment.CenterVertically){
   Text("P"+(i+1),Modifier.width(30.dp),color=Color.White,fontSize=11.sp)
   Box(Modifier.size(24.dp).background(palette[a.id%palette.size],androidx.compose.foundation.shape.CircleShape),contentAlignment=Alignment.Center){Text(grid[a.id].number.toString(),color=Color.Black,fontSize=12.sp,fontWeight=FontWeight.Bold)}
   Spacer(Modifier.width(6.dp))
   Text(grid[a.id].name.substringAfterLast(" "),Modifier.weight(1.6f),color=Color.White,fontSize=13.sp)
   Text((a.speed*3.6).toInt().toString()+" km/h",Modifier.weight(1f),color=Color.White,fontSize=11.sp)
   Box(Modifier.size(19.dp).background(when(a.tyre){RaceTyre.SOFT->Color(0xFFFF4055);RaceTyre.MEDIUM->Color(0xFFFFD84D);RaceTyre.HARD->Color.White;RaceTyre.INTERMEDIATE->Color(0xFF55D98B);RaceTyre.WET->Color(0xFF65B9FF)},androidx.compose.foundation.shape.CircleShape),contentAlignment=Alignment.Center){Text(a.tyre.label,color=Color.Black,fontSize=10.sp,fontWeight=FontWeight.Bold)}
   Text(if(a.retired)"DNF" else if(a.recovery>0)"INCIDENT" else if(a.pitRemaining>0)"PIT "+a.pitRemaining.toInt()+"s" else if(a.damage>0)"DMG "+(a.damage*100).toInt()+"%" else (a.wear*100).toInt().toString()+"% / "+a.stops,Modifier.weight(1.1f),color=if(a.action=="ATTACK")Color(0xFF55D98B)else Color(0xFFABB5C4),fontSize=9.sp)
  }
 }
 if(engine.incidentLog.isNotEmpty()) { Text(tr("INCIDENT LOG","INCIDENTLOG"),fontWeight=FontWeight.Bold);engine.incidentLog.takeLast(4).forEach{Text(it,fontSize=11.sp)} }
 Text(tr("S/M/H/I/W = tyre compound • wear % / stops. Pit stops use a simplified time-loss model.","S/M/H = bandentype • slijtage % / stops. Pitstops gebruiken een vereenvoudigd tijdverliesmodel."),fontSize=11.sp)
}
