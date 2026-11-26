package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.model.ShortVideo
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.ui.components.EmptyReelState
import com.example.ui.components.UserAvatar
import com.example.ui.components.VideoGridCard
import com.example.ui.components.formatCompactCount
import com.example.ui.components.rememberGifImageLoader
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.SlateText
import com.example.ui.theme.SubtleBorder
import com.example.ui.viewmodel.UpReelViewModel

private enum class DiscoverTab(val label: String, val icon: ImageVector) {
    EXPLORE("Explore", Icons.Rounded.Explore),
    PEOPLE("People", Icons.Rounded.Group),
    VIDEOS("Videos", Icons.Rounded.Videocam),
    TAGS("Tags", Icons.Rounded.Tag)
}

private data class TagExploreStat(
    val tag: String,
    val videos: List<ShortVideo>,
    val totalViews: Long
)

@Composable
fun DiscoverScreen(
    viewModel: UpReelViewModel,
    initialQuery: String = "",
    onOpenVideo: (String) -> Unit,
    onOpenCreatorProfile: (String) -> Unit
) {
    val videosState by viewModel.publicVideos.collectAsStateWithLifecycle()
    val creators by viewModel.creators.collectAsStateWithLifecycle()
    val followingIds by viewModel.followingIds.collectAsStateWithLifecycle()
    val themeWallpaper by viewModel.themeWallpaper.collectAsStateWithLifecycle()
    val appSettings by viewModel.appSettings.collectAsStateWithLifecycle()

    var searchQuery by remember(initialQuery) { mutableStateOf(initialQuery) }
    var activeTab by remember(initialQuery) {
        mutableStateOf(
            if (initialQuery.trim().startsWith("#")) DiscoverTab.VIDEOS else DiscoverTab.EXPLORE
        )
    }
    var selectedFilter by remember { mutableStateOf("Trending") }

    val allVideos = (videosState as? UiState.Success)?.data.orEmpty()

    val allTagStats = remember(allVideos) {
        allVideos
            .flatMap { video -> video.hashtags.distinct().map { tag -> tag to video } }
            .groupBy({ it.first }, { it.second })
            .map { (tag, vids) ->
                TagExploreStat(
                    tag = tag,
                    videos = vids.sortedByDescending { it.likesCount * 2 + it.viewsCount },
                    totalViews = vids.sumOf { it.viewsCount }
                )
            }
            .sortedWith(compareByDescending<TagExploreStat> { it.videos.size }.thenByDescending { it.totalViews })
    }

    val normalizedQuery = searchQuery.trim().removePrefix("#").removePrefix("@").lowercase()

    val filteredTagStats = remember(allTagStats, normalizedQuery) {
        if (normalizedQuery.isBlank()) allTagStats
        else allTagStats.filter { it.tag.lowercase().contains(normalizedQuery) }
    }

    val filteredCreators = remember(creators, normalizedQuery) {
        if (normalizedQuery.isBlank()) creators
        else creators.filter {
            it.username.lowercase().contains(normalizedQuery) ||
                it.displayName.lowercase().contains(normalizedQuery) ||
                it.bio.lowercase().contains(normalizedQuery)
        }
    }

    val filteredVideos = remember(allVideos, normalizedQuery, selectedFilter) {
        val matching = if (normalizedQuery.isBlank()) allVideos else {
            allVideos.filter { video ->
                video.title.lowercase().contains(normalizedQuery) ||
                    video.caption.lowercase().contains(normalizedQuery) ||
                    video.creatorUsername.lowercase().contains(normalizedQuery) ||
                    video.creatorDisplayName.lowercase().contains(normalizedQuery) ||
                    video.musicTitle.lowercase().contains(normalizedQuery) ||
                    video.hashtags.any { it.lowercase().contains(normalizedQuery) }
            }
        }
        when (selectedFilter) {
            "Trending" -> matching.sortedByDescending { it.likesCount * 2 + it.viewsCount + it.commentsCount * 3 }
            "Popular" -> matching.sortedByDescending { it.viewsCount }
            "Music" -> matching.filter { it.musicTitle.isNotBlank() && it.musicTitle != "Original Sound" }
                .ifEmpty { matching }
            else -> matching
        }
    }

    val hasWallpaper = themeWallpaper.uri.isNotBlank()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(if (hasWallpaper) Color.Transparent else MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.LocalFireDepartment,
                        contentDescription = null,
                        tint = CrimsonRed,
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Discover",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                if (activeTab != DiscoverTab.EXPLORE) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(ElectricPurple.copy(alpha = 0.16f))
                            .border(1.dp, ElectricPurple.copy(alpha = 0.45f), RoundedCornerShape(50))
                            .clickable { activeTab = DiscoverTab.EXPLORE }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Explore All",
                            style = MaterialTheme.typography.labelMedium,
                            color = ElectricPurple
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search people, @accounts, videos, #tags...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "Search") },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ElectricPurple,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                    focusedContainerColor = if (hasWallpaper) MaterialTheme.colorScheme.surface.copy(alpha = 0.72f) else Color.Transparent,
                    unfocusedContainerColor = if (hasWallpaper) MaterialTheme.colorScheme.surface.copy(alpha = 0.65f) else Color.Transparent
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("discover_search_input")
            )
        }

        // Primary Discover Tabs: Explore | People | Videos | Tags
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (hasWallpaper) 0.80f else 0.94f))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            DiscoverTab.entries.forEach { tab ->
                val selected = activeTab == tab
                val badgeCount = when (tab) {
                    DiscoverTab.EXPLORE -> null
                    DiscoverTab.PEOPLE -> filteredCreators.size
                    DiscoverTab.VIDEOS -> filteredVideos.size
                    DiscoverTab.TAGS -> filteredTagStats.size
                }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) CrimsonRed else Color.Transparent)
                        .clickable { activeTab = tab }
                        .padding(vertical = 9.dp, horizontal = 4.dp)
                        .testTag("discover_tab_${tab.name.lowercase()}"),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = null,
                        tint = if (selected) CrispWhite else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (badgeCount != null) "${tab.label} ($badgeCount)" else tab.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) CrispWhite else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        if (activeTab == DiscoverTab.EXPLORE || activeTab == DiscoverTab.VIDEOS) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(listOf("Trending", "Popular", "Recent", "Music")) { filter ->
                    val selected = selectedFilter == filter
                    FilterChip(
                        selected = selected,
                        onClick = { selectedFilter = filter },
                        label = { Text(filter) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ElectricPurple,
                            selectedLabelColor = CrispWhite
                        ),
                        modifier = Modifier.testTag("discover_filter_${filter.lowercase()}")
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            when (activeTab) {
                DiscoverTab.EXPLORE -> {
                    // Trending Tags Section + See All
                    item {
                        SectionHeaderWithSeeAll(
                            title = "Trending Tags",
                            count = filteredTagStats.size,
                            seeAllTag = "see_all_tags_button",
                            onSeeAll = { activeTab = DiscoverTab.TAGS }
                        )
                        Spacer(Modifier.height(8.dp))
                        if (filteredTagStats.isEmpty()) {
                            Text(
                                text = "Hashtags from uploaded Shorts will appear here.",
                                style = MaterialTheme.typography.bodySmall,
                                color = SlateText
                            )
                        } else {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(filteredTagStats.take(12), key = { it.tag }) { stat ->
                                    TagPill(
                                        tag = stat.tag,
                                        count = stat.videos.size,
                                        onClick = {
                                            searchQuery = "#${stat.tag}"
                                            activeTab = DiscoverTab.VIDEOS
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // People & Accounts Section + See All
                    item {
                        SectionHeaderWithSeeAll(
                            title = "People & Accounts",
                            count = filteredCreators.size,
                            seeAllTag = "see_all_people_button",
                            onSeeAll = { activeTab = DiscoverTab.PEOPLE }
                        )
                        Spacer(Modifier.height(8.dp))
                        if (filteredCreators.isEmpty()) {
                            EmptyReelState(
                                title = if (normalizedQuery.isBlank()) "No Creator Accounts Yet" else "No Matching People",
                                subtitle = if (normalizedQuery.isBlank())
                                    "Real creators who join UpReel will appear here."
                                else
                                    "Try another name or @username."
                            )
                        } else {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                items(filteredCreators.take(10), key = { it.userId }) { creator ->
                                    CreatorChipCard(
                                        creator = creator,
                                        isSelf = creator.userId == viewModel.currentUserId,
                                        isFollowing = creator.userId in followingIds,
                                        hasWallpaper = hasWallpaper,
                                        onOpenProfile = { onOpenCreatorProfile(creator.userId) },
                                        onToggleFollow = { viewModel.toggleFollow(creator) }
                                    )
                                }
                            }
                        }
                    }

                    // Videos Section + See All
                    item {
                        SectionHeaderWithSeeAll(
                            title = if (normalizedQuery.isBlank()) "$selectedFilter Videos" else "Matching Videos",
                            count = filteredVideos.size,
                            seeAllTag = "see_all_videos_button",
                            onSeeAll = { activeTab = DiscoverTab.VIDEOS }
                        )
                    }

                    if (filteredVideos.isEmpty()) {
                        item {
                            EmptyReelState(
                                title = "No matching Shorts found",
                                subtitle = "Try another keyword, creator handle, or #tag."
                            )
                        }
                    } else {
                        item {
                            AdaptiveVideoGrid(
                                videos = filteredVideos.take(12),
                                onOpenVideo = onOpenVideo,
                                animatedThumbnails = appSettings.animatedThumbnails
                            )
                        }
                    }
                }

                DiscoverTab.PEOPLE -> {
                    item {
                        Text(
                            text = if (normalizedQuery.isBlank()) {
                                "All Creators (${filteredCreators.size})"
                            } else {
                                "Matching Accounts (${filteredCreators.size})"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    if (filteredCreators.isEmpty()) {
                        item {
                            EmptyReelState(
                                title = "No accounts found",
                                subtitle = if (normalizedQuery.isBlank())
                                    "Registered UpReel creators will appear here."
                                else
                                    "No creators matched \"$searchQuery\"."
                            )
                        }
                    } else {
                        items(filteredCreators, key = { it.userId }) { creator ->
                            PersonAccountCard(
                                creator = creator,
                                isSelf = creator.userId == viewModel.currentUserId,
                                isFollowing = creator.userId in followingIds,
                                hasWallpaper = hasWallpaper,
                                onOpenAccount = { onOpenCreatorProfile(creator.userId) },
                                onToggleFollow = { viewModel.toggleFollow(creator) }
                            )
                        }
                    }
                }

                DiscoverTab.VIDEOS -> {
                    item {
                        Text(
                            text = if (normalizedQuery.isBlank()) {
                                "All $selectedFilter Videos (${filteredVideos.size})"
                            } else {
                                "Videos for \"$searchQuery\" (${filteredVideos.size})"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    if (filteredVideos.isEmpty()) {
                        item {
                            EmptyReelState(
                                title = "No matching Shorts found",
                                subtitle = "Try clearing your search or choosing another filter."
                            )
                        }
                    } else {
                        item {
                            AdaptiveVideoGrid(
                                videos = filteredVideos,
                                onOpenVideo = onOpenVideo,
                                animatedThumbnails = appSettings.animatedThumbnails
                            )
                        }
                    }
                }

                DiscoverTab.TAGS -> {
                    item {
                        Text(
                            text = if (normalizedQuery.isBlank()) {
                                "Explore Hashtags (${filteredTagStats.size})"
                            } else {
                                "Matching Tags (${filteredTagStats.size})"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    if (filteredTagStats.isEmpty()) {
                        item {
                            EmptyReelState(
                                title = "No hashtags yet",
                                subtitle = "Add hashtags when publishing Shorts to populate trending tags."
                            )
                        }
                    } else {
                        items(filteredTagStats, key = { it.tag }) { stat ->
                            TagExploreRowCard(
                                stat = stat,
                                hasWallpaper = hasWallpaper,
                                onExploreTag = {
                                    searchQuery = "#${stat.tag}"
                                    activeTab = DiscoverTab.VIDEOS
                                },
                                onOpenVideo = onOpenVideo
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeaderWithSeeAll(
    title: String,
    count: Int,
    seeAllTag: String,
    onSeeAll: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground
        )
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .clickable(onClick = onSeeAll)
                .padding(horizontal = 8.dp, vertical = 4.dp)
                .testTag(seeAllTag),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "See all ($count)",
                style = MaterialTheme.typography.labelLarge,
                color = ElectricPurple
            )
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = "See all $title",
                tint = ElectricPurple,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun TagPill(
    tag: String,
    count: Int,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(ElectricPurple.copy(alpha = 0.16f))
            .border(1.dp, ElectricPurple.copy(alpha = 0.45f), RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp)
            .testTag("discover_tag_pill_$tag"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Rounded.Tag,
            contentDescription = null,
            tint = ElectricPurple,
            modifier = Modifier.size(14.dp)
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = tag,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.labelSmall,
            color = CrimsonRed
        )
    }
}

@Composable
private fun CreatorChipCard(
    creator: UserProfile,
    isSelf: Boolean,
    isFollowing: Boolean,
    hasWallpaper: Boolean = false,
    onOpenProfile: () -> Unit,
    onToggleFollow: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(146.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (hasWallpaper) 0.80f else 1f))
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
            .clickable(onClick = onOpenProfile)
            .padding(12.dp)
            .testTag("discover_creator_card_${creator.userId}"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        UserAvatar(
            avatarUrl = creator.avatarUrl,
            displayName = creator.displayName,
            size = 54.dp,
            borderColor = if (isFollowing) ElectricPurple else CrimsonRed
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = creator.displayName,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = "@${creator.username}",
            style = MaterialTheme.typography.labelSmall,
            color = ElectricPurple,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = "${formatCompactCount(creator.followersCount)} followers",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))
        if (!isSelf) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(50))
                    .background(if (isFollowing) Color.Transparent else CrimsonRed)
                    .border(
                        1.dp,
                        if (isFollowing) MaterialTheme.colorScheme.outline else Color.Transparent,
                        RoundedCornerShape(50)
                    )
                    .clickable(onClick = onToggleFollow)
                    .padding(vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isFollowing) "Following" else "Follow",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isFollowing) MaterialTheme.colorScheme.onSurface else CrispWhite
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(50))
                    .border(1.dp, ElectricPurple.copy(alpha = 0.6f), RoundedCornerShape(50))
                    .padding(vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "See Account",
                    style = MaterialTheme.typography.labelSmall,
                    color = ElectricPurple
                )
            }
        }
    }
}

@Composable
private fun PersonAccountCard(
    creator: UserProfile,
    isSelf: Boolean,
    isFollowing: Boolean,
    hasWallpaper: Boolean,
    onOpenAccount: () -> Unit,
    onToggleFollow: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (hasWallpaper) 0.80f else 0.95f))
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
            .clickable(onClick = onOpenAccount)
            .padding(14.dp)
            .testTag("people_account_card_${creator.userId}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        UserAvatar(
            avatarUrl = creator.avatarUrl,
            displayName = creator.displayName,
            size = 56.dp,
            borderColor = if (isFollowing) ElectricPurple else CrimsonRed
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = creator.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (isSelf) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "You",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricPurple
                    )
                }
            }
            Text(
                text = "@${creator.username}",
                style = MaterialTheme.typography.labelMedium,
                color = ElectricPurple
            )
            if (creator.bio.isNotBlank()) {
                Text(
                    text = creator.bio,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = "${formatCompactCount(creator.followersCount)} followers • ${formatCompactCount(creator.likesReceivedCount)} likes",
                style = MaterialTheme.typography.labelSmall,
                color = SlateText
            )
        }
        Spacer(Modifier.width(8.dp))
        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (!isSelf) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (isFollowing) ObsidianSurfaceVariant else CrimsonRed)
                        .border(
                            1.dp,
                            if (isFollowing) SubtleBorder else Color.Transparent,
                            RoundedCornerShape(50)
                        )
                        .clickable(onClick = onToggleFollow)
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                        .testTag("people_follow_${creator.userId}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isFollowing) "Following" else "Follow",
                        style = MaterialTheme.typography.labelMedium,
                        color = CrispWhite
                    )
                }
            }
            OutlinedButton(
                onClick = onOpenAccount,
                shape = RoundedCornerShape(50),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                modifier = Modifier.testTag("see_account_${creator.userId}")
            ) {
                Text("See Account", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun TagExploreRowCard(
    stat: TagExploreStat,
    hasWallpaper: Boolean,
    onExploreTag: () -> Unit,
    onOpenVideo: (String) -> Unit
) {
    val gifImageLoader = rememberGifImageLoader()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (hasWallpaper) 0.80f else 0.95f))
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
            .clickable(onClick = onExploreTag)
            .padding(14.dp)
            .testTag("tag_explore_card_${stat.tag}"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(ElectricPurple.copy(alpha = 0.2f))
                        .border(1.dp, ElectricPurple.copy(alpha = 0.5f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Tag, contentDescription = null, tint = ElectricPurple, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = "#${stat.tag}",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${stat.videos.size} Shorts • ${formatCompactCount(stat.totalViews)} views",
                        style = MaterialTheme.typography.labelSmall,
                        color = SlateText
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("See all", style = MaterialTheme.typography.labelLarge, color = CrimsonRed)
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = CrimsonRed)
            }
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(stat.videos.take(5), key = { "${stat.tag}_${it.id}" }) { video ->
                Box(
                    modifier = Modifier
                        .size(width = 78.dp, height = 112.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(ObsidianBlack)
                        .border(1.dp, SubtleBorder, RoundedCornerShape(10.dp))
                        .clickable { onOpenVideo(video.id) }
                ) {
                    if (video.thumbnailUrl.isNotBlank()) {
                        AsyncImage(
                            model = video.thumbnailUrl,
                            imageLoader = gifImageLoader,
                            contentDescription = video.title.ifBlank { video.caption },
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = CrispWhite.copy(alpha = 0.8f))
                        }
                    }
                    Text(
                        text = video.title.ifBlank { "@${video.creatorUsername}" },
                        style = MaterialTheme.typography.labelSmall,
                        color = CrispWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .background(ObsidianBlack.copy(alpha = 0.65f))
                            .padding(horizontal = 5.dp, vertical = 3.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun AdaptiveVideoGrid(
    videos: List<ShortVideo>,
    onOpenVideo: (String) -> Unit,
    animatedThumbnails: Boolean = true
) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val columns = if (maxWidth >= 640.dp) 3 else 2
        val rows = videos.chunked(columns)
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            rows.forEach { rowVideos ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    rowVideos.forEach { video ->
                        VideoGridCard(
                            video = video,
                            animatedThumbnails = animatedThumbnails,
                            onClick = { onOpenVideo(video.id) },
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(9f / 14f)
                                .testTag("discover_video_${video.id}")
                        )
                    }
                    repeat(columns - rowVideos.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}
