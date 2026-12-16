package nl.apexacademy.app

import android.os.Bundle
import android.content.Intent
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.net.URL
import javax.net.ssl.HttpsURLConnection
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight

class MainActivity : ComponentActivity() {
 override fun onCreate(savedInstanceState: Bundle?) {
  super.onCreate(savedInstanceState)
  enableEdgeToEdge()
  val prefs = getSharedPreferences("academy", MODE_PRIVATE)
  setContent {
   var name by remember { mutableStateOf(prefs.getString("name", "") ?: "") }
   var dutch by remember { mutableStateOf(prefs.getBoolean("dutch", false)) }
   var dark by remember { mutableStateOf(prefs.getBoolean("dark", true)) }
   var completed by remember { mutableStateOf(prefs.getStringSet("knowledge_completed", emptySet())?.toSet() ?: emptySet()) }
   var page by rememberSaveable { mutableStateOf(0) }
   var studioFocus by rememberSaveable { mutableStateOf(false) }
   val focused=studioFocus && (page==1 || page==6)
   androidx.activity.compose.BackHandler(enabled=focused){studioFocus=false}
   fun tr(en: String, nl: String) = if (dutch) nl else en
   val labels = listOf(tr("Dashboard","Dashboard"),tr("Broadcast Studio","Uitzendstudio"),tr("Race Knowledge","Racekennis"),tr("Strategy Lab","Strategielab"),tr("Media Centre","Mediacentrum"),tr("Settings","Instellingen"))
   val scope = rememberCoroutineScope()
   var update by remember { mutableStateOf<AcademyUpdate?>(null) }
   var status by remember { mutableStateOf("") }
   var checking by remember { mutableStateOf(false) }
   fun checkUpdate() {
    if (checking) return
    checking = true
    scope.launch {
     try {
      val installed = packageManager.getPackageInfo(packageName, 0).versionName ?: "0.1.0"
      update = withContext(Dispatchers.IO) { findAcademyUpdate(installed) }
      status = if (update == null) tr("No update available", "Geen update beschikbaar") else ""
     } catch (e: kotlinx.coroutines.CancellationException) { throw e }
     catch (_: Exception) { status = tr("Update check unavailable", "Updatecontrole niet beschikbaar") }
     finally { checking = false }
    }
   }
   LaunchedEffect(Unit) { checkUpdate() }
   val red = Color(0xFFEF4055)
   MaterialTheme(colorScheme = if(dark) darkColorScheme(primary=red, background=Color(0xFF101216), surface=Color(0xFF20242C)) else lightColorScheme(primary=Color(0xFFB91C35))) {
    Surface(Modifier.fillMaxSize()) {
     BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding()) {
      val wide = maxWidth >= 700.dp
      val fourColumns = maxWidth >= 1050.dp
      val navigation: @Composable () -> Unit = {
       Text("APEX", color=MaterialTheme.colorScheme.primary, fontSize=30.sp, fontWeight=FontWeight.Black)
       Text("A C A D E M Y", fontSize=12.sp)
       Spacer(Modifier.height(20.dp))
       labels.forEachIndexed { index, label ->
        TextButton(onClick={page=index}, modifier=Modifier.fillMaxWidth()) { Text(label, color=if(page==index) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface) }
       }
      }
      val content: @Composable () -> Unit = {
       Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement=Arrangement.spacedBy(16.dp)) {
        update?.let { available ->
         Card(Modifier.fillMaxWidth()) {
          Column(Modifier.padding(16.dp), verticalArrangement=Arrangement.spacedBy(8.dp)) {
           Text(tr("Update available", "Update beschikbaar") + " " + available.version, color=MaterialTheme.colorScheme.primary)
           Text(available.notes.take(1600))
           Button(onClick={
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(available.url)))
           }) { Text(tr("Download update", "Download update")) }
          }
         }
        }
        if(page==0) {
         Box(Modifier.fillMaxWidth().height(if(wide) 220.dp else 180.dp)) {
          RaceArtwork(0, Modifier.fillMaxSize())
          Column(Modifier.align(Alignment.CenterStart).padding(20.dp)) {
           Text(if(name.isBlank()) tr("Welcome to Apex Academy","Welkom bij Apex Academy") else tr("Welcome, ","Welkom, ")+name, color=Color.White, fontWeight=FontWeight.Black, fontSize=28.sp)
           Text(tr("YOUR MOTORSPORT JOURNEY","JOUW MOTORSPORTREIS"), color=Color(0xFFFF6575))
          }
         }
         Card(Modifier.fillMaxWidth()) {
          Column(Modifier.padding(24.dp), verticalArrangement=Arrangement.spacedBy(12.dp)) {
           Text(tr("RECOMMENDED TRAINING","AANBEVOLEN TRAINING"), color=MaterialTheme.colorScheme.primary)
           Text(tr("Race Knowledge Academy","Academie voor racekennis"), style=MaterialTheme.typography.headlineSmall)
           Text(tr("Master flags, racing terms and race procedures.","Leer vlaggen, racetermen en raceprocedures."))
           Button(onClick={page=2}) { Text(tr("View training","Bekijk training")) }
           OutlinedButton(onClick={page=1}) { Text(tr("Broadcast Studio","Uitzendstudio")) }
          }
         }
         Text(tr("Training centre","Trainingscentrum"), style=MaterialTheme.typography.titleLarge)
         val descriptions=listOf(tr("Find your voice","Vind je stem"),tr("Rules and flags","Regels en vlaggen"),tr("Think like an engineer","Denk als een engineer"),tr("Report the race","Versla de race"))
         val groups = if(fourColumns) listOf(1..4) else listOf(1..2,3..4)
         for(group in groups) {
          Row(horizontalArrangement=Arrangement.spacedBy(12.dp)) {
           for(i in group) {
            Card(onClick={page=i}, modifier=Modifier.weight(1f)) {
             Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
              RaceArtwork(i, Modifier.fillMaxWidth().height(112.dp))
              Column(Modifier.padding(12.dp), verticalArrangement=Arrangement.spacedBy(8.dp)) {
              Text("0"+i, color=MaterialTheme.colorScheme.primary, fontWeight=FontWeight.Bold)
              Text(labels[i], style=MaterialTheme.typography.titleMedium)
              Text(descriptions[i-1])
              }
             }
            }
           }
          }
         }
         Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(20.dp), verticalArrangement=Arrangement.spacedBy(8.dp)) {
          Text(tr("Academy progress","Academievoortgang"), style=MaterialTheme.typography.titleLarge)
          Text(tr("Rookie commentator","Beginnend commentator"))
          LinearProgressIndicator(progress={completed.intersect(knowledgeIds).size.toFloat()/knowledgeIds.size}, modifier=Modifier.fillMaxWidth())
          Text("${completed.intersect(knowledgeIds).size} / ${knowledgeIds.size} " + tr("Race Knowledge lessons completed","Racekennislessen voltooid"))
         } }
        } else if(page==1) {
         TextButton(onClick={studioFocus=!studioFocus}){Text(if(focused)tr("Exit focus mode","Focusmodus sluiten")else tr("Enter focus mode","Focusmodus openen"))}
         CommentaryBooth(dutch)
        } else if(page==2) {
         KnowledgeAcademy(dutch, completed) { id ->
          completed = completed + id
          prefs.edit().putStringSet("knowledge_completed", completed).apply()
         }
        } else if(page==3) {
         StrategyLab(dutch)
        } else if(page==6) {
         TextButton(onClick={studioFocus=!studioFocus}){Text(if(focused)tr("Exit focus mode","Focusmodus sluiten")else tr("Enter focus mode","Focusmodus openen"))}
         CommentaryBooth(dutch,initialTab=4)
        } else if(page==4) {
         MediaCentre(dutch)
        } else if(page==5) {
         Text(labels[5], style=MaterialTheme.typography.headlineMedium)
         Text("Version " + packageManager.getPackageInfo(packageName, 0).versionName)
         Button(onClick={checkUpdate()}, enabled=!checking) { Text(if(checking) tr("Checking…","Controleren…") else tr("Check for updates","Controleer op updates")) }
         if(status.isNotBlank()) Text(status)
         OutlinedTextField(value=name,onValueChange={name=it; prefs.edit().putString("name",it).apply()},label={Text(tr("Your name","Je naam"))},singleLine=true)
         Row(horizontalArrangement=Arrangement.spacedBy(12.dp)) {
          FilterChip(selected=!dutch,onClick={dutch=false;prefs.edit().putBoolean("dutch",false).apply()},label={Text("English")})
          FilterChip(selected=dutch,onClick={dutch=true;prefs.edit().putBoolean("dutch",true).apply()},label={Text("Nederlands")})
         }
         Row(horizontalArrangement=Arrangement.spacedBy(12.dp)) { Text(tr("Dark theme","Donker thema")); Switch(checked=dark,onCheckedChange={dark=it;prefs.edit().putBoolean("dark",it).apply()}) }
        } else {
         Text(labels[page],style=MaterialTheme.typography.headlineMedium)
         Text(tr("Coming soon","Binnenkort beschikbaar"),color=MaterialTheme.colorScheme.primary)
         Text(tr("This training module is not available in Phase 1A yet.","Deze trainingsmodule is nog niet beschikbaar in fase 1A."))
         Button(onClick={page=0}) { Text(tr("Back to dashboard","Terug naar dashboard")) }
        }
       }
      }
      if(wide) Row(Modifier.fillMaxSize()) {
       if(!focused) Column(Modifier.width(220.dp).fillMaxHeight().background(MaterialTheme.colorScheme.surface).verticalScroll(rememberScrollState()).padding(16.dp)) { navigation() }
       Box(Modifier.weight(1f)) { content() }
      } else Column {
       if(!focused) Row(Modifier.fillMaxWidth().padding(8.dp), horizontalArrangement=Arrangement.SpaceBetween) {
        TextButton(onClick={page=0}) { Text("APEX") }
        TextButton(onClick={page=5}) { Text(labels[5]) }
       }
       Box(Modifier.weight(1f)) { content() }
      }
     }
    }
   }
  }
 }
}

