package kz.anivibe

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import kotlin.random.Random

private val palette = listOf(0xFFFF998D,0xFFFFD582,0xFF91EACB,0xFF8ED9FF,
    0xFFC2AAFF,0xFFFFAED6).map { Color(it) }

@Composable
internal fun NightCover(winter: Boolean, modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val random = Random(27)
        drawRect(Brush.verticalGradient(listOf(Color(0xFF171439),Color(0xFF594996),
            if (winter) Color(0xFF87E4EC) else Color(0xFFFFAD98))))
        val moon = Offset(w*.73f,h*.32f)
        drawCircle(Brush.radialGradient(listOf(Color(0x99FFF1C5),Color.Transparent),
            moon,h*.39f),h*.39f,moon)
        drawCircle(Color(0xFFFFF1CA),h*.135f,moon)
        repeat(3) { layer ->
            val ridge = Path().apply {
                moveTo(0f,h)
                for (i in 0..12) lineTo(w*i/12,h*(.37f+layer*.16f+random.nextFloat()*.24f))
                lineTo(w,h)
                close()
            }
            drawPath(ridge,listOf(Color(0xFF655C99),Color(0xFF393B70),Color(0xFF23254D))[layer])
        }
        fun pine(x: Float, base: Float, height: Float, lit: Boolean) {
            for (i in 0..3) {
                val y = base-height+i*.19f*height
                val r = height*(.115f+i*.035f)
                drawPath(Path().apply {
                    moveTo(x,y)
                    lineTo(x-r,y+height*.43f)
                    lineTo(x+r,y+height*.43f)
                    close()
                }, if (lit) Color(0xFF10525B) else Color(0xFF171935))
                if (lit) for (j in -1..1) {
                    val p = Offset(x+j*r*.58f,y+height*(.32f-j*.035f))
                    val c = palette[i+j+1]
                    drawCircle(c.copy(alpha=.25f),3.6.dp.toPx(),p)
                    drawCircle(c,1.8.dp.toPx(),p)
                }
            }
            if (lit) drawCircle(Color(0xFFFFDB80),3.dp.toPx(),Offset(x,base-height))
        }
        repeat(28) { pine(w*random.nextFloat(),h,h*(.13f+random.nextFloat()*.31f),false) }
        pine(w*.08f,h,h*.83f,false)
        pine(w*.92f,h,h*.71f,false)
        if (winter) pine(w*.21f,h,h*.67f,true)
        repeat(if (winter) 86 else 30) {
            val p = Offset(w*random.nextFloat(),h*random.nextFloat())
            if (winter || p.y < h*.39f)
                drawCircle(Color.White.copy(alpha=.4f+random.nextFloat()*.6f),
                    (.45f+random.nextFloat()).dp.toPx(),p)
        }
    }
}

internal fun Saved.genreNamesForProfile() = item.genres.split(',')
    .map { it.trim() }.filter { it.isNotEmpty() }.distinct()

@Composable
internal fun Breakdown(heading: String, data: List<Pair<String,Int>>, select: (String)->Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
        .background(MaterialTheme.colorScheme.surfaceVariant).padding(14.dp)) {
        Text(heading, fontWeight = FontWeight.Bold)
        if (data.isEmpty()) {
            Text("Жанры көрсетілген шығарманы жинаққа қосыңыз.",
                Modifier.padding(top=8.dp), style=MaterialTheme.typography.bodySmall)
        } else {
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(vertical=8.dp),
                horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                data.forEachIndexed { i, (label,count) ->
                    Column(Modifier.clip(RoundedCornerShape(10.dp)).clickable { select(label) }
                        .heightIn(min=48.dp), horizontalAlignment=Alignment.CenterHorizontally) {
                        Text(label,Modifier.background(palette[i%palette.size],RoundedCornerShape(9.dp))
                            .padding(horizontal=12.dp,vertical=6.dp),color=Color(0xFF171426),
                            style=MaterialTheme.typography.labelLarge)
                        Text(count.toString(),Modifier.padding(top=4.dp),fontWeight=FontWeight.Bold)
                    }
                }
            }
            Row(Modifier.fillMaxWidth().height(6.dp).background(Color.White.copy(alpha=.08f),
                RoundedCornerShape(50)),horizontalArrangement=Arrangement.spacedBy(2.dp)) {
                data.forEachIndexed { i, entry ->
                    if (entry.second>0) Spacer(Modifier.weight(entry.second.toFloat()).fillMaxHeight()
                        .background(palette[i%palette.size],RoundedCornerShape(50)))
                }
            }
        }
    }
}

@Composable
internal fun ProfileLink(icon: ImageVector, label: String, count: Int, click: ()->Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
        .background(MaterialTheme.colorScheme.surfaceVariant).clickable(onClick=click)
        .padding(16.dp),verticalAlignment=Alignment.CenterVertically) {
        Icon(icon,null,tint=MaterialTheme.colorScheme.primary)
        Text(label,Modifier.weight(1f).padding(horizontal=12.dp))
        Text(count.toString(),color=MaterialTheme.colorScheme.primary)
        Icon(Icons.Default.KeyboardArrowRight,null)
    }
}
