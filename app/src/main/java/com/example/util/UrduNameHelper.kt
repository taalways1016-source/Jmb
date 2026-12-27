package com.example.util

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.Student
import com.example.ui.theme.BlueSemantic
import com.example.ui.theme.DeepNavyBlue
import com.example.ui.theme.PaleBlue
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.UrduNastaliqFamily
import java.util.Locale

object UrduNameHelper {

    private val arabicScriptRegex = Regex("[\u0600-\u06FF\u0750-\u077F\u08A0-\u08FF\uFB50-\uFDFF\uFE70-\uFEFF]")

    private val nameTokenDictionary: Map<String, String> = mapOf(
        // Honorifics & Titles
        "muhammad" to "محمد",
        "mohammad" to "محمد",
        "mohammed" to "محمد",
        "muhammed" to "محمد",
        "md" to "محمد",
        "m" to "محمد",
        "hafiz" to "حافظ",
        "qari" to "قاری",
        "maulana" to "مولانا",
        "molana" to "مولانا",
        "mufti" to "مفتی",
        "allama" to "علامہ",
        "syed" to "سید",
        "sayyid" to "سید",
        "sardar" to "سردار",
        "ch" to "چوہدری",
        "chaudhry" to "چوہدری",
        "mian" to "میاں",
        "pir" to "پیر",
        "haji" to "حاجی",
        "sufi" to "صوفی",
        // Common First / Given Names
        "ahmad" to "احمد",
        "ahmed" to "احمد",
        "ali" to "علی",
        "hassan" to "حسن",
        "hasan" to "حسن",
        "hussain" to "حسین",
        "husain" to "حسین",
        "hussein" to "حسین",
        "usman" to "عثمان",
        "uthman" to "عثمان",
        "osman" to "عثمان",
        "umar" to "عمر",
        "omar" to "عمر",
        "abu" to "ابو",
        "abubakar" to "ابوبکر",
        "bakr" to "بکر",
        "bakar" to "بکر",
        "khalid" to "خالد",
        "bilal" to "بلال",
        "hamza" to "حمزہ",
        "zaid" to "زید",
        "zayd" to "زید",
        "talha" to "طلحہ",
        "zubair" to "زبیر",
        "salman" to "سلمان",
        "sufyan" to "سفیان",
        "sufiyan" to "سفیان",
        "ibrahim" to "ابراہیم",
        "ebrahim" to "ابراہیم",
        "ismail" to "اسماعیل",
        "ismael" to "اسماعیل",
        "yusuf" to "یوسف",
        "yousuf" to "یوسف",
        "yousaf" to "یوسف",
        "yunus" to "یونس",
        "younus" to "یونس",
        "younas" to "یونس",
        "yahya" to "یحییٰ",
        "zakariya" to "زکریا",
        "zakaria" to "زکریا",
        "musa" to "موسیٰ",
        "moosa" to "موسیٰ",
        "isa" to "عیسیٰ",
        "essa" to "عیسیٰ",
        "dawood" to "داؤد",
        "daud" to "داؤد",
        "sulaiman" to "سلیمان",
        "suleman" to "سلیمان",
        "salman" to "سلمان",
        "adam" to "آدم",
        "abdullah" to "عبداللہ",
        "abdul" to "عبد",
        "abdur" to "عبدال",
        "rahman" to "رحمان",
        "rehman" to "رحمان",
        "rahim" to "رحیم",
        "raheem" to "رحیم",
        "aziz" to "عزیز",
        "karim" to "کریم",
        "kareem" to "کریم",
        "qadir" to "قادر",
        "wahab" to "وہاب",
        "wahhab" to "وہاب",
        "sattar" to "ستار",
        "majeed" to "مجید",
        "majid" to "ماجد",
        "hakim" to "حکیم",
        "hakeem" to "حکیم",
        "hameed" to "حمید",
        "hamid" to "حامد",
        "rasheed" to "رشید",
        "rashid" to "راشد",
        "latif" to "لطیف",
        "jabbar" to "جبار",
        "baseer" to "بصیر",
        "basir" to "بصیر",
        "ghafoor" to "غفور",
        "ghaffar" to "غفار",
        "shakoor" to "شکور",
        "samad" to "صمد",
        "salam" to "سلام",
        "khaliq" to "خالق",
        "razzaq" to "رزاق",
        "fattah" to "فتاح",
        "aleem" to "علیم",
        "alim" to "عالم",
        "malik" to "ملک",
        "mannan" to "منان",
        "wadood" to "ودود",
        "rafay" to "رافع",
        "rafe" to "رافع",
        "baset" to "باسط",
        "basit" to "باسط",
        "muqtadir" to "مقتدر",
        "qayyum" to "قیوم",
        "quddus" to "قدوس",
        "waheed" to "وحید",
        "mateen" to "متین",
        "haseeb" to "حسیب",
        "hafeez" to "حفیظ",
        "azim" to "عظیم",
        "azeem" to "عظیم",
        "tariq" to "طارق",
        "imran" to "عمران",
        "kamran" to "کامران",
        "adnan" to "عدنان",
        "farhan" to "فرحان",
        "irfan" to "عرفان",
        "rizwan" to "رضوان",
        "rehan" to "ریحان",
        "noman" to "نعمان",
        "numan" to "نعمان",
        "faizan" to "فیضان",
        "ahsan" to "احسن",
        "arslan" to "ارسلان",
        "arsalan" to "ارسلان",
        "awais" to "اویس",
        "owais" to "اویس",
        "umair" to "عمیر",
        "uzair" to "عزیر",
        "anas" to "انس",
        "saad" to "سعد",
        "muaz" to "معاذ",
        "hammad" to "حماد",
        "huzaifa" to "حذیفہ",
        "huzefa" to "حذیفہ",
        "kashif" to "کاشف",
        "asif" to "آصف",
        "atif" to "عاطف",
        "arif" to "عارف",
        "sajid" to "ساجد",
        "shahid" to "شاہد",
        "zahid" to "زاہد",
        "naveed" to "نوید",
        "javed" to "جاوید",
        "javaid" to "جاوید",
        "saeed" to "سعید",
        "waleed" to "ولید",
        "faisal" to "فیصل",
        "yasir" to "یاسر",
        "nasir" to "ناصر",
        "qasim" to "قاسم",
        "hashim" to "ہاشم",
        "asim" to "عاصم",
        "wasim" to "وسیم",
        "waseem" to "وسیم",
        "nadeem" to "ندیم",
        "saleem" to "سلیم",
        "salim" to "سلیم",
        "kaleem" to "کلیم",
        "naeem" to "نعیم",
        "fahad" to "فہد",
        "danish" to "دانش",
        "babar" to "بابر",
        "akram" to "اکرم",
        "ashraf" to "اشرف",
        "anwar" to "انور",
        "akhtar" to "اختر",
        "asghar" to "اصغر",
        "akbar" to "اکبر",
        "azhar" to "اظہر",
        "mazhar" to "مظہر",
        "fakhar" to "فخر",
        "tahir" to "طاہر",
        "zahir" to "ظاہر",
        "shakir" to "شاکر",
        "sabir" to "صابر",
        "zakir" to "ذاکر",
        "mubeen" to "مبین",
        "mubin" to "مبین",
        "ameen" to "امین",
        "amin" to "امین",
        "yaseen" to "یاسین",
        "yasin" to "یاسین",
        "sameer" to "سمیر",
        "ameer" to "امیر",
        "amir" to "عامر",
        "aamir" to "عامر",
        "zaheer" to "ظہیر",
        "bashir" to "بشیر",
        "nazeer" to "نذیر",
        "nazir" to "نذیر",
        "shabbir" to "شبیر",
        "tanveer" to "تنویر",
        "munir" to "منیر",
        "muneer" to "منیر",
        "qadeer" to "قدیر",
        "furqan" to "فرقان",
        "luqman" to "لقمان",
        "rayyan" to "ریان",
        "ayaan" to "ایان",
        "ayan" to "ایان",
        "armaan" to "ارمان",
        "zeeshan" to "ذیشان",
        "zeshan" to "ذیشان",
        "shayan" to "شایان",
        "affan" to "عفان",
        "ashfaq" to "اشفاق",
        "mushtaq" to "مشتاق",
        "ishaq" to "اسحاق",
        "siddiq" to "صدیق",
        "rafiq" to "رفیق",
        "shafiq" to "شفیق",
        "taufiq" to "توفیق",
        "tawfiq" to "توفیق",
        "farooq" to "فاروق",
        "faruq" to "فاروق",
        "haroon" to "ہارون",
        "maqsood" to "مقصود",
        "mahmood" to "محمود",
        "mehmood" to "محمود",
        "masood" to "مسعود",
        "subhan" to "سبحان",
        "tayyab" to "طیب",
        "tayyib" to "طیب",
        "haris" to "حارث",
        "harris" to "حارث",
        "idrees" to "ادریس",
        "idris" to "ادریس",
        "ilyas" to "الیاس",
        "ayub" to "ایوب",
        "ayyub" to "ایوب",
        "shoaib" to "شعیب",
        "shuaib" to "شعیب",
        "suhaib" to "صہیب",
        "junaid" to "جنید",
        "jibran" to "جبران",
        "hasnain" to "حسنین",
        "saqlain" to "ثقلین",
        "sibtain" to "سبطین",
        "mustafa" to "مصطفیٰ",
        "murtaza" to "مرتضیٰ",
        "mujtaba" to "مجتبیٰ",
        "haider" to "حیدر",
        "hyder" to "حیدر",
        "abbas" to "عباس",
        "jafar" to "جعفر",
        "jaffar" to "جعفر",
        "sadiq" to "صادق",
        "baqir" to "باقر",
        "kazim" to "کاظم",
        "raza" to "رضا",
        "taqi" to "تقی",
        "naqi" to "نقی",
        "askari" to "عسکری",
        "mehdi" to "مہدی",
        "mahdi" to "مہدی",
        "waqas" to "وقاص",
        "waqar" to "وقار",
        "wiqar" to "وقار",
        "sarwar" to "سرور",
        "munawar" to "منور",
        "dawar" to "داور",
        "dilawar" to "دلاور",
        "sikandar" to "سکندر",
        "zafar" to "ظفر",
        "sadar" to "صدر",
        "badr" to "بدر",
        "badar" to "بدر",
        "qamar" to "قمر",
        "samar" to "سمر",
        "nazar" to "نظر",
        "khizar" to "خضر",
        "khizr" to "خضر",
        "zubayr" to "زبیر",
        "habib" to "حبیب",
        "labib" to "لبیب",
        "adib" to "ادیب",
        "adeeb" to "ادیب",
        "najam" to "نجم",
        "najeeb" to "نجیب",
        "haseeb" to "حسیب",
        "shakeel" to "شکیل",
        "jameel" to "جمیل",
        "jamil" to "جمیل",
        "kamil" to "کامل",
        "aqeel" to "عقیل",
        "nabeel" to "نبیل",
        "sohail" to "سہیل",
        "suhail" to "سہیل",
        "raheel" to "راحیل",
        "adeel" to "عدیل",
        "touseef" to "توصیف",
        "tausif" to "توصیف",
        "musharraf" to "مشرف",
        "sharif" to "شریف",
        "hanif" to "حنیف",
        "haneef" to "حنیف",
        "noor" to "نور",
        "nur" to "نور",
        "uddin" to "الدین",
        "din" to "دین",
        "islam" to "اسلام",
        "ullah" to "اللہ",
        "alam" to "عالم",
        "huda" to "ہدیٰ",
        "ahmad" to "احمد",
        "iqbal" to "اقبال",
        "rasool" to "رسول",
        "rasul" to "رسول",
        "bakhsh" to "بخش",
        "bux" to "بخش",
        "nawaz" to "نواز",
        "fraz" to "فراز",
        "faraz" to "فراز",
        "ejaz" to "اعجاز",
        "ijaz" to "اعجاز",
        "aijaz" to "اعجاز",
        "imam" to "امام",
        "inayat" to "عنایت",
        "hidayat" to "ہدایت",
        "riyasat" to "ریاست",
        "liyaqat" to "لیاقت",
        "shafaqat" to "شفاقت",
        "sadaqat" to "صداقت",
        "shaukat" to "شوکت",
        "rahat" to "راحت",
        "farhat" to "فرحت",
        "nusrat" to "نصرت",
        "azmat" to "عظمت",
        "hashmat" to "حشمت",
        "rahmat" to "رحمت",
        "rehmat" to "رحمت",
        "barkat" to "برکت",
        "niamat" to "نعمت",
        "karamat" to "کرامت",
        "salamat" to "سلامت",
        "azam" to "اعظم",
        "fazal" to "فضل",
        "faiz" to "فیض",
        "fiq" to "فائق",
        "faeq" to "فائق",
        "tariq" to "طارق",
        "saqib" to "ثاقب",
        "aqib" to "عاقب",
        "naqib" to "نقیب",
        "raghib" to "راغب",
        "ghalib" to "غالب",
        "talib" to "طالب",
        // Female / Common Madrasah Names
        "fatima" to "فاطمہ",
        "ayesha" to "عائشہ",
        "aisha" to "عائشہ",
        "zainab" to "زینب",
        "khadija" to "خدیجہ",
        "maryam" to "مریم",
        "hafsa" to "حفصہ",
        "asma" to "اسماء",
        "amna" to "آمنہ",
        "sara" to "سارہ",
        "hina" to "حنا",
        "sana" to "ثناء",
        "iqra" to "اقراء",
        "bushra" to "بشریٰ",
        "sumaira" to "سمیرا",
        "humaira" to "حمیرا",
        "rabia" to "رابعہ",
        "sidra" to "سدرہ",
        "nimra" to "نمرہ",
        "alisha" to "علیشہ",
        "arooj" to "عروج",
        "kiran" to "کرن",
        "sadia" to "سعدیہ",
        "nadia" to "نادیہ",
        "maria" to "ماریہ",
        // Surnames / Clans
        "shah" to "شاہ",
        "khan" to "خان",
        "bhatti" to "بھٹی",
        "rajput" to "راجپوت",
        "mughal" to "مغل",
        "sheikh" to "شیخ",
        "shaikh" to "شیخ",
        "siddiqui" to "صدیقی",
        "qureshi" to "قریشی",
        "farooqi" to "فاروقی",
        "hashmi" to "ہاشمی",
        "bukhari" to "بخاری",
        "gillani" to "گیلانی",
        "gilani" to "گیلانی",
        "razvi" to "رضوی",
        "rizvi" to "رضوی",
        "chishti" to "چشتی",
        "naqvi" to "نقوی",
        "zaidi" to "زیدی",
        "abbasi" to "عباسی",
        "afridi" to "آفریدی",
        "niazi" to "نیازی",
        "ansari" to "انصاری",
        "madni" to "مدنی",
        "qadri" to "قادری",
        "attari" to "عطاری",
        "azhari" to "ازہری",
        "nadvi" to "ندوی",
        "deobandi" to "دیوبندی",
        "arain" to "آرائیں",
        "gujjar" to "گجر",
        "jatt" to "جٹ",
        "awan" to "اعوان",
        "abbasi" to "عباسی",
        "gondal" to "گوندل",
        "warraich" to "وڑائچ",
        "butt" to "بٹ",
        "dar" to "ڈار",
        "mir" to "میر",
        "mirza" to "مرزا",
        "baig" to "بیگ",
        "baloch" to "بلوچ",
        "khokhar" to "کھوکھر",
        "rind" to "رند",
        "soomro" to "سومرو",
        "memon" to "میمن",
        "patel" to "پٹیل",
        "pathan" to "پٹھان",
    )