@Composable
private fun RaceArtwork(kind: Int, modifier: Modifier) {
 val context = LocalContext.current
 val artworkId = context.resources.getIdentifier("race_art_" + kind, "drawable", context.packageName)
 if (artworkId != 0) {
  Box(modifier) {
   Image(painterResource(artworkId), contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
   if (kind == 0) Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(listOf(Color(0xEE101216), Color(0x77101216), Color.Transparent))))
  }
  return
 }
 Canvas(modifier) {
  val w=size.width; val h=size.height
  val red=Color(0xFFFF304D); val steel=Color(0xFF8093A8)
  drawRect(Brush.linearGradient(listOf(Color(0xFF10131C),Color(0xFF303C50),Color(0xFF151821))))
  fun polygon(points: List<Offset>, color: Color) {
   val p=Path().apply { moveTo(points.first().x,points.first().y); points.drop(1).forEach { lineTo(it.x,it.y) }; close() }; drawPath(p,color)
  }
  for(i in 0..7) drawLine(red.copy(alpha=.18f),Offset(w*.45f+i*w*.09f,0f),Offset(w*.15f+i*w*.12f,h),strokeWidth=2f)
  when(kind) {
   0 -> {
    polygon(listOf(Offset(w*.43f,h),Offset(w*.74f,h*.38f),Offset(w*.83f,h*.38f),Offset(w,h)),Color(0xFF343842))
    for(i in 0..5) drawLine(Color.White.copy(alpha=.6f),Offset(w*.78f,h*.45f+i*h*.1f),Offset(w*.78f,h*.48f+i*h*.1f),strokeWidth=3f+i)
    val x=w*.79f; val y=h*.73f
    for(dx in listOf(-.13f,.13f)) drawRoundRect(Color(0xFF08090C),Offset(x+dx*w-w*.045f,y-h*.13f),Size(w*.09f,h*.25f),androidx.compose.ui.geometry.CornerRadius(h*.035f))
    polygon(listOf(Offset(x-w*.15f,y+h*.06f),Offset(x-w*.07f,y-h*.08f),Offset(x-w*.035f,y-h*.27f),Offset(x+w*.035f,y-h*.27f),Offset(x+w*.07f,y-h*.08f),Offset(x+w*.15f,y+h*.06f)),red)
    drawOval(Color(0xFF111722),Offset(x-w*.035f,y-h*.19f),Size(w*.07f,h*.12f))
    drawRect(red,Offset(x-w*.17f,y+h*.07f),Size(w*.34f,h*.035f))
   }
   1 -> {
    drawRoundRect(steel,Offset(w*.42f,h*.12f),Size(w*.16f,h*.49f),androidx.compose.ui.geometry.CornerRadius(w*.08f))
    for(i in 0..5) drawLine(Color(0xFF293342),Offset(w*.44f,h*(.18f+i*.055f)),Offset(w*.56f,h*(.18f+i*.055f)),2f)
    drawArc(red,0f,180f,false,Offset(w*.34f,h*.23f),Size(w*.32f,h*.48f),style=androidx.compose.ui.graphics.drawscope.Stroke(5f))
    drawLine(steel,Offset(w*.5f,h*.71f),Offset(w*.5f,h*.9f),5f)
   }
   2 -> {
    for(a in 0..5) for(b in 0..3) drawRect(if((a+b)%2==0) Color.White else Color(0xFF151821),Offset(w*.22f+a*w*.105f,h*.15f+b*h*.15f),Size(w*.105f,h*.15f))
    drawLine(steel,Offset(w*.22f,h*.12f),Offset(w*.22f,h*.94f),5f)
   }
   3 -> {
    for(i in 0..4) drawLine(steel.copy(alpha=.3f),Offset(w*.1f,h*(.15f+i*.16f)),Offset(w*.9f,h*(.15f+i*.16f)),1f)
    val values=listOf(.8f,.55f,.65f,.3f,.45f,.18f,.32f)
    for(i in 0 until values.lastIndex) drawLine(red,Offset(w*(.1f+i*.13f),h*values[i]),Offset(w*(.1f+(i+1)*.13f),h*values[i+1]),4f)
   }
   4 -> {
    drawRoundRect(steel,Offset(w*.24f,h*.25f),Size(w*.48f,h*.5f),androidx.compose.ui.geometry.CornerRadius(8f))
    drawCircle(Color(0xFF111722),h*.19f,Offset(w*.48f,h*.5f))
    drawCircle(red,h*.12f,Offset(w*.48f,h*.5f),style=androidx.compose.ui.graphics.drawscope.Stroke(4f))
    polygon(listOf(Offset(w*.72f,h*.38f),Offset(w*.88f,h*.25f),Offset(w*.88f,h*.75f),Offset(w*.72f,h*.62f)),steel)
   }
  }
  if(kind==0) drawRect(Brush.horizontalGradient(listOf(Color(0xEE101216),Color(0x99101216),Color.Transparent)))
 }
}

