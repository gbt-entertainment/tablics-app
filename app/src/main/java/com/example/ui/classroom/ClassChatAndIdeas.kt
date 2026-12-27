package com.example.ui.classroom

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.classroom.FirestoreClassIdea
import com.example.data.classroom.IdeaStatus
import com.example.ui.localization.AppL10nClass
import com.example.ui.localization.AppLanguage
import com.example.ui.theme.BubbleShapes
import com.example.ui.theme.bubbleGlowBorder

private enum class IdeaFilterOption {
    ALL, TOP, PROPOSED, IN_PROGRESS, DONE, DECLINED
}

@Composable
fun ClassIdeasTab(
    ideas: List<FirestoreClassIdea>,
    votedIdeaIds: Set<String>,
    currentUid: String,
    isClassOwner: Boolean,
    displayName: String,
    language: AppLanguage,
    onCreateIdea: (authorName: String, title: String, description: String) -> Unit,
    onToggleVote: (ideaId: String) -> Unit,
    onUpdateStatus: (ideaId: String, status: IdeaStatus) -> Unit,
    onDeleteIdea: (ideaId: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedFilter by remember { mutableStateOf(IdeaFilterOption.ALL) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var statusTargetIdea by remember { mutableStateOf<FirestoreClassIdea?>(null) }

    val filteredIdeas = remember(ideas, selectedFilter) {
        when (selectedFilter) {
            IdeaFilterOption.ALL -> ideas
            IdeaFilterOption.TOP -> ideas.sortedByDescending { it.votesCount }
            IdeaFilterOption.PROPOSED -> ideas.filter { IdeaStatus.fromCode(it.status) == IdeaStatus.PROPOSED }
            IdeaFilterOption.IN_PROGRESS -> ideas.filter { IdeaStatus.fromCode(it.status) == IdeaStatus.IN_PROGRESS }
            IdeaFilterOption.DONE -> ideas.filter { IdeaStatus.fromCode(it.status) == IdeaStatus.DONE }
            IdeaFilterOption.DECLINED -> ideas.filter { IdeaStatus.fromCode(it.status) == IdeaStatus.DECLINED }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = selectedFilter == IdeaFilterOption.ALL,
                    onClick = { selectedFilter = IdeaFilterOption.ALL },
                    label = { Text(AppL10nClass.filterAll(language)) }
                )
                FilterChip(
                    selected = selectedFilter == IdeaFilterOption.TOP,
                    onClick = { selectedFilter = IdeaFilterOption.TOP },
                    label = { Text(AppL10nClass.filterTop(language)) }
                )
                IdeaStatus.entries.forEach { st ->
                    val opt = when (st) {
                        IdeaStatus.PROPOSED -> IdeaFilterOption.PROPOSED
                        IdeaStatus.IN_PROGRESS -> IdeaFilterOption.IN_PROGRESS
                        IdeaStatus.DONE -> IdeaFilterOption.DONE
                        IdeaStatus.DECLINED -> IdeaFilterOption.DECLINED
                    }
                    FilterChip(
                        selected = selectedFilter == opt,
                        onClick = { selectedFilter = opt },
                        label = { Text(AppL10nClass.ideaStatusLabel(st, language)) }
                    )
                }
            }

            Spacer(Modifier.width(8.dp))

            Button(
                onClick = { showCreateDialog = true },
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier = Modifier.testTag("propose_idea_btn")
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(AppL10nClass.newIdeaBtn(language), maxLines = 1)
            }
        }

        if (filteredIdeas.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = BubbleShapes.Card,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    border = bubbleGlowBorder(alpha = 0.2f)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lightbulb,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(40.dp)
                        )
                        Text(
                            text = AppL10nClass.ideasEmpty(language),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 100.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filteredIdeas, key = { it.id }) { idea ->
                    val status = IdeaStatus.fromCode(idea.status)
                    val isVoted = idea.id in votedIdeaIds
                    val canDelete = idea.authorId == currentUid || isClassOwner

                    IdeaCardItem(
                        idea = idea,
                        status = status,
                        isVoted = isVoted,
                        isOwner = isClassOwner,
                        canDelete = canDelete,
                        language = language,
                        onVoteClick = { onToggleVote(idea.id) },
                        onStatusClick = { if (isClassOwner) statusTargetIdea = idea },
                        onDeleteClick = { onDeleteIdea(idea.id) }
                    )
                }
            }
        }
    }

    if (showCreateDialog) {
        var title by remember { mutableStateOf("") }
        var details by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text(AppL10nClass.newIdeaBtn(language)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { if (it.length <= 120) title = it },
                        label = { Text(AppL10nClass.ideaTitleLabel(language)) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("idea_title_input")
                    )
                    OutlinedTextField(
                        value = details,
                        onValueChange = { if (it.length <= 1000) details = it },
                        label = { Text(AppL10nClass.ideaDescLabel(language)) },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("idea_desc_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            onCreateIdea(displayName, title, details)
                            showCreateDialog = false
                        }
                    },
                    enabled = title.isNotBlank(),
                    modifier = Modifier.testTag("confirm_create_idea_btn")
                ) {
                    Text(AppL10nClass.sendBtn(language))
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text(AppL10nClass.cancelBtn(language))
                }
            }
        )
    }

    statusTargetIdea?.let { target ->
        AlertDialog(
            onDismissRequest = { statusTargetIdea = null },
            title = { Text(target.title) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    IdeaStatus.entries.forEach { st ->
                        val active = IdeaStatus.fromCode(target.status) == st
                        Surface(
                            onClick = {
                                onUpdateStatus(target.id, st)
                                statusTargetIdea = null
                            },
                            shape = RoundedCornerShape(16.dp),
                            color = if (active) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = AppL10nClass.ideaStatusLabel(st, language),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { statusTargetIdea = null }) {
                    Text(AppL10nClass.cancelBtn(language))
                }
            }
        )
    }
}

@Composable
private fun IdeaCardItem(
    idea: FirestoreClassIdea,
    status: IdeaStatus,
    isVoted: Boolean,
    isOwner: Boolean,
    canDelete: Boolean,
    language: AppLanguage,
    onVoteClick: () -> Unit,
    onStatusClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val (statusBg, statusFg) = when (status) {
        IdeaStatus.PROPOSED -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        IdeaStatus.IN_PROGRESS -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
        IdeaStatus.DONE -> Color(0xFF1F7A4D).copy(alpha = 0.18f) to Color(0xFF166534)
        IdeaStatus.DECLINED -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = BubbleShapes.Card,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 3.dp,
        border = bubbleGlowBorder(alpha = 0.24f)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = statusBg,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(enabled = isOwner, onClick = onStatusClick)
                        .testTag("idea_status_chip_${idea.id}")
                ) {
                    Text(
                        text = AppL10nClass.ideaStatusLabel(status, language),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = statusFg,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        onClick = onVoteClick,
                        shape = RoundedCornerShape(18.dp),
                        color = if (isVoted) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("idea_vote_btn_${idea.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (isVoted) Icons.Filled.ThumbUp else Icons.Outlined.ThumbUp,
                                contentDescription = AppL10nClass.subTabTitle(
                                    com.example.data.classroom.ClassSubTab.IDEAS,
                                    language
                                ),
                                tint = if (isVoted) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = idea.votesCount.coerceAtLeast(0).toString(),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (isVoted) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (canDelete) {
                        IconButton(
                            onClick = onDeleteClick,
                            modifier = Modifier.testTag("delete_idea_${idea.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = AppL10nClass.deleteBtn(language),
                                tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            Text(
                text = idea.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (idea.description.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = idea.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = idea.authorName.ifBlank { "Student" },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}
