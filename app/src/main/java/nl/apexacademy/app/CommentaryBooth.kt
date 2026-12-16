package nl.apexacademy.app

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import android.Manifest
import android.content.pm.PackageManager
import android.media.MediaRecorder
import android.media.MediaPlayer
import android.os.Build
import android.os.SystemClock
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.animation.core.animateFloat
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.io.File
import java.util.UUID
import kotlinx.coroutines.delay

@Composable
internal fun CommentaryBooth(dutch:Boolean,initialTab:Int=3) {
 val context=LocalContext.current
 fun tr(en:String,nl:String)=if(dutch) nl else en
 val folder=remember { File(context.filesDir,"commentary").apply { mkdirs() } }
 val prefs=remember { context.getSharedPreferences("commentary_reviews",0) }
 fun library()=folder.listFiles()?.filter { it.extension in listOf("m4a","wav") && it.length()>0 }?.sortedByDescending { it.lastModified() } ?: emptyList()
 val recovered=remember { recoverPulseFiles(folder,prefs) }
 var files by remember { mutableStateOf(library()) }
 var recorder by remember { mutableStateOf<PulseCapture?>(null) }
 var pending by remember { mutableStateOf<File?>(null) }
 var player by remember { mutableStateOf<MediaPlayer?>(null) }
 var ambiencePlayer by remember { mutableStateOf<MediaPlayer?>(null) }
 var effectsPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
 var playing by remember { mutableStateOf<String?>(null) }
 var selected by remember { mutableStateOf<File?>(null) }
 var deleteTarget by remember { mutableStateOf<File?>(null) }
 var started by remember { mutableStateOf(0L) }
 var seconds by remember { mutableStateOf(0L) }
 var status by remember { mutableStateOf(if(recovered>0)tr("$recovered recording(s) recovered","$recovered opname(n) hersteld")else "") }
 var assignment by remember { mutableStateOf(0) }
 var tier by remember { mutableStateOf(0) }
 var countdown by remember { mutableStateOf(0) }
 var revision by remember { mutableStateOf(0) }
 val tiers=listOf("Rookie","Pro","Expert")
 var tab by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(initialTab) }
 var bassDb by remember { mutableStateOf(prefs.getFloat("pulse_bass",0f).coerceIn(-6f,6f)) }
 var presenceDb by remember { mutableStateOf(prefs.getFloat("pulse_presence",0f).coerceIn(-6f,6f)) }
 var airDb by remember { mutableStateOf(prefs.getFloat("pulse_air",0f).coerceIn(-6f,6f)) }
 var gainDb by remember { mutableStateOf(prefs.getFloat("pulse_gain",0f).coerceIn(-12f,12f)) }
 var gateDb by remember { mutableStateOf(prefs.getFloat("pulse_gate",-55f).coerceIn(-60f,-25f)) }
 var gateOn by remember { mutableStateOf(prefs.getBoolean("pulse_gate_on",false)) }
 var compressorOn by remember { mutableStateOf(prefs.getBoolean("pulse_comp_on",false)) }
 var limiterOn by remember { mutableStateOf(prefs.getBoolean("pulse_limit_on",true)) }
 var usePcm by remember { mutableStateOf(prefs.getBoolean("pulse_pcm",true)) }
 var bands by remember { mutableStateOf(listOf(0f,0f,0f)) }
 var quality by remember { mutableStateOf(prefs.getInt("audio_quality",1).coerceIn(0,2)) }
 var source by remember { mutableStateOf(prefs.getInt("audio_source",0).coerceIn(0,1)) }
 var preRoll by remember { mutableStateOf(prefs.getInt("audio_countdown",3)) }
 var testing by remember { mutableStateOf(false) }
 var markerCount by remember { mutableStateOf(0) }
 var peakHold by remember { mutableStateOf(0f) }
 var hotSamples by remember { mutableStateOf(0) }
 var discardConfirm by remember { mutableStateOf(false) }
 var sessionName by remember { mutableStateOf("") }
 var amplitude by remember { mutableStateOf(0f) }
 var paused by remember { mutableStateOf(false) }
 var pauseAt by remember { mutableStateOf(0L) }
 var pausedMillis by remember { mutableStateOf(0L) }
 var peaks by remember { mutableStateOf(listOf<Float>()) }
 var telemetryFile by remember { mutableStateOf<File?>(null) }
 var lastFrame by remember { mutableStateOf<org.json.JSONObject?>(null) }
 fun audioMillis()=( (if(paused)pauseAt else SystemClock.elapsedRealtime())-started-pausedMillis).coerceAtLeast(0L)
 fun logFrame(frame:org.json.JSONObject){
  if(recorder==null || testing)return
  runCatching{telemetryFile?.appendText(org.json.JSONObject(frame.toString()).put("audioMs",audioMillis()).toString()+"\n")}
 }
 fun togglePause(){
  if(Build.VERSION.SDK_INT<24)return
  val active=recorder?:return
  runCatching{
   if(paused){active.resume();pausedMillis+=SystemClock.elapsedRealtime()-pauseAt;paused=false}
   else{active.pause();pauseAt=SystemClock.elapsedRealtime();paused=true}
   logFrame(org.json.JSONObject().put("marker",if(paused)"pause" else "resume"))
  }
 }
 val accent=Color(0xFFFF4055)
 val panel=Color(0xFF151922)
 val titles=listOf(tr("Free practice","Vrij oefenen"),tr("Opening lap","Openingsronde"),tr("Battle for position","Positieduel"),tr("Final lap","Laatste ronde"),tr("Changing weather","Veranderend weer"))
 val prompts=listOf(tr("Choose any GT7 replay and describe the action in your own words.","Kies een GT7-herhaling en beschrijf de actie in je eigen woorden."),tr("Introduce the race, identify the leaders and describe the start without guessing.","Introduceer de race, benoem de leiders en beschrijf de start zonder te gokken."),tr("Identify both drivers, explain the gap and describe an attempted pass.","Benoem beide coureurs, leg het gat uit en beschrijf een inhaalpoging."),tr("Build excitement, identify the stakes and confirm the result.","Bouw spanning op, benoem wat op het spel staat en bevestig de uitslag."),tr("Explain changing grip and possible strategy choices without claiming certainty.","Leg veranderende grip en mogelijke strategie uit zonder zekerheid te claimen."))
 val coaching=listOf(
  listOf(tr("Name the cars and describe one visible event.","Benoem de auto's en beschrijf één zichtbare gebeurtenis."),tr("Connect the action to the race situation.","Verbind de actie met de racesituatie."),tr("Build a coherent story, distinguish facts from analysis and summarise the stakes.","Bouw een samenhangend verhaal, onderscheid feiten van analyse en vat de belangen samen.")),
  listOf(tr("Name the circuit and describe the start.","Benoem het circuit en beschrijf de start."),tr("Explain position changes and identify a developing battle.","Leg positiewisselingen uit en herken een opkomend duel."),tr("Compare starting strategies and explain their consequences without speculation as fact.","Vergelijk startstrategieën en leg gevolgen uit zonder speculatie als feit te brengen.")),
  listOf(tr("Identify the attacker and defender.","Benoem de aanvaller en verdediger."),tr("Explain the racing lines and why a pass succeeds or fails.","Leg de racelijnen uit en waarom een actie slaagt of mislukt."),tr("Analyse the battle in the context of tyres, traffic and race objectives.","Analyseer het duel in de context van banden, verkeer en racedoelen.")),
  listOf(tr("Identify the leader and announce the finish.","Benoem de leider en kondig de finish aan."),tr("Explain what is at stake and follow a second battle.","Leg uit wat op het spel staat en volg een tweede duel."),tr("Balance excitement with accurate classification and unresolved penalties.","Combineer spanning met een juiste uitslag en nog openstaande straffen.")),
  listOf(tr("Describe visible rain and changes in grip.","Beschrijf zichtbare regen en veranderingen in grip."),tr("Compare drivers on different tyres.","Vergelijk coureurs op verschillende banden."),tr("Explain competing tyre strategies and uncertainty as conditions evolve.","Leg verschillende bandenstrategieën en onzekerheid uit terwijl omstandigheden veranderen."))
 )
 val cues=listOf(tr("Who is involved?","Wie is betrokken?"),tr("What changed?","Wat veranderde?"),tr("Why does it matter?","Waarom is het belangrijk?"),tr("What can you confirm?","Wat kun je bevestigen?"))
 fun stopPlayback() { listOfNotNull(player,ambiencePlayer,effectsPlayer).forEach { runCatching { it.release() } }; player=null; ambiencePlayer=null; effectsPlayer=null; playing=null }
 fun finish(save:Boolean) {
  val active=recorder ?: return
  val file=pending
  val sidecar=telemetryFile
  seconds=audioMillis()/1000
  val ok=runCatching { active.stop() }.isSuccess
  runCatching { active.release() }
  recorder=null; pending=null; telemetryFile=null; paused=false
  if(save && !testing && ok && file!=null && file.length()>0) {
   val target=File(folder,file.nameWithoutExtension+active.extension)
   if(file.renameTo(target)) {
    sidecar?.renameTo(File(folder,target.nameWithoutExtension+".jsonl"))
    prefs.edit().putInt(target.name+"_assignment",assignment).putInt(target.name+"_tier",tier).putLong(target.name+"_seconds",seconds).putInt(target.name+"_studio_tab",tab).putString(target.name+"_title",sessionName.trim()).putInt(target.name+"_markers",markerCount).putInt(target.name+"_hot_samples",hotSamples).apply()
    files=library(); if(tab==0){selected=target;tab=1}
    status=tr("Recording saved","Opname opgeslagen")
   } else { status=tr("Save failed; recording retained for recovery","Opslaan mislukt; opname bewaard voor herstel") }
  } else if(save && !testing && file!=null && active.extension==".wav" && file.length()>44) { status=tr("Recording interrupted; recovery available when reopening the studio","Opname onderbroken; herstel bij heropenen van de studio") } else { file?.delete(); sidecar?.delete(); if(save && !testing) status=tr("Recording too short or unavailable","Opname te kort of niet beschikbaar") }
 }
 fun start() {
  if(recorder!=null) return
  stopPlayback()
  if(folder.usableSpace<32L*1024*1024){status=tr("Not enough storage to record","Onvoldoende opslagruimte");return}
  val file=File(folder,UUID.randomUUID().toString()+if(usePcm && !testing)".pcm.tmp" else ".tmp")
  var candidate:PulseCapture?=null
  try {
   val active=PulseCapture(context,file,quality,source,usePcm,PulseEffects(gainDb,gateOn,gateDb,compressorOn,limiterOn,bassDb,presenceDb,airDb))
   candidate=active
   active.start()
   pending=file; recorder=active; started=SystemClock.elapsedRealtime(); seconds=0; status="";paused=false;pausedMillis=0;peaks=emptyList();peakHold=0f;hotSamples=0;markerCount=0;telemetryFile=File(folder,file.nameWithoutExtension+".jsonl.tmp");lastFrame?.let{logFrame(it)}
  } catch(e:Exception) {
   runCatching { candidate?.release() }; file.delete()
   status=tr("Microphone unavailable. Check permissions or other apps.","Microfoon niet beschikbaar. Controleer rechten of andere apps.")
  }
 }
 val permission=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
  if(granted) {if(preRoll==0)start() else countdown=preRoll} else status=tr("Microphone permission is needed to record.","Microfoontoegang is nodig om op te nemen.")
 }
 LaunchedEffect(countdown) {
  if(countdown>0) { delay(1000); if(countdown==1) { countdown=0; start() } else countdown-- }
 }
 LaunchedEffect(recorder) {
  while(recorder!=null) {
   if(recorder?.failed==true || folder.usableSpace<16L*1024*1024){finish(true);status=tr("Recording stopped for safety. Check archive or reopen studio for recovery.","Opname veilig gestopt. Controleer archief of heropen studio voor herstel.");break}
   seconds=audioMillis()/1000; amplitude=if(paused)0f else runCatching { (recorder?.maxAmplitude ?: 0)/32767f }.getOrDefault(0f); bands=if(paused)listOf(0f,0f,0f)else recorder?.bands?.toList()?:listOf(0f,0f,0f); if(!paused){peaks=(peaks+amplitude).takeLast(100);peakHold=maxOf(peakHold,amplitude);if(amplitude>.95f)hotSamples++}; delay(33) }
 }
 DisposableEffect(Unit) {
  onDispose { finish(true); stopPlayback() }
 }
 if(tab==0) Box(Modifier.fillMaxWidth().height(160.dp).clip(RoundedCornerShape(16.dp))) {
  BoothArt("booth_hero",Modifier.fillMaxSize())
  Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent,Color(0xDD080B10)))))
  Column(Modifier.align(Alignment.BottomStart).padding(16.dp)) {
   Text("APEX / BROADCAST",color=accent,style=MaterialTheme.typography.labelLarge)
   Text(tr("Commentary Booth","Commentaarstudio"),color=Color.White,style=MaterialTheme.typography.headlineMedium)
   Text(tr("Find your voice. Tell the race.","Vind je stem. Vertel de race."),color=Color.White)
  }
 }
 Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
  listOf(3 to tr("Live broadcast","Live uitzending"),4 to tr("Scenarios","Scenario’s"),0 to tr("Free practice","Vrij oefenen"),1 to tr("Archive","Archief"),2 to tr("Progress","Voortgang")).forEach { (i,label) ->
   FilterChip(selected=tab==i,onClick={tab=i},enabled=recorder==null && countdown==0,label={Text(label)},colors=FilterChipDefaults.filterChipColors(selectedContainerColor=accent,selectedLabelColor=Color.White))
  }
 }
 if(tab==3 || tab==4){
  Text("APEX / BROADCAST STUDIO",color=accent,style=MaterialTheme.typography.titleLarge)
  Text(tr("Live timing • Producer desk • Offline simulation","Live timing • Regie • Offline simulatie"),style=MaterialTheme.typography.bodySmall)
  Card(Modifier.fillMaxWidth(),shape=RoundedCornerShape(28.dp),colors=CardDefaults.cardColors(containerColor=Color(0xFF151126),contentColor=Color.White)){
   Column(Modifier.background(Brush.verticalGradient(listOf(Color(0xFF25183D),Color(0xFF101522),Color(0xFF151126)))).padding(18.dp),verticalArrangement=Arrangement.spacedBy(14.dp)){
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
     Text("APEX / FLOW",color=Color(0xFFD8B4FE),style=MaterialTheme.typography.titleMedium,modifier=Modifier.weight(1f))
     Text(if(testing && recorder!=null)"MIC CHECK" else if(paused)"PAUSED" else if(recorder!=null)"● ON AIR" else "Ready to go",color=if(recorder!=null)accent else Color(0xFF55D98B))
    }
    Text(if(countdown>0)countdown.toString() else "%02d:%02d".format(seconds/60,seconds%60),style=MaterialTheme.typography.displayLarge,color=Color(0xFFF5EEFF))
    val smoothLevel by androidx.compose.animation.core.animateFloatAsState(amplitude,animationSpec=androidx.compose.animation.core.tween(if(amplitude>0.08f)35 else 100),label="input")
    val pulse=androidx.compose.animation.core.rememberInfiniteTransition(label="flow")
    val phase by pulse.animateFloat(initialValue=0f,targetValue=6.283185f,animationSpec=androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(4800,easing=androidx.compose.animation.core.LinearEasing)),label="orbit")
    androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().height(156.dp).clip(RoundedCornerShape(24.dp)).background(Brush.horizontalGradient(listOf(Color(0xFF211539),Color(0xFF10283A))))){
     val center=androidx.compose.ui.geometry.Offset(size.width/2,size.height/2)
     val radius=size.height*.29f
     val energy=if(recorder!=null && !paused)kotlin.math.sqrt(((smoothLevel-.008f).coerceAtLeast(0f)*3.5f).coerceIn(0f,1f)) else 0f
     drawCircle(Brush.radialGradient(listOf(Color(0xFF9854FF).copy(alpha=.25f+energy*.25f),Color.Transparent),center=center,radius=radius*1.7f),radius*1.7f,center)
     val glow=Brush.linearGradient(listOf(Color(0xFF65E8FF),Color(0xFFB084FF),Color(0xFFFF65C3)))
     repeat(4){ring->
      val path=androidx.compose.ui.graphics.Path()
      for(i in 0..120){
       val angle=i/120.0*2*kotlin.math.PI
       val sample=if(peaks.isEmpty())0f else peaks[(i*peaks.size/121).coerceAtMost(peaks.lastIndex)]
       val r=radius*(.65f+ring*.15f+energy*.22f)+radius*(.012f+energy*.24f)*kotlin.math.sin(angle*7+phase+ring).toFloat()+radius*kotlin.math.sqrt(sample.coerceIn(0f,1f))*energy*.12f+radius*bands[ring%3]*.18f
       val x=center.x+kotlin.math.cos(angle).toFloat()*r
       val y=center.y+kotlin.math.sin(angle).toFloat()*r
       if(i==0)path.moveTo(x,y)else path.lineTo(x,y)
      }
      path.close()
      drawPath(path,glow,alpha=.12f,style=androidx.compose.ui.graphics.drawscope.Stroke(8.dp.toPx()))
      drawPath(path,glow,alpha=1f-ring*.16f,style=androidx.compose.ui.graphics.drawscope.Stroke(1.8.dp.toPx()))
     }
     val u=radius*.22f
     drawRoundRect(Color(0xFFF5EEFF),topLeft=androidx.compose.ui.geometry.Offset(center.x-u*.55f,center.y-u*1.7f),size=androidx.compose.ui.geometry.Size(u*1.1f,u*2.2f),cornerRadius=androidx.compose.ui.geometry.CornerRadius(u*.55f))
     drawArc(Color(0xFFF5EEFF),0f,180f,false,topLeft=androidx.compose.ui.geometry.Offset(center.x-u,center.y-u*.6f),size=androidx.compose.ui.geometry.Size(u*2,u*2),style=androidx.compose.ui.graphics.drawscope.Stroke(2.dp.toPx(),cap=androidx.compose.ui.graphics.StrokeCap.Round))
     drawLine(Color(0xFFF5EEFF),androidx.compose.ui.geometry.Offset(center.x,center.y+u*1.4f),androidx.compose.ui.geometry.Offset(center.x,center.y+u*2),2.dp.toPx())
    }
    Text(if(testing)tr("Find your level","Vind je niveau")else if(recorder!=null)tr("Your voice. Your broadcast.","Jouw stem. Jouw uitzending.")else tr("Ready when you are.","Klaar wanneer jij dat bent."),color=Color(0xFFD8B4FE),style=MaterialTheme.typography.bodySmall)
    val db=20*kotlin.math.log10(smoothLevel.coerceAtLeast(.001f).toDouble())
    Box(Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(50)).background(Color(0xFF332B49))){
     Box(Modifier.fillMaxWidth(((db+60)/60).toFloat().coerceIn(0f,1f)).fillMaxHeight().background(Brush.horizontalGradient(listOf(Color(0xFF65E8FF),Color(0xFFB084FF),Color(0xFFFF65C3)))))
    }
    Text("%.1f dBFS  •  ".format(db)+tr("Peak ","Piek ")+"%.1f dBFS".format(20*kotlin.math.log10(peakHold.coerceAtLeast(.001f).toDouble()))+"  •  "+tr("Markers ","Markeringen ")+markerCount,style=MaterialTheme.typography.bodySmall)
    if(amplitude>.95f)Text(tr("INPUT HOT: move away from microphone","INGANG TE HARD: neem afstand van microfoon"),color=Color(0xFFFFB34F))
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){
     Button(onClick={
      if(recorder!=null){finish(!testing);testing=false}
      else if(countdown>0){countdown=0;testing=false}
      else{testing=false;if(context.checkSelfPermission(Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED){if(preRoll==0)start()else countdown=preRoll}else permission.launch(Manifest.permission.RECORD_AUDIO)}
     },colors=ButtonDefaults.buttonColors(containerColor=Color(0xFF8B46D8),contentColor=Color.White)){Text(if(recorder!=null)if(testing)tr("End check","Stop test") else tr("Save take","Sla opname op") else if(countdown>0)tr("Cancel","Annuleer") else tr("● Record","● Opnemen"))}
     OutlinedButton(onClick={togglePause()},enabled=recorder!=null && !testing && Build.VERSION.SDK_INT>=24){Text(if(paused)tr("Resume","Hervat") else tr("Pause","Pauze"))}
     OutlinedButton(onClick={markerCount++;logFrame(org.json.JSONObject().put("marker","manual"))},enabled=recorder!=null && !testing && !paused){Text(tr("Mark","Markeer"))}
     OutlinedButton(onClick={discardConfirm=true},enabled=recorder!=null && !testing){Text(tr("Discard","Verwijder"))}
    }
    OutlinedButton(onClick={testing=true;if(context.checkSelfPermission(Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED)start()else permission.launch(Manifest.permission.RECORD_AUDIO)},enabled=recorder==null && countdown==0){Text(tr("Microphone check","Microfoontest"))}
    OutlinedTextField(value=sessionName,onValueChange={sessionName=it},enabled=recorder==null && countdown==0,label={Text(tr("Session title","Sessietitel"))},singleLine=true,modifier=Modifier.fillMaxWidth())
    var expanded by remember { mutableStateOf(false) }
    TextButton(onClick={expanded=!expanded}){Text(tr("Audio settings","Audio-instellingen") + if(expanded) "  ▴" else "  ▾",color=Color(0xFFD8B4FE))}
    if(expanded){
    Row(verticalAlignment=Alignment.CenterVertically){Text(if(usePcm)"Pulse PCM / WAV" else "Classic AAC",modifier=Modifier.weight(1f));Switch(checked=usePcm,onCheckedChange={usePcm=it;prefs.edit().putBoolean("pulse_pcm",it).apply()},enabled=recorder==null && countdown==0)}
    if(usePcm){
     val editable=recorder==null && countdown==0
     Text(tr("Broadcast Voice Lab","Stemstudio"),color=Color(0xFFD8B4FE),style=MaterialTheme.typography.titleMedium)
     val profiles=listOf("Natural","Broadcast Pro","Race Hype","Podcast")
     val settings=listOf(listOf(0f,0f,0f,0f),listOf(-2f,3f,1f,2f),listOf(1f,4f,2f,3f),listOf(3f,1f,-2f,1f))
     Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)){
      profiles.forEachIndexed{index,name->
       val v=settings[index]
       val selectedProfile=bassDb==v[0] && presenceDb==v[1] && airDb==v[2] && gainDb==v[3] && gateOn==(index!=0) && compressorOn==(index!=0) && limiterOn
       FilterChip(selected=selectedProfile,enabled=editable,onClick={
        bassDb=v[0];presenceDb=v[1];airDb=v[2];gainDb=v[3];gateOn=index!=0;gateDb=-55f;compressorOn=index!=0;limiterOn=true
        prefs.edit().putFloat("pulse_bass",bassDb).putFloat("pulse_presence",presenceDb).putFloat("pulse_air",airDb).putFloat("pulse_gain",gainDb).putBoolean("pulse_gate_on",gateOn).putFloat("pulse_gate",gateDb).putBoolean("pulse_comp_on",compressorOn).putBoolean("pulse_limit_on",limiterOn).apply()
       },label={Text(name)})
      }
     }
     Text(tr("Bass / warmth","Bas / warmte")+"  %+.1f dB".format(bassDb))
     Slider(value=bassDb,onValueChange={bassDb=it;prefs.edit().putFloat("pulse_bass",it).apply()},valueRange=-6f..6f,enabled=editable)
     Text(tr("Presence / clarity","Presentie / helderheid")+"  %+.1f dB".format(presenceDb))
     Slider(value=presenceDb,onValueChange={presenceDb=it;prefs.edit().putFloat("pulse_presence",it).apply()},valueRange=-6f..6f,enabled=editable)
     Text(tr("Air / detail","Hoog / detail")+"  %+.1f dB".format(airDb))
     Slider(value=airDb,onValueChange={airDb=it;prefs.edit().putFloat("pulse_air",it).apply()},valueRange=-6f..6f,enabled=editable)
     Text(tr("Voice processing","Stemverwerking"),color=Color(0xFFD8B4FE),style=MaterialTheme.typography.titleMedium)
     Text(tr("Digital gain","Digitale versterking")+"  %+.1f dB".format(gainDb))
     Slider(value=gainDb,onValueChange={gainDb=it;prefs.edit().putFloat("pulse_gain",it).apply()},valueRange=-12f..12f,enabled=editable)
     Row(verticalAlignment=Alignment.CenterVertically){Text(tr("Noise gate","Noise gate"),modifier=Modifier.weight(1f));Switch(checked=gateOn,onCheckedChange={gateOn=it;prefs.edit().putBoolean("pulse_gate_on",it).apply()},enabled=editable)}
     if(gateOn){Text(tr("Gate threshold","Gate-drempel")+"  %.0f dBFS".format(gateDb));Slider(value=gateDb,onValueChange={gateDb=it;prefs.edit().putFloat("pulse_gate",it).apply()},valueRange=-60f..-25f,enabled=editable)}
     Row(verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){Text(tr("Compressor","Compressor"));Text("-18 dBFS • 3:1",style=MaterialTheme.typography.bodySmall)};Switch(checked=compressorOn,onCheckedChange={compressorOn=it;prefs.edit().putBoolean("pulse_comp_on",it).apply()},enabled=editable)}
     Row(verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){Text(tr("Peak limiter","Piekbegrenzer"));Text("-1 dBFS",style=MaterialTheme.typography.bodySmall)};Switch(checked=limiterOn,onCheckedChange={limiterOn=it;prefs.edit().putBoolean("pulse_limit_on",it).apply()},enabled=editable)}
     Text(tr("Effects are applied to the saved WAV. Use microphone check before recording.","Effecten worden toegepast op de opgeslagen WAV. Test de microfoon voor de opname."),style=MaterialTheme.typography.bodySmall)
    }
    Text(if(usePcm)tr("Lossless mono • 16 bit • 44.1 kHz","Lossless mono • 16 bit • 44,1 kHz")else tr("Compressed audio","Gecomprimeerde audio"),style=MaterialTheme.typography.bodySmall)
    Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){
     listOf("64k / 22kHz","128k / 44kHz","192k / 44kHz").forEachIndexed{i,v->FilterChip(selected=quality==i,onClick={quality=i;prefs.edit().putInt("audio_quality",i).apply()},enabled=recorder==null && countdown==0,label={Text(v)})}
    }
    Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){
     listOf(tr("Default mic","Standaardmicrofoon"),tr("Voice recognition input","Spraakherkenningsingang")).forEachIndexed{i,v->FilterChip(selected=source==i,onClick={source=i;prefs.edit().putInt("audio_source",i).apply()},enabled=recorder==null && countdown==0,label={Text(v)})}
    }
    Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){
     listOf(0,3,5).forEach{n->FilterChip(selected=preRoll==n,onClick={preRoll=n;prefs.edit().putInt("audio_countdown",n).apply()},enabled=recorder==null && countdown==0,label={Text(if(n==0)"Instant" else "$n s")})}
    }
    }
    if(status.isNotBlank())Text(status,style=MaterialTheme.typography.bodySmall)
   }
  }
  key(tab){RaceScenarios(dutch,if(tab==4)2 else 0){frame->lastFrame=frame;if(!paused)logFrame(frame)}}

 }
 if(tab==0) {
 Text(tr("Training assignment","Trainingsopdracht"),style=MaterialTheme.typography.titleLarge)
 Row(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
  tiers.forEachIndexed { i,label -> FilterChip(selected=tier==i,onClick={tier=i},enabled=recorder==null && countdown==0,label={Text(label)}) }
 }
 Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(10.dp)) {
  val art=listOf("free","opening","battle","final","weather")
  titles.forEachIndexed { i,title ->
   val shape=RoundedCornerShape(12.dp)
   Box(Modifier.width(116.dp).height(150.dp).clip(shape).border(if(assignment==i) 2.dp else 1.dp,if(assignment==i) accent else Color(0xFF454B55),shape).clickable(enabled=recorder==null && countdown==0){assignment=i}) {
    BoothArt("booth_"+art[i],Modifier.fillMaxSize())
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent,Color(0xEE080B10)))))
    Text(title,color=Color.White,style=MaterialTheme.typography.titleSmall,modifier=Modifier.align(Alignment.BottomStart).padding(10.dp))
   }
  }
 }
 Card(Modifier.fillMaxWidth(),colors=CardDefaults.cardColors(containerColor=panel,contentColor=Color.White)) {
  Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
   Text(titles[assignment],color=accent,style=MaterialTheme.typography.titleLarge)
   Text(prompts[assignment])
   Text(tr("Broadcast briefing","Uitzendbriefing"),style=MaterialTheme.typography.titleMedium)
   Text(coaching[assignment][tier])
   Text(tr("Suggested duration: ","Voorgestelde duur: ")+listOf("30–60 s","1–2 min","2–3 min")[tier])
   Text(tr("Use a race replay on another screen.","Gebruik een raceherhaling op een ander scherm."),color=Color(0xFFB8C0CC))
  }
 }
 Card(Modifier.fillMaxWidth().border(1.dp,accent,RoundedCornerShape(16.dp)),shape=RoundedCornerShape(16.dp),colors=CardDefaults.cardColors(containerColor=panel,contentColor=Color.White)) {
  Column(Modifier.padding(20.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(12.dp)) {
   Text(if(recorder!=null) tr("● ON AIR","● LIVE") else if(countdown>0) tr("GET READY","MAAK JE KLAAR") else tr("STUDIO READY","STUDIO GEREED"),color=if(recorder!=null) accent else Color(0xFF55D98B))
   Text(if(countdown>0) countdown.toString() else "%02d:%02d".format(seconds/60,seconds%60),style=MaterialTheme.typography.displayMedium)
   LinearProgressIndicator(progress={if(recorder!=null) amplitude.coerceIn(0f,1f) else 0f},modifier=Modifier.fillMaxWidth().height(8.dp),color=accent,trackColor=Color(0xFF303640))
   Button(onClick={
    if(recorder!=null) finish(true)
    else if(countdown>0) countdown=0
    else if(context.checkSelfPermission(Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED) {if(preRoll==0)start() else countdown=preRoll}
    else permission.launch(Manifest.permission.RECORD_AUDIO)
   },modifier=Modifier.fillMaxWidth().height(54.dp),colors=ButtonDefaults.buttonColors(containerColor=accent,contentColor=Color.White)) { Text(if(recorder!=null) tr("■ Stop and save","■ Stop en sla op") else if(countdown>0) tr("Cancel countdown","Annuleer aftellen") else tr("● Start recording","● Start opname")) }
   if(recorder!=null) OutlinedButton(onClick={finish(false)}) { Text(tr("Discard recording","Verwijder opname")) }
   if(recorder!=null) cues.forEach { Text(it,color=Color(0xFFB8C0CC)) }
   Text(tr("AAC audio • Private local storage","AAC-audio • Privé lokale opslag"),color=Color(0xFFB8C0CC))
  }
 }
 }
 if(discardConfirm)AlertDialog(onDismissRequest={discardConfirm=false},title={Text(tr("Discard broadcast?","Uitzending verwijderen?"))},confirmButton={TextButton(onClick={finish(false);discardConfirm=false}){Text(tr("Discard","Verwijder"))}},dismissButton={TextButton(onClick={discardConfirm=false}){Text(tr("Cancel","Annuleer"))}})
 if(status.isNotBlank()) Text(status)
 if(tab==2) {
  Text(tr("Studio progress","Studiovoortgang"),style=MaterialTheme.typography.titleLarge)
  Text("${files.size} "+tr("saved recordings","opgeslagen opnames"))
  val refresh=revision
  val reviewed=files.count { file -> (0..3).all { prefs.getInt(file.name+"_score_"+it,0)>0 } }
  Text("$reviewed "+tr("completed self-assessments","voltooide zelfbeoordelingen"))
  val skills=listOf(tr("Clarity","Duidelijkheid"),tr("Accuracy","Nauwkeurigheid"),tr("Pacing","Tempo"),tr("Enthusiasm","Enthousiasme"))
  skills.forEachIndexed { i,label ->
   val scores=files.map { prefs.getInt(it.name+"_score_"+i,0) }.filter { it>0 }
   Text(label+" • "+if(scores.isEmpty()) tr("Not assessed","Niet beoordeeld") else "%.1f / 5".format(scores.average()))
   LinearProgressIndicator(progress={if(scores.isEmpty()) 0f else scores.average().toFloat()/5f},modifier=Modifier.fillMaxWidth(),color=Color(0xFF55D98B))
  }
  Text(tr("Portfolio favourites","Portfoliofavorieten")+": "+files.count { prefs.getBoolean(it.name+"_favourite",false) })
 }
 if(tab==1 || tab==2) {
 Text(tr("Recording library","Opnamebibliotheek"),style=MaterialTheme.typography.titleLarge)
 if(files.isEmpty()) Text(tr("Your saved recordings will appear here.","Je opgeslagen opnames verschijnen hier."))
 files.forEach { file ->
  Card(Modifier.fillMaxWidth()) {
   Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
    Text(when(prefs.getInt(file.name+"_studio_tab",0)){3->tr("Live broadcast","Live uitzending");4->tr("Race scenario","Racescenario");else->titles.getOrElse(prefs.getInt(file.name+"_assignment",0)){titles[0]}},style=MaterialTheme.typography.titleMedium)
    Text(tiers.getOrElse(prefs.getInt(file.name+"_tier",0)){tiers[0]})
    var favourite by remember(file.name) { mutableStateOf(prefs.getBoolean(file.name+"_favourite",false)) }
    TextButton(onClick={favourite=!favourite;prefs.edit().putBoolean(file.name+"_favourite",favourite).apply();revision++}) { Text(if(favourite) tr("★ Portfolio favourite","★ Portfoliofavoriet") else tr("☆ Add to portfolio","☆ Voeg toe aan portfolio")) }
    prefs.getString(file.name+"_title","")?.takeIf{it.isNotBlank()}?.let{Text(it,style=MaterialTheme.typography.titleMedium)}
    if(File(folder,file.nameWithoutExtension+".jsonl").exists())Text(tr("Race telemetry attached","Racetelemetrie bijgevoegd"),color=accent)
    Text(java.text.DateFormat.getDateTimeInstance().format(java.util.Date(file.lastModified())))
    var voiceMix by remember(file.name){mutableStateOf(prefs.getFloat(file.name+"_voice_mix",1f))}
    var raceMix by remember(file.name){mutableStateOf(prefs.getFloat(file.name+"_race_mix",0f))}
    var fxMix by remember(file.name){mutableStateOf(prefs.getFloat(file.name+"_fx_mix",0f))}
    val hasRace=File(folder,file.nameWithoutExtension+".jsonl").exists()
    if(hasRace){
     ReplayDesk(File(folder,file.nameWithoutExtension+".jsonl"),if(playing==file.name)player else null,dutch){ms->if(playing==file.name){player?.seekTo(ms);ambiencePlayer?.let{a->runCatching{a.seekTo(ms%a.duration.coerceAtLeast(1))}};effectsPlayer?.let{a->runCatching{a.seekTo(ms.coerceAtMost(a.duration));if(ms>=a.duration)a.pause()else a.start()}}}}
     Text(tr("Broadcast mixer","Uitzendmixer"),color=Color(0xFFD8B4FE),style=MaterialTheme.typography.titleMedium)
     Text(tr("Commentary","Commentaar")+"  "+(voiceMix*100).toInt()+"%")
     Slider(value=voiceMix,onValueChange={voiceMix=it;prefs.edit().putFloat(file.name+"_voice_mix",it).apply();if(playing==file.name)player?.setVolume(it,it)})
     Text(tr("Simulated race ambience","Gesimuleerd racegeluid")+"  "+(raceMix*100).toInt()+"%")
     Slider(value=raceMix,onValueChange={raceMix=it;prefs.edit().putFloat(file.name+"_race_mix",it).apply();if(playing==file.name)ambiencePlayer?.setVolume(it,it)})
     Text(tr("Broadcast cues","Uitzendsignalen")+"  "+(fxMix*100).toInt()+"%")
     Slider(value=fxMix,onValueChange={fxMix=it;prefs.edit().putFloat(file.name+"_fx_mix",it).apply();if(playing==file.name)effectsPlayer?.setVolume(it,it)})
     Text(tr("Non-destructive playback mix. Synthetic engine bed and opening cue; original voice unchanged.","Niet-destructieve afspeelmix. Synthetisch motorgeluid en openingssignaal; originele stem ongewijzigd."),style=MaterialTheme.typography.bodySmall)
    }
    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
     Button(enabled=recorder==null && countdown==0,onClick={
      if(playing==file.name) stopPlayback() else {
       stopPlayback()
       val next=MediaPlayer()
       try {
        next.setDataSource(file.absolutePath); next.prepare()
        next.setOnCompletionListener { stopPlayback() }
        next.setOnErrorListener { _,_,_ -> stopPlayback(); status=tr("Playback failed","Afspelen mislukt"); true }
        player=next; playing=file.name
        next.setVolume(voiceMix,voiceMix)
        if(hasRace){
         runCatching{
          val bed=File(context.cacheDir,"apex_race_bed_v1.wav")
          val cue=File(context.cacheDir,"apex_broadcast_cue_v1.wav")
          if(!bed.exists())writeBroadcastSound(bed,false)
          if(!cue.exists())writeBroadcastSound(cue,true)
          ambiencePlayer=MediaPlayer().also{it.setDataSource(bed.absolutePath);it.isLooping=true;it.prepare();it.setVolume(raceMix,raceMix)}
          effectsPlayer=MediaPlayer().also{it.setDataSource(cue.absolutePath);it.prepare();it.setVolume(fxMix,fxMix)}
         }.onFailure{runCatching{ambiencePlayer?.release()};runCatching{effectsPlayer?.release()};ambiencePlayer=null;effectsPlayer=null;status=tr("Voice playback only: ambience unavailable","Alleen stem: racegeluid niet beschikbaar")}
        }
        next.start();ambiencePlayer?.start();effectsPlayer?.start()
       } catch(e:Exception) { runCatching { next.release() }; stopPlayback(); status=tr("Playback failed","Afspelen mislukt") }
      }
     }) { Text(if(playing==file.name) tr("Stop","Stop") else tr("Play","Afspelen")) }
     OutlinedButton(onClick={selected=file}) { Text(tr("Review","Beoordeel")) }
    }
    TextButton(onClick={deleteTarget=file},enabled=recorder==null && countdown==0) { Text(tr("Delete","Verwijder")) }
   }
  }
 }
 }
 selected?.let { file ->
  key(file.name) {
   Card(Modifier.fillMaxWidth()) {
    Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
     Text(tr("Self-assessment","Zelfbeoordeling"),style=MaterialTheme.typography.titleLarge)
     Text(tr("Listen back and rate each skill from 1 to 5.","Luister terug en beoordeel elke vaardigheid van 1 tot 5."))
     listOf(tr("Clarity","Duidelijkheid"),tr("Accuracy","Nauwkeurigheid"),tr("Pacing","Tempo"),tr("Enthusiasm","Enthousiasme")).forEachIndexed { index,label ->
      var score by remember { mutableStateOf(prefs.getInt(file.name+"_score_"+index,0)) }
      Text(label)
      Text(listOf(tr("Could a listener understand who and what you meant?","Kon een luisteraar begrijpen wie en wat je bedoelde?"),tr("Did you distinguish confirmed facts from guesses?","Onderscheidde je bevestigde feiten van vermoedens?"),tr("Did you leave room for pauses and avoid rushing?","Liet je ruimte voor pauzes en voorkwam je haast?"),tr("Did your energy match the action naturally?","Paste je energie natuurlijk bij de actie?"))[index],style=MaterialTheme.typography.bodySmall)
      Row(horizontalArrangement=Arrangement.spacedBy(4.dp)) {
       (1..5).forEach { n -> FilterChip(selected=score==n,onClick={score=n;prefs.edit().putInt(file.name+"_score_"+index,n).apply();revision++},label={Text(n.toString())}) }
      }
     }
     var notes by remember { mutableStateOf(prefs.getString(file.name+"_notes","") ?: "") }
     OutlinedTextField(value=notes,onValueChange={notes=it;prefs.edit().putString(file.name+"_notes",it).apply()},label={Text(tr("What will you improve next time?","Wat verbeter je de volgende keer?"))},modifier=Modifier.fillMaxWidth())
     TextButton(onClick={selected=null}) { Text(tr("Done","Klaar")) }
    }
   }
  }
 }
 deleteTarget?.let { file ->
  AlertDialog(onDismissRequest={deleteTarget=null},title={Text(tr("Delete recording?","Opname verwijderen?"))},text={Text(tr("This cannot be undone.","Dit kan niet ongedaan worden gemaakt."))},confirmButton={TextButton(onClick={
   if(playing==file.name) stopPlayback()
   if(file.delete()) {
    File(folder,file.nameWithoutExtension+".jsonl").delete()
    val edit=prefs.edit(); prefs.all.keys.filter { it.startsWith(file.name+"_") }.forEach { edit.remove(it) }; edit.apply()
    if(selected==file) selected=null
    files=library()
   } else status=tr("Could not delete recording","Opname verwijderen mislukt")
   deleteTarget=null
  }){Text(tr("Delete","Verwijder"))}},dismissButton={TextButton(onClick={deleteTarget=null}){Text(tr("Cancel","Annuleer"))}})
 }
}

