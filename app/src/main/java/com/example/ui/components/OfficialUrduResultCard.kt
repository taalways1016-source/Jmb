package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.SubjectMark
import com.example.ui.theme.UrduNastaliqFamily
import java.util.Locale

private val CardDeepEmerald = Color(0xFF074A22)
private val CardDarkEmerald = Color(0xFF033015)
private val CardRichGold = Color(0xFFD4AF37)
private val CardBorderGold = Color(0xFFC4972B)
private val CardCreamLight = Color(0xFFFDF8E1)
private val CardCreamAlt = Color(0xFFF6ECC5)
private val CardInk = Color(0xFF141812)
private val CardGoldText = Color(0xFFF7DC72)
private val CardFailRed = Color(0xFFB3261E)
private val CardFailCream = Color(0xFFFDECEB)

data class UrduResultCardData(
    val instituteName: String = "جامعہ محمدیہ بدریہ",
    val examName: String,
    val sessionName: String = "",
    val academicYear: String,
    val studentName: String,
    val fatherName: String,
    val rollNumber: String,
    val className: String,
    val district: String = "",
    val subjectMarks: List<SubjectMark>,
    val totalMarks: Double,
    val obtainedMarks: Double,
    val percentage: Double,
    val grade: String,
    val urduDivision: String = "",
    val passFailStatus: String,
)

