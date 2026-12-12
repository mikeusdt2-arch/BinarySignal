package com.example.binarysignal

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import java.util.Locale

private val CallGreen = Color(0xFF16A34A)
private val PutRed = Color(0xFFDC2626)
private val NeutralGray = Color(0xFF6B7280)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    SignalScreen()
                }
            }
        }
    }
}

private val symbols = listOf("BTCUSDT", "ETHUSDT", "BNBUSDT", "SOLUSDT", "XRPUSDT")
private val intervals = listOf("1m", "5m", "15m", "1h")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SignalScreen(vm: MainViewModel = viewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Binary Signal", fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Text(
            "ข้อมูลราคาจริงจาก Binance · อัปเดตอัตโนมัติทุก 30 วินาที",
            fontSize = 12.sp,
            color = Color.Gray,
        )

        Text("คู่เหรียญ", fontSize = 13.sp, color = Color.Gray)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            symbols.take(3).forEach { s ->
                FilterChip(
                    selected = state.symbol == s,
                    onClick = { vm.select(symbol = s) },
                    label = { Text(s.removeSuffix("USDT")) },
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            symbols.drop(3).forEach { s ->
                FilterChip(
                    selected = state.symbol == s,
                    onClick = { vm.select(symbol = s) },
                    label = { Text(s.removeSuffix("USDT")) },
                )
            }
        }

        Text("กรอบเวลา (อายุสัญญา = 1 แท่ง)", fontSize = 13.sp, color = Color.Gray)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            intervals.forEach { i ->
                FilterChip(
                    selected = state.interval == i,
                    onClick = { vm.select(interval = i) },
                    label = { Text(i) },
                )
            }
        }

        state.price?.let {
            Text(
                "${state.symbol}  ${String.format(Locale.US, "%,.4f", it)}",
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }

        state.error?.let {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF3B1212))) {
                Text(it, modifier = Modifier.padding(12.dp), color = Color(0xFFFCA5A5))
            }
        }

        val signal = state.signal
        if (signal != null) {
            val color = when (signal.direction) {
                Direction.CALL -> CallGreen
                Direction.PUT -> PutRed
                Direction.NEUTRAL -> NeutralGray
            }
            val label = when (signal.direction) {
                Direction.CALL -> "CALL ▲ (ขึ้น)"
                Direction.PUT -> "PUT ▼ (ลง)"
                Direction.NEUTRAL -> "รอดูก่อน"
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(color, RoundedCornerShape(16.dp))
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(label, fontSize = 32.sp, fontWeight = FontWeight.Bold, color = Color.White)
                Text(
                    "ตัวชี้วัดเห็นตรงกัน ${signal.agreement}%",
                    fontSize = 13.sp,
                    color = Color.White.copy(alpha = 0.9f),
                )
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("เหตุผลของสัญญาณ", fontWeight = FontWeight.SemiBold)
                    signal.reasons.forEach { Text("• $it", fontSize = 14.sp) }
                }
            }
        }

        state.backtest?.let { bt ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("ย้อนทดสอบกับข้อมูลจริงล่าสุด", fontWeight = FontWeight.SemiBold)
                    if (bt.trades == 0) {
                        Text("ยังไม่มีสัญญาณให้ทดสอบ", fontSize = 14.sp)
                    } else {
                        Text(
                            "ชนะ ${bt.wins} จาก ${bt.trades} ครั้ง " +
                                "(${String.format(Locale.US, "%.1f", bt.winRate)}%)",
                            fontSize = 16.sp,
                        )
                        Text(
                            "ไม่รวมค่าธรรมเนียม/payout ของโบรกเกอร์ และผลในอดีตไม่การันตีอนาคต",
                            fontSize = 12.sp,
                            color = Color.Gray,
                        )
                    }
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(onClick = { vm.refresh() }, enabled = !state.loading) {
                Text(if (state.loading) "กำลังโหลด..." else "รีเฟรช")
            }
            state.updatedAt?.let { Text("อัปเดตล่าสุด $it", fontSize = 12.sp, color = Color.Gray) }
        }

        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF2A2312))) {
            Text(
                "คำเตือน: แอพนี้เป็นเครื่องมือวิเคราะห์ทางเทคนิคเพื่อการศึกษาเท่านั้น ไม่ใช่คำแนะนำการลงทุน " +
                    "สัญญาณไม่ได้บอกความน่าจะเป็นที่จะชนะ การเทรดไบนารี่ออปชันมีความเสี่ยงสูงและเสียเงินทั้งหมดได้ " +
                    "ราคาในแอพเป็นราคาคริปโตจาก Binance อาจไม่ตรงกับราคาที่โบรกเกอร์ใช้ตัดสินผล",
                modifier = Modifier.padding(12.dp),
                fontSize = 12.sp,
                color = Color(0xFFFCD34D),
            )
        }
    }
}
