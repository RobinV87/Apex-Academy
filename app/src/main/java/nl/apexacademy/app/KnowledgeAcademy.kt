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
 Lesson("yellow", 0, Bi("Yellow flag","Gele vlag"),Bi("Yellow warns of danger. Drivers must slow down and must not overtake in the affected zone.","Geel waarschuwt voor gevaar. Coureurs moeten vertragen en mogen niet inhalen in de betreffende zone."),Bi("A car spins ahead and yellow flags appear. What should the drivers behind do?","Een auto spint en gele vlaggen verschijnen. Wat moeten de achtervolgers doen?"), listOf(Bi("Slow down and avoid overtaking","Vertragen en niet inhalen"),Bi("Overtake before the next corner","Inhalen voor de volgende bocht"),Bi("Maintain race speed","Racesnelheid behouden"))),
 Lesson("green", 0, Bi("Green flag","Groene vlag"),Bi("Green marks the end of a local danger zone.","Groen markeert het einde van een lokale gevarenzone."),Bi("You see green after a yellow zone. What changes?","Je ziet groen na een gele zone. Wat verandert er?"), listOf(Bi("Normal racing can resume in that area","Normaal racen mag daar worden hervat"),Bi("The whole race is restarted","De hele race wordt herstart"),Bi("The safety car must come out","De safetycar moet de baan op"))),
 Lesson("red", 0, Bi("Red flag","Rode vlag"),Bi("Red suspends the session. Drivers follow race control instructions.","Rood onderbreekt de sessie. Coureurs volgen de instructies van de wedstrijdleiding."),Bi("A serious incident causes a red flag. What happens to the race?","Een ernstig incident veroorzaakt een rode vlag. Wat gebeurt er met de race?"), listOf(Bi("It is suspended until race control decides what happens next","De race wordt onderbroken totdat de wedstrijdleiding beslist"),Bi("It continues behind the safety car","De race gaat verder achter de safetycar"),Bi("The current leader automatically wins","De huidige leider wint automatisch"))),
 Lesson("blue", 0, Bi("Blue flag","Blauwe vlag"),Bi("Blue warns of approaching faster traffic. Exact obligations vary by series.","Blauw waarschuwt voor naderend sneller verkeer. De precieze regels verschillen per klasse."),Bi("The race leader approaches a car that is a lap behind. Why might marshals show blue?","De leider nadert een auto met een ronde achterstand. Waarom tonen marshals mogelijk blauw?"), listOf(Bi("To warn the slower car about approaching traffic","Om de langzamere auto te waarschuwen voor naderend verkeer"),Bi("To tell the leader to pit","Om de leider naar de pits te sturen"),Bi("To announce a penalty for the leader","Om een straf voor de leider aan te kondigen"))),
 Lesson("finish", 0, Bi("Chequered flag","Geblokte vlag"),Bi("The chequered flag marks the end of the session for each car receiving it.","De geblokte vlag markeert het einde van de sessie voor elke auto die hem krijgt."),Bi("The winner receives the chequered flag while other cars are still racing. What should you expect?","De winnaar krijgt de geblokte vlag terwijl andere auto's nog racen. Wat verwacht je?"), listOf(Bi("The other cars finish as they reach the flag","De andere auto's finishen wanneer ze de vlag bereiken"),Bi("Everyone stops immediately on track","Iedereen stopt direct op de baan"),Bi("Everyone starts another racing lap","Iedereen begint nog een raceronde"))),
 Lesson("apex", 1, Bi("Apex","Apex"),Bi("The apex is the closest point to the inside of a corner on the chosen line.","De apex is het dichtstbijzijnde punt bij de binnenkant van een bocht op de gekozen lijn."),Bi("Why might a driver aim close to the inside of a corner?","Waarom rijdt een coureur mogelijk dicht langs de binnenkant van een bocht?"), listOf(Bi("To follow an efficient racing line","Om een efficiënte racelijn te volgen"),Bi("To increase braking distance","Om de remafstand te vergroten"),Bi("To avoid accelerating on exit","Om accelereren bij de uitgang te vermijden"))),
 Lesson("slipstream", 1, Bi("Slipstream","Slipstream"),Bi("A slipstream can reduce air resistance on a straight.","Een slipstream kan luchtweerstand op een recht stuk verminderen."),Bi("A car follows another down a long straight. What advantage might it gain?","Een auto volgt een andere op een lang recht stuk. Welk voordeel kan dit geven?"), listOf(Bi("Less air resistance and a chance to gain speed","Minder luchtweerstand en kans op meer snelheid"),Bi("More braking grip in every corner","Meer remgrip in elke bocht"),Bi("Less tyre wear in every situation","Minder bandenslijtage in elke situatie"))),
 Lesson("understeer", 1, Bi("Understeer","Onderstuur"),Bi("Understeer happens when the front loses grip and the car turns less than intended.","Onderstuur ontstaat wanneer de voorkant grip verliest en de auto minder draait dan bedoeld."),Bi("A driver turns the wheel but the car runs wide. Which tyres are likely losing grip?","Een coureur stuurt maar de auto loopt wijd. Welke banden verliezen waarschijnlijk grip?"), listOf(Bi("Front tyres","Voorbanden"),Bi("Rear tyres","Achterbanden"),Bi("Only the inside rear tyre","Alleen de binnenste achterband"))),
 Lesson("oversteer", 1, Bi("Oversteer","Overstuur"),Bi("Oversteer happens when the rear loses grip and the car rotates more than intended.","Overstuur ontstaat wanneer de achterkant grip verliest en de auto meer draait dan bedoeld."),Bi("The rear of a car slides outward in a corner. What is happening?","De achterkant van een auto glijdt naar buiten in een bocht. Wat gebeurt er?"), listOf(Bi("Oversteer","Overstuur"),Bi("Understeer","Onderstuur"),Bi("Slipstream","Slipstream"))),
 Lesson("line", 1, Bi("Racing line","Racelijn"),Bi("The best racing line depends on grip, braking and acceleration.","De beste racelijn hangt af van grip, remmen en accelereren."),Bi("Why might a driver choose a different racing line when it rains?","Waarom kiest een coureur mogelijk een andere racelijn bij regen?"), listOf(Bi("Grip can be different on wet parts of the track","Grip kan verschillen op natte delen van de baan"),Bi("The normal line is always forbidden in rain","De normale lijn is altijd verboden bij regen"),Bi("The outside line is always shorter","De buitenlijn is altijd korter"))),
 Lesson("qualifying", 2, Bi("Qualifying","Kwalificatie"),Bi("Qualifying usually determines the starting order using lap times or a series-specific format.","Kwalificatie bepaalt meestal de startvolgorde via rondetijden of een klassegebonden format."),Bi("Two drivers complete qualifying. One has a faster valid lap. What advantage does that normally give?","Twee coureurs voltooien de kwalificatie. Een heeft een snellere geldige ronde. Welk voordeel geeft dat normaal?"), listOf(Bi("A better starting position","Een betere startpositie"),Bi("A head start measured in seconds","Een voorsprong in seconden"),Bi("An extra lap in the race","Een extra ronde in de race"))),
 Lesson("grid", 2, Bi("Starting grid","Startopstelling"),Bi("Grid penalties can move a driver back on the starting grid.","Gridstraffen kunnen een coureur terugzetten op de startopstelling."),Bi("A driver qualifies fastest but receives a grid penalty. What can change?","Een coureur kwalificeert als snelste maar krijgt een gridstraf. Wat kan veranderen?"), listOf(Bi("Their starting position","Zijn startpositie"),Bi("Their recorded lap time","Zijn geregistreerde rondetijd"),Bi("The length of the race","De lengte van de race"))),
 Lesson("safety", 2, Bi("Safety car","Safetycar"),Bi("A conventional safety car slows and bunches the field, usually reducing gaps.","Een gewone safetycar vertraagt het veld en brengt auto's dichter bij elkaar."),Bi("The safety car comes out and cars bunch together. What happens to the leader's advantage?","De safetycar komt de baan op en auto's sluiten aan. Wat gebeurt er met de voorsprong van de leider?"), listOf(Bi("The time gap usually becomes smaller","Het tijdsverschil wordt meestal kleiner"),Bi("The leader automatically loses first place","De leider verliest automatisch de eerste plaats"),Bi("The time gap always stays the same","Het tijdsverschil blijft altijd gelijk"))),
 Lesson("pit", 2, Bi("Pit stops","Pitstops"),Bi("A tyre change costs time but can improve pace later in the race.","Een bandenwissel kost tijd maar kan later het tempo verbeteren."),Bi("A driver is struggling for grip on worn tyres. Why might the team call them into the pits?","Een coureur heeft weinig grip op versleten banden. Waarom roept het team hem mogelijk naar de pits?"), listOf(Bi("Fresh tyres may improve pace and grip","Nieuwe banden kunnen tempo en grip verbeteren"),Bi("A pit stop always improves track position immediately","Een pitstop verbetert altijd direct de baanpositie"),Bi("Worn tyres are always faster than fresh ones","Versleten banden zijn altijd sneller dan nieuwe"))),
 Lesson("penalty", 2, Bi("Penalties","Straffen"),Bi("An investigation is not a confirmed penalty. Report the official decision when available.","Een onderzoek is geen bevestigde straf. Meld de officiële beslissing zodra die bekend is."),Bi("Race control says a driver is under investigation. Has a penalty already been given?","De wedstrijdleiding meldt dat een coureur wordt onderzocht. Is er al een straf gegeven?"), listOf(Bi("Not necessarily; wait for the decision","Niet noodzakelijk; wacht op de beslissing"),Bi("Yes, every investigation means a time penalty","Ja, elk onderzoek betekent tijdstraf"),Bi("Yes, the driver must retire","Ja, de coureur moet opgeven"))),
 Lesson("facts", 3, Bi("Facts versus guesses","Feiten en vermoedens"),Bi("Good commentators separate what they see from what they suspect.","Goede commentatoren onderscheiden wat ze zien van wat ze vermoeden."),Bi("A car suddenly slows down. What should a commentator say before the cause is confirmed?","Een auto vertraagt plotseling. Wat zegt een commentator voordat de oorzaak bekend is?"), listOf(Bi("The car is slowing and we do not yet know why","De auto vertraagt en we weten nog niet waarom"),Bi("The engine has definitely failed","De motor is zeker kapot"),Bi("The driver has definitely run out of fuel","De brandstof is zeker op"))),
 Lesson("battle", 3, Bi("Tell the battle","Vertel het duel"),Bi("Describe the action and explain why it matters to the race.","Beschrijf de actie en leg uit waarom die belangrijk is voor de race."),Bi("A driver passes another for third place. What makes the best commentary?","Een coureur haalt een ander in voor de derde plaats. Wat is het beste commentaar?"), listOf(Bi("Explain who passed, where and which position changed","Leg uit wie inhaalde, waar en welke positie veranderde"),Bi("Only describe the speed of the leading car","Beschrijf alleen de snelheid van de leidende auto"),Bi("Predict the winner immediately","Voorspel direct de winnaar"))),
 Lesson("gap", 3, Bi("Explain the gap","Leg het verschil uit"),Bi("A shrinking time gap means the following driver is gaining time, not necessarily passing yet.","Een kleiner tijdsverschil betekent dat de achtervolger tijd wint, maar nog niet noodzakelijk inhaalt."),Bi("The gap between first and second gets smaller over several laps. What does that tell you?","Het verschil tussen de eerste en tweede wordt over meerdere ronden kleiner. Wat vertelt dat je?"), listOf(Bi("The second-place driver is catching the leader","De nummer twee loopt in op de leider"),Bi("The leader is pulling away","De leider loopt verder uit"),Bi("An overtake has already happened","Er is al ingehaald")))
)
internal val knowledgeIds = lessons.map { it.id }.toSet()
private val groups = listOf(Bi("Flags and signals","Vlaggen en signalen"),Bi("Racing terminology","Racetermen"),Bi("Race procedures","Raceprocedures"),Bi("Think like a commentator","Denk als commentator"))
@Composable
internal fun KnowledgeAcademy(dutch:Boolean, completed:Set<String>, onComplete:(String)->Unit) {
 fun tr(en:String,nl:String)=if(dutch) nl else en
 var selected by rememberSaveable { mutableStateOf("") }
 var answer by rememberSaveable(selected) { mutableStateOf(-1) }
 val lesson=lessons.firstOrNull { it.id==selected }
 Text(tr("Motorsport Fundamentals","Basiskennis motorsport"),style=MaterialTheme.typography.headlineMedium)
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
   if(answer==0) Text(lesson.body.get(dutch))
  }
  if(answer==0) Button(onClick={selected=lessons.getOrNull(lessons.indexOf(lesson)+1)?.id ?: ""}){Text(tr("Next lesson","Volgende les"))}
 }
}
