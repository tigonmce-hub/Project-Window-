package dev.projectwindow

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                ProjectWindowDesktop()
            }
        }
    }
}

@Composable
private fun ProjectWindowDesktop() {
    var startOpen by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF07152F),
                        Color(0xFF123B70),
                        Color(0xFF07152F)
                    )
                )
            )
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .size(300.dp)
                .clip(CircleShape)
                .background(Color(0x553B9CFF))
                .blur(90.dp)
        )

        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            DesktopShortcut("This PC", "▣")
            DesktopShortcut("Recycle Bin", "▤")
        }

        AnimatedVisibility(
            visible = startOpen,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 76.dp),
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            StartPanel(
                onDismiss = { startOpen = false },
                modifier = Modifier.width(360.dp)
            )
        }

        Taskbar(
            onStartClick = { startOpen = !startOpen },
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

@Composable
private fun DesktopShortcut(label: String, symbol: String) {
    Column(
        modifier = Modifier
            .width(76.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable { }
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = symbol, color = Color.White, fontSize = 30.sp)
        Spacer(Modifier.height(5.dp))
        Text(
            text = label,
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun Taskbar(
    onStartClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .height(54.dp)
            .clip(RoundedCornerShape(17.dp))
            .background(Color(0xDDE9F1FA))
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Text(
            text = "⊞",
            modifier = Modifier
                .clip(RoundedCornerShape(9.dp))
                .clickable(onClick = onStartClick)
                .padding(horizontal = 10.dp, vertical = 5.dp),
            color = Color(0xFF1769C2),
            fontSize = 27.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.width(10.dp))
        Surface(
            modifier = Modifier.weight(1f).height(36.dp),
            shape = RoundedCornerShape(18.dp),
            color = Color(0xFFF8FAFD)
        ) {
            Box(contentAlignment = Alignment.CenterStart) {
                Text(
                    "⌕  Search",
                    modifier = Modifier.padding(start = 14.dp),
                    color = Color(0xFF465568),
                    fontSize = 13.sp
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Text("◧", color = Color(0xFF24364A), fontSize = 20.sp)
        Spacer(Modifier.width(12.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text("21:55", color = Color(0xFF1D2A3A), fontSize = 12.sp)
            Text("28/12/2026", color = Color(0xFF405064), fontSize = 10.sp)
        }
    }
}

@Composable
private fun StartPanel(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        color = Color(0xF2F1F5FA),
        shadowElevation = 24.dp
    ) {
        Column(Modifier.padding(22.dp)) {
            Text(
                "Pinned",
                color = Color(0xFF182536),
                fontSize = 19.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                StartTile("File Explorer", "▤")
                StartTile("Settings", "⚙")
                StartTile("Photos", "▧")
            }
            Spacer(Modifier.height(22.dp))
            Text(
                "Recommended",
                color = Color(0xFF182536),
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(12.dp))
            Text(
                "Your Android apps will appear here as they are discovered.",
                color = Color(0xFF536174),
                fontSize = 12.sp
            )
            Spacer(Modifier.height(18.dp))
            Text(
                "Close",
                modifier = Modifier
                    .align(Alignment.End)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onDismiss)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                color = Color(0xFF1769C2),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun StartTile(label: String, symbol: String) {
    Column(
        modifier = Modifier
            .width(92.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable { }
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(symbol, color = Color(0xFF1769C2), fontSize = 26.sp)
        Spacer(Modifier.height(6.dp))
        Text(label, color = Color(0xFF263548), fontSize = 10.sp)
    }
}
