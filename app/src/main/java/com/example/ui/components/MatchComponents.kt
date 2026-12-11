package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.BuildConfig
import com.example.data.remote.SportScoreMatchDetail
import com.example.domain.Lang
import com.example.domain.Market
import com.example.domain.MarketViewHelper
import com.example.domain.MatchRow
import com.example.domain.MatchStats
import com.example.domain.Selection
import com.example.domain.TimeFormatter
import com.example.ui.LiveFeedStatus
import com.example.ui.theme.LocalWinPariColors
import java.util.Locale

val LocalMatchDetailLoader = staticCompositionLocalOf<(suspend (MatchRow) -> SportScoreMatchDetail?)?> { null }

@Composable
fun LiveFeedStatusBanner(
    status: LiveFeedStatus,
    liveCount: Int,
    upcomingCount: Int,
    lang: Lang,
    onSyncNow: () -> Unit,
    onOpenApiSetup: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val ext = LocalWinPariColors.current
    val sw = lang == Lang.SW
    val dotColor = when {
        status.isSyncing -> ext.gold
        status.usingRealApiData -> ext.success
        else -> ext.mutedText
    }
    val headline = when {
        status.isSyncing -> if (sw) "Inavuta mechi halisi..." else "Syncing live fixtures & odds..."
        status.usingRealApiData -> if (sw) "LIVE API FEED · $liveCount Live · $upcomingCount Zijazo" else "LIVE API FEED · $liveCount Live · $upcomingCount Upcoming"
        else -> if (sw) "Demo Mode · $liveCount Live · $upcomingCount Zijazo" else "Demo Mode · $liveCount Live · $upcomingCount Upcoming"
    }
    val providersLine = buildList {
        if (status.moviOddsCount > 0) add("MoviOdds (${status.moviOddsCount})")
        else if (status.moviOddsError != null) {
            add(if (sw) "MoviOdds: weka key" else "MoviOdds: key needed")
        }
        if (status.fanlineCount > 0) {
            add(if (status.fanlineUsedKey) "FanLine Pro (${status.fanlineCount})" else "FanLine (${status.fanlineCount})")
        } else if (status.fanlineError != null) {
            add("FanLine: err")
        }
        if (status.sportScoreUpdated > 0) add("SportScore (${status.sportScoreUpdated})")
    }.joinToString(" · ").ifBlank {
        "MoviOdds · FanLine · SportScore"
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (status.usingRealApiData) ext.success.copy(alpha = 0.45f) else ext.border),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                    Text(
                        text = headline,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = providersLine,
                    style = MaterialTheme.typography.labelSmall,
                    color = ext.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                if (onOpenApiSetup != null) {
                    Surface(
                        color = if (status.moviOddsError != null) ext.gold.copy(alpha = 0.16f) else MaterialTheme.colorScheme.secondary.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, if (status.moviOddsError != null) ext.gold.copy(alpha = 0.55f) else ext.border),
                        modifier = Modifier
                            .clickable(onClick = onOpenApiSetup)
                            .testTag("open_api_keys_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Key,
                                contentDescription = if (sw) "Weka API Keys" else "API Keys",
                                tint = if (status.moviOddsError != null) ext.gold else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "API",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (status.moviOddsError != null) ext.gold else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
                Surface(
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .clickable(enabled = !status.isSyncing) { onSyncNow() }
                        .testTag("sync_live_feeds_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (status.isSyncing) {
                            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = if (sw) "Sasisha mechi" else "Sync live feeds",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        Text(
                            text = if (sw) "Sasisha" else "Sync",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LiveApiKeysDialog(
    visible: Boolean,
    lang: Lang,
    savedMoviOddsKey: String,
    savedFanlineKey: String,
    status: LiveFeedStatus,
    onSaveAndSync: (moviKey: String, fanlineKey: String) -> Unit,
    onSyncNow: () -> Unit,
    onDismiss: () -> Unit
) {
    if (!visible) return
    val ext = LocalWinPariColors.current
    val sw = lang == Lang.SW
    var moviInput by remember(visible, savedMoviOddsKey) { mutableStateOf(savedMoviOddsKey) }
    var fanlineInput by remember(visible, savedFanlineKey) { mutableStateOf(savedFanlineKey) }
    var showMovi by remember { mutableStateOf(false) }
    var showFanline by remember { mutableStateOf(false) }

    val buildMoviReady = BuildConfig.MOVIODDS_API_KEY.isNotBlank() &&
        BuildConfig.MOVIODDS_API_KEY != "MOVIODDS_API_KEY_PLACEHOLDER"
    val buildFanlineReady = BuildConfig.FANLINEWIRE_API_KEY.isNotBlank() &&
        BuildConfig.FANLINEWIRE_API_KEY != "FANLINEWIRE_API_KEY_PLACEHOLDER"

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, ext.border),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Key, contentDescription = null, tint = ext.gold)
                        Text(
                            text = if (sw) "Live Sports API Feeds" else "Live Sports API Feeds",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close")
                    }
                }

                Text(
                    text = if (sw) {
                        "Weka API key ya MoviOdds (Soka) au FanLine Wire (US & Michezo Mbalimbali) kuvuta mechi na odds halisi moja kwa moja. SportScore inafanya kazi bila key."
                    } else {
                        "Enter your MoviOdds (Soccer) or FanLine Wire (Full Pro Board) API keys to stream live fixtures & odds. SportScore works automatically without a key."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.mutedText
                )

                Surface(
                    color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "MoviOdds: ${if (status.moviOddsCount > 0) "${status.moviOddsCount} fixtures" else status.moviOddsError ?: if (buildMoviReady) "Env configured" else "Waiting for key"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (status.moviOddsCount > 0) ext.success else ext.mutedText
                        )
                        Text(
                            text = "FanLine Wire: ${if (status.fanlineCount > 0) "${status.fanlineCount} fixtures (${if (status.fanlineUsedKey) "Full Board" else "Public Snapshot"})" else status.fanlineError ?: if (buildFanlineReady) "Env configured" else "Public feed ready"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (status.fanlineCount > 0) ext.success else ext.mutedText
                        )
                        Text(
                            text = "SportScore: ${if (status.sportScoreUpdated > 0) "${status.sportScoreUpdated} live scores enriched" else "Active (no key required)"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.success
                        )
                    }
                }

                OutlinedTextField(
                    value = moviInput,
                    onValueChange = { moviInput = it },
                    label = { Text("MOVIODDS_API_KEY") },
                    placeholder = { Text(if (buildMoviReady) "Using secret / .env key" else "Paste MoviOdds x-api-key") },
                    singleLine = true,
                    visualTransformation = if (showMovi) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                    trailingIcon = {
                        IconButton(onClick = { showMovi = !showMovi }) {
                            Icon(
                                imageVector = if (showMovi) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = "Toggle key visibility"
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("dialog_moviodds_key_input")
                )

                OutlinedTextField(
                    value = fanlineInput,
                    onValueChange = { fanlineInput = it },
                    label = { Text("FANLINEWIRE_API_KEY (Optional)") },
                    placeholder = { Text(if (buildFanlineReady) "Using secret / .env key" else "Optional full board key") },
                    singleLine = true,
                    visualTransformation = if (showFanline) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                    trailingIcon = {
                        IconButton(onClick = { showFanline = !showFanline }) {
                            Icon(
                                imageVector = if (showFanline) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = "Toggle key visibility"
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("dialog_fanline_key_input")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            onSyncNow()
                            onDismiss()
                        },
                        enabled = !status.isSyncing,
                        modifier = Modifier.weight(1f).testTag("dialog_sync_feeds_btn")
                    ) {
                        Text(if (sw) "Vuta Sasa" else "Sync Now")
                    }
                    Button(
                        onClick = {
                            onSaveAndSync(moviInput.trim(), fanlineInput.trim())
                            onDismiss()
                        },
                        enabled = !status.isSyncing,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ext.gold,
                            contentColor = ext.goldForeground
                        ),
                        modifier = Modifier.weight(1.25f).testTag("dialog_save_api_keys_btn")
                    ) {
                        Text(if (sw) "Hifadhi & Vuta" else "Save & Sync", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun MatchCard(
    match: MatchRow,
    selections: List<Selection>,
    onToggleOdd: (Selection) -> Unit,
    preferredMarket: String = "1X2",
    boosted: Boolean = false,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val ext = LocalWinPariColors.current
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = if (compact) RoundedCornerShape(0.dp) else RoundedCornerShape(8.dp),
        border = if (compact) null else BorderStroke(1.dp, ext.border),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!compact) {
                    Text(
                        text = "${match.league.sport.icon ?: "⚽"} ${match.league.country ?: "International"} / ${match.league.name}",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.mutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    )
                }
                if (match.status == "live") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(ext.live)
                        )
                        Text(
                            text = "LIVE ${match.minute?.let { "$it'" } ?: ""}".trim(),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = ext.live
                        )
                    }
                } else {
                    Text(
                        text = TimeFormatter.kickoff(match.kickoffAt),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = ext.mutedText
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = match.home.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = match.away.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (match.status == "live") {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = (match.homeScore ?: 0).toString(),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = ext.live
                        )
                        Text(
                            text = (match.awayScore ?: 0).toString(),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = ext.live
                        )
                    }
                }
            }

            if (match.status == "live" && match.stats != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(4.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Poss ${match.stats.homePossession}%-${match.stats.awayPossession}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.mutedText
                    )
                    Text(
                        text = "On Target ${match.stats.homeShotsOnTarget}-${match.stats.awayShotsOnTarget}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.mutedText
                    )
                    Text(
                        text = "Cor ${match.stats.homeCorners}-${match.stats.awayCorners}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.mutedText
                    )
                }
            }

            MatchMarketsBlock(
                match = match,
                selections = selections,
                onToggleOdd = onToggleOdd,
                preferred = preferredMarket,
                boosted = boosted
            )
        }
    }
}

@Composable
fun UpcomingMatchCard(
    match: MatchRow,
    selections: List<Selection>,
    onToggleOdd: (Selection) -> Unit,
    marketName: String,
    boosted: Boolean,
    favorite: Boolean,
    onToggleFavorite: () -> Unit
) {
    val ext = LocalWinPariColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = TimeFormatter.kickoff(match.kickoffAt),
                style = MaterialTheme.typography.bodySmall,
                color = ext.mutedText
            )
            IconButton(onClick = onToggleFavorite, modifier = Modifier.size(36.dp)) {
                Icon(
                    imageVector = if (favorite) Icons.Filled.Star else Icons.Outlined.StarOutline,
                    contentDescription = "Favorite league",
                    tint = if (favorite) ext.gold else ext.mutedText,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Text(
            text = match.home.name,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = match.away.name,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "${match.league.sport.name} / ${match.league.country ?: "International"} / ${match.league.name}",
            style = MaterialTheme.typography.bodySmall,
            color = ext.mutedText
        )
        MatchMarketsBlock(
            match = match,
            selections = selections,
            onToggleOdd = onToggleOdd,
            preferred = marketName,
            boosted = boosted
        )
    }
    HorizontalDivider(color = ext.border)
}

@Composable
fun MatchMarketsBlock(
    match: MatchRow,
    selections: List<Selection>,
    onToggleOdd: (Selection) -> Unit,
    preferred: String = "1X2",
    boosted: Boolean = false
) {
    val ext = LocalWinPariColors.current
    var dialogOpen by remember { mutableStateOf(false) }
    val allMarkets = remember(match.markets) { MarketViewHelper.suppliedMarkets(match.markets) }
    val preview = remember(match.markets, preferred, boosted) {
        MarketViewHelper.previewMarkets(match.markets, preferred, boosted)
    }

    Column(modifier = Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        preview.forEach { market ->
            MarketRowItem(
                match = match,
                market = market,
                selections = selections,
                onToggleOdd = onToggleOdd
            )
        }
        if (preview.isEmpty()) {
            Text(
                text = "Odds bado hazijatolewa.",
                style = MaterialTheme.typography.bodySmall,
                color = ext.mutedText
            )
        }
        if (allMarkets.isNotEmpty()) {
            HorizontalDivider(color = ext.border.copy(alpha = 0.6f))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { dialogOpen = true }
                    .padding(vertical = 4.dp)
                    .testTag("all_markets_button_${match.id}"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Masoko yote",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "(${allMarkets.size})",
                        style = MaterialTheme.typography.labelMedium,
                        color = ext.mutedText
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "View all markets",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }

    if (dialogOpen) {
        FullMarketsDialog(
            match = match,
            markets = allMarkets,
            selections = selections,
            onToggleOdd = onToggleOdd,
            onDismiss = { dialogOpen = false }
        )
    }
}

@Composable
private fun MarketRowItem(
    match: MatchRow,
    market: Market,
    selections: List<Selection>,
    onToggleOdd: (Selection) -> Unit
) {
    val ext = LocalWinPariColors.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row {
                Text(
                    text = market.name,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                if (market.name == "1X2") {
                    Text(
                        text = " | Full Time",
                        style = MaterialTheme.typography.labelMedium,
                        color = ext.mutedText
                    )
                }
            }
            if (market.status != "open") {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = "Soko limefungwa",
                    tint = ext.mutedText,
                    modifier = Modifier.size(14.dp)
                )
            }
        }

        val rows = market.odds.chunked(3)
        rows.forEach { chunk ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                chunk.forEach { odd ->
                    val picked = selections.any { it.oddId == odd.id }
                    val disabled = market.status != "open" ||
                        odd.result != "pending" ||
                        match.status !in listOf("upcoming", "live")
                    Surface(
                        color = if (picked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(4.dp),
                        border = BorderStroke(
                            1.dp,
                            if (picked) MaterialTheme.colorScheme.primary else Color.Transparent
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 42.dp)
                            .clickable(enabled = !disabled) {
                                onToggleOdd(
                                    Selection(
                                        oddId = odd.id,
                                        matchId = match.id,
                                        matchLabel = "${match.home.name} vs ${match.away.name}",
                                        marketName = market.name,
                                        label = odd.label,
                                        price = odd.price
                                    )
                                )
                            }
                            .testTag("odd_btn_${odd.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = odd.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (picked) MaterialTheme.colorScheme.onPrimary else ext.mutedText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f).padding(end = 4.dp)
                            )
                            if (disabled) {
                                Icon(
                                    imageVector = Icons.Filled.Lock,
                                    contentDescription = "Locked",
                                    tint = ext.mutedText,
                                    modifier = Modifier.size(14.dp)
                                )
                            } else {
                                Text(
                                    text = String.format(Locale.US, "%.2f", odd.price),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (picked) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FullMarketsDialog(
    match: MatchRow,
    markets: List<Market>,
    selections: List<Selection>,
    onToggleOdd: (Selection) -> Unit,
    onDismiss: () -> Unit
) {
    val ext = LocalWinPariColors.current
    var search by remember { mutableStateOf("") }
    var group by remember { mutableStateOf("Yote") }
    var dialogTab by remember { mutableIntStateOf(0) } // 0 = Markets, 1 = Stats & Timeline
    val groups = remember(markets) { listOf("Yote") + markets.map { MarketViewHelper.marketGroup(it.name) }.distinct() }
    val filtered = remember(markets, search, group) {
        val term = search.trim().lowercase(Locale.ROOT)
        markets.filter { m ->
            (group == "Yote" || MarketViewHelper.marketGroup(m.name) == group) &&
                (term.isEmpty() || "${m.name} ${m.odds.joinToString(" ") { it.label }}".lowercase(Locale.ROOT).contains(term))
        }
    }
    val matchSelections = selections.count { it.matchId == match.id }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.88f),
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, top = 14.dp, end = 8.dp, bottom = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${match.league.country ?: "International"} / ${match.league.name} · ${TimeFormatter.kickoff(match.kickoffAt)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.mutedText
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${match.home.name}\n${match.away.name}",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        if (match.status == "live") {
                            Text(
                                text = "LIVE ${match.minute?.let { "$it'" } ?: ""} · ${match.homeScore ?: 0} : ${match.awayScore ?: 0}",
                                style = MaterialTheme.typography.labelLarge,
                                color = ext.live,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close")
                    }
                }
                HorizontalDivider(color = ext.border)

                Row(modifier = Modifier.fillMaxWidth()) {
                    listOf(0 to "Markets (${markets.size})", 1 to "Stats & Timeline").forEach { (tabIdx, label) ->
                        val selected = dialogTab == tabIdx
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { dialogTab = tabIdx }
                                .testTag(if (tabIdx == 0) "match_dialog_tab_markets" else "match_dialog_tab_stats"),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) MaterialTheme.colorScheme.primary else ext.mutedText,
                                modifier = Modifier.padding(vertical = 10.dp)
                            )
                            HorizontalDivider(
                                thickness = 2.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else ext.border
                            )
                        }
                    }
                }

                if (dialogTab == 0) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = search,
                            onValueChange = { search = it },
                            placeholder = { Text("Tafuta soko") },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            groups.forEach { item ->
                                val selected = group == item
                                Surface(
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.clickable { group = item }
                                ) {
                                    Text(
                                        text = item,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                        style = MaterialTheme.typography.labelMedium,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                    }
                    HorizontalDivider(color = ext.border)

                    LazyColumn(
                        modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        item { Spacer(modifier = Modifier.height(4.dp)) }
                        items(filtered, key = { it.id }) { market ->
                            MarketRowItem(
                                match = match,
                                market = market,
                                selections = selections,
                                onToggleOdd = onToggleOdd
                            )
                        }
                        if (filtered.isEmpty()) {
                            item {
                                Text(
                                    text = "Hakuna soko kwa chaguo hili.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ext.mutedText,
                                    modifier = Modifier.padding(vertical = 24.dp)
                                )
                            }
                        }
                        item { Spacer(modifier = Modifier.height(8.dp)) }
                    }
                } else {
                    val loader = LocalMatchDetailLoader.current
                    var remoteDetail by remember(match.id) { mutableStateOf<SportScoreMatchDetail?>(null) }
                    var loadingRemote by remember(match.id) { mutableStateOf(match.stats == null && loader != null) }

                    LaunchedEffect(match.id, loader) {
                        if (match.stats == null && loader != null) {
                            loadingRemote = true
                            remoteDetail = runCatching { loader(match) }.getOrNull()
                            loadingRemote = false
                        }
                    }

                    MatchStatsTimelineContent(
                        homeName = match.home.name,
                        awayName = match.away.name,
                        stats = match.stats,
                        remoteDetail = remoteDetail,
                        loadingRemote = loadingRemote,
                        modifier = Modifier.weight(1f)
                    )
                }

                HorizontalDivider(color = ext.border)
                val thisMatchSelections = selections.filter { it.matchId == match.id }
                val builderCombinedOdds = thisMatchSelections.fold(1.0) { acc, s -> acc * s.price }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            tint = if (matchSelections >= 2) ext.gold else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        if (matchSelections >= 2) {
                            Surface(
                                color = ext.gold.copy(alpha = 0.22f),
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = "BET BUILDER ${matchSelections}x · @${String.format(Locale.US, "%.2f", builderCombinedOdds)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = ext.gold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        } else {
                            Text(
                                text = if (matchSelections == 1) "1 chaguo (Bet Builder iko tayari)" else "Machaguo: 0 · Bet Builder iko tayari",
                                style = MaterialTheme.typography.labelMedium,
                                color = ext.mutedText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Text("Tayari")
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun MatchStatsTimelineContent(
    homeName: String,
    awayName: String,
    stats: MatchStats?,
    remoteDetail: SportScoreMatchDetail? = null,
    loadingRemote: Boolean = false,
    modifier: Modifier = Modifier
) {
    val ext = LocalWinPariColors.current
    if (loadingRemote) {
        Box(
            modifier = modifier.fillMaxWidth().padding(32.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                CircularProgressIndicator(modifier = Modifier.size(28.dp))
                Text(
                    text = "Loading live SportScore Match Center...",
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.mutedText
                )
            }
        }
        return
    }

    LazyColumn(
        modifier = modifier.padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Spacer(modifier = Modifier.height(4.dp)) }

        if (remoteDetail != null) {
            if (remoteDetail.stats.isNotEmpty()) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("SportScore Live Stats", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            remoteDetail.stats.forEach { st ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(st.homeValue, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                                    Text(st.label, style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                                    Text(st.awayValue, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Match Timeline",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            if (remoteDetail.incidents.isEmpty()) {
                item {
                    Text(
                        text = "No timeline events recorded yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.mutedText
                    )
                }
            } else {
                items(remoteDetail.incidents) { inc ->
                    val iconText = when (inc.type) {
                        "goal" -> "⚽"
                        "yellow" -> "🟨"
                        "red" -> "🟥"
                        "sub" -> "🔄"
                        else -> "⏱️"
                    }
                    val teamLabel = when (inc.side) {
                        "home" -> homeName
                        "away" -> awayName
                        else -> ""
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(if (inc.minute.isNotBlank()) "${inc.minute}'" else "•", fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                                Text(iconText)
                                Column {
                                    Text(inc.player.ifBlank { teamLabel }, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                    if (teamLabel.isNotBlank()) {
                                        Text(teamLabel, style = MaterialTheme.typography.labelSmall, color = ext.mutedText)
                                    }
                                }
                            }
                            if (inc.detail.isNotBlank()) {
                                Text(inc.detail, style = MaterialTheme.typography.labelSmall, color = ext.mutedText)
                            }
                        }
                    }
                }
            }

            if (remoteDetail.homeLineup.isNotEmpty() || remoteDetail.awayLineup.isNotEmpty()) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Starting Lineups", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(homeName, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                    remoteDetail.homeLineup.take(11).forEach { p ->
                                        Text(p, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(awayName, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = ext.gold)
                                    remoteDetail.awayLineup.take(11).forEach { p ->
                                        Text(p, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else if (stats != null) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${stats.homePossession}%", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            Text("Possession", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                            Text("${stats.awayPossession}%", fontWeight = FontWeight.Bold)
                        }
                        LinearProgressIndicator(
                            progress = { (stats.homePossession / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
                        )
                        StatComparisonRow("Shots", stats.homeShots, stats.awayShots)
                        StatComparisonRow("Shots on Target", stats.homeShotsOnTarget, stats.awayShotsOnTarget)
                        StatComparisonRow("Corners", stats.homeCorners, stats.awayCorners)
                        StatComparisonRow("Yellow Cards", stats.homeYellowCards, stats.awayYellowCards)
                    }
                }
            }
            item {
                Text(
                    text = "Match Timeline",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            if (stats.events.isEmpty()) {
                item {
                    Text(
                        text = "No major events yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.mutedText
                    )
                }
            } else {
                items(stats.events) { ev ->
                    val iconText = when (ev.type) {
                        "goal" -> "⚽"
                        "yellow_card" -> "🟨"
                        else -> "🚩"
                    }
                    val teamLabel = if (ev.teamSide == "home") homeName else awayName
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("${ev.minute}'", fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                                Text(iconText)
                                Column {
                                    Text(ev.player.ifBlank { teamLabel }, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                    Text(teamLabel, style = MaterialTheme.typography.labelSmall, color = ext.mutedText)
                                }
                            }
                            if (ev.detail.isNotBlank()) {
                                Text(ev.detail, style = MaterialTheme.typography.labelSmall, color = ext.mutedText)
                            }
                        }
                    }
                }
            }
        } else {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "$homeName vs $awayName",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Live match statistics, lineups, and timeline incidents appear automatically when SportScore telemetry begins for this fixture.",
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.mutedText
                        )
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}

@Composable
private fun StatComparisonRow(label: String, home: Int, away: Int) {
    val ext = LocalWinPariColors.current
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(home.toString(), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
        Text(label, style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
        Text(away.toString(), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
fun LeagueGroupedMatchList(
    rows: List<MatchRow>,
    selections: List<Selection>,
    onToggleOdd: (Selection) -> Unit,
    preferredMarket: String = "1X2",
    favoriteLeagues: Set<String> = emptySet(),
    onToggleFavorite: ((String) -> Unit)? = null
) {
    val ext = LocalWinPariColors.current
    val grouped = remember(rows, favoriteLeagues) {
        rows.groupBy { it.league.id }
            .values
            .sortedWith(
                compareByDescending<List<MatchRow>> { favoriteLeagues.contains(it.first().league.id) }
                    .thenBy { it.first().league.country ?: "" }
                    .thenBy { it.first().league.name }
            )
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        grouped.forEach { leagueMatches ->
            val league = leagueMatches.first().league
            val isFav = favoriteLeagues.contains(league.id)
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(1.dp, ext.border)
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${league.sport.icon ?: "⚽"} ${league.country ?: "International"} · ${league.name}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (onToggleFavorite != null) {
                            IconButton(
                                onClick = { onToggleFavorite(league.id) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = if (isFav) Icons.Filled.Star else Icons.Outlined.StarOutline,
                                    contentDescription = "Favorite league",
                                    tint = if (isFav) ext.gold else ext.mutedText,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                    leagueMatches.forEachIndexed { idx, match ->
                        if (idx > 0) HorizontalDivider(color = ext.border)
                        MatchCard(
                            match = match,
                            selections = selections,
                            onToggleOdd = onToggleOdd,
                            preferredMarket = preferredMarket,
                            compact = true
                        )
                    }
                }
            }
        }
    }
}