    fun containsArabicScript(text: String): Boolean =
        arabicScriptRegex.containsMatchIn(text)

    /**
     * Auto-converts an English student name into Urdu script ONLY if every word
     * is confidently found in our curated Islamic/Pakistani name dictionary.
     * Returns null if any word cannot be auto-converted so the app demands the
     * exact Urdu spelling from the admin.
     */
    fun autoConvertToUrdu(englishName: String): String? {
        val trimmed = englishName.trim()
        if (trimmed.isBlank()) return null
        if (containsArabicScript(trimmed)) return trimmed

        val rawTokens = trimmed.split(Regex("[\\s.-]+")).filter { it.isNotBlank() }
        if (rawTokens.isEmpty()) return null

        val converted = mutableListOf<String>()
        for (token in rawTokens) {
            val clean = token.lowercase(Locale.ROOT).replace(Regex("[^a-z]"), "")
            val urdu = nameTokenDictionary[clean] ?: return null
            converted.add(urdu)
        }
        return converted.joinToString(" ").replace("عبدال ", "عبدال")
    }

    /**
     * Returns a best-effort partial Urdu suggestion for pre-filling the admin prompt
     * input (leaving unknown tokens in English so admin clearly sees what to fix).
     */
    fun partialSuggestion(englishName: String): String {
        val trimmed = englishName.trim()
        if (trimmed.isBlank() || containsArabicScript(trimmed)) return trimmed
        val rawTokens = trimmed.split(Regex("\\s+")).filter { it.isNotBlank() }
        return rawTokens.joinToString(" ") { token ->
            val clean = token.lowercase(Locale.ROOT).replace(Regex("[^a-z]"), "")
            nameTokenDictionary[clean] ?: token
        }
    }