private data class AcademyUpdate(val version: String, val notes: String, val url: String)
private fun findAcademyUpdate(installed: String): AcademyUpdate? {
 val connection = URL("https://api.github.com/repos/RobinV87/Apex-Academy/releases/latest").openConnection() as HttpsURLConnection
 connection.connectTimeout = 8000
 connection.readTimeout = 8000
 connection.setRequestProperty("Accept", "application/vnd.github+json")
 try {
  if (connection.responseCode == 404) return null
  check(connection.responseCode == 200)
  val release = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
  val version = release.getString("tag_name").removePrefix("v")
  fun parts(v: String) = v.split(".").map { it.toIntOrNull() ?: 0 }
  val a = parts(version); val b = parts(installed)
  val difference = (0 until maxOf(a.size,b.size)).map { a.getOrElse(it){0}.compareTo(b.getOrElse(it){0}) }.firstOrNull { it != 0 } ?: 0
  if (difference <= 0) return null
  val assets = release.getJSONArray("assets")
  for (i in 0 until assets.length()) {
   val asset = assets.getJSONObject(i)
   if (asset.getString("name") == "Apex-Academy.apk") {
    val url = asset.getString("browser_download_url")
    if (url.startsWith("https://github.com/RobinV87/Apex-Academy/releases/download/"))
     return AcademyUpdate(version, release.optString("body"), url)
   }
  }
  return null
 } finally { connection.disconnect() }
}

private data class StrategyExercise(val title:String,val titleNl:String,val brief:String,val briefNl:String,val lap:Int,val total:Int,val age:Int,val remaining:Int,val gap:Double,val loss:Double,val options:List<String>,val optionsNl:List<String>,val costs:List<Double>,val explanations:List<String>,val explanationsNl:List<String>)
private val strategyExercises=listOf(
 StrategyExercise("The undercut","De undercut","The leader is slowing on old tyres. You have clear air after a stop.","De leider vertraagt op oude banden. Na een stop heb je vrije baan.",18,53,18,38,2.4,23.5,listOf("Pit now for hard tyres","Wait three laps","Pit for soft tyres"),listOf("Nu naar harde banden","Wacht drie ronden","Naar zachte banden"),listOf(23.5+35*.35,23.5+3*1.4+32*.35,2*23.5+35*.1),listOf("Fresh tyres can recover time while the rival stays out. The hard compound can reach the finish in this model.","Waiting costs time on worn tyres.","The soft tyre needs another stop in this model."),listOf("Verse banden winnen tijd terwijl de rivaal doorrijdt. Hard haalt in dit model de finish.","Wachten kost tijd op versleten banden.","Zacht vereist in dit model nog een stop.")),
 StrategyExercise("Rain is arriving","Regen op komst","Rain is increasing. Slicks lose four seconds per lap over the next three laps compared with intermediates. Both strategies need one stop.","De regen neemt toe. Slicks verliezen de komende drie ronden vier seconden per ronde ten opzichte van intermediates. Beide strategieën vereisen één stop.",27,45,12,65,5.0,21.0,listOf("Fit intermediates now","Wait three laps","Fit full wets now"),listOf("Nu intermediates","Wacht drie ronden","Nu regenbanden"),listOf(21.0,21.0+3*4,21.0+18*.8),listOf("Intermediates suit the modeled damp conditions.","Waiting loses twelve seconds before the stop.","Full wets are slower on the modeled damp surface."),listOf("Intermediates passen bij de gemodelleerde vochtige baan.","Wachten kost twaalf seconden voor de stop.","Regenbanden zijn trager op de gemodelleerde vochtige baan.")),
 StrategyExercise("Safety car opportunity","Safetycar-kans","A safety car reduces pit loss to twelve seconds. You need one more stop and have enough tyre life to finish after it.","Een safetycar verlaagt pitverlies tot twaalf seconden. Je hebt nog één stop nodig en kunt daarna de finish halen.",32,50,20,30,3.2,12.0,listOf("Pit under safety car","Wait for green flag","Stay out without stopping"),listOf("Stop onder safetycar","Wacht op groen","Rijd door zonder stop"),listOf(12.0,23.0,18*1.6),listOf("The neutralised field reduces the relative cost of a stop.","A green flag stop costs eleven seconds more in this model.","Old tyres lose time over the remaining laps; this is a pace-only comparison, not a legality check."),listOf("Het geneutraliseerde veld verlaagt het relatieve pitverlies.","Een stop onder groen kost in dit model elf seconden meer.","Oude banden verliezen tijd; dit vergelijkt tempo, niet reglementen."))
)
@Composable
private fun GuidedStrategy(dutch:Boolean){
 fun tr(en:String,nl:String)=if(dutch)nl else en
 val prefs=LocalContext.current.getSharedPreferences("strategy_lab_v1",0)
 var index by rememberSaveable{mutableStateOf(0)}
 var selected by rememberSaveable{mutableStateOf(-1)}
 var completed by remember{mutableStateOf(prefs.getStringSet("completed",emptySet())?.toSet()?:emptySet())}
 val e=strategyExercises[index]
 val best=e.costs.minOrNull()?:0.0
 Text("APEX / STRATEGY LAB",style=MaterialTheme.typography.headlineMedium,color=MaterialTheme.colorScheme.primary)
 Text(tr("Think like a race engineer","Denk als een race-engineer"))
 Text(tr("Completed scenarios","Voltooide scenario's")+": ${completed.size} / ${strategyExercises.size}")
 LinearProgressIndicator(progress={completed.size.toFloat()/strategyExercises.size},modifier=Modifier.fillMaxWidth())
 Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){
  for(i in strategyExercises.indices)FilterChip(selected=index==i,onClick={index=i;selected=-1},label={Text("${i+1}")})
 }
 Card(Modifier.fillMaxWidth()){
  Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
   Text(if(dutch)e.titleNl else e.title,style=MaterialTheme.typography.headlineSmall)
   Text(tr("Lap","Ronde")+" ${e.lap} / ${e.total} • P2 • +${e.gap}s")
   Text(tr("Medium tyres","Medium banden")+" • ${e.age} "+tr("laps old","ronden oud"))
   LinearProgressIndicator(progress={e.remaining/100f},modifier=Modifier.fillMaxWidth(),color=Color(0xFFFFC447))
   Text("${e.remaining}% "+tr("tyre life remaining","bandenleven over"))
   Text(tr("Pit time loss","Pitverlies")+": ${e.loss}s")
   HorizontalDivider()
   Text(tr("PIT WALL BRIEFING","PITMUURBRIEFING"),fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.primary)
   Text(if(dutch)e.briefNl else e.brief)
   for(i in e.options.indices){
    OutlinedButton(modifier=Modifier.fillMaxWidth(),enabled=selected<0,onClick={selected=i;completed=completed+index.toString();prefs.edit().putStringSet("completed",completed).apply()}){Text(if(dutch)e.optionsNl[i]else e.options[i])}
   }
   if(selected>=0){
    HorizontalDivider()
    Text(if(e.costs[selected]==best)tr("Best modeled decision","Beste gemodelleerde keuze")else tr("Alternative decision","Alternatieve keuze"),fontWeight=FontWeight.Bold)
    Text(if(dutch)e.explanationsNl[selected]else e.explanations[selected])
    for(i in e.costs.indices){
     Text((if(dutch)e.optionsNl[i]else e.options[i])+" • +"+String.format(java.util.Locale.US,"%.1fs",e.costs[i]-best),color=if(e.costs[i]==best)Color(0xFF55D98B)else MaterialTheme.colorScheme.onSurface)
    }
    Text(tr("Commentary challenge: explain the decision, its risk and its likely consequence in 30 seconds.","Commentaaropdracht: leg de keuze, het risico en het waarschijnlijke gevolg uit in 30 seconden."))
    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
     OutlinedButton(onClick={selected=-1}){Text(tr("Retry","Opnieuw"))}
     Button(onClick={index=(index+1)%strategyExercises.size;selected=-1}){Text(tr("Next scenario","Volgend scenario"))}
    }
   }
  }
 }
 Text(tr("Training model: illustrative time costs, not live race predictions. Lower modeled time cost is better.","Trainingsmodel: illustratieve tijdkosten, geen live racevoorspellingen. Lagere gemodelleerde tijdkosten zijn beter."),style=MaterialTheme.typography.bodySmall)
}

