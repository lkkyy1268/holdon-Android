package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.util.RecapRankEntry
import com.example.data.util.YearlyRecapStats
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun YearlyRecapScreen(
    stats: YearlyRecapStats,
    onAddFirstItem: () -> Unit,
    onClose: () -> Unit,
) {
    BackHandler(onBack = onClose)

    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        cs.primaryContainer.copy(alpha = 0.55f),
                        cs.background,
                        cs.secondaryContainer.copy(alpha = 0.35f),
                    ),
                ),
            )
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        if (stats.totalCount == 0) {
            // Friendly empty state with zero divide-by-zero risk
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${stats.year} 年度回顧",
                        style = MaterialTheme.typography.titleMedium,
                        color = cs.primary,
                        fontWeight = FontWeight.Bold,
                    )
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("recap_close_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "關閉年度回顧",
                            tint = cs.onBackground,
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                Surface(
                    shape = CircleShape,
                    color = cs.primary.copy(alpha = 0.16f),
                    modifier = Modifier.size(92.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(stats.personaEmoji, fontSize = 44.sp)
                    }
                }
                Spacer(Modifier.height(24.dp))
                Text(
                    text = "${stats.year} 年還沒開始收集靈感",
                    style = MaterialTheme.typography.headlineMedium,
                    color = cs.onBackground,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "先放進幾則文章、影片、截圖或靈感筆記，\n我們就會為你整理出專屬的年度排行榜與成就！",
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(28.dp))
                Button(
                    onClick = onAddFirstItem,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = cs.primary,
                        contentColor = cs.onPrimary,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 320.dp)
                        .height(52.dp)
                        .testTag("recap_empty_add_button"),
                ) {
                    Text("去新增第一則收藏", fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.weight(1.2f))
            }
            return@Box
        }

        val pagerState = rememberPagerState(initialPage = 0, pageCount = { 4 })

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 14.dp),
        ) {
            // Story Progress Bars + Close
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                repeat(4) { idx ->
                    val filled = idx <= pagerState.currentPage
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(4.dp)
                            .clip(RoundedCornerShape(50))
                            .background(if (filled) cs.primary else cs.outline.copy(alpha = 0.6f)),
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = cs.primary.copy(alpha = 0.16f),
                    border = BorderStroke(0.5.dp, cs.primary.copy(alpha = 0.4f)),
                ) {
                    Text(
                        text = "${stats.year} HOLDON WRAPPED",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.primary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    )
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("recap_close_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "關閉年度回顧",
                        tint = cs.onBackground,
                    )
                }
            }

            // Main HorizontalPager Cards
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("recap_pager"),
            ) { page ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    when (page) {
                        0 -> RecapOverviewCard(stats = stats)
                        1 -> RecapTopSourcesCard(stats = stats)
                        2 -> RecapTagsAndAchievementCard(stats = stats)
                        else -> RecapSummaryCard(
                            stats = stats,
                            onShare = {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "我的 ${stats.year} 先放這年度回顧")
                                    putExtra(Intent.EXTRA_TEXT, stats.buildShareText())
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "分享我的年度回顧"))
                            },
                        )
                    }
                }
            }

            // Bottom Navigation Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = {
                        if (pagerState.currentPage > 0) {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                        } else {
                            onClose()
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, cs.outline),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(if (pagerState.currentPage == 0) "離開" else "上一張")
                }

                Text(
                    text = "${pagerState.currentPage + 1} / 4",
                    style = MaterialTheme.typography.labelLarge,
                    color = cs.onSurfaceVariant,
                )

                Button(
                    onClick = {
                        if (pagerState.currentPage < 3) {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                        } else {
                            onClose()
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = cs.primary,
                        contentColor = cs.onPrimary,
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("recap_next_button"),
                ) {
                    Text(
                        text = if (pagerState.currentPage < 3) "下一張" else "完成",
                        fontWeight = FontWeight.Bold,
                    )
                    if (pagerState.currentPage < 3) {
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RecapCardShell(
    content: @Composable () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(30.dp),
        color = cs.surface,
        border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.28f)),
        tonalElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 460.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 30.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            content()
        }
    }
}

@Composable
private fun RecapOverviewCard(stats: YearlyRecapStats) {
    val cs = MaterialTheme.colorScheme
    RecapCardShell {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = cs.primary.copy(alpha = 0.14f),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = cs.primary,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = "總覽回顧",
                    style = MaterialTheme.typography.labelLarge,
                    color = cs.primary,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "今年你總共先放了",
                style = MaterialTheme.typography.titleLarge,
                color = cs.onSurfaceVariant,
            )
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "${stats.totalCount}",
                    fontSize = 68.sp,
                    lineHeight = 72.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = cs.primary,
                )
                Text(
                    text = "則靈感",
                    style = MaterialTheme.typography.headlineMedium,
                    color = cs.onSurface,
                    modifier = Modifier.padding(bottom = 10.dp),
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = cs.secondary.copy(alpha = 0.12f),
                border = BorderStroke(0.5.dp, cs.secondary.copy(alpha = 0.4f)),
                modifier = Modifier.weight(1f),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhotoLibrary,
                        contentDescription = null,
                        tint = cs.secondary,
                        modifier = Modifier.size(22.dp),
                    )
                    Text(
                        text = "${stats.photoCount} 則",
                        style = MaterialTheme.typography.headlineSmall,
                        color = cs.secondary,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "含照片的收藏",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = cs.surfaceVariant,
                border = BorderStroke(0.5.dp, cs.outline),
                modifier = Modifier.weight(1f),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(text = "🔗", fontSize = 20.sp)
                    Text(
                        text = "${stats.textOrLinkCount} 則",
                        style = MaterialTheme.typography.headlineSmall,
                        color = cs.onSurface,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "連結與純文字",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                    )
                }
            }
        }

        Text(
            text = "左右滑動看看你的專屬排行 →",
            style = MaterialTheme.typography.labelMedium,
            color = cs.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun RecapTopSourcesCard(stats: YearlyRecapStats) {
    val cs = MaterialTheme.colorScheme
    RecapCardShell {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Leaderboard,
                contentDescription = null,
                tint = cs.primary,
                modifier = Modifier.size(22.dp),
            )
            Text(
                text = "最常來源排行榜",
                style = MaterialTheme.typography.headlineSmall,
                color = cs.onSurface,
                fontWeight = FontWeight.Bold,
            )
        }

        Text(
            text = "今年你最常從這些地方把內容丟進來：",
            style = MaterialTheme.typography.bodyMedium,
            color = cs.onSurfaceVariant,
        )

        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            stats.topSources.forEachIndexed { idx, entry ->
                RankBarRow(rank = idx + 1, entry = entry, showPercent = true)
            }
        }
    }
}