@Composable
private fun BoothArt(name:String,modifier:Modifier) {
 val context=LocalContext.current
 val id=context.resources.getIdentifier(name,"drawable",context.packageName)
 if(id!=0) Image(painterResource(id),contentDescription=null,modifier=modifier,contentScale=ContentScale.Crop)
 else Box(modifier.background(Brush.linearGradient(listOf(Color(0xFF343B49),Color(0xFF101319)))))
}

/** PCM capture on a dedicated worker; legacy AAC remains selectable. */
private class PulseCapture(private val context:android.content.Context,private val file:File,private val quality:Int,private val source:Int,private val pcm:Boolean,private val effects:PulseEffects){
 val extension=if(pcm)".wav" else ".m4a"
 private var legacy:MediaRecorder?=null
 private var input:android.media.AudioRecord?=null
 private var worker:Thread?=null
 @Volatile private var running=false
 @Volatile private var paused=false
 @Volatile private var failure:Throwable?=null
 @Volatile private var peak=0
 @Volatile var bands=floatArrayOf(0f,0f,0f)
 val failed:Boolean get()=failure!=null
 val maxAmplitude:Int get()=legacy?.maxAmplitude?:peak
 private val rate=44100
 @android.annotation.SuppressLint("MissingPermission")
 fun start(){
  val src=if(source==1)MediaRecorder.AudioSource.VOICE_RECOGNITION else MediaRecorder.AudioSource.MIC
  if(!pcm){
   @Suppress("DEPRECATION")
   val m=if(Build.VERSION.SDK_INT>=31)MediaRecorder(context)else MediaRecorder()
   legacy=m;m.setAudioSource(src);m.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);m.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);m.setAudioEncodingBitRate(listOf(64000,128000,192000)[quality]);m.setAudioSamplingRate(if(quality==0)22050 else rate);m.setOutputFile(file.absolutePath);m.prepare();m.start();return
  }
  val min=android.media.AudioRecord.getMinBufferSize(rate,android.media.AudioFormat.CHANNEL_IN_MONO,android.media.AudioFormat.ENCODING_PCM_16BIT)
  require(min>0)
  val rec=android.media.AudioRecord(src,rate,android.media.AudioFormat.CHANNEL_IN_MONO,android.media.AudioFormat.ENCODING_PCM_16BIT,maxOf(min,8192))
  input=rec;check(rec.state==android.media.AudioRecord.STATE_INITIALIZED)
  java.io.RandomAccessFile(file,"rw").use{it.setLength(0);it.write(ByteArray(44))}
  rec.startRecording();check(rec.recordingState==android.media.AudioRecord.RECORDSTATE_RECORDING);running=true
  worker=Thread({
   try{
    java.io.RandomAccessFile(file,"rw").use{out->
     out.seek(44)
     val samples=ShortArray(1024);val bytes=ByteArray(2048)
     val dsp=PulseProcessor(rate,effects)
     var low=0f;var mid=0f
     val lowAlpha=(1-kotlin.math.exp(-2*kotlin.math.PI*250/rate)).toFloat()
     val midAlpha=(1-kotlin.math.exp(-2*kotlin.math.PI*2500/rate)).toFloat()
     var checkpoint=android.os.SystemClock.elapsedRealtime()
     while(running){
      val n=rec.read(samples,0,samples.size)
      if(n<=0){if(running)error("Audio read failed: "+n);break}
      if(paused){peak=0;bands=floatArrayOf(0f,0f,0f);continue}
      var p=0;var l=0f;var m=0f;var h=0f
      for(i in 0 until n){
       val v=dsp.process(samples[i]);p=maxOf(p,kotlin.math.abs(v));bytes[i*2]=v.toByte();bytes[i*2+1]=(v shr 8).toByte()
       val x=v/32768f;low+=lowAlpha*(x-low);mid+=midAlpha*(x-mid)
       l+=low*low;m+=(mid-low)*(mid-low);h+=(x-mid)*(x-mid)
      }
      out.write(bytes,0,n*2);peak=p.coerceAtMost(32767)
      if(android.os.SystemClock.elapsedRealtime()-checkpoint>=5000){writePulseHeader(out);out.fd.sync();checkpoint=android.os.SystemClock.elapsedRealtime()}
      bands=floatArrayOf(l,m,h).map{kotlin.math.sqrt(it/n)*5f}.map{it.coerceIn(0f,1f)}.toFloatArray()
     }
     writePulseHeader(out);out.fd.sync()
    }
   }catch(t:Throwable){failure=t;running=false}
  },"ApexPulse").apply{start()}
 }
 fun pause(){legacy?.pause();paused=true}
 fun resume(){legacy?.resume();paused=false}
 fun stop(){legacy?.let{it.stop();return};running=false;runCatching{input?.stop()};worker?.join(2000);check(worker?.isAlive!=true);failure?.let{throw IllegalStateException("PCM capture failed",it)};check(file.length()>44)}
 fun release(){running=false;runCatching{input?.stop()};runCatching{worker?.join(2000)};runCatching{input?.release()};runCatching{legacy?.release()}}
}