    /**
     * Resolves the best Urdu name for display in Urdu lists & PDFs.
     * Priority: saved urduName -> existing Arabic script name -> 100% confident auto-convert -> fallback name.
     */
    fun resolveUrduStudentName(urduName: String, englishName: String): String {
        val u = urduName.trim()
        if (u.isNotBlank()) return u
        val e = englishName.trim()
        if (e.isBlank()) return "—"
        if (containsArabicScript(e)) return e
        return autoConvertToUrdu(e) ?: e
    }

    fun resolveUrduStudentName(student: Student): String =
        resolveUrduStudentName(student.urduName, student.name)

    fun needsAdminUrduName(student: Student): Boolean =
        student.name.isNotBlank() &&
            student.urduName.isBlank() &&
            !containsArabicScript(student.name) &&
            autoConvertToUrdu(student.name) == null

    fun studentsMissingUrduName(students: List<Student>): List<Student> =
        students.filter { needsAdminUrduName(it) }
}

/**
 * Dialog demanding exact Urdu names from the admin for students whose English names
 * could not be automatically converted to Urdu script. Saves entered names permanently
 * to Firestore via [onSaveAndContinue] so future Urdu lists render in Urdu automatically.
 */
@Composable
fun MissingUrduNamesDialog(
    students: List<Student>,
    onDismiss: () -> Unit,
    onSaveAndContinue: (Map<String, String>) -> Unit,
) {
    val inputs = remember(students) {
        mutableStateMapOf<String, String>().apply {
            students.forEach { st ->
                val hint = UrduNameHelper.autoConvertToUrdu(st.name).orEmpty()
                put(st.id, hint)
            }
        }
    }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(shape = RoundedCornerShape(10.dp), color = PaleBlue) {
                    Icon(
                        imageVector = Icons.Rounded.Translate,
                        contentDescription = null,
                        tint = PrimaryBlue,
                        modifier = Modifier.padding(8.dp).size(22.dp)
                    )
                }
                Column {
                    Text(
                        text = "اردو نام درج کریں",
                        fontFamily = UrduNastaliqFamily,
                        style = MaterialTheme.typography.titleLarge,
                        color = DeepNavyBlue,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Urdu Names Required (${students.size})",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "ایپ ان طلباء کے نام خودکار طور پر اردو میں تبدیل نہیں کر سکی۔ براہِ کرم اردو لسٹ/پی ڈی ایف کے لیے درست اردو نام درج کریں (یہ مستقل محفوظ ہو جائیں گے):",
                    fontFamily = UrduNastaliqFamily,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                students.forEach { st ->
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                        border = BorderStroke(1.dp, BlueSemantic.divider),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "${st.name}  •  رول: ${st.rollNumber.ifBlank { "—" }}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = DeepNavyBlue
                            )
                            OutlinedTextField(
                                value = inputs[st.id].orEmpty(),
                                onValueChange = {
                                    inputs[st.id] = it
                                    validationError = null
                                },
                                label = { Text("اردو نام (Urdu Name) *") },
                                placeholder = { Text("مثال: محمد احمد") },
                                singleLine = true,
                                shape = RoundedCornerShape(10.dp),
                                textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = UrduNastaliqFamily),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("missing_urdu_name_input_${st.id}")
                            )
                        }
                    }
                }

                if (validationError != null) {
                    Text(
                        text = validationError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleaned = mutableMapOf<String, String>()
                    var missingAny = false
                    for (st in students) {
                        val value = inputs[st.id].orEmpty().trim()
                        if (value.isBlank() || !UrduNameHelper.containsArabicScript(value)) {
                            missingAny = true
                            break
                        }
                        cleaned[st.id] = value
                    }
                    if (missingAny) {
                        validationError = "براہِ کرم ہر طالب علم کا نام اردو حروف میں درج کریں۔"
                    } else {
                        onSaveAndContinue(cleaned)
                    }
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue, contentColor = PureWhite),
                modifier = Modifier.heightIn(min = 48.dp).testTag("save_urdu_names_continue_btn")
            ) {
                Text("محفوظ کریں اور جاری رکھیں", fontFamily = UrduNastaliqFamily, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("منسوخ کریں")
            }
        }
    )
}
