package nl.apexacademy.app
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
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
private data class Lesson(val id:String,val group:Int,val title:Bi,val body:Bi,val question:Bi,val options:List<Bi>,val level:Int=0)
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
 Lesson("gap", 3, Bi("Explain the gap","Leg het verschil uit"),Bi("A shrinking time gap means the following driver is gaining time, not necessarily passing yet.","Een kleiner tijdsverschil betekent dat de achtervolger tijd wint, maar nog niet noodzakelijk inhaalt."),Bi("The gap between first and second gets smaller over several laps. What does that tell you?","Het verschil tussen de eerste en tweede wordt over meerdere ronden kleiner. Wat vertelt dat je?"), listOf(Bi("The second-place driver is catching the leader","De nummer twee loopt in op de leider"),Bi("The leader is pulling away","De leider loopt verder uit"),Bi("An overtake has already happened","Er is al ingehaald"))),
 Lesson("scenario_0",0,Bi("Double yellow","Dubbel geel"),Bi("Be prepared to stop; no overtaking.","Wees bereid te stoppen; niet inhalen."),Bi("What does a waved double yellow warn of?","Waarvoor waarschuwt dubbel gezwaaid geel?"),listOf(Bi("Serious danger","Ernstig gevaar"),Bi("End of danger","Einde gevaar"),Bi("Race finish","Finish")),0),
 Lesson("scenario_1",0,Bi("Surface flag","Baanoppervlak"),Bi("The striped flag warns of reduced adhesion.","De gestreepte vlag waarschuwt voor minder grip."),Bi("A yellow flag with red stripes appears. What is the warning?","Een gele vlag met rode strepen verschijnt. Wat is de waarschuwing?"),listOf(Bi("Reduced grip on the surface","Minder grip op het baanoppervlak"),Bi("Pit lane closed","Pitstraat gesloten"),Bi("Faster traffic approaching","Sneller verkeer nadert")),1),
 Lesson("scenario_2",0,Bi("Black and orange","Zwart met oranje"),Bi("The driver must follow instructions to address the mechanical problem.","De coureur moet instructies volgen om het technische probleem op te lossen."),Bi("A car receives a black flag with orange disc and its number. What is the likely reason?","Een auto krijgt zwart met oranje cirkel en zijn nummer. Wat is de waarschijnlijke reden?"),listOf(Bi("A dangerous mechanical problem","Een gevaarlijk technisch probleem"),Bi("A qualifying lap record","Een kwalificatierecord"),Bi("A routine blue flag warning","Een gewone blauwe vlag")),2),
 Lesson("scenario_3",1,Bi("Sector","Sector"),Bi("Tracks are divided into timing sectors.","Circuits zijn verdeeld in tijdsectoren."),Bi("What is a sector time?","Wat is een sectortijd?"),listOf(Bi("Time for part of a lap","Tijd voor een deel van een ronde"),Bi("Time spent in the garage","Tijd in de garage"),Bi("Time behind the leader","Tijd achter de leider")),0),
 Lesson("scenario_4",1,Bi("Dirty air","Vuile lucht"),Bi("Turbulent air can reduce aerodynamic grip.","Turbulente lucht kan aerodynamische grip verminderen."),Bi("Why can following closely through a fast corner be difficult for an aero-dependent car?","Waarom kan dicht volgen in een snelle bocht lastig zijn voor een auto die afhankelijk is van aerodynamica?"),listOf(Bi("Disturbed airflow reduces downforce","Verstoorde lucht vermindert neerwaartse druk"),Bi("Fuel becomes heavier","Brandstof wordt zwaarder"),Bi("Gear ratios change","Overbrengingen veranderen")),1),
 Lesson("scenario_5",1,Bi("Balance","Balans"),Bi("Balance depends on the phase of the corner.","Balans hangt af van de fase van de bocht."),Bi("A car understeers on entry but oversteers on exit. What should an analyst conclude?","Een auto heeft onderstuur bij insturen en overstuur bij uitkomen. Wat concludeert een analist?"),listOf(Bi("Balance changes through the corner","De balans verandert tijdens de bocht"),Bi("Only front grip matters","Alleen grip voor telt"),Bi("The car has neutral balance throughout","De auto is overal neutraal")),2),
 Lesson("scenario_6",2,Bi("Formation lap","Formatieronde"),Bi("Drivers prepare cars and form up before the start.","Coureurs bereiden auto's voor en stellen zich op."),Bi("What is a formation lap for?","Waarvoor dient een formatieronde?"),listOf(Bi("Preparing for the start","Voorbereiden op de start"),Bi("Setting the final race result","De einduitslag bepalen"),Bi("Serving every penalty","Alle straffen uitzitten")),0),
 Lesson("scenario_7",2,Bi("Rolling start","Rollende start"),Bi("Start procedures depend on the series.","Startprocedures verschillen per klasse."),Bi("In a rolling start, what should a driver wait for before racing?","Waarop wacht een coureur bij een rollende start voordat hij racet?"),listOf(Bi("The authorised start signal","Het officiële startsignaal"),Bi("The first pit stop","De eerste pitstop"),Bi("The fastest lap","De snelste ronde")),1),
 Lesson("scenario_8",2,Bi("Restart","Herstart"),Bi("Use the applicable sporting regulations.","Gebruik het toepasselijke sportreglement."),Bi("Why should a commentator check the restart rules before declaring an early overtake illegal?","Waarom controleert een commentator de herstartregels voordat hij een vroege inhaalactie illegaal noemt?"),listOf(Bi("The permitted overtaking point varies by series","Het toegestane inhaalpunt verschilt per klasse"),Bi("All restarts allow passing anywhere","Alle herstarts laten overal inhalen toe"),Bi("Restart rules only apply to the leader","Herstartregels gelden alleen voor de leider")),2),
 Lesson("scenario_9",3,Bi("Driver names","Coureursnamen"),Bi("Numbers and timing help identify entries.","Nummers en timing helpen deelnemers herkennen."),Bi("What should you check before identifying a car on air?","Wat controleer je voordat je een auto op uitzending identificeert?"),listOf(Bi("Car number and driver information","Autonummer en coureursinformatie"),Bi("Only paint colour","Alleen de kleur"),Bi("Only engine sound","Alleen motorgeluid")),0),
 Lesson("scenario_10",3,Bi("Replay","Herhaling"),Bi("Distinguish live action from replay footage.","Onderscheid livebeelden van herhalingen."),Bi("A replay shows an earlier pass. How should you introduce it?","Een herhaling toont een eerdere inhaalactie. Hoe introduceer je die?"),listOf(Bi("Make clear it is a replay","Maak duidelijk dat het een herhaling is"),Bi("Describe it as live","Beschrijf het als live"),Bi("Announce a new race leader without checking","Meld zonder controle een nieuwe leider")),1),
 Lesson("scenario_11",3,Bi("Uncertain contact","Onzeker contact"),Bi("Avoid assigning responsibility without evidence.","Wijs geen schuld toe zonder bewijs."),Bi("Two cars collide but the camera misses the beginning. What is the best report?","Twee auto's botsen maar de camera mist het begin. Wat is het beste verslag?"),listOf(Bi("Describe visible contact and await evidence","Beschrijf zichtbaar contact en wacht op bewijs"),Bi("Assign blame to the trailing car","Geef de achterste auto de schuld"),Bi("Declare a penalty immediately","Kondig direct een straf aan")),2),
 Lesson("scenario_12",4,Bi("Braking","Remmen"),Bi("Heavy braking usually happens before corner entry.","Hard remmen gebeurt meestal voor het insturen."),Bi("Where do drivers normally do most heavy braking?","Waar remmen coureurs normaal het hardst?"),listOf(Bi("Before turning into a corner","Voor het insturen"),Bi("At full throttle on exit","Bij vol gas uit de bocht"),Bi("After crossing the finish only","Alleen na de finish")),0),
 Lesson("scenario_13",4,Bi("Exit","Uitgang"),Bi("Exit speed matters along the following straight.","Uitrijsnelheid telt op het volgende rechte stuk."),Bi("Why sacrifice entry speed before a long straight?","Waarom lever je instuursnelheid in voor een lang recht stuk?"),listOf(Bi("To improve exit speed","Om de uitrijsnelheid te verbeteren"),Bi("To increase drag","Om luchtweerstand te verhogen"),Bi("To avoid using gears","Om schakelen te vermijden")),1),
 Lesson("scenario_14",4,Bi("Linked corners","Gecombineerde bochten"),Bi("Optimise the sequence rather than one corner alone.","Optimaliseer de combinatie in plaats van één bocht."),Bi("Why might the ideal line through the first of two linked corners be slower in isolation?","Waarom kan de ideale lijn door de eerste van twee verbonden bochten op zichzelf trager zijn?"),listOf(Bi("It positions the car for the second corner","Het positioneert de auto voor de tweede bocht"),Bi("The first corner is untimed","De eerste bocht wordt niet gemeten"),Bi("The second corner has no grip","De tweede bocht heeft geen grip")),2),
 Lesson("scenario_15",5,Bi("Passing","Inhalen"),Bi("An overtake changes the order on track.","Een inhaalactie verandert de volgorde op de baan."),Bi("What is an overtake?","Wat is een inhaalactie?"),listOf(Bi("Passing another car","Een andere auto passeren"),Bi("Entering the pits","De pits inrijden"),Bi("Starting a formation lap","Een formatieronde beginnen")),0),
 Lesson("scenario_16",5,Bi("Switchback","Kruislijn"),Bi("A switchback can exploit a compromised exit.","Een kruislijn kan een slechte uitgang benutten."),Bi("A rival brakes late and runs wide. What can create a passing chance?","Een rivaal remt laat en loopt wijd. Wat kan een inhaalkans geven?"),listOf(Bi("A tighter exit with better acceleration","Een krappere uitgang met betere acceleratie"),Bi("Following the same wide line","Dezelfde wijde lijn volgen"),Bi("Braking after the next straight","Remmen na het volgende rechte stuk")),1),
 Lesson("scenario_17",5,Bi("Defending","Verdedigen"),Bi("Defence trades position against pace and exit quality.","Verdedigen vraagt een afweging tussen positie en tempo."),Bi("Why can a successful defence into one corner still cost a position later?","Waarom kan succesvol verdedigen in één bocht later toch een positie kosten?"),listOf(Bi("A compromised line can reduce exit speed","Een slechte lijn kan uitrijsnelheid kosten"),Bi("Defending automatically incurs a penalty","Verdedigen geeft automatisch straf"),Bi("The following car always has more power","De achtervolger heeft altijd meer vermogen")),2),
 Lesson("scenario_18",6,Bi("Wet tyres","Regenbanden"),Bi("Grooves help evacuate water.","Groeven helpen water afvoeren."),Bi("What helps a wet tyre move water away?","Wat helpt een regenband water afvoeren?"),listOf(Bi("Tread grooves","Profielgroeven"),Bi("Smooth tread","Glad loopvlak"),Bi("Wheel paint","Velgverf")),0),
 Lesson("scenario_19",6,Bi("Drying track","Opdrogende baan"),Bi("Wet tyres rely partly on water for cooling.","Regenbanden zijn deels afhankelijk van water voor koeling."),Bi("Why might wet tyres overheat on a drying track?","Waarom kunnen regenbanden oververhitten op een opdrogende baan?"),listOf(Bi("Less water cools them","Minder water koelt ze"),Bi("They gain more tread","Ze krijgen meer profiel"),Bi("The brakes stop working","De remmen stoppen met werken")),1),
 Lesson("scenario_20",6,Bi("Crossover","Omslagpunt"),Bi("The crossover depends on conditions, pace and risk.","Het omslagpunt hangt af van omstandigheden, tempo en risico."),Bi("What matters when choosing slicks on a drying track?","Wat telt bij de keuze voor slicks op een opdrogende baan?"),listOf(Bi("Expected grip and lap pace across the stint","Verwachte grip en tempo tijdens de stint"),Bi("Only the current air temperature","Alleen de huidige luchttemperatuur"),Bi("Only the leader's tyre choice","Alleen de bandenkeuze van de leider")),2),
 Lesson("scenario_21",7,Bi("Pit lane","Pitstraat"),Bi("Pit lane speed limits protect personnel.","Snelheidslimieten beschermen personeel."),Bi("Why is there a pit lane speed limit?","Waarom is er een snelheidslimiet in de pitstraat?"),listOf(Bi("To protect people in the pit lane","Om mensen in de pitstraat te beschermen"),Bi("To set qualifying order","Om kwalificatievolgorde te bepalen"),Bi("To warm tyres faster","Om banden sneller op te warmen")),0),
 Lesson("scenario_22",7,Bi("Undercut","Undercut"),Bi("An undercut works if fresh-tyre gains outweigh the costs.","Een undercut werkt als de winst op nieuwe banden de kosten overtreft."),Bi("What is the idea behind an undercut?","Wat is het idee achter een undercut?"),listOf(Bi("Pit earlier and gain time on fresh tyres","Eerder stoppen en tijd winnen op nieuwe banden"),Bi("Stay out until the race ends","Buiten blijven tot de finish"),Bi("Change drivers during qualifying","Coureurs wisselen tijdens kwalificatie")),1),
 Lesson("scenario_23",7,Bi("Traffic","Verkeer"),Bi("Traffic can erase the pace advantage.","Verkeer kan het tempovoordeel tenietdoen."),Bi("Why can an undercut fail even with faster fresh tyres?","Waarom kan een undercut mislukken ondanks snellere nieuwe banden?"),listOf(Bi("The car rejoins in slower traffic","De auto komt terug in langzamer verkeer"),Bi("Fresh tyres always cause penalties","Nieuwe banden geven altijd straf"),Bi("Pit stops cancel lap times","Pitstops wissen rondetijden")),2),
 Lesson("scenario_24",8,Bi("Race control","Wedstrijdleiding"),Bi("Officials communicate race decisions.","Officials communiceren wedstrijdbesluiten."),Bi("Who communicates official race decisions?","Wie communiceert officiële wedstrijdbesluiten?"),listOf(Bi("Race officials","Wedstrijdleiding"),Bi("The leading driver","De leidende coureur"),Bi("The television audience","Het televisiepubliek")),0),
 Lesson("scenario_25",8,Bi("Virtual safety car","Virtuele safetycar"),Bi("Virtual neutralisation generally controls pace rather than forming a queue.","Virtuele neutralisatie regelt doorgaans tempo in plaats van een rij te vormen."),Bi("How does a virtual safety car differ from a conventional safety car?","Hoe verschilt een virtuele safetycar van een gewone safetycar?"),listOf(Bi("Cars follow prescribed reduced pace without necessarily bunching up","Auto's volgen voorgeschreven lager tempo zonder noodzakelijk aan te sluiten"),Bi("Cars must all enter the garage","Alle auto's moeten naar de garage"),Bi("Cars race at full speed","Auto's racen op volle snelheid")),1),
 Lesson("scenario_26",8,Bi("Neutralisation","Neutralisatie"),Bi("Relative time loss depends on the pace of cars remaining on track.","Relatief tijdverlies hangt af van het tempo van auto's op de baan."),Bi("Why might a pit stop cost less relative race time during neutralisation?","Waarom kan een pitstop relatief minder racetijd kosten tijdens neutralisatie?"),listOf(Bi("Cars on track are travelling more slowly","Auto's op de baan rijden langzamer"),Bi("Tyre changes become instantaneous","Bandenwissels worden onmiddellijk"),Bi("The pit lane speed limit disappears","De pitlimiet verdwijnt")),2),
 Lesson("scenario_27",9,Bi("Endurance","Endurance"),Bi("A stint is a continuous period of driving.","Een stint is een aaneengesloten rijperiode."),Bi("What is a driver stint?","Wat is een rijdersstint?"),listOf(Bi("A period of driving before a change or stop","Een rijperiode voor een wissel of stop"),Bi("The entire qualifying classification","De hele kwalificatieuitslag"),Bi("A marshal's shift only","Alleen een marshaldienst")),0),
 Lesson("scenario_28",9,Bi("Classes","Klassen"),Bi("Overall and class standings are different.","Algemene en klasseklassementen verschillen."),Bi("A prototype passes a GT car in a multiclass race. Does it necessarily gain a class position?","Een prototype passeert een GT-auto in een race met meerdere klassen. Wint het noodzakelijk een klassepositie?"),listOf(Bi("No, class positions compare cars in the same class","Nee, klasseposities vergelijken auto's in dezelfde klasse"),Bi("Yes, every pass gains a class position","Ja, elke inhaalactie wint een klassepositie"),Bi("Only if it happens in the pits","Alleen in de pits")),1),
 Lesson("scenario_29",9,Bi("Endurance pace","Endurancetempo"),Bi("Endurance rewards sustained performance and reliability.","Endurance beloont constante prestaties en betrouwbaarheid."),Bi("Why might a team choose a sustainable pace rather than maximum attack for every lap?","Waarom kiest een team mogelijk een houdbaar tempo in plaats van elke ronde maximaal aan te vallen?"),listOf(Bi("To manage tyres, fuel and reliability","Om banden, brandstof en betrouwbaarheid te beheren"),Bi("Because fastest laps never count","Omdat snelste ronden nooit tellen"),Bi("Because passing is forbidden in endurance","Omdat inhalen verboden is in endurance")),2)
)
internal val knowledgeIds = lessons.map { it.id }.toSet()
private val groups = listOf(Bi("Flags and signals","Vlaggen en signalen"),Bi("Racing terminology","Racetermen"),Bi("Race procedures","Raceprocedures"),Bi("Think like a commentator","Denk als commentator"),Bi("Cornering","Bochten"),Bi("Overtaking","Inhalen"),Bi("Tyres and weather","Banden en weer"),Bi("Pit stops","Pitstops"),Bi("Race control","Wedstrijdleiding"),Bi("GT and endurance","GT en endurance"))
private val levels=listOf("Rookie","Pro","Expert")
private data class SkillEvidence(val attempts:Int=0,val score:Int=0,val seen:Set<String> = emptySet()) {
 fun record(id:String, correct:Boolean):SkillEvidence = SkillEvidence(attempts+1,(score + if(correct) (if(id in seen) 3 else 15) else -12).coerceIn(0,100),seen+id)
}
@Composable
private fun AcademyArt(name:String, modifier:Modifier){
 val context=androidx.compose.ui.platform.LocalContext.current
 val id=remember(name,context){context.resources.getIdentifier(name,"drawable",context.packageName)}
 if(id!=0) Image(painterResource(id),contentDescription=null,modifier=modifier,contentScale=ContentScale.Crop)
 else Box(modifier.background(Color(0xFF252B35)))
}
@Composable
internal fun KnowledgeAcademy(dutch:Boolean, completed:Set<String>, onComplete:(String)->Unit) {
 fun tr(en:String,nl:String)=if(dutch) nl else en
 val context=androidx.compose.ui.platform.LocalContext.current
 val prefs=remember(context){context.getSharedPreferences("academy_skills_v1",android.content.Context.MODE_PRIVATE)}
 val evidence=remember { mutableStateMapOf<Int,SkillEvidence>().apply {
  groups.indices.forEach { g -> put(g,SkillEvidence(prefs.getInt("attempts_$g",0),prefs.getInt("score_$g",0),prefs.getStringSet("seen_$g",emptySet())?.toSet() ?: emptySet())) }
 } }
 var session by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
 var cursor by rememberSaveable { mutableStateOf(0) }
 var answer by rememberSaveable { mutableStateOf(-1) }
 var correctCount by rememberSaveable { mutableStateOf(0) }
 var teaching by rememberSaveable { mutableStateOf(false) }
 var hint by rememberSaveable { mutableStateOf(false) }
 fun start(pool:List<Lesson>, learn:Boolean){
  session=ArrayList(pool.shuffled().take(5).map{it.id});cursor=0;answer=-1;correctCount=0;teaching=learn;hint=false
 }
 fun record(item:Lesson,correct:Boolean){
  val next=(evidence[item.group] ?: SkillEvidence()).record(item.id,correct)
  evidence[item.group]=next
  prefs.edit().putInt("attempts_${item.group}",next.attempts).putInt("score_${item.group}",next.score).putStringSet("seen_${item.group}",next.seen).apply()
 }
 var expanded by rememberSaveable { mutableStateOf(-1) }
 if(session.isEmpty()){
  Box(Modifier.fillMaxWidth().height(180.dp).clip(RoundedCornerShape(16.dp))){
   AcademyArt("academy_hero",Modifier.fillMaxSize())
   Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent,Color(0xEE10151D)))))
   Text(tr("Race Knowledge Academy","Academie voor racekennis"),modifier=Modifier.align(Alignment.BottomStart).padding(16.dp),color=Color.White,style=MaterialTheme.typography.headlineSmall)
  }
  Card(colors=CardDefaults.cardColors(containerColor=Color(0xFF202833)),modifier=Modifier.fillMaxWidth()){
   Row(Modifier.padding(16.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(16.dp)){
    val overall=groups.indices.map{evidence[it]?.score ?: 0}.average().toInt()
    Box(Modifier.size(76.dp),contentAlignment=Alignment.Center){
     CircularProgressIndicator(progress={overall/100f},modifier=Modifier.fillMaxSize(),color=Color(0xFFFF4057),trackColor=Color(0xFF404854))
     Text("$overall%",color=Color.White,style=MaterialTheme.typography.titleLarge)
    }
    Column(Modifier.weight(1f)){
     Text(tr("Your skill profile","Jouw vaardigheidsprofiel"),color=Color.White,style=MaterialTheme.typography.titleLarge)
     Text(tr("Train smarter. Build your race knowledge.","Train slimmer. Bouw je racekennis op."),color=Color(0xFFCFD5DF))
    }
   }
  }
  Button(onClick={
   val weakest=groups.indices.sortedBy{evidence[it]?.score ?: 0}
   val pool=weakest.flatMap{g-> val skill=evidence[g] ?: SkillEvidence(); val level=if(skill.score>=75 && skill.seen.size>=3) 2 else if(skill.score>=35) 1 else 0; lessons.filter{it.group==g && it.level==level}.shuffled().take(2)}
   start(pool.take(5),false)
  },modifier=Modifier.fillMaxWidth(),colors=ButtonDefaults.buttonColors(containerColor=Color(0xFFD52B43),contentColor=Color.White)){Text(tr("Recommended practice","Aanbevolen oefening"))}
  OutlinedButton(onClick={start(lessons.filter{it.level==0},false)},modifier=Modifier.fillMaxWidth()){Text(tr("Mixed challenge","Gemengde uitdaging"))}
  Text(tr("Training topics","Trainingsthema’s"),style=MaterialTheme.typography.titleLarge)
  groups.forEachIndexed { g, group ->
   val skill=evidence[g] ?: SkillEvidence()
   val label=when {
    skill.attempts==0 -> tr("Not assessed yet","Nog niet beoordeeld")
    skill.score>=75 && skill.seen.size>=3 -> tr("Strong fundamentals","Sterke basiskennis")
    skill.score>=35 -> tr("Developing","In ontwikkeling")
    else -> tr("Building foundations","Basis opbouwen")
   }
   Card(onClick={expanded=if(expanded==g) -1 else g},modifier=Modifier.fillMaxWidth(),colors=CardDefaults.cardColors(containerColor=Color(0xFF202833))){
    Row(Modifier.fillMaxWidth().heightIn(min=112.dp),verticalAlignment=Alignment.CenterVertically){
     AcademyArt(listOf("academy_flags","academy_terminology","academy_procedures","academy_commentary","academy_hero","academy_hero","academy_terminology","academy_procedures","academy_flags","academy_hero")[g],Modifier.width(108.dp).height(112.dp))
     Column(Modifier.weight(1f).padding(12.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
      Text(group.get(dutch),color=Color.White,style=MaterialTheme.typography.titleMedium)
      Text(label,color=Color(0xFFCFD5DF),style=MaterialTheme.typography.bodySmall)
      LinearProgressIndicator(progress={skill.score/100f},modifier=Modifier.fillMaxWidth(),color=Color(0xFFFF4057),trackColor=Color(0xFF404854))
      Text("${skill.score}%  ·  ${skill.attempts} "+tr("answers","antwoorden"),color=Color(0xFFCFD5DF),style=MaterialTheme.typography.labelSmall)
     }
     Text(if(expanded==g) "⌄" else "›",color=Color(0xFFFF4057),modifier=Modifier.padding(end=12.dp),style=MaterialTheme.typography.headlineSmall)
    }
    if(expanded==g) Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
     Button(onClick={start(lessons.filter{it.group==g && it.level==0},true)},modifier=Modifier.fillMaxWidth(),colors=ButtonDefaults.buttonColors(containerColor=Color(0xFFD52B43),contentColor=Color.White)){Text(tr("Learn fundamentals","Leer de basis"))}
     levels.forEachIndexed { level,name ->
      val pool=lessons.filter{it.group==g && it.level==level}
      OutlinedButton(onClick={start(pool,false)},modifier=Modifier.fillMaxWidth(),enabled=pool.isNotEmpty()){Text("$name · ${pool.size} "+tr("questions","vragen"),color=Color.White)}
     }
    }
   }
  }
 } else if(cursor>=session.size){
  Text(tr("Session complete","Sessie voltooid"),style=MaterialTheme.typography.headlineSmall)
  Text("$correctCount / ${session.size} "+tr("correct on first try","direct goed"))
  Text(tr("Your skill profile has been updated. Keep practising!","Je vaardigheidsprofiel is bijgewerkt. Blijf oefenen!"))
  Button(onClick={session=arrayListOf()}){Text(tr("Back to training","Terug naar training"))}
 } else {
  val item=lessons.first{it.id==session[cursor]}
  TextButton(onClick={session=arrayListOf()}){Text(tr("Back to training","Terug naar training"))}
  Text("${cursor+1} / ${session.size}")
  LinearProgressIndicator(progress={cursor.toFloat()/session.size},modifier=Modifier.fillMaxWidth())
  Text(groups[item.group].get(dutch)+" · "+levels[item.level],style=MaterialTheme.typography.titleMedium)
  if(teaching) Card(Modifier.fillMaxWidth()){Text(item.body.get(dutch),Modifier.padding(16.dp))}
  Text(item.question.get(dutch),style=MaterialTheme.typography.headlineSmall)
  val order=remember(session,cursor){listOf(0,1,2).shuffled()}
  order.forEach { index ->
   OutlinedButton(onClick={
    answer=index
    if(index==0){correctCount++;onComplete(item.id)}
    if(!teaching && !hint) record(item,index==0)
   },enabled=answer<0,modifier=Modifier.fillMaxWidth()){Text(item.options[index].get(dutch))}
  }
  if(answer<0 && !teaching){
   TextButton(onClick={hint=true}){Text(tr("Show lesson","Toon les"))}
   if(hint) Text(item.body.get(dutch))
  }
  if(answer>=0){
   Text(if(answer==0)tr("Correct!","Correct!") else tr("Keep learning","Blijf leren"),color=MaterialTheme.colorScheme.primary)
   if(answer!=0) Text(tr("Correct answer: ","Juiste antwoord: ")+item.options[0].get(dutch))
   Text(item.body.get(dutch))
   Button(onClick={cursor++;answer=-1;hint=false},modifier=Modifier.fillMaxWidth()){Text(tr("Continue","Verder"))}
  }
 }
}