@Composable
private fun RecapTagsAndAchievementCard(stats: YearlyRecapStats) {
    val cs = MaterialTheme.colorScheme
    RecapCardShell {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Tag,
                contentDescription = null,
                tint = cs.secondary,
                modifier = Modifier.size(22.dp),
            )
            Text(
                text = "標籤與整理成就",
                style = MaterialTheme.typography.headlineSmall,
                color = cs.onSurface,
                fontWeight = FontWeight.Bold,
            )
        }

        if (stats.topTags.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "最常使用的前 ${stats.topTags.size} 個標籤",
                    style = MaterialTheme.typography.labelLarge,
                    color = cs.onSurfaceVariant,
                )
                stats.topTags.forEachIndexed { idx, entry ->
                    RankBarRow(
                        rank = idx + 1,
                        entry = entry.copy(label = "#${entry.label}"),
                        showPercent = false,
                    )
                }
            }
        } else {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = cs.surfaceVariant,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "今年還沒有加上標籤，試著替收藏分類看看吧！",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                    modifier = Modifier.padding(14.dp),
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = cs.tertiaryContainer.copy(alpha = 0.45f),
            border = BorderStroke(0.5.dp, cs.tertiary.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = cs.tertiary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = "已分類／歸檔整理了 ${stats.organizedCount} 則",
                        style = MaterialTheme.typography.titleMedium,
                        color = cs.onSurface,
                        fontWeight = FontWeight.Bold,
                    )
                }
                LinearProgressIndicator(
                    progress = { (stats.organizedRatePercent / 100f).coerceIn(0f, 1f) },
                    color = cs.tertiary,
                    trackColor = cs.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(50)),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "整理完成率 ${stats.organizedRatePercent}%",
                        style = MaterialTheme.typography.labelLarge,
                        color = cs.tertiary,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "已歸檔 ${stats.archivedCount} · 待分類 ${stats.uncategorizedCount}",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun RecapSummaryCard(
    stats: YearlyRecapStats,
    onShare: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    RecapCardShell {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = cs.primary.copy(alpha = 0.18f),
                border = BorderStroke(1.5.dp, cs.primary.copy(alpha = 0.45f)),
                modifier = Modifier.size(96.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(stats.personaEmoji, fontSize = 46.sp)
                }
            }

            Text(
                text = "你的 ${stats.year} 年度稱號",
                style = MaterialTheme.typography.labelLarge,
                color = cs.onSurfaceVariant,
            )

            Text(
                text = stats.personaTitle,
                style = MaterialTheme.typography.headlineLarge,
                color = cs.primary,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
            )

            Text(
                text = stats.personaSubtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = cs.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = cs.surfaceVariant,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 14.dp, horizontal = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    SummaryMiniStat("總收藏", "${stats.totalCount}")
                    SummaryMiniStat("含照片", "${stats.photoCount}")
                    SummaryMiniStat("整理率", "${stats.organizedRatePercent}%")
                }
            }

            Spacer(Modifier.height(4.dp))

            Button(
                onClick = onShare,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = cs.primary,
                    contentColor = cs.onPrimary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("recap_share_button"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Share,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text("分享我的回顧", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun SummaryMiniStat(label: String, value: String) {
    val cs = MaterialTheme.colorScheme
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            color = cs.onSurface,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = cs.onSurfaceVariant,
        )
    }
}

@Composable
private fun RankBarRow(
    rank: Int,
    entry: RecapRankEntry,
    showPercent: Boolean,
) {
    val cs = MaterialTheme.colorScheme
    val barColor = when (rank) {
        1 -> cs.primary
        2 -> cs.secondary
        else -> cs.tertiary
    }
    val pct = (entry.fraction * 100f).roundToInt()

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = barColor.copy(alpha = 0.2f),
                    modifier = Modifier.size(26.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "$rank",
                            style = MaterialTheme.typography.labelMedium,
                            color = barColor,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                Text(
                    text = entry.label,
                    style = MaterialTheme.typography.titleSmall,
                    color = cs.onSurface,
                )
            }
            Text(
                text = if (showPercent) "${entry.count} 則 · $pct%" else "${entry.count} 次",
                style = MaterialTheme.typography.labelLarge,
                color = barColor,
                fontWeight = FontWeight.SemiBold,
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(50))
                .background(cs.surfaceVariant),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(entry.fraction.coerceIn(0.06f, 1f))
                    .clip(RoundedCornerShape(50))
                    .background(barColor),
            )
        }
    }
}
