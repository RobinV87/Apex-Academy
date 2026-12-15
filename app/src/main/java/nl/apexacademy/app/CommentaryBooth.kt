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
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.io.File
import java.util.UUID
import kotlinx.coroutines.delay

@Composable
internal fun CommentaryBooth(dutch:Boolean) {
 val context=LocalContext.current
 fun tr(en:String,nl:String)=if(dutch) nl else en
 val folder=remember { File(context.filesDir,"commentary").apply { mkdirs() } }
 val prefs=remember { context.getSharedPreferences("commentary_reviews",0) }
 fun library()=folder.listFiles()?.filter { it.extension=="m4a" && it.length()>0 }?.sortedByDescending { it.lastModified() } ?: emptyList()
 var files by remember { mutableStateOf(library()) }
 var recorder by remember { mutableStateOf<MediaRecorder?>(null) }
 var pending by remember { mutableStateOf<File?>(null) }
 var player by remember { mutableStateOf<MediaPlayer?>(null) }
 var playing by remember { mutableStateOf<String?>(null) }
 var selected by remember { mutableStateOf<File?>(null) }
 var deleteTarget by remember { mutableStateOf<File?>(null) }
 var started by remember { mutableStateOf(0L) }
 var seconds by remember { mutableStateOf(0L) }
 var status by remember { mutableStateOf("") }
 var assignment by remember { mutableStateOf(0) }
 var tab by remember { mutableStateOf(0) }
 var amplitude by remember { mutableStateOf(0f) }
 val accent=Color(0xFFFF4055)
 val panel=Color(0xFF151922)
 val titles=listOf(tr("Free practice","Vrij oefenen"),tr("Opening lap","Openingsronde"),tr("Battle for position","Positieduel"),tr("Final lap","Laatste ronde"),tr("Changing weather","Veranderend weer"))
 val prompts=listOf(tr("Choose any GT7 replay and describe the action in your own words.","Kies een GT7-herhaling en beschrijf de actie in je eigen woorden."),tr("Introduce the race, identify the leaders and describe the start without guessing.","Introduceer de race, benoem de leiders en beschrijf de start zonder te gokken."),tr("Identify both drivers, explain the gap and describe an attempted pass.","Benoem beide coureurs, leg het gat uit en beschrijf een inhaalpoging."),tr("Build excitement, identify the stakes and confirm the result.","Bouw spanning op, benoem wat op het spel staat en bevestig de uitslag."),tr("Explain changing grip and possible strategy choices without claiming certainty.","Leg veranderende grip en mogelijke strategie uit zonder zekerheid te claimen."))
 fun stopPlayback() { player?.let { runCatching { it.release() } }; player=null; playing=null }
 fun finish(save:Boolean) {
  val active=recorder ?: return
  val file=pending
  val ok=runCatching { active.stop() }.isSuccess
  runCatching { active.release() }
  recorder=null; pending=null
  if(save && ok && file!=null && file.length()>0) {
   val target=File(folder,file.nameWithoutExtension+".m4a")
   if(file.renameTo(target)) {
    prefs.edit().putInt(target.name+"_assignment",assignment).apply()
    files=library(); selected=target; tab=1
    status=tr("Recording saved","Opname opgeslagen")
   } else { file.delete(); status=tr("Could not save recording","Opname opslaan mislukt") }
  } else { file?.delete(); if(save) status=tr("Recording too short or unavailable","Opname te kort of niet beschikbaar") }
 }
 fun start() {
  if(recorder!=null) return
  stopPlayback()
  val file=File(folder,UUID.randomUUID().toString()+".tmp")
  var candidate:MediaRecorder?=null
  try {
   @Suppress("DEPRECATION")
   val active=if(Build.VERSION.SDK_INT>=31) MediaRecorder(context) else MediaRecorder()
   candidate=active
   active.setAudioSource(MediaRecorder.AudioSource.MIC)
   active.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
   active.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
   active.setOutputFile(file.absolutePath)
   active.prepare(); active.start()
   pending=file; recorder=active; started=SystemClock.elapsedRealtime(); seconds=0; status=""
  } catch(e:Exception) {
   runCatching { candidate?.release() }; file.delete()
   status=tr("Microphone unavailable. Check permissions or other apps.","Microfoon niet beschikbaar. Controleer rechten of andere apps.")
  }
 }
 val permission=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
  if(granted) start() else status=tr("Microphone permission is needed to record.","Microfoontoegang is nodig om op te nemen.")
 }
 LaunchedEffect(recorder) {
  while(recorder!=null) { seconds=(SystemClock.elapsedRealtime()-started)/1000; amplitude=runCatching { (recorder?.maxAmplitude ?: 0)/32767f }.getOrDefault(0f); delay(100) }
 }
 DisposableEffect(Unit) {
  onDispose { finish(false); stopPlayback() }
 }
 Box(Modifier.fillMaxWidth().height(200.dp).clip(RoundedCornerShape(16.dp))) {
  BoothArt("booth_hero",Modifier.fillMaxSize())
  Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent,Color(0xDD080B10)))))
  Column(Modifier.align(Alignment.BottomStart).padding(16.dp)) {
   Text("APEX / BROADCAST",color=accent,style=MaterialTheme.typography.labelLarge)
   Text(tr("Commentary Booth","Commentaarstudio"),color=Color.White,style=MaterialTheme.typography.headlineMedium)
   Text(tr("Find your voice. Tell the race.","Vind je stem. Vertel de race."),color=Color.White)
  }
 }
 Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
  listOf(tr("Record","Opnemen"),tr("My recordings","Mijn opnames"),tr("Progress","Voortgang")).forEachIndexed { i,label ->
   FilterChip(selected=tab==i,onClick={tab=i},enabled=recorder==null,label={Text(label)},colors=FilterChipDefaults.filterChipColors(selectedContainerColor=accent,selectedLabelColor=Color.White))
  }
 }
 if(tab==0) {
 Text(tr("Training assignment","Trainingsopdracht"),style=MaterialTheme.typography.titleLarge)
 Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(10.dp)) {
  val art=listOf("free","opening","battle","final","weather")
  titles.forEachIndexed { i,title ->
   val shape=RoundedCornerShape(12.dp)
   Box(Modifier.width(116.dp).height(150.dp).clip(shape).border(if(assignment==i) 2.dp else 1.dp,if(assignment==i) accent else Color(0xFF454B55),shape).clickable(enabled=recorder==null){assignment=i}) {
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
   Text(tr("Use a race replay on another screen.","Gebruik een raceherhaling op een ander scherm."),color=Color(0xFFB8C0CC))
  }
 }
 Card(Modifier.fillMaxWidth().border(1.dp,accent,RoundedCornerShape(16.dp)),shape=RoundedCornerShape(16.dp),colors=CardDefaults.cardColors(containerColor=panel,contentColor=Color.White)) {
  Column(Modifier.padding(20.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(12.dp)) {
   Text(if(recorder!=null) tr("● ON AIR","● LIVE") else tr("STUDIO READY","STUDIO GEREED"),color=if(recorder!=null) accent else Color(0xFF55D98B))
   Text("%02d:%02d".format(seconds/60,seconds%60),style=MaterialTheme.typography.displayMedium)
   LinearProgressIndicator(progress={if(recorder!=null) amplitude.coerceIn(0f,1f) else 0f},modifier=Modifier.fillMaxWidth().height(8.dp),color=accent,trackColor=Color(0xFF303640))
   Button(onClick={
    if(recorder!=null) finish(true)
    else if(context.checkSelfPermission(Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED) start()
    else permission.launch(Manifest.permission.RECORD_AUDIO)
   },modifier=Modifier.fillMaxWidth().height(54.dp),colors=ButtonDefaults.buttonColors(containerColor=accent,contentColor=Color.White)) { Text(if(recorder!=null) tr("■ Stop and save","■ Stop en sla op") else tr("● Start recording","● Start opname")) }
   if(recorder!=null) OutlinedButton(onClick={finish(false)}) { Text(tr("Discard recording","Verwijder opname")) }
   Text(tr("AAC audio • Private local storage","AAC-audio • Privé lokale opslag"),color=Color(0xFFB8C0CC))
  }
 }
 }
 if(status.isNotBlank()) Text(status)
 if(tab==2) {
  Text(tr("Studio progress","Studiovoortgang"),style=MaterialTheme.typography.titleLarge)
  Text("${files.size} "+tr("saved recordings","opgeslagen opnames"))
  val reviewed=files.count { file -> (0..3).all { prefs.getInt(file.name+"_score_"+it,0)>0 } }
  Text("$reviewed "+tr("completed self-assessments","voltooide zelfbeoordelingen"))
 }
 if(tab==1 || tab==2) {
 Text(tr("Recording library","Opnamebibliotheek"),style=MaterialTheme.typography.titleLarge)
 if(files.isEmpty()) Text(tr("Your saved recordings will appear here.","Je opgeslagen opnames verschijnen hier."))
 files.forEach { file ->
  Card(Modifier.fillMaxWidth()) {
   Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
    Text(titles.getOrElse(prefs.getInt(file.name+"_assignment",0)){titles[0]},style=MaterialTheme.typography.titleMedium)
    Text(java.text.DateFormat.getDateTimeInstance().format(java.util.Date(file.lastModified())))
    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
     Button(enabled=recorder==null,onClick={
      if(playing==file.name) stopPlayback() else {
       stopPlayback()
       val next=MediaPlayer()
       try {
        next.setDataSource(file.absolutePath); next.prepare()
        next.setOnCompletionListener { stopPlayback() }
        next.setOnErrorListener { _,_,_ -> stopPlayback(); status=tr("Playback failed","Afspelen mislukt"); true }
        player=next; playing=file.name; next.start()
       } catch(e:Exception) { runCatching { next.release() }; player=null; playing=null; status=tr("Playback failed","Afspelen mislukt") }
      }
     }) { Text(if(playing==file.name) tr("Stop","Stop") else tr("Play","Afspelen")) }
     OutlinedButton(onClick={selected=file}) { Text(tr("Review","Beoordeel")) }
    }
    TextButton(onClick={deleteTarget=file},enabled=recorder==null) { Text(tr("Delete","Verwijder")) }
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
      Row(horizontalArrangement=Arrangement.spacedBy(4.dp)) {
       (1..5).forEach { n -> FilterChip(selected=score==n,onClick={score=n;prefs.edit().putInt(file.name+"_score_"+index,n).apply()},label={Text(n.toString())}) }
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
