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
