package com.d3nver.rage.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.d3nver.rage.R
import com.d3nver.rage.domain.Badges
import com.d3nver.rage.ui.MainViewModel
import com.d3nver.rage.ui.components.BadgeMedal
import com.d3nver.rage.ui.components.BadgeTile
import com.d3nver.rage.ui.components.BrushHeader
import com.d3nver.rage.ui.components.RageDialog
import com.d3nver.rage.ui.components.grouped
import com.d3nver.rage.ui.components.staggerIn
import com.d3nver.rage.ui.theme.RageColors
import com.d3nver.rage.ui.theme.RageType

@Composable
fun BadgesScreen(vm: MainViewModel, onLock: () -> Unit, onBack: () -> Unit) {
    val loaded by vm.badges.collectAsStateWithLifecycle()
    val badges = loaded.orEmpty()
    var open by remember { mutableStateOf<Badges.Badge?>(null) }
    val earned = badges.count { it.earned }
    // earned first, then the ones you're closest to
    val sorted = remember(badges) { badges.sortedWith(compareByDescending<Badges.Badge> { it.earned }.thenByDescending { it.fraction }) }

    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            BrushHeader("BADGES", "$earned OF ${badges.size} EARNED", onLock, seed = 53, leading = {
                IconButton(onClick = onBack) {
                    Icon(painterResource(R.drawable.ic_chevron_left), "Back", tint = RageColors.Bone)
                }
            })
        }
        itemsIndexed(sorted, key = { _, b -> b.id }) { i, b ->
            BadgeTile(b, Modifier.staggerIn(i / 3).animateItem()) { open = b }
        }
    }

    open?.let { b ->
        RageDialog(
            title = b.title,
            onDismiss = { open = null },
            confirmText = "OK",
            confirmEnabled = true,
            onConfirm = { open = null },
        ) {
            BadgeMedal(b, 96.dp, Modifier.align(Alignment.CenterHorizontally))
            Text(b.description, style = RageType.BodyM, color = RageColors.Bone, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            Text(
                if (b.earned) "Earned." else "Progress: ${b.progress.coerceAtMost(b.goal).grouped()} of ${b.goal.grouped()}",
                style = RageType.BodyS,
                color = if (b.earned) RageColors.Gold else RageColors.Ash,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