private data class PulseEffects(val gainDb:Float,val gate:Boolean,val gateDb:Float,val compressor:Boolean,val limiter:Boolean,val bassDb:Float,val presenceDb:Float,val airDb:Float)

/** Stateful mono PCM processing. No allocations in the per-sample path. */
private class PulseProcessor(private val rate:Int,private val config:PulseEffects){
 private fun linear(db:Float)=kotlin.math.exp(kotlin.math.ln(10.0)*db.toDouble()/20).toFloat()
 private fun coefficient(ms:Double)=kotlin.math.exp(-1.0/(rate*ms/1000)).toFloat()
 private val gain=linear(config.gainDb)
 private val gateThreshold=linear(config.gateDb)
 private val compThreshold=linear(-18f)
 private val ceiling=linear(-1f)
 private val attack=coefficient(5.0)
 private val release=coefficient(100.0)
 private val gateAttack=coefficient(3.0)
 private val gateRelease=coefficient(150.0)
 private val bassGain=linear(config.bassDb)
 private val presenceGain=linear(config.presenceDb)
 private val airGain=linear(config.airDb)
 private val bassAlpha=(1-kotlin.math.exp(-2*kotlin.math.PI*250/rate)).toFloat()
 private val presenceAlpha=(1-kotlin.math.exp(-2*kotlin.math.PI*3500/rate)).toFloat()
 private var bassState=0f
 private var presenceState=0f
 private var envelope=0f
 private var gateGain=if(config.gate)0f else 1f
 private var compGain=1f
 fun process(sample:Short):Int{
  val raw=sample/32768f
  bassState+=bassAlpha*(raw-bassState)
  presenceState+=presenceAlpha*(raw-presenceState)
  var x=(bassState*bassGain+(presenceState-bassState)*presenceGain+(raw-presenceState)*airGain)*gain
  val level=kotlin.math.abs(x)
  val ec=if(level>envelope)attack else release
  envelope=ec*envelope+(1-ec)*level
  if(config.gate){
   val target=if(envelope>=gateThreshold)1f else 0f
   val c=if(target>gateGain)gateAttack else gateRelease
   gateGain=c*gateGain+(1-c)*target
   x*=gateGain
  }
  if(config.compressor){
   val target=if(envelope>compThreshold)kotlin.math.exp(kotlin.math.ln((compThreshold/envelope).toDouble())*(2.0/3.0)).toFloat() else 1f
   val c=if(target<compGain)attack else release
   compGain=c*compGain+(1-c)*target
   x*=compGain
  }
  if(config.limiter)x=x.coerceIn(-ceiling,ceiling)
  return (x*32768f).toInt().coerceIn(-32768,32767)
 }
}