private data class LabCompound(val name:String,val nl:String,val pace:Double,val wear:Double,val color:Color)
private val labTyres=listOf(
 LabCompound("Soft","Zacht",-.8,.052,Color(0xFFFF4055)),
 LabCompound("Medium","Medium",0.0,.032,Color(0xFFFFD447)),
 LabCompound("Hard","Hard",.65,.020,Color(0xFFEEEEEE)),
 LabCompound("Intermediate","Intermediate",2.0,.035,Color(0xFF55D98B)),
 LabCompound("Wet","Regen",4.0,.028,Color(0xFF488AFF))
)
private data class LabCircuit(val name:String,val laps:Int,val pace:Double,val wear:Double,val pit:Double)
private val labCircuits=listOf(LabCircuit("Monza",53,81.0,1.0,23.5),LabCircuit("Spa",44,108.0,.95,22.0),LabCircuit("Silverstone",52,90.0,1.15,22.5),LabCircuit("Suzuka",53,94.0,1.12,23.0),LabCircuit("Monaco",78,75.0,.75,20.0),LabCircuit("Zandvoort",72,73.0,1.05,21.0))
private data class StrategyRun(val pace:List<Double>,val life:List<Double>,val cumulative:List<Double>,val stops:List<Int>,val exhausted:Int)
private fun calculateStrategy(laps:Int,first:Int,second:Int,third:Int,stop:Int,stop2:Int,rain:Int,rainLap:Int,traffic:Int,safetyLap:Int,circuit:LabCircuit=labCircuits[0],rival:List<Double>?=null):StrategyRun{
 val pace=mutableListOf<Double>();val life=mutableListOf<Double>();val cumulative=mutableListOf<Double>();val stops=mutableListOf<Int>()
 var tyre=first;var wear=0.0;var total=0.0;var exhausted=0
 for(lap in 1..laps){
  val pit=lap==stop+1 || (stop2>stop && lap==stop2+1)
  if(pit){tyre=if(lap==stop+1)second else third;wear=0.0;stops.add(lap-1)}
  val t=labTyres[tyre]
  val water=if(lap>=rainLap)rain/100.0 else 0.0
  val weather=when(tyre){0,1,2->water*water*24;3->kotlin.math.abs(water-.45)*9;else->kotlin.math.abs(water-.85)*10}
  val neutral=safetyLap>0 && lap in safetyLap..safetyLap+2
  val gap=if(lap>1 && rival!=null)total-rival[lap-2] else 999.0
  val lapTime=circuit.pace+t.pace+wear*3+maxOf(0.0,wear-1)*12+weather+traffic*.04*(if(gap in 0.0..2.0)1.0 else .15)
  val pitLoss=if(pit){if(neutral)circuit.pit*.51 else circuit.pit}else 0.0
  val elapsed=(if(neutral)maxOf(circuit.pace*1.54,lapTime)else lapTime)+pitLoss
  total+=elapsed
  wear+=t.wear*circuit.wear*(if(neutral).35 else 1.0)*(if(tyre>=3 && water<.2)2.5 else 1.0)
  if(wear>1)exhausted++
  pace.add(elapsed);life.add((1-wear).coerceIn(0.0,1.0)*100);cumulative.add(total)
 }
 return StrategyRun(pace,life,cumulative,stops,exhausted)
}
@Composable
private fun StrategyLab(dutch:Boolean){
 fun tr(en:String,nl:String)=if(dutch)nl else en
 var guided by rememberSaveable{mutableStateOf(false)}
 Text("APEX / STRATEGY LAB",style=MaterialTheme.typography.headlineMedium,color=Color(0xFF35B6CE))
 Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
  FilterChip(selected=!guided,onClick={guided=false},label={Text(tr("Sandbox","Sandbox"))})
  FilterChip(selected=guided,onClick={guided=true},label={Text(tr("Guided experiments","Begeleide oefeningen"))})
 }
 if(guided){GuidedStrategy(dutch);return}
 var circuitIndex by rememberSaveable{mutableStateOf(0)}
 val circuit=labCircuits[circuitIndex]
 val laps=circuit.laps
 var first by rememberSaveable{mutableStateOf(1)}
 var second by rememberSaveable{mutableStateOf(2)}
 var third by rememberSaveable{mutableStateOf(0)}
 var stop by rememberSaveable{mutableStateOf(18)}
 var two by rememberSaveable{mutableStateOf(false)}
 var stop2 by rememberSaveable{mutableStateOf(36)}
 var rain by rememberSaveable{mutableStateOf(0)}
 var rainLap by rememberSaveable{mutableStateOf(25)}
 var traffic by rememberSaveable{mutableStateOf(0)}
 var safety by rememberSaveable{mutableStateOf(false)}
 var safetyLap by rememberSaveable{mutableStateOf(19)}
 val prefs=LocalContext.current.getSharedPreferences("strategy_sandbox_v3",0)
 var saved by remember{mutableStateOf(prefs.getString("experiment","")?:"")}
 var rivalStop by rememberSaveable{mutableStateOf(24)}
 var rivalTyre by rememberSaveable{mutableStateOf(2)}
 val rival=remember(circuit,rivalStop,rivalTyre,rain,rainLap,traffic,safety,safetyLap){calculateStrategy(laps,1,rivalTyre,0,rivalStop,-1,rain,rainLap,traffic,if(safety)safetyLap else -1,circuit)}
 var baseline by remember{mutableStateOf<StrategyRun?>(null)}
 var baselineConditions by remember{mutableStateOf("")}
 val conditions="$circuitIndex/$rain/$rainLap/$traffic/$safety/$safetyLap/$rivalStop/$rivalTyre"
 val run=remember(circuit,first,second,third,stop,two,stop2,rain,rainLap,traffic,safety,safetyLap,rival){calculateStrategy(laps,first,second,third,stop,if(two)stop2 else -1,rain,rainLap,traffic,if(safety)safetyLap else -1,circuit,rival.cumulative)}
 fun time(v:Double)="%d:%05.2f".format(java.util.Locale.US,(v/60).toInt(),v%60)
 Card(Modifier.fillMaxWidth(),colors=CardDefaults.cardColors(containerColor=Color(0xFF151C29),contentColor=Color.White)){
  Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
   Text("PIT WALL / "+circuit.name.uppercase(),color=Color(0xFF35B6CE),fontWeight=FontWeight.Bold)
   Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
    Column{Text(tr("Projected race time","Verwachte racetijd"));Text(time(run.cumulative.last()),style=MaterialTheme.typography.headlineMedium,color=Color(0xFF65E8FF))}
    Column{Text(tr("Stops","Stops"));Text(run.stops.size.toString(),style=MaterialTheme.typography.headlineMedium)}
   }
   Text(tr("Stint plan","Stintplan"))
   Row(Modifier.fillMaxWidth().height(28.dp)){
    Box(Modifier.weight(stop.toFloat()).fillMaxHeight().background(labTyres[first].color),contentAlignment=Alignment.Center){Text(labTyres[first].name.take(1),color=Color.Black)}
    Box(Modifier.weight((if(two)stop2-stop else laps-stop).coerceAtLeast(1).toFloat()).fillMaxHeight().background(labTyres[second].color),contentAlignment=Alignment.Center){Text(labTyres[second].name.take(1),color=Color.Black)}
    if(two)Box(Modifier.weight((laps-stop2).coerceAtLeast(1).toFloat()).fillMaxHeight().background(labTyres[third].color),contentAlignment=Alignment.Center){Text(labTyres[third].name.take(1),color=Color.Black)}
   }
   StrategyGraph(tr("Lap time including stops (s)","Rondetijd inclusief stops (s)"),run.pace,baseline?.takeIf{baselineConditions==conditions}?.pace)
   StrategyGraph(tr("Tyre life (%)","Bandenleven (%)"),run.life,baseline?.takeIf{baselineConditions==conditions}?.life)
   baseline?.takeIf{baselineConditions==conditions}?.let{b->
    StrategyGraph(tr("Cumulative time delta (s)","Cumulatief tijdverschil (s)"),run.cumulative.zip(b.cumulative){a,z->a-z},List(laps){0.0})
    Text(tr("Difference vs saved plan","Verschil met opgeslagen plan")+": "+String.format(java.util.Locale.US,"%+.2fs",run.cumulative.last()-b.cumulative.last()))
   }
   if(baseline!=null && baselineConditions!=conditions)Text(tr("Conditions changed. Save a new reference for a fair comparison.","Omstandigheden gewijzigd. Sla een nieuwe referentie op voor een eerlijke vergelijking."))
   OutlinedButton(onClick={baseline=run;baselineConditions=conditions}){Text(tr("Save as comparison A","Bewaar als vergelijking A"))}
  }
 }
 Text(tr("Circuit","Circuit"),style=MaterialTheme.typography.titleLarge)
 for(group in listOf(0..2,3..5))Row(horizontalArrangement=Arrangement.spacedBy(4.dp)){
  for(i in group)FilterChip(selected=circuitIndex==i,onClick={circuitIndex=i;val n=labCircuits[i].laps;stop=stop.coerceIn(1,n-2);stop2=stop2.coerceIn(stop+1,n-1);rainLap=rainLap.coerceIn(1,n);safetyLap=safetyLap.coerceIn(1,n);rivalStop=rivalStop.coerceIn(1,n-1)},label={Text(labCircuits[i].name)})
 }
 Text(tr("Rival strategy","Strategie tegenstander"),style=MaterialTheme.typography.titleLarge)
 StrategySlider(tr("Rival pit lap","Pitronde tegenstander"),rivalStop,1,laps-1){rivalStop=it}
 StrategyTyrePicker(tr("Rival second compound","Tweede compound tegenstander"),rivalTyre,dutch){rivalTyre=it}
 val delta=run.cumulative.zip(rival.cumulative){a,b->a-b}
 StrategyGraph(tr("Gap to rival at lap end (s)","Verschil met tegenstander per ronde (s)"),delta,List(laps){0.0})
 Text(tr("Finish gap (negative = ahead)","Finishverschil (negatief = voor)")+": "+String.format(java.util.Locale.US,"%+.2fs",delta.last()))
 Text(tr("Estimated gap after first pit lap","Geschat verschil na eerste pitronde")+": "+String.format(java.util.Locale.US,"%+.2fs",delta[stop]))
 Text(tr("Gap after both first stops","Verschil na beide eerste stops")+": "+String.format(java.util.Locale.US,"%+.2fs",delta[maxOf(stop,rivalStop)]))
 Text(tr("Strategy controls","Strategiebediening"),style=MaterialTheme.typography.titleLarge)
 StrategyTyrePicker(tr("Starting compound","Startcompound"),first,dutch){first=it}
 StrategySlider(tr("First pit lap","Eerste pitronde"),stop,1,if(two)stop2-1 else laps-1){stop=it}
 StrategyTyrePicker(tr("Second stint","Tweede stint"),second,dutch){second=it}
 Row(verticalAlignment=Alignment.CenterVertically){Text(tr("Two-stop strategy","Tweestopstrategie"),Modifier.weight(1f));Switch(checked=two,onCheckedChange={two=it;if(it && stop>=laps-1)stop=laps-2;if(it)stop2=stop2.coerceIn(stop+1,laps-1)})}
 if(two){StrategySlider(tr("Second pit lap","Tweede pitronde"),stop2,stop+1,laps-1){stop2=it};StrategyTyrePicker(tr("Final stint","Laatste stint"),third,dutch){third=it}}
 Text(tr("Race conditions","Raceomstandigheden"),style=MaterialTheme.typography.titleLarge)
 StrategySlider(tr("Rain intensity (%)","Regenintensiteit (%)"),rain,0,100){rain=it}
 StrategySlider(tr("Rain begins on lap","Regen begint in ronde"),rainLap,1,laps){rainLap=it}
 StrategySlider(tr("Traffic intensity (%)","Verkeersdrukte (%)"),traffic,0,100){traffic=it}
 Row(verticalAlignment=Alignment.CenterVertically){Text(tr("Safety car (3 laps)","Safetycar (3 ronden)"),Modifier.weight(1f));Switch(checked=safety,onCheckedChange={safety=it})}
 if(safety)StrategySlider(tr("Safety car lap","Safetycar-ronde"),safetyLap,1,laps){safetyLap=it}
 var recommendation by remember(conditions,first,second,third,two){mutableStateOf<List<Int>?>(null)}
 val scope=rememberCoroutineScope()
 var optimizing by remember{mutableStateOf(false)}
 OutlinedButton(enabled=!optimizing,onClick={
  optimizing=true
  scope.launch{
   try{recommendation=withContext(Dispatchers.Default){
    var best=Double.POSITIVE_INFINITY;var pick=emptyList<Int>()
    for(a in 1 until laps){val candidates=if(two)(a+1 until laps).toList()else listOf(-1)
     for(b in candidates){val trial=calculateStrategy(laps,first,second,third,a,b,rain,rainLap,traffic,if(safety)safetyLap else -1,circuit,rival.cumulative)
      if(trial.exhausted==0 && trial.cumulative.last()<best){best=trial.cumulative.last();pick=listOf(a,b)}
     }
    };pick
   }}finally{optimizing=false}
  }
 }){Text(if(optimizing)tr("Calculating","Berekenen")else tr("Find best pit windows","Zoek beste pitvensters"))}
 recommendation?.let{pick->if(pick.isEmpty())Text(tr("No plan within modeled tyre life for these compounds.","Geen plan binnen gemodelleerd bandenleven voor deze compounds."))else{
  Text(tr("Suggested pit laps","Voorgestelde pitronde(s)")+": "+pick.filter{it>0}.joinToString())
  TextButton(onClick={stop=pick[0].coerceIn(1,laps-1);if(two)stop2=pick[1].coerceIn(stop+1,laps-1)}){Text(tr("Apply suggestion","Pas voorstel toe"))}
 }}
 Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){
  OutlinedButton(onClick={saved=listOf(circuitIndex,first,second,third,stop,if(two)1 else 0,stop2,rain,rainLap,traffic,if(safety)1 else 0,safetyLap,rivalStop,rivalTyre).joinToString(",");prefs.edit().putString("experiment",saved).apply()}){Text(tr("Save experiment","Bewaar experiment"))}
  OutlinedButton(enabled=saved.isNotEmpty(),onClick={val v=saved.split(",").mapNotNull{it.toIntOrNull()};if(v.size==14){circuitIndex=v[0];first=v[1];second=v[2];third=v[3];stop=v[4];two=v[5]==1;stop2=v[6];rain=v[7];rainLap=v[8];traffic=v[9];safety=v[10]==1;safetyLap=v[11];rivalStop=v[12];rivalTyre=v[13]}}){Text(tr("Load","Laad"))}
 }
 Text(tr("Engineering debrief","Engineering-evaluatie"),style=MaterialTheme.typography.titleLarge)
 Text(tr("Laps beyond modeled tyre life","Ronden voorbij gemodelleerd bandenleven")+": ${run.exhausted}",color=if(run.exhausted>0)Color(0xFFFF4055)else MaterialTheme.colorScheme.onSurface)
 Text(tr("Try changing one variable at a time. Compare total time, tyre life and pit losses.","Verander één variabele tegelijk. Vergelijk totaaltijd, bandenleven en pitverlies."))
 Text(tr("Simplified offline model. Traffic is a proximity-based pace penalty against one modeled rival; circuit parameters, safety car and weather are illustrative. No real race predictions or regulations validation.","Vereenvoudigd offline model. Verkeer is een tijdstraf op basis van afstand tot één tegenstander; circuitparameters, safetycar en weer zijn illustratief. Geen echte racevoorspellingen of reglementencontrole."),style=MaterialTheme.typography.bodySmall)
 OutlinedButton(onClick={circuitIndex=0;rivalStop=24;rivalTyre=2;first=1;second=2;third=0;stop=18;stop2=36;two=false;rain=0;rainLap=25;traffic=0;safety=false;safetyLap=19;baseline=null}){Text(tr("Reset experiment","Reset experiment"))}
}
@Composable
private fun StrategySlider(label:String,value:Int,min:Int,max:Int,onChange:(Int)->Unit){
 Text("$label: $value")
 if(max>min)Slider(value=value.toFloat(),onValueChange={onChange(kotlin.math.round(it).toInt().coerceIn(min,max))},valueRange=min.toFloat()..max.toFloat())
}
@Composable
private fun StrategyTyrePicker(label:String,selected:Int,dutch:Boolean,onChange:(Int)->Unit){
 Text(label,fontWeight=FontWeight.Bold)
 for(group in listOf(0..2,3..4))Row(horizontalArrangement=Arrangement.spacedBy(5.dp)){
  for(i in group){val t=labTyres[i];FilterChip(selected=selected==i,onClick={onChange(i)},label={Text(if(dutch)t.nl else t.name)},leadingIcon={Box(Modifier.size(10.dp).background(t.color))})}
 }
}
@Composable
private fun StrategyGraph(label:String,values:List<Double>,reference:List<Double>?){
 Text(label,style=MaterialTheme.typography.bodySmall)
 val all=values+(reference?:emptyList())
 val low=all.minOrNull()?:0.0
 val high=maxOf(low+1,all.maxOrNull()?:1.0)
 Canvas(Modifier.fillMaxWidth().height(95.dp)){
  for(i in 0..3)drawLine(Color(0xFF344050),Offset(0f,size.height*i/3),Offset(size.width,size.height*i/3),1f)
  fun line(data:List<Double>,color:Color){
   for(i in 1 until data.size){
    fun point(j:Int)=Offset(size.width*j/(data.size-1).coerceAtLeast(1),size.height*(1-((data[j]-low)/(high-low)).toFloat()))
    drawLine(color,point(i-1),point(i),2.dp.toPx())
   }
  }
  reference?.let{line(it,Color(0xFFFFB547))}
  line(values,Color(0xFF65E8FF))
 }
 Text(String.format(java.util.Locale.US,"%.1f – %.1f",low,high)+" • "+(if(reference!=null)"A / B" else "B"),style=MaterialTheme.typography.bodySmall)
}

