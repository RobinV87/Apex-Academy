package nl.apexacademy.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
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
   var page by rememberSaveable { mutableStateOf(0) }
   fun tr(en: String, nl: String) = if (dutch) nl else en
   val labels = listOf(tr("Dashboard","Dashboard"),tr("Commentary Booth","Commentaarstudio"),tr("Race Knowledge","Racekennis"),tr("Strategy Lab","Strategielab"),tr("Media Centre","Mediacentrum"),tr("Settings","Instellingen"))
   val red = Color(0xFFEF4055)
   MaterialTheme(colorScheme = if(dark) darkColorScheme(primary=red, background=Color(0xFF101216), surface=Color(0xFF20242C)) else lightColorScheme(primary=Color(0xFFB91C35))) {
    Surface(Modifier.fillMaxSize()) {
     BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding()) {
      val wide = maxWidth >= 700.dp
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
        if(page==0) {
         Text(if(name.isBlank()) tr("Welcome to Apex Academy","Welkom bij Apex Academy") else tr("Welcome, ","Welkom, ")+name, style=MaterialTheme.typography.headlineMedium)
         Text(tr("YOUR MOTORSPORT JOURNEY","JOUW MOTORSPORTREIS"), color=MaterialTheme.colorScheme.primary)
         Card(Modifier.fillMaxWidth()) {
          Column(Modifier.padding(24.dp), verticalArrangement=Arrangement.spacedBy(12.dp)) {
           Text(tr("RECOMMENDED TRAINING","AANBEVOLEN TRAINING"), color=MaterialTheme.colorScheme.primary)
           Text(tr("Your first race commentary","Je eerste raceverslag"), style=MaterialTheme.typography.headlineSmall)
           Text(tr("Learn to describe an overtake and tell the story of a race.","Leer een inhaalactie te beschrijven en het verhaal van een race te vertellen."))
           Button(onClick={page=1}) { Text(tr("View training","Bekijk training")) }
          }
         }
         Text(tr("Training centre","Trainingscentrum"), style=MaterialTheme.typography.titleLarge)
         val descriptions=listOf(tr("Find your voice","Vind je stem"),tr("Rules and flags","Regels en vlaggen"),tr("Think like an engineer","Denk als een engineer"),tr("Report the race","Versla de race"))
         for(start in listOf(1,3)) {
          Row(horizontalArrangement=Arrangement.spacedBy(12.dp)) {
           for(i in start..start+1) {
            Card(onClick={page=i}, modifier=Modifier.weight(1f)) {
             Column(Modifier.padding(20.dp), verticalArrangement=Arrangement.spacedBy(8.dp)) {
              Text("0"+i, color=MaterialTheme.colorScheme.primary, fontWeight=FontWeight.Bold)
              Text(labels[i], style=MaterialTheme.typography.titleMedium)
              Text(descriptions[i-1])
             }
            }
           }
          }
         }
         Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(20.dp), verticalArrangement=Arrangement.spacedBy(8.dp)) {
          Text(tr("Academy progress","Academievoortgang"), style=MaterialTheme.typography.titleLarge)
          Text(tr("Rookie commentator","Beginnend commentator"))
          LinearProgressIndicator(progress={0f}, modifier=Modifier.fillMaxWidth())
          Text(tr("Training modules are in development.","Trainingsmodules zijn in ontwikkeling."))
         } }
        } else if(page==5) {
         Text(labels[5], style=MaterialTheme.typography.headlineMedium)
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
       Column(Modifier.width(220.dp).fillMaxHeight().background(MaterialTheme.colorScheme.surface).verticalScroll(rememberScrollState()).padding(16.dp)) { navigation() }
       Box(Modifier.weight(1f)) { content() }
      } else Column {
       Row(Modifier.fillMaxWidth().padding(8.dp), horizontalArrangement=Arrangement.SpaceBetween) {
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