/** Repair only explicitly marked PCM captures; never reinterpret AAC as PCM. */
private fun writePulseHeader(out:java.io.RandomAccessFile){
 val length=(out.length()-44).coerceAtLeast(0L) and -2L
 require(length<=4294967258L)
 out.setLength(44+length)
 val header=java.nio.ByteBuffer.allocate(44).order(java.nio.ByteOrder.LITTLE_ENDIAN)
 header.put("RIFF".toByteArray()).putInt((length+36).toInt()).put("WAVEfmt ".toByteArray()).putInt(16).putShort(1.toShort()).putShort(1.toShort()).putInt(44100).putInt(88200).putShort(2.toShort()).putShort(16.toShort()).put("data".toByteArray()).putInt(length.toInt())
 out.seek(0);out.write(header.array());out.seek(44+length)
}
private fun recoverPulseFiles(folder:File,prefs:android.content.SharedPreferences):Int{
 var count=0
 folder.listFiles()?.filter{it.name.endsWith(".pcm.tmp") && it.length()>45}?.forEach{file->
  runCatching{
   val target=File(folder,file.nameWithoutExtension+".wav")
   if(target.exists())return@runCatching
   java.io.RandomAccessFile(file,"rw").use{writePulseHeader(it);it.fd.sync()}
   if(file.renameTo(target)){
    val sidecar=File(folder,target.nameWithoutExtension+".jsonl.tmp")
    if(sidecar.exists())sidecar.renameTo(File(folder,target.nameWithoutExtension+".jsonl"))
    prefs.edit().putBoolean(target.name+"_recovered",true).putLong(target.name+"_seconds",(target.length()-44)/88200).apply()
    count++
   }
  }
 }
 return count
}