private data class NewsAssignment(val title:String,val nl:String,val brief:String,val briefNl:String,val script:String,val scriptNl:String)
private val newsAssignments=listOf(
 NewsAssignment("Race preview","Racevoorbeschouwing","Fictional briefing: Monza, dry start, rain possible halfway, two rivals on the front row. Explain the stakes without predicting a winner.","Fictieve briefing: Monza, droge start, mogelijk regen halverwege, twee rivalen op de eerste rij. Leg uit wat er op het spel staat.","Welcome to Monza. Today the front row sets up an intriguing battle.\n\nThe key strategic question is...\n\nWatch out for...","Welkom in Monza. De eerste startrij belooft een spannend duel.\n\nDe belangrijkste strategische vraag is...\n\nLet vooral op..."),
 NewsAssignment("Breaking news","Laatste nieuws","Fictional briefing: rain has arrived on lap 24. The leader has stayed out while the second driver has stopped for intermediates. Distinguish facts from speculation.","Fictieve briefing: regen in ronde 24. De leider rijdt door, de tweede coureur stopt voor intermediates. Scheid feiten van speculatie.","We have an important update from the circuit.\n\nWhat we know is...\n\nWhat remains uncertain is...","We hebben belangrijk nieuws vanaf het circuit.\n\nWat we weten is...\n\nWat nog onzeker is..."),
 NewsAssignment("Post-race report","Raceverslag","Fictional briefing: driver A wins after starting fourth. Driver B finishes second after a late stop. Driver C retires with an unspecified mechanical problem.","Fictieve briefing: coureur A wint vanaf plek vier. Coureur B wordt tweede na een late stop. Coureur C valt uit met een onbekend technisch probleem.","The chequered flag has fallen.\n\nThe turning point of the race was...\n\nThe result means...","De finishvlag is gevallen.\n\nHet keerpunt van de race was...\n\nDe uitslag betekent..."),
 NewsAssignment("Press conference","Persconferentie","Fictional briefing: interview a driver who lost the lead during a pit stop. Prepare open questions without inventing their answers.","Fictieve briefing: interview een coureur die de leiding verloor tijdens een pitstop. Bedenk open vragen zonder antwoorden te verzinnen.","Thank you for joining us.\n\nHow did you experience the race from the cockpit?\n\nWhat influenced the timing of your stop?\n\nWhat would you change next time?","Bedankt dat je er bent.\n\nHoe beleefde je de race vanuit de cockpit?\n\nWat bepaalde het moment van je pitstop?\n\nWat zou je volgende keer anders doen?")
)
@Composable
private fun MediaCentre(dutch:Boolean){
 fun tr(en:String,nl:String)=if(dutch)nl else en
 val context=LocalContext.current
 val prefs=context.getSharedPreferences("media_centre_v1",0)
 var assignment by rememberSaveable{mutableStateOf(0)}
 var mode by rememberSaveable{mutableStateOf(0)}
 val item=newsAssignments[assignment]
 val key="script_"+assignment+"_"+dutch
 var script by remember(key){mutableStateOf(prefs.getString(key,if(dutch)item.scriptNl else item.script)?: "")}
 var speed by rememberSaveable{mutableStateOf(110f)}
 var font by rememberSaveable{mutableStateOf(28f)}
 var scrolling by remember{mutableStateOf(false)}
 val scroll=rememberScrollState()
 var recording by remember{mutableStateOf<android.media.MediaRecorder?>(null)}
 var pending by remember{mutableStateOf<java.io.File?>(null)}
 var player by remember{mutableStateOf<android.media.MediaPlayer?>(null)}
 var status by remember{mutableStateOf("")}
 var revision by remember{mutableStateOf(0)}
 val folder=remember{java.io.File(context.filesDir,"media_centre").apply{mkdirs()}}
 fun stopPlayer(){runCatching{player?.release()};player=null}
 fun finish(save:Boolean){
  val rec=recording?:return
  val file=pending
  val ok=runCatching{rec.stop()}.isSuccess
  runCatching{rec.release()};recording=null;pending=null
  if(save && ok && file!=null && file.length()>0){
   val target=java.io.File(folder,file.name.removeSuffix(".part")+".m4a")
   if(file.renameTo(target)){prefs.edit().putString(target.name,if(dutch)item.nl else item.title).apply();revision++;status=tr("Presentation saved","Presentatie opgeslagen")}else{status=tr("Could not save recording","Opname kon niet worden opgeslagen")}
  }else{file?.delete();status=tr("Recording discarded or too short","Opname verwijderd of te kort")}
 }
 fun start(){
  if(recording!=null)return
  stopPlayer()
  val file=java.io.File(folder,"news_"+System.currentTimeMillis()+".part")
  var rec:android.media.MediaRecorder?=null
  try{
   rec=if(android.os.Build.VERSION.SDK_INT>=31)android.media.MediaRecorder(context)else android.media.MediaRecorder()
   rec.setAudioSource(android.media.MediaRecorder.AudioSource.MIC)
   rec.setOutputFormat(android.media.MediaRecorder.OutputFormat.MPEG_4)
   rec.setAudioEncoder(android.media.MediaRecorder.AudioEncoder.AAC)
   rec.setOutputFile(file.absolutePath);rec.prepare();rec.start()
   pending=file;recording=rec;status=""
  }catch(e:Exception){runCatching{rec?.release()};file.delete();status=tr("Microphone unavailable","Microfoon niet beschikbaar")}
 }
 val permission=androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()){granted->if(granted)start()else status=tr("Microphone permission denied","Microfoontoegang geweigerd")}
 DisposableEffect(Unit){onDispose{finish(false);stopPlayer()}}
 LaunchedEffect(scrolling,speed,mode){
  while(scrolling && mode==1 && scroll.value<scroll.maxValue){
   scroll.scrollTo((scroll.value+maxOf(1,(speed/45).toInt())).coerceAtMost(scroll.maxValue));kotlinx.coroutines.delay(30)
  }
  scrolling=false
 }

 val subtitles=listOf(tr("Build the race-day story","Bouw het raceverhaal"),tr("Report sudden events","Verslag van onverwachte gebeurtenissen"),tr("Analyse the decisive moments","Analyseer de beslissende momenten"),tr("Interview the drivers","Interview de coureurs"))
 MediaArtwork(0,Modifier.fillMaxWidth().height(170.dp)){
  Column(Modifier.align(Alignment.BottomStart).padding(16.dp)){
   Text("APEX / MEDIA CENTRE",fontSize=24.sp,fontWeight=FontWeight.Black,color=Color.White)
   Text(tr("YOUR MOTORSPORT NEWSROOM","JOUW MOTORSPORTREDACTIE"),fontSize=11.sp,color=Color(0xFF65E8FF))
  }
  Box(Modifier.align(Alignment.TopEnd).padding(12.dp).background(Color(0xFFB91C35),androidx.compose.foundation.shape.RoundedCornerShape(4.dp)).padding(8.dp)){Text(if(recording!=null)"● ON AIR" else "STUDIO",color=Color.White,fontWeight=FontWeight.Bold,fontSize=11.sp)}
 }
 Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
  listOf(tr("Newsroom","Redactie"),tr("On air","Live"),tr("Archive","Archief")).forEachIndexed{i,label->
   Surface(onClick={scrolling=false;mode=i;stopPlayer()},enabled=recording==null,modifier=Modifier.weight(1f),shape=androidx.compose.foundation.shape.RoundedCornerShape(9.dp),color=if(mode==i)Color(0xFF991B32)else Color(0xFF121D2C),border=androidx.compose.foundation.BorderStroke(1.dp,if(mode==i)Color(0xFFFF4055)else Color(0xFF39546D))){
    Box(Modifier.height(48.dp),contentAlignment=Alignment.Center){Text(label,color=Color.White,fontWeight=FontWeight.Bold,fontSize=13.sp)}
   }
  }
 }
 if(mode==0){
  for(group in listOf(0..1,2..3))Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
   for(i in group)Surface(onClick={assignment=i},modifier=Modifier.weight(1f),shape=androidx.compose.foundation.shape.RoundedCornerShape(12.dp),border=androidx.compose.foundation.BorderStroke(if(assignment==i)2.dp else 1.dp,if(assignment==i)Color(0xFFFF4055)else Color(0xFF39546D))){
    MediaArtwork(listOf(0,2,3,4)[i],Modifier.fillMaxWidth().height(144.dp)){
     Column(Modifier.align(Alignment.BottomStart).padding(10.dp)){
      Text(if(dutch)newsAssignments[i].nl else newsAssignments[i].title,color=Color.White,fontWeight=FontWeight.Bold,fontSize=16.sp)
      Text(subtitles[i],color=Color(0xFFCEDAE9),fontSize=11.sp,lineHeight=14.sp)
     }
     if(assignment==i)Text("●",color=Color(0xFFFF4055),modifier=Modifier.align(Alignment.TopEnd).padding(8.dp))
    }
   }
  }
  Surface(Modifier.fillMaxWidth(),shape=androidx.compose.foundation.shape.RoundedCornerShape(14.dp),color=Color(0xFF101B2A),contentColor=Color.White,border=androidx.compose.foundation.BorderStroke(1.dp,Color(0xFF39546D))){
   Column(Modifier.padding(14.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
    Box(Modifier.fillMaxWidth().background(Brush.horizontalGradient(listOf(Color(0xFF781C30),Color(0xFF101B2A)))).padding(10.dp)){Text(tr("EDITORIAL BRIEF","REDACTIONELE BRIEFING"),fontWeight=FontWeight.Black,color=Color.White)}
    Text(if(dutch)item.briefNl else item.brief,color=Color(0xFFDCE6F4))
    OutlinedTextField(value=script,onValueChange={script=it.take(16000);prefs.edit().putString(key,script).apply()},modifier=Modifier.fillMaxWidth(),minLines=4,label={Text(tr("Your script","Jouw script"))},colors=OutlinedTextFieldDefaults.colors(focusedTextColor=Color.White,unfocusedTextColor=Color.White,focusedBorderColor=Color(0xFF65E8FF),unfocusedBorderColor=Color(0xFF52657D),focusedLabelColor=Color(0xFF65E8FF),unfocusedLabelColor=Color(0xFFCEDAE9)))
    Button(onClick={mode=1},modifier=Modifier.fillMaxWidth().height(50.dp),shape=androidx.compose.foundation.shape.RoundedCornerShape(8.dp),colors=ButtonDefaults.buttonColors(containerColor=Color(0xFFC51F38),contentColor=Color.White)){Text(tr("Open teleprompter","Open teleprompter"),fontWeight=FontWeight.Bold)}
   }
  }
 }else if(mode==1){
  Text(if(dutch)item.nl else item.title,style=MaterialTheme.typography.titleLarge)
  Card(Modifier.fillMaxWidth(),colors=CardDefaults.cardColors(containerColor=Color(0xFF101620),contentColor=Color.White)){
   Column(Modifier.padding(16.dp)){
    Text(if(recording!=null)"● REC" else "STANDBY",color=if(recording!=null)Color(0xFFFF4055)else Color(0xFF65E8FF),fontWeight=FontWeight.Bold)
    Box(Modifier.fillMaxWidth().height(280.dp).verticalScroll(scroll)){Text(script,fontSize=font.sp,lineHeight=(font*1.5f).sp)}
   }
  }
  Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){
   OutlinedButton(onClick={scrolling=!scrolling}){Text(if(scrolling)tr("Pause scroll","Pauze")else tr("Scroll","Scroll"))}
   val scope=rememberCoroutineScope()
   OutlinedButton(onClick={scrolling=false;scope.launch{scroll.scrollTo(0)}}){Text(tr("Rewind","Terug"))}
  }
  Text(tr("Scroll speed","Scrollsnelheid"));Slider(value=speed,onValueChange={speed=it},valueRange=45f..240f)
  Text(tr("Text size","Tekstgrootte"));Slider(value=font,onValueChange={font=it},valueRange=18f..44f)
  if(recording==null)Button(onClick={if(context.checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)==android.content.pm.PackageManager.PERMISSION_GRANTED)start()else permission.launch(android.Manifest.permission.RECORD_AUDIO)}){Text(tr("Record presentation","Neem presentatie op"))}
  else Button(onClick={scrolling=false;finish(true)}){Text(tr("Stop and save","Stop en bewaar"))}
 }else{
  val files=remember(revision,mode){folder.listFiles()?.filter{it.extension=="m4a"}?.sortedByDescending{it.lastModified()}?:emptyList()}
  if(files.isEmpty())Text(tr("Your recorded presentations will appear here.","Je opgenomen presentaties verschijnen hier."))
  for(file in files)Card(Modifier.fillMaxWidth()){Column(Modifier.padding(12.dp)){
   Text(prefs.getString(file.name,file.name)?:file.name,fontWeight=FontWeight.Bold)
   Text(java.text.DateFormat.getDateTimeInstance().format(java.util.Date(file.lastModified())))
   Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){
    OutlinedButton(onClick={stopPlayer();runCatching{val p=android.media.MediaPlayer();player=p;p.setDataSource(file.absolutePath);p.prepare();p.start()}.onFailure{stopPlayer();status=tr("Playback failed","Afspelen mislukt")}}){Text(tr("Play","Afspelen"))}
    OutlinedButton(onClick={stopPlayer()}){Text("Stop")}
   }
  }}
 }
 if(status.isNotBlank())Text(status)
 Text(tr("All scripts and audio stay on this device. Training briefings are fictional.","Alle scripts en audio blijven op dit apparaat. Trainingsbriefings zijn fictief."),style=MaterialTheme.typography.bodySmall)
}

@Composable
private fun MediaArtwork(kind:Int,modifier:Modifier,content:@Composable BoxScope.()->Unit){
 val context=LocalContext.current
 val artwork=context.resources.getIdentifier("race_art_"+kind,"drawable",context.packageName)
 Box(modifier.background(Brush.linearGradient(listOf(Color(0xFF263B58),Color(0xFF101724),Color(0xFF56192B))))){
  if(artwork!=0)Image(painterResource(artwork),contentDescription=null,modifier=Modifier.fillMaxSize(),contentScale=ContentScale.Crop)
  Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0x22070D17),Color(0x66070D17),Color(0xF2070D17)))))
  content()
 }
}
