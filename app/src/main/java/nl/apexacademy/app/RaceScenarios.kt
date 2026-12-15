package nl.apexacademy.app

import androidx.compose.foundation.layout.*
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
 var dynamic by rememberSaveable { mutableStateOf(true) }
 Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
 FilterChip(selected=dynamic,onClick={dynamic=true},label={Text(tr("Dynamic F1","Dynamische F1"))})
 FilterChip(selected=!dynamic,onClick={dynamic=false},label={Text(tr("Scripted","Vast scenario"))})
 }
 if(dynamic) { DynamicRace(dutch); return }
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

private data class SimDriver(val name:String,val pace:Int,val consistency:Int,val wet:Int,val car:Int)
private val grid=listOf(
 SimDriver("Max Verstappen",98,97,99,94),SimDriver("Lando Norris",96,91,94,96),
 SimDriver("Oscar Piastri",95,94,91,96),SimDriver("Charles Leclerc",97,93,92,94),
 SimDriver("Lewis Hamilton",95,96,98,94),SimDriver("George Russell",95,93,94,93),
 SimDriver("Fernando Alonso",94,96,96,88),SimDriver("Carlos Sainz",93,94,91,87),
 SimDriver("Alex Albon",90,91,90,87),SimDriver("Pierre Gasly",90,90,91,86),
 SimDriver("Esteban Ocon",89,90,90,85),SimDriver("Nico Hülkenberg",90,92,88,84),
 SimDriver("Yuki Tsunoda",89,87,89,89),SimDriver("Lance Stroll",86,85,91,88),
 SimDriver("Oliver Bearman",87,85,86,85),SimDriver("Kimi Antonelli",90,85,90,93),
 SimDriver("Isack Hadjar",88,86,88,85),SimDriver("Liam Lawson",87,85,88,85),
 SimDriver("Gabriel Bortoleto",86,86,85,84),SimDriver("Jack Doohan",85,84,85,86)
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
 var fast by rememberSaveable { mutableStateOf(true) }
 var profiles by rememberSaveable { mutableStateOf(false) }
 val frames=remember(seed,total,storm){simulate(seed,total,storm)}
 val current=frames[index.coerceIn(0,total)]
 LaunchedEffect(running,index,fast){if(running){delay(if(fast)2000L else 12000L);if(index<total)index++;if(index>=total)running=false}}
 Text(tr("Dynamic F1 simulator","Dynamische F1-simulator"),style=MaterialTheme.typography.headlineMedium)
 Text(tr("Fictional race • 2025-inspired driver roster • Estimated ratings, not official statistics","Fictieve race • Op 2025 geïnspireerde coureurs • Geschatte ratings, geen officiële statistieken"))
 Text("Seed: "+seed)
 Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){
  OutlinedButton(onClick={running=false;index=0}){Text(tr("Replay","Herhaal"))}
  Button(onClick={running=false;index=0;seed=kotlin.random.Random.nextInt(1,Int.MAX_VALUE)}){Text(tr("New race","Nieuwe race"))}
 }
 Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){
  FilterChip(selected=total==12,onClick={running=false;index=0;total=12},label={Text("12 laps")})
  FilterChip(selected=total==25,onClick={running=false;index=0;total=25},label={Text("25 laps")})
  FilterChip(selected=storm,onClick={running=false;index=0;storm=!storm},label={Text(tr("Rain test","Regentest"))})
 }
 Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){
  Button(onClick={running=!running},enabled=index<total){Text(if(running)tr("Pause","Pauze")else tr("Play","Start"))}
  OutlinedButton(onClick={running=false;index++},enabled=index<total){Text(tr("Next lap","Volgende"))}
  FilterChip(selected=fast,onClick={fast=!fast},label={Text(if(fast)"2s/lap" else "12s/lap")})
 }
 Text(tr("Lap ","Ronde ")+current.lap+" / "+total,style=MaterialTheme.typography.titleLarge)
 Text(if(index==total)tr("FINISH","FINISH")else if(current.sc>0)"SAFETY CAR" else "GREEN",color=if(current.sc>0)Color(0xFFFFC447)else Color(0xFF55D98B))
 Text(if(current.rain)tr("Wet track","Natte baan")else tr("Dry track","Droge baan"))
 LinearProgressIndicator(progress={index.toFloat()/total},modifier=Modifier.fillMaxWidth())
 Card(Modifier.fillMaxWidth()){Column(Modifier.padding(12.dp)){
  Text(tr("Race feed","Racefeed"),style=MaterialTheme.typography.titleMedium)
  current.events.forEach{Text(if(dutch)it.second else it.first)}
 }}
 val leader=current.entries.firstOrNull{!it.retired}?.time ?: 0.0
 current.entries.forEachIndexed { pos,e ->
  HorizontalDivider()
  Row(Modifier.fillMaxWidth().padding(vertical=5.dp)){
   Text(if(e.retired)"DNF" else "P"+(pos+1),Modifier.weight(0.65f))
   Text(grid[e.id].name,Modifier.weight(2f))
   Text(if(e.retired)"—" else if(pos==0)"LEAD" else "+%.1f".format(e.time-leader),Modifier.weight(1f))
   Text(e.tyre+" / "+e.age,Modifier.weight(0.8f))
  }
 }
 Text(tr("Tyre / age in laps • M medium, H hard, I intermediate","Band / leeftijd in ronden • M medium, H hard, I intermediate"))
 Text(tr("Commentary cue: describe the key change and its consequences.","Commentaartip: beschrijf de belangrijkste verandering en gevolgen."))
 TextButton(onClick={profiles=!profiles}){Text(tr("Driver simulation ratings","Simulatieratings coureurs"))}
 if(profiles)grid.forEach{d->Text(d.name+" • "+tr("Pace","Tempo")+" "+d.pace+" • "+tr("Consistency","Consistentie")+" "+d.consistency+" • Wet "+d.wet+" • Car "+d.car)}
}