/** Small original synthetic sound beds, generated locally without licensed audio assets. */
private fun writeBroadcastSound(file:File,cue:Boolean){
 val rate=44100
 val count=rate*(if(cue)1 else 4)
 val temp=File(file.parentFile,file.name+".part")
 java.io.RandomAccessFile(temp,"rw").use{out->
  out.setLength(0);out.write(ByteArray(44))
  val data=java.nio.ByteBuffer.allocate(count*2).order(java.nio.ByteOrder.LITTLE_ENDIAN)
  val tau=2*kotlin.math.PI
  for(i in 0 until count){
   val t=i.toDouble()/rate
   val sample=if(cue){
    val env=kotlin.math.sin(kotlin.math.PI*t).coerceAtLeast(0.0)
    (kotlin.math.sin(tau*440*t)+.5*kotlin.math.sin(tau*660*t))*env*.12
   }else{
    val phase=tau*100*t+2*kotlin.math.sin(tau*t/4)
    (.55*kotlin.math.sin(phase)+.25*kotlin.math.sin(phase*2)+.12*kotlin.math.sin(phase*4)+.08*kotlin.math.sin(phase*7))*.16
   }
   data.putShort((sample*32767).toInt().coerceIn(-32768,32767).toShort())
  }
  out.write(data.array());writePulseHeader(out);out.fd.sync()
 }
 check(temp.renameTo(file))
}

