package il.filteredai.creator

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Ink = Color(0xFF18243A)
private val Muted = Color(0xFF667085)
private val Canvas = Color(0xFFF5F7FB)
private val Accent = Color(0xFF465ED8)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val inventory = ModelInventory(this)
        setContent {
            MaterialTheme(
                colorScheme = lightColorScheme(
                    primary = Accent,
                    background = Canvas,
                    surface = Color.White,
                    onBackground = Ink,
                    onSurface = Ink
                )
            ) {
                StudioScreen(components = inventory.inspect(), device = DeviceCompatibility.read(this))
            }
        }
    }
}

@Composable
private fun StudioScreen(components: List<ComponentStatus>, device: DeviceSnapshot) {
    val context = LocalContext.current
    val modelPackRepository = remember { LocalModelPackRepository(context) }
    var modelPack by remember { mutableStateOf(modelPackRepository.inspectSaved()) }
    val folderPicker = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                modelPackRepository.saveTree(uri)
                modelPack = modelPackRepository.inspect(uri)
            } catch (_: SecurityException) {
                modelPack = ModelPackInspection(false, "לא ניתן לשמור גישה לתיקייה", "בחר תיקייה שניתן להעניק לה הרשאת קריאה קבועה.")
            }
        }
    }
    var prompt by remember { mutableStateOf("") }
    var tab by remember { mutableStateOf("create") }
    val ready = components.all { it.installed }

    CompositionLocalProvider(LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Rtl) {
        Scaffold(containerColor = Canvas) { padding ->
            Column(
                modifier = Modifier.fillMaxSize().padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()) {
                    Column {
                        Text("יוצר תמונות", fontSize = 27.sp, fontWeight = FontWeight.Bold, color = Ink)
                        Text("AI מסונן · עבודה מקומית", color = Muted, fontSize = 13.sp)
                    }
                    Surface(color = Color(0xFFE9EDFF), shape = RoundedCornerShape(14.dp)) {
                        Text("אופליין", color = Accent, fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp))
                    }
                }

                Surface(shape = RoundedCornerShape(22.dp), color = Color.White, tonalElevation = 1.dp) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("מה תרצה ליצור?", fontSize = 19.sp, fontWeight = FontWeight.Bold)
                        Text("כתוב תיאור בעברית. יצירה תיפתח לאחר התקנת מנוע יצירה ומנוע סינון שנבדקו במכשיר.", color = Muted, fontSize = 13.sp)
                        OutlinedTextField(
                            value = prompt,
                            onValueChange = { prompt = it },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp),
                            placeholder = { Text("לדוגמה: בית כנסת עתיק בשעת שקיעה...") },
                            enabled = true,
                            shape = RoundedCornerShape(15.dp)
                        )
                        Button(
                            onClick = {},
                            enabled = false,
                            modifier = Modifier.fillMaxWidth().height(52.dp),
                            shape = RoundedCornerShape(15.dp)
                        ) { Text("יצירת תמונה") }
                        Text("היצירה נעולה כרגע כדי למנוע הצגת תמונה שלא עברה סינון.", color = Color(0xFF9A5B16), fontSize = 12.sp)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    StudioTile("עריכת תמונה", "ממתין למנוע עריכה", Modifier.weight(1f))
                    StudioTile("הגלריה שלי", "תמונות מאושרות בלבד", Modifier.weight(1f))
                }

                Surface(shape = RoundedCornerShape(22.dp), color = Color.White) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("בדיקת רכיבים", fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            Surface(color = if (ready) Color(0xFFE7F7ED) else Color(0xFFFFF1E8), shape = RoundedCornerShape(30.dp)) {
                                Text(if (ready) "מוכן" else "חסרים רכיבים",
                                    color = if (ready) Color(0xFF18794E) else Color(0xFF9A4D13),
                                    fontSize = 11.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                            }
                        }
                        components.forEach { item ->
                            Row(verticalAlignment = Alignment.Top, modifier = Modifier.fillMaxWidth()) {
                                Text(if (item.installed) "✓" else "○",
                                    color = if (item.installed) Color(0xFF18794E) else Muted,
                                    fontSize = 17.sp, modifier = Modifier.padding(start = 8.dp))
                                Column {
                                    Text(item.name, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                    Text(if (item.installed) "נמצא" else item.detail, color = Muted, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }

                DeviceInfoCard(device)\n\n                ModelPackCard(modelPack, onChoose = { folderPicker.launch(null) })

                Surface(shape = RoundedCornerShape(18.dp), color = Color(0xFFEFF2FF)) {
                    Text(
                        "הגנה מחמירה: אם רכיב סינון חסר או נכשל, לא תוצג תמונה. אין חיבור לרשת ואין הורדת מודלים ברקע.",
                        color = Ink, fontSize = 12.sp, modifier = Modifier.padding(15.dp)
                    )
                }
                Text("גרסת פיתוח 0.1.0 · ממשק בלבד, מנועי AI עדיין לא משולבים",
                    color = Muted, fontSize = 11.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
            }
        }
    }
}

@Composable
private fun ModelPackCard(result: ModelPackInspection, onChoose: () -> Unit) {
    Surface(shape = RoundedCornerShape(22.dp), color = Color.White) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("חבילת מודלים מקומית", fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Surface(
                    color = if (result.valid) Color(0xFFE7F7ED) else Color(0xFFFFF1E8),
                    shape = RoundedCornerShape(30.dp)
                ) {
                    Text(
                        if (result.valid) "מבנה תקין" else "לא אומתה",
                        color = if (result.valid) Color(0xFF18794E) else Color(0xFF9A4D13),
                        fontSize = 11.sp,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
            Text(result.title, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Text(result.detail, color = Muted, fontSize = 12.sp)
            if (result.requiredFilesTotal > 0) {
                Text(
                    "קבצים שנמצאו: ${result.requiredFilesFound}/${result.requiredFilesTotal} · גודל שנבדק: ${result.modelBytes / (1024L * 1024L)} MB",
                    color = Muted,
                    fontSize = 11.sp
                )
            }
            OutlinedButton(
                onClick = onChoose,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            ) { Text("בחירת תיקיית מודלים מהמכשיר") }
            Text(
                "הבדיקה קוראת רק את manifest ואת פרטי הקבצים. היא אינה מפעילה את מודל היצירה או מאשרת שהסינון בטוח.",
                color = Color(0xFF8A5717),
                fontSize = 11.sp
            )
        }
    }
}

@Composable
private fun DeviceInfoCard(device: DeviceSnapshot) {
    Surface(shape = RoundedCornerShape(22.dp), color = Color.White) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Text("התאמה למכשיר", fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text("${device.manufacturer} ${device.model}", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            DeviceInfoLine("מעבד / שבב", device.soc)
            DeviceInfoLine("גרסת Android", device.androidVersion)
            DeviceInfoLine("ארכיטקטורה", device.supportedAbis.joinToString())
            DeviceInfoLine("זיכרון פיזי", "${device.totalRamMb / 1024} GB")
            DeviceInfoLine("זיכרון פנוי כרגע", "${device.availableRamMb} MB")
            DeviceInfoLine("מחלקת זיכרון לאפליקציה", "${device.appMemoryClassMb} MB")
            DeviceInfoLine("ליבות CPU זמינות", device.cpuCores.toString())
            Text(
                DeviceCompatibility.cpuEngineNote(device),
                color = Color(0xFF8A5717),
                fontSize = 12.sp
            )
            Text(
                "הנתונים אינם מבטיחים שהמודל ירוץ. נדרשת מדידת זיכרון ומהירות עם המנוע והמודל הסופיים.",
                color = Muted,
                fontSize = 11.sp
            )
        }
    }
}

@Composable
private fun DeviceInfoLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = Muted, fontSize = 12.sp)
        Text(value, color = Ink, fontSize = 12.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun StudioTile(title: String, subtitle: String, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, shape = RoundedCornerShape(18.dp), color = Color.White) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Text(subtitle, color = Muted, fontSize = 11.sp)
            Text("בפיתוח", color = Accent, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}
