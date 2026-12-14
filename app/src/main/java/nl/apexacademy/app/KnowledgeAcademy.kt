package nl.apexacademy.app
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp

private data class Bi(val en:String,val nl:String){ fun get(d:Boolean)=if(d) nl else en }
private data class Lesson(val id:String,val group:Int,val title:Bi,val body:Bi,val question:Bi,val options:List<Bi>)
private val lessons = listOf(
 Lesson("yellow", 0, Bi("Yellow flag","Gele vlag"),Bi("Danger ahead. Slow down and do not overtake in the affected zone.","Gevaar verderop. Vertraag en haal niet in in de betreffende zone."),Bi("A marshal waves yellow. What do you report?","Een marshal zwaait geel. Wat meld je?"), listOf(Bi("Danger ahead; no overtaking","Gevaar; niet inhalen"),Bi("Race finished","Race afgelopen"),Bi("Pit lane closed","Pitstraat gesloten"))),
 Lesson("green", 0, Bi("Green flag","Groene vlag"),Bi("Green signals that the previous danger zone has ended.","Groen geeft aan dat de vorige gevarenzone voorbij is."),Bi("What does green after yellow mean?","Wat betekent groen na geel?"), listOf(Bi("Normal racing may resume","Normaal racen mag worden hervat"),Bi("Stop immediately","Stop direct"),Bi("Race cancelled","Race afgelast"))),
 Lesson("red", 0, Bi("Red flag","Rode vlag"),Bi("A red flag suspends a session. Drivers slow down and follow race control instructions.","Een rode vlag onderbreekt de sessie. Coureurs vertragen en volgen de instructies van de wedstrijdleiding."),Bi("What happens under red?","Wat gebeurt er bij rood?"), listOf(Bi("Session suspended","Sessie onderbroken"),Bi("Extra racing lap","Extra raceronde"),Bi("Winner declared automatically","Winnaar automatisch bepaald"))),
 Lesson("blue", 0, Bi("Blue flag","Blauwe vlag"),Bi("A blue flag warns of a faster approaching car, often when being lapped. Exact obligations depend on the series.","Blauw waarschuwt voor een snellere naderende auto, vaak bij een ronde achterstand. De regels verschillen per klasse."),Bi("What should you look for?","Waar let je op?"), listOf(Bi("A faster approaching car","Een snellere naderende auto"),Bi("Rain","Regen"),Bi("A finish signal","Een finishsignaal"))),
 Lesson("finish", 0, Bi("Chequered flag","Geblokte vlag"),Bi("The chequered flag signals the end of a race or session.","De geblokte vlag geeft het einde van een race of sessie aan."),Bi("What does the flag announce?","Wat kondigt de vlag aan?"), listOf(Bi("End of session","Einde van de sessie"),Bi("Danger ahead","Gevaar verderop"),Bi("Start of qualifying","Start van kwalificatie"))),
 Lesson("apex", 1, Bi("Apex","Apex"),Bi("The apex is the point where a car passes closest to the inside of a corner on its chosen line.","De apex is het punt waar een auto op zijn gekozen lijn het dichtst langs de binnenkant van een bocht rijdt."),Bi("Where is the apex?","Waar ligt de apex?"), listOf(Bi("Near the inside of a corner","Bij de binnenkant van een bocht"),Bi("Always on the straight","Altijd op het rechte stuk"),Bi("In the garage","In de garage"))),
 Lesson("slipstream", 1, Bi("Slipstream","Slipstream"),Bi("Following another car can reduce aerodynamic drag and help build speed on a straight.","Achter een andere auto rijden kan de luchtweerstand verminderen en helpen snelheid op te bouwen."),Bi("Why follow closely on a straight?","Waarom volg je op een recht stuk?"), listOf(Bi("Reduced drag","Minder luchtweerstand"),Bi("More fuel in the tank","Meer brandstof"),Bi("Automatic extra grip","Automatisch meer grip"))),
 Lesson("understeer", 1, Bi("Understeer","Onderstuur"),Bi("Understeer occurs when the front tyres lose grip and the car turns less than intended.","Onderstuur ontstaat wanneer de voorbanden grip verliezen en de auto minder draait dan bedoeld."),Bi("The car runs wide despite steering. What might explain it?","De auto loopt wijd ondanks sturen. Wat kan dit verklaren?"), listOf(Bi("Understeer","Onderstuur"),Bi("A pit stop","Een pitstop"),Bi("A blue flag","Een blauwe vlag"))),
 Lesson("oversteer", 1, Bi("Oversteer","Overstuur"),Bi("Oversteer occurs when the rear loses grip and the car rotates more than intended.","Overstuur ontstaat wanneer de achterkant grip verliest en de auto meer draait dan bedoeld."),Bi("The rear slides outward. What might be happening?","De achterkant glijdt naar buiten. Wat kan er gebeuren?"), listOf(Bi("Oversteer","Overstuur"),Bi("Qualifying","Kwalificatie"),Bi("Slipstream","Slipstream"))),
 Lesson("line", 1, Bi("Racing line","Racelijn"),Bi("A racing line balances braking, turning and acceleration. The best line depends on conditions and the car.","Een racelijn combineert remmen, insturen en accelereren. De beste lijn hangt af van omstandigheden en auto."),Bi("Why can the best line change in rain?","Waarom kan de beste lijn veranderen bij regen?"), listOf(Bi("Grip changes","Grip verandert"),Bi("Lap numbers disappear","Rondenummers verdwijnen"),Bi("The track becomes shorter","De baan wordt korter"))),
 Lesson("qualifying", 2, Bi("Qualifying","Kwalificatie"),Bi("Qualifying usually determines the starting order using lap times or a series-specific format.","Kwalificatie bepaalt meestal de startvolgorde via rondetijden of een klassegebonden format."),Bi("What is the usual goal?","Wat is meestal het doel?"), listOf(Bi("Earn a strong grid position","Een goede startpositie behalen"),Bi("Finish the race","De race uitrijden"),Bi("Change the flag colour","De vlagkleur veranderen"))),
 Lesson("grid", 2, Bi("Starting grid","Startopstelling"),Bi("The grid is the ordered arrangement of cars at the start. Penalties can change the order.","De startopstelling is de volgorde van auto's bij de start. Straffen kunnen de volgorde wijzigen."),Bi("What is pole position?","Wat is poleposition?"), listOf(Bi("First starting position","Eerste startpositie"),Bi("Last pit box","Laatste pitbox"),Bi("Fastest race lap","Snelste raceronde"))),
 Lesson("safety", 2, Bi("Safety car","Safetycar"),Bi("A safety car controls the field during an incident. Overtaking is generally restricted; follow series rules.","Een safetycar controleert het veld bij een incident. Inhalen is meestal beperkt; volg de regels van de klasse."),Bi("Why is it deployed?","Waarom wordt deze ingezet?"), listOf(Bi("To manage danger safely","Om gevaar veilig te beheersen"),Bi("To award bonus points","Om bonuspunten te geven"),Bi("To end every race","Om elke race te beëindigen"))),
 Lesson("pit", 2, Bi("Pit stops","Pitstops"),Bi("A pit stop can change tyres, repair damage or refuel where permitted. It costs time but can improve later pace.","Een pitstop kan banden wisselen, schade herstellen of tanken waar toegestaan. Het kost tijd maar kan later snelheid opleveren."),Bi("Why might a driver pit for tyres?","Waarom stopt een coureur voor banden?"), listOf(Bi("To regain grip","Om grip terug te krijgen"),Bi("To shorten the circuit","Om het circuit te verkorten"),Bi("To erase penalties automatically","Om straffen automatisch te wissen"))),
 Lesson("penalty", 2, Bi("Penalties","Straffen"),Bi("Race control may impose time penalties or other sanctions for rule breaches. Wait for official confirmation.","De wedstrijdleiding kan tijdstraffen of andere sancties opleggen. Wacht op officiële bevestiging."),Bi("A driver is under investigation. What do you report?","Een coureur wordt onderzocht. Wat meld je?"), listOf(Bi("An investigation, not a confirmed penalty","Een onderzoek, geen bevestigde straf"),Bi("A definite disqualification","Een zekere diskwalificatie"),Bi("Nothing can happen","Er kan niets gebeuren"))),
 Lesson("facts", 3, Bi("Facts versus guesses","Feiten en vermoedens"),Bi("Describe what you can see, then distinguish possible explanations from confirmed facts.","Beschrijf wat je ziet en onderscheid mogelijke verklaringen van bevestigde feiten."),Bi("A car slows unexpectedly. What do you say?","Een auto vertraagt onverwacht. Wat zeg je?"), listOf(Bi("The car is slowing; the cause is unclear","De auto vertraagt; de oorzaak is onbekend"),Bi("The engine has definitely failed","De motor is zeker kapot"),Bi("The driver has retired for sure","De coureur is zeker uitgevallen"))),
 Lesson("battle", 3, Bi("Tell the battle","Vertel het duel"),Bi("Explain who is fighting for position, where the action happens and what changes.","Leg uit wie om positie strijdt, waar de actie gebeurt en wat verandert."),Bi("Two cars swap positions. What matters most?","Twee auto's wisselen van positie. Wat is het belangrijkst?"), listOf(Bi("Who passed whom and where","Wie wie inhaalde en waar"),Bi("The colour of your microphone","De kleur van je microfoon"),Bi("An unrelated lap record","Een ongerelateerd ronderecord"))),
 Lesson("gap", 3, Bi("Explain the gap","Leg het verschil uit"),Bi("A time gap measures separation in seconds. A shrinking gap means the following car is gaining time.","Een tijdsverschil meet de afstand in seconden. Een kleiner verschil betekent dat de achtervolger tijd wint."),Bi("The gap drops from 4 to 2 seconds. What happened?","Het verschil daalt van 4 naar 2 seconden. Wat gebeurde er?"), listOf(Bi("The following car gained two seconds","De achtervolger won twee seconden"),Bi("The leader gained two seconds","De leider won twee seconden"),Bi("The race ended","De race eindigde")))
)
internal val knowledgeIds = lessons.map { it.id }.toSet()
private val groups = listOf(Bi("Flags and signals","Vlaggen en signalen"),Bi("Racing terminology","Racetermen"),Bi("Race procedures","Raceprocedures"),Bi("Think like a commentator","Denk als commentator"))
@Composable
internal fun KnowledgeAcademy(dutch:Boolean, completed:Set<String>, onComplete:(String)->Unit) {
 fun tr(en:String,nl:String)=if(dutch) nl else en
 var selected by rememberSaveable { mutableStateOf("") }
 var answer by rememberSaveable(selected) { mutableStateOf(-1) }
 val lesson=lessons.firstOrNull { it.id==selected }
 Text(tr("Race Knowledge Academy","Academie voor racekennis"),style=MaterialTheme.typography.headlineMedium)
 Text("${completed.intersect(knowledgeIds).size} / ${lessons.size} "+tr("lessons completed","lessen voltooid"))
 LinearProgressIndicator(progress={completed.intersect(knowledgeIds).size.toFloat()/lessons.size},modifier=Modifier.fillMaxWidth())
 if(lesson==null){
  groups.forEachIndexed { index, group ->
   Text(group.get(dutch),style=MaterialTheme.typography.titleLarge)
   lessons.filter{it.group==index}.forEach { item ->
    Card(onClick={selected=item.id},modifier=Modifier.fillMaxWidth()){
     Column(Modifier.padding(16.dp)){
      Text(item.title.get(dutch),style=MaterialTheme.typography.titleMedium)
      Text(if(item.id in completed) tr("Completed · practise again","Voltooid · opnieuw oefenen") else tr("Start lesson","Start les"))
     }
    }
   }
  }
 } else {
  TextButton(onClick={selected=""}){Text(tr("All lessons","Alle lessen"))}
  Text(lesson.title.get(dutch),style=MaterialTheme.typography.headlineSmall)
  if(lesson.group==0) Canvas(Modifier.fillMaxWidth().height(100.dp)){
   val x=size.width*.35f; val y=size.height*.12f; val w=size.width*.38f; val h=size.height*.65f
   drawLine(Color.Gray,Offset(x,y),Offset(x,size.height),5f)
   if(lesson.id=="finish"){
    for(a in 0..5) for(b in 0..3) drawRect(if((a+b)%2==0) Color.White else Color.Black,Offset(x+a*w/6,y+b*h/4),Size(w/6,h/4))
   } else drawRect(when(lesson.id){"yellow"->Color.Yellow;"green"->Color(0xFF22AA55);"red"->Color.Red;else->Color.Blue},Offset(x,y),Size(w,h))
  }
  Card(Modifier.fillMaxWidth()){Text(lesson.body.get(dutch),Modifier.padding(16.dp))}
  Text(lesson.question.get(dutch),style=MaterialTheme.typography.titleMedium)
  val order=remember(lesson.id){listOf(0,1,2).shuffled(kotlin.random.Random(lesson.id.hashCode()))}
  order.forEach { index ->
   OutlinedButton(onClick={answer=index;if(index==0)onComplete(lesson.id)},modifier=Modifier.fillMaxWidth(),enabled=answer!=0){Text(lesson.options[index].get(dutch))}
  }
  if(answer>=0){
   Text(if(answer==0)tr("Correct!","Correct!") else tr("Not quite. Try again.","Bijna. Probeer opnieuw."),color=MaterialTheme.colorScheme.primary)
   Text(lesson.body.get(dutch))
  }
  if(answer==0) Button(onClick={selected=lessons.getOrNull(lessons.indexOf(lesson)+1)?.id ?: ""}){Text(tr("Next lesson","Volgende les"))}
 }
}