private data class ReplayFrame(val ms:Long,val json:org.json.JSONObject)
private data class ReplayEvent(val ms:Long,val text:String)
private data class ReviewBookmark(val id:String,val ms:Long,val category:Int,val note:String)
@Composable
private fun ReplayDesk(sidecar:File,player:MediaPlayer?,dutch:Boolean,onSeek:(Int)->Unit){
 fun tr(en:String,nl:String)=if(dutch)nl else en
 var expanded by remember(sidecar){mutableStateOf(false)}
 TextButton(onClick={expanded=!expanded}){Text(tr("Race replay studio","Raceherhaling")+" "+if(expanded)"▴" else "▾")}
 if(!expanded)return
 var frames by remember(sidecar){mutableStateOf(emptyList<ReplayFrame>())}
 var loaded by remember(sidecar){mutableStateOf(false)}
 LaunchedEffect(sidecar){
  frames=kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO){
   runCatching{sidecar.useLines{lines->lines.mapNotNull{line->runCatching{val j=org.json.JSONObject(line);ReplayFrame(j.getLong("audioMs"),j)}.getOrNull()}.toList().sortedBy{it.ms}}}.getOrDefault(emptyList())
  };loaded=true
 }
 if(!loaded){Text(tr("Loading telemetry…","Telemetrie laden…"));return}
 if(frames.isEmpty()){Text(tr("No usable telemetry","Geen bruikbare telemetrie"));return}
 val raceFrames=remember(frames){frames.filter{it.json.has("cars")||it.json.has("scenario")}}
 val events=remember(frames,dutch){
  val seen=mutableSetOf<String>();val result=mutableListOf<ReplayEvent>()
  frames.forEach{f->
   val a=f.json.optJSONArray("events")
   if(a!=null)for(i in 0 until a.length()){
    val e=a.optJSONObject(i)?:continue
    val key=e.optString("key")+":"+e.optDouble("raceSeconds")
    if(seen.add(key))result.add(ReplayEvent(f.ms,e.optString(if(dutch)"nl" else "en")))
   }
   if(f.json.has("marker"))result.add(ReplayEvent(f.ms,f.json.optString("marker")))
  };result.sortedBy{it.ms}
 }
 val reviewPrefs=LocalContext.current.getSharedPreferences("commentary_reviews",0)
 val reviewKey=sidecar.name+"_bookmarks_v1"
 var bookmarks by remember(sidecar){mutableStateOf(runCatching{
  val a=org.json.JSONArray(reviewPrefs.getString(reviewKey,"[]"))
  (0 until a.length()).mapNotNull{i->a.optJSONObject(i)?.let{ReviewBookmark(it.getString("id"),it.getLong("ms"),it.optInt("category").coerceIn(0,3),it.optString("note"))}}
 }.getOrDefault(emptyList()))}
 fun saveBookmarks(items:List<ReviewBookmark>){
  bookmarks=items.sortedBy{it.ms}
  reviewPrefs.edit().putString(reviewKey,org.json.JSONArray().apply{bookmarks.forEach{b->put(org.json.JSONObject().apply{put("id",b.id);put("ms",b.ms);put("category",b.category);put("note",b.note)})}}.toString()).apply()
 }
 var editing by remember(sidecar){mutableStateOf<ReviewBookmark?>(null)}
 var note by remember(sidecar){mutableStateOf("")}
 var category by remember(sidecar){mutableStateOf(0)}
 val categories=listOf(tr("Strong moment","Sterk moment"),tr("Accuracy","Nauwkeurigheid"),tr("Pacing","Tempo"),tr("Clarity","Duidelijkheid"))
 var position by remember(sidecar){mutableStateOf(0L)}
 var duration by remember(sidecar){mutableStateOf(frames.last().ms.coerceAtLeast(1))}
 var dragging by remember{mutableStateOf(false)}
 LaunchedEffect(player,frames){
  if(player!=null)while(true){
   runCatching{duration=player.duration.toLong().coerceAtLeast(1);if(!dragging)position=player.currentPosition.toLong()}
   delay(33)
  }
 }
 val index=raceFrames.binarySearchBy(position){it.ms}.let{if(it>=0)it else -it-2}
 val current=raceFrames.getOrNull(index)
 val following=raceFrames.getOrNull(index+1)
 val frame=current?.json
 val next=following?.json?.takeIf{j->frame!=null && j.optString("circuit")==frame.optString("circuit") && j.optInt("seed")==frame.optInt("seed") && j.optDouble("raceSeconds",0.0)>=frame.optDouble("raceSeconds",0.0) && following.ms-current!!.ms in 1..1500}
 val fraction=if(next!=null && current!=null && following!=null)((position-current.ms).toFloat()/(following.ms-current.ms)).coerceIn(0f,1f)else 0f
 Card(Modifier.fillMaxWidth(),colors=CardDefaults.cardColors(containerColor=Color(0xFF151126),contentColor=Color.White)){
  Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
   Text("APEX / REPLAY",color=Color(0xFFD8B4FE),style=MaterialTheme.typography.titleLarge)
   Text("%02d:%02d.%01d".format(position/60000,position/1000%60,position/100%10),color=Color(0xFF65E8FF),style=MaterialTheme.typography.headlineMedium)
   Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
    OutlinedButton(onClick={position=(position-10000).coerceAtLeast(0);onSeek(position.toInt())}){Text("-10s")}
    OutlinedButton(onClick={position=(position+10000).coerceAtMost(duration);onSeek(position.toInt())}){Text("+10s")}
   }
   androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().height(22.dp)){
    drawLine(Color(0xFF414858),androidx.compose.ui.geometry.Offset(0f,size.height/2),androidx.compose.ui.geometry.Offset(size.width,size.height/2),strokeWidth=2.dp.toPx())
    bookmarks.forEach{b->val x=(b.ms.toFloat()/duration).coerceIn(0f,1f)*size.width;drawCircle(Color(0xFFFFC447),3.dp.toPx(),androidx.compose.ui.geometry.Offset(x,size.height/2))}
    events.forEach{e->val x=(e.ms.toFloat()/duration).coerceIn(0f,1f)*size.width;drawLine(Color(0xFFFF749A),androidx.compose.ui.geometry.Offset(x,0f),androidx.compose.ui.geometry.Offset(x,size.height),strokeWidth=2.dp.toPx())}
    val x=(position.toFloat()/duration).coerceIn(0f,1f)*size.width
    drawLine(Color(0xFF65E8FF),androidx.compose.ui.geometry.Offset(x,0f),androidx.compose.ui.geometry.Offset(x,size.height),strokeWidth=3.dp.toPx())
   }
   Slider(value=(position.toFloat()/duration).coerceIn(0f,1f),onValueChange={dragging=true;position=(it*duration).toLong()},onValueChangeFinished={onSeek(position.coerceAtMost(Int.MAX_VALUE.toLong()).toInt());dragging=false})
   Text(if(player==null)tr("Telemetry preview • Play recording to synchronize audio","Telemetrievoorbeeld • Speel opname af voor synchronisatie")else tr("Synced to commentary playback","Gesynchroniseerd met commentaar"),style=MaterialTheme.typography.bodySmall)
   if(frame!=null){
    Text(frame.optString("circuit",frame.optString("scenario")),color=Color(0xFFD8B4FE))
    val cars=frame.optJSONArray("cars")
    if(cars!=null){
     ReplayCircuit(frame,next,fraction)
     Text(frame.optString("raceControl",if(frame.optBoolean("yellow"))"YELLOW" else "GREEN")+" • "+tr("Race time","Racetijd")+" "+frame.optDouble("raceSeconds",0.0).toInt()+"s",color=Color(0xFF65E8FF))
     val ranked=(0 until cars.length()).mapNotNull{cars.optJSONObject(it)}.sortedWith(compareBy<org.json.JSONObject>{if(it.optBoolean("retired"))2 else if(it.optInt("finishRank")>0)0 else 1}.thenBy{if(it.optInt("finishRank")>0)it.optInt("finishRank")else Int.MAX_VALUE}.thenByDescending{it.optDouble("distance",0.0)})
     ranked.take(10).forEachIndexed{i,c->
      Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
       Text("P"+(i+1)+"  #"+c.optInt("number"),color=Color(0xFF65E8FF))
       Text(if(c.optBoolean("retired"))"DNF" else if(c.optInt("finishRank")>0)"FIN P"+c.optInt("finishRank") else "${(c.optDouble("speed",0.0)*3.6).toInt()} km/h  •  ${c.optString("tyre")}")
      }
     }
    }else Text(frame.optString(if(dutch)"nl" else "en"))
   }
   Text(tr("Commentary review","Commentaar beoordelen"),color=Color(0xFFFFC447),style=MaterialTheme.typography.titleMedium)
   Text(tr("Mark a strong moment or something to improve. Describe what you heard and what you would change.","Markeer een sterk moment of verbeterpunt. Beschrijf wat je hoorde en wat je zou veranderen."),style=MaterialTheme.typography.bodySmall)
   OutlinedButton(onClick={editing=ReviewBookmark(UUID.randomUUID().toString(),position,0,"");note="";category=0}){Text(tr("Bookmark this moment","Markeer dit moment"))}
   bookmarks.forEach{b->
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
     TextButton(modifier=Modifier.weight(1f),onClick={position=b.ms.coerceIn(0L,duration);onSeek(position.toInt())}){Text("%02d:%02d • ".format(b.ms/60000,b.ms/1000%60)+categories[b.category]+"\n"+b.note,color=Color(0xFFFFC447))}
     TextButton(onClick={editing=b;note=b.note;category=b.category}){Text(tr("Edit","Bewerk"))}
    }
   }
   editing?.let{b->
    AlertDialog(onDismissRequest={editing=null},title={Text(tr("Review moment","Moment beoordelen"))},text={
     Column{
      categories.forEachIndexed{i,label->Row(verticalAlignment=Alignment.CenterVertically){RadioButton(selected=category==i,onClick={category=i});Text(label)}}
      OutlinedTextField(value=note,onValueChange={note=it.take(1000)},label={Text(tr("Your notes","Jouw notities"))})
     }
    },confirmButton={TextButton(onClick={saveBookmarks(bookmarks.filterNot{it.id==b.id}+b.copy(category=category,note=note.trim()));editing=null}){Text(tr("Save","Opslaan"))}},dismissButton={
     Row{
      if(bookmarks.any{it.id==b.id})TextButton(onClick={saveBookmarks(bookmarks.filterNot{it.id==b.id});editing=null}){Text(tr("Delete","Verwijder"))}
      TextButton(onClick={editing=null}){Text(tr("Cancel","Annuleer"))}
     }
    })
   }
   Text(tr("Race highlights","Racehoogtepunten"),color=Color(0xFFFF749A))
   if(events.isEmpty())Text(tr("No recorded events","Geen opgenomen gebeurtenissen"))
   events.forEach{e->
    TextButton(onClick={position=e.ms.coerceIn(0L,duration);onSeek(position.coerceAtMost(Int.MAX_VALUE.toLong()).toInt())}){
     Text("%02d:%02d  ".format(e.ms/60000,e.ms/1000%60)+e.text,color=Color(0xFFD8B4FE))
    }
   }
  }
 }
}