@Composable
fun OfficialUrduResultCard(
    data: UrduResultCardData,
    modifier: Modifier = Modifier,
) {
    val isPass = data.passFailStatus.equals("Pass", ignoreCase = true)
    val isIncomplete = data.passFailStatus.equals("Incomplete", ignoreCase = true)
    val statusUrdu = when {
        isIncomplete -> "نامکمل"
        isPass -> "پاس"
        else -> "فیل"
    }
    val divisionUrdu = data.urduDivision.ifBlank {
        when {
            isIncomplete -> "نامکمل"
            !isPass -> "فیل"
            data.percentage >= 85.0 -> "ممتاز"
            data.percentage >= 70.0 -> "اول"
            data.percentage >= 55.0 -> "دوم"
            else -> "سوم"
        }
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("official_urdu_result_card"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = CardCreamLight),
        border = BorderStroke(2.5.dp, CardRichGold),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(CardCreamLight, Color(0xFFFAF1CE), CardCreamLight)
                    )
                )
                .border(1.5.dp, CardDeepEmerald, RoundedCornerShape(14.dp))
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Exact Official Top Header Artwork (Logo, Masjid-e-Nabawi, Title Cartouche, نتیجہ کارڈ)
                Image(
                    painter = painterResource(id = R.drawable.result_card_header_bg),
                    contentDescription = "جامعہ محمدیہ بدریہ نتیجہ کارڈ",
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1199f / 308f),
                    contentScale = ContentScale.FillWidth
                )

                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Student Information Panel
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            color = CardCreamLight,
                            border = BorderStroke(1.5.dp, CardBorderGold),
                            shadowElevation = 1.dp
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min)
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Right Column (RTL start)
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    UrduInfoField(label = "نام:", value = data.studentName)
                                    UrduInfoField(label = "امتحان:", value = data.sessionName.ifBlank { data.examName })
                                    UrduInfoField(
                                        label = "ضلع:",
                                        value = data.district.ifBlank { data.academicYear }
                                    )
                                }

                                VerticalDivider(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .padding(horizontal = 8.dp, vertical = 2.dp),
                                    thickness = 1.5.dp,
                                    color = CardInk.copy(alpha = 0.75f)
                                )

                                // Left Column (RTL end)
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    UrduInfoField(label = "والد کا نام:", value = data.fatherName)
                                    UrduInfoField(label = "رول نمبر:", value = data.rollNumber, forceLtr = true)
                                    UrduInfoField(label = "جماعت:", value = data.className)
                                }
                            }
                        }

                        // Subject-wise Marks Table
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .border(1.5.dp, CardBorderGold, RoundedCornerShape(10.dp))
                        ) {
                            // Table Header
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        Brush.verticalGradient(listOf(CardDeepEmerald, CardDarkEmerald))
                                    )
                                    .padding(vertical = 7.dp, horizontal = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TableHeaderCell("مضمون", Modifier.weight(1.7f))
                                TableHeaderCell("کل نمبر", Modifier.weight(0.95f))
                                TableHeaderCell("حاصل کردہ نمبر", Modifier.weight(1.25f))
                                TableHeaderCell("فیصد", Modifier.weight(1.0f))
                            }

                            data.subjectMarks.forEachIndexed { idx, sub ->
                                val bg = if (idx % 2 == 0) CardCreamLight else CardCreamAlt
                                val pct = if (sub.totalMarks > 0.0) (sub.obtainedMarks / sub.totalMarks) * 100.0 else 0.0
                                val isSubPassed = sub.isEntered && sub.obtainedMarks >= sub.passingMarks

                                HorizontalDivider(color = CardBorderGold.copy(alpha = 0.85f), thickness = 1.dp)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(IntrinsicSize.Min)
                                        .background(bg)
                                        .padding(horizontal = 6.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = sub.urduName.ifBlank { sub.subjectName },
                                        fontFamily = UrduNastaliqFamily,
                                        fontSize = 13.sp,
                                        lineHeight = 20.sp,
                                        color = CardInk,
                                        fontWeight = FontWeight.SemiBold,
                                        textAlign = TextAlign.Center,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1.7f)
                                    )
                                    CellVerticalSep()
                                    Text(
                                        text = formatCardNumber(sub.totalMarks),
                                        fontSize = 13.sp,
                                        color = CardInk,
                                        fontWeight = FontWeight.Medium,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.weight(0.95f)
                                    )
                                    CellVerticalSep()
                                    Text(
                                        text = if (sub.isEntered) formatCardNumber(sub.obtainedMarks) else "—",
                                        fontSize = 13.sp,
                                        color = if (!sub.isEntered || isSubPassed) CardInk else CardFailRed,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.weight(1.25f)
                                    )
                                    CellVerticalSep()
                                    Text(
                                        text = if (sub.isEntered) String.format(Locale.US, "%.2f%%", pct) else "—",
                                        fontSize = 12.5.sp,
                                        color = CardInk,
                                        fontWeight = FontWeight.Medium,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.weight(1.0f)
                                    )
                                }
                            }
                        }

                        // Totals Bar (Emerald with Gold Trim)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .border(1.5.dp, CardRichGold, RoundedCornerShape(10.dp))
                                .background(
                                    Brush.verticalGradient(listOf(CardDeepEmerald, CardDarkEmerald))
                                )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min)
                                    .padding(vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TableHeaderCell("کل نمبر", Modifier.weight(1f))
                                GoldVerticalSep()
                                TableHeaderCell("حاصل کردہ نمبر", Modifier.weight(1f))
                                GoldVerticalSep()
                                TableHeaderCell("فیصد", Modifier.weight(1f))
                            }
                            HorizontalDivider(color = CardRichGold.copy(alpha = 0.7f), thickness = 1.dp)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min)
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = formatCardNumber(data.totalMarks),
                                    color = Color.White,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f)
                                )
                                GoldVerticalSep()
                                Text(
                                    text = formatCardNumber(data.obtainedMarks),
                                    color = Color.White,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f)
                                )
                                GoldVerticalSep()
                                Text(
                                    text = String.format(Locale.US, "%.2f%%", data.percentage),
                                    color = Color.White,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        // Pass/Fail Status & Urdu Division Cartouches
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // نتیجہ : پاس (Cream/Gold cartouche on Right in RTL)
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(24.dp),
                                color = if (isPass) CardCreamAlt else CardFailCream,
                                border = BorderStroke(1.8.dp, CardRichGold),
                                shadowElevation = 1.dp
                            ) {
                                Text(
                                    text = "نتیجہ : $statusUrdu",
                                    fontFamily = UrduNastaliqFamily,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isPass) CardInk else CardFailRed,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 6.dp, horizontal = 8.dp)
                                )
                            }

                            // درجہ : اول (Emerald/Gold cartouche on Left in RTL)
                            Surface(
                                modifier = Modifier.weight(1.1f),
                                shape = RoundedCornerShape(24.dp),
                                color = if (isPass) CardDeepEmerald else CardFailRed,
                                border = BorderStroke(2.dp, CardRichGold),
                                shadowElevation = 2.dp
                            ) {
                                Text(
                                    text = "درجہ : $divisionUrdu",
                                    fontFamily = UrduNastaliqFamily,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = CardGoldText,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 6.dp, horizontal = 8.dp)
                                )
                            }
                        }

                        // Congratulatory Urdu Dua
                        Text(
                            text = if (isPass) {
                                "اللہ تعالیٰ آپ کی مزید کامیابیوں میں اضافہ فرمائے ۔ آمین"
                            } else if (isIncomplete) {
                                "نوٹ: بعض مضامین کے نمبر ابھی درج نہیں کیے گئے ۔"
                            } else {
                                "اللہ تعالیٰ آئندہ امتحانات میں محنت اور کامیابی عطا فرمائے ۔ آمین"
                            },
                            fontFamily = UrduNastaliqFamily,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = CardInk,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 2.dp)
                        )
                    }
                }

                // Bottom Footer with Exact Signature Image Positioned Above Principal Section
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.BottomEnd
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.result_card_footer_bg),
                        contentDescription = "امتحانی مہر و دستخط",
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1199f / 162f),
                        contentScale = ContentScale.FillWidth
                    )
                    // Exact user-provided personal signature placed cleanly above Principal line (bottom-right)
                    Image(
                        painter = painterResource(id = R.drawable.img_principal_signature),
                        contentDescription = "پرنسپل دستخط",
                        modifier = Modifier
                            .padding(end = 18.dp, bottom = 36.dp)
                            .width(86.dp)
                            .aspectRatio(235f / 153f),
                        contentScale = ContentScale.Fit
                    )
                }
            }
        }
    }
}

