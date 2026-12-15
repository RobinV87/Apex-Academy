package nl.apexacademy.app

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
    files=library(); selected=target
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
  while(recorder!=null) { seconds=(SystemClock.elapsedRealtime()-started)/1000; delay(250) }
 }
 DisposableEffect(Unit) {
  onDispose { finish(false); stopPlayback() }
 }
 Text(tr("COMMENTARY BOOTH","COMMENTAARSTUDIO"),style=MaterialTheme.typography.headlineMedium)
 Text(tr("Find your voice. Tell the race.","Vind je stem. Vertel de race."))
 Card(Modifier.fillMaxWidth()) {
  Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
   Text(tr("Training assignment","Trainingsopdracht"),style=MaterialTheme.typography.titleLarge)
   titles.forEachIndexed { index,title ->
    FilterChip(selected=assignment==index,onClick={assignment=index},enabled=recorder==null,label={Text(title)})
   }
   Text(prompts[assignment])
   Text(tr("Play a race replay on another screen, then record your commentary.","Speel een raceherhaling af op een ander scherm en neem je commentaar op."))
  }
 }
 Card(Modifier.fillMaxWidth()) {
  Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
   Text(if(recorder!=null) tr("● ON AIR","● LIVE") else tr("READY TO RECORD","KLAAR VOOR OPNAME"),color=if(recorder!=null) Color(0xFFEF4055) else MaterialTheme.colorScheme.onSurface)
   Text("%02d:%02d".format(seconds/60,seconds%60),style=MaterialTheme.typography.displayMedium)
   Button(onClick={
    if(recorder!=null) finish(true)
    else if(context.checkSelfPermission(Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED) start()
    else permission.launch(Manifest.permission.RECORD_AUDIO)
   },modifier=Modifier.fillMaxWidth()) { Text(if(recorder!=null) tr("Stop and save","Stop en sla op") else tr("Start recording","Start opname")) }
   if(recorder!=null) OutlinedButton(onClick={finish(false)}) { Text(tr("Discard recording","Verwijder opname")) }
   if(status.isNotBlank()) Text(status)
  }
 }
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