@Composable
private fun UrduInfoField(
    label: String,
    value: String,
    forceLtr: Boolean = false,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontFamily = UrduNastaliqFamily,
            fontSize = 13.sp,
            color = CardInk,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.width(6.dp))
        CompositionLocalProvider(
            LocalLayoutDirection provides if (forceLtr) LayoutDirection.Ltr else LayoutDirection.Rtl
        ) {
            Text(
                text = value,
                fontFamily = UrduNastaliqFamily,
                fontSize = 13.sp,
                color = CardInk,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.End
            )
        }
    }
}

@Composable
private fun TableHeaderCell(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        fontFamily = UrduNastaliqFamily,
        fontSize = 12.5.sp,
        fontWeight = FontWeight.Bold,
        color = Color.White,
        textAlign = TextAlign.Center,
        maxLines = 1,
        modifier = modifier
    )
}

@Composable
private fun CellVerticalSep() {
    VerticalDivider(
        modifier = Modifier
            .fillMaxHeight()
            .padding(vertical = 2.dp),
        thickness = 0.8.dp,
        color = CardBorderGold.copy(alpha = 0.75f)
    )
}

@Composable
private fun GoldVerticalSep() {
    VerticalDivider(
        modifier = Modifier
            .fillMaxHeight()
            .padding(vertical = 2.dp),
        thickness = 1.dp,
        color = CardRichGold.copy(alpha = 0.75f)
    )
}

private fun formatCardNumber(value: Double): String =
    if (value % 1.0 == 0.0) value.toLong().toString()
    else String.format(Locale.US, "%.2f", value)
