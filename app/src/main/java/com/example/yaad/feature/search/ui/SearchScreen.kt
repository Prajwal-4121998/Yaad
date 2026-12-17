package com.example.yaad.feature.search.ui

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.yaad.R
import com.example.yaad.core.designsystem.theme.Dimens
import com.example.yaad.core.designsystem.theme.YaadTheme
import com.example.yaad.feature.notes.ui.toFormattedMediumString
import com.example.yaad.feature.search.domain.SearchMode
import java.time.Instant
import java.time.ZoneId

@Composable
fun SearchRoute(
    onBackClick: () -> Unit,
    onNoteClick: (Long) -> Unit,
    onTestSearchClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SearchViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    SearchContent(
        state = uiState,
        onEvent = viewModel::onEvent,
        onBackClick = onBackClick,
        onNoteClick = onNoteClick,
        onTestSearchClick = onTestSearchClick,
        modifier = modifier
    )
}

@Composable
fun SearchContent(
    state: SearchUiState,
    onEvent: (SearchEvent) -> Unit,
    onBackClick: () -> Unit,
    onNoteClick: (Long) -> Unit,
    onTestSearchClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            SearchTopBar(
                query = state.query,
                onQueryChange = { onEvent(SearchEvent.QueryChanged(it)) },
                onBackClick = onBackClick,
                onTestSearchClick = onTestSearchClick
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            SearchFilterChips(
                selectedMode = state.mode,
                onModeSelect = { onEvent(SearchEvent.ModeChanged(it)) }
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = Dimens.contentMaxWidth)
                    .padding(horizontal = Dimens.pageMargin),
                verticalArrangement = Arrangement.spacedBy(Dimens.md)
            ) {
                if (state.isIndexing) {
                    IndexingBanner()
                }

                if (!state.meaningAvailable && (state.mode == SearchMode.MEANING || state.mode == SearchMode.BOTH)) {
                    ModelMissingBanner()
                }

                SearchBodyContent(
                    body = state.body,
                    meaningAvailable = state.meaningAvailable,
                    searchMode = state.mode,
                    onNoteClick = onNoteClick
                )
            }
        }
    }
}

@Composable
private fun SearchTopBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onBackClick: () -> Unit,
    onTestSearchClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val keyboardController = LocalSoftwareKeyboardController.current

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(
                    start = Dimens.pageMargin,
                    end = Dimens.pageMargin,
                    top = Dimens.md,
                    bottom = Dimens.sm
                )
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Dimens.sm)
            ) {
                IconButton(
                    onClick = onBackClick,
                    modifier = Modifier.size(Dimens.minTouchTarget)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = stringResource(R.string.search_back_to_notes),
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(Dimens.iconSizeMd)
                    )
                }

                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = Dimens.minTouchTarget),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(
                        width = Dimens.borderWidth,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = Dimens.lg),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(Dimens.iconSizeTiny)
                        )
                        Spacer(modifier = Modifier.width(Dimens.sm))
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (query.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.search_placeholder),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            BasicTextField(
                                value = query,
                                onValueChange = onQueryChange,
                                textStyle = MaterialTheme.typography.bodyLarge.copy(
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(
                                    onSearch = { keyboardController?.hide() }
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (query.isNotEmpty()) {
                            IconButton(
                                onClick = { onQueryChange("") },
                                modifier = Modifier.size(Dimens.minTouchTarget)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = stringResource(R.string.search_clear),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(Dimens.iconSizeTiny)
                                )
                            }
                        }
                    }
                }

                IconButton(
                    onClick = onTestSearchClick,
                    modifier = Modifier.size(Dimens.minTouchTarget)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Science,
                        contentDescription = stringResource(R.string.search_test_my_search),
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(Dimens.iconSizeMd)
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchFilterChips(
    selectedMode: SearchMode,
    onModeSelect: (SearchMode) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Dimens.pageMargin, vertical = Dimens.sm),
        horizontalArrangement = Arrangement.spacedBy(Dimens.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SearchModeChip(
            mode = SearchMode.WORDS,
            label = stringResource(R.string.search_mode_words),
            isSelected = selectedMode == SearchMode.WORDS,
            onSelect = { onModeSelect(SearchMode.WORDS) }
        )
        SearchModeChip(
            mode = SearchMode.MEANING,
            label = stringResource(R.string.search_mode_meaning),
            isSelected = selectedMode == SearchMode.MEANING,
            onSelect = { onModeSelect(SearchMode.MEANING) }
        )
        SearchModeChip(
            mode = SearchMode.BOTH,
            label = stringResource(R.string.search_mode_both),
            isSelected = selectedMode == SearchMode.BOTH,
            onSelect = { onModeSelect(SearchMode.BOTH) }
        )
    }
}

@Composable
private fun SearchModeChip(
    mode: SearchMode,
    label: String,
    isSelected: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier
) {
    FilterChip(
        selected = isSelected,
        onClick = onSelect,
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium
            )
        },
        leadingIcon = if (isSelected) {
            {
                Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = null,
                    modifier = Modifier.size(Dimens.iconSizeXs)
                )
            }
        } else null,
        colors = FilterChipDefaults.filterChipColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            labelColor = MaterialTheme.colorScheme.onSurface,
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = isSelected,
            borderColor = MaterialTheme.colorScheme.outlineVariant,
            selectedBorderColor = MaterialTheme.colorScheme.primaryContainer
        ),
        modifier = modifier.defaultMinSize(minHeight = Dimens.minTouchTarget)
    )
}

@Composable
private fun IndexingBanner(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Dimens.md, vertical = Dimens.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.sm)
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = stringResource(R.string.search_indexing),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ModelMissingBanner(modifier: Modifier = Modifier) {
    val warningColors = YaadTheme.semanticColors
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small,
        color = warningColors.warningContainer
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Dimens.md, vertical = Dimens.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.sm)
        ) {
            Icon(
                imageVector = Icons.Outlined.Warning,
                contentDescription = null,
                tint = warningColors.onWarningContainer,
                modifier = Modifier.size(Dimens.iconSizeXs)
            )
            Text(
                text = stringResource(R.string.search_model_missing),
                style = MaterialTheme.typography.labelMedium,
                color = warningColors.onWarningContainer
            )
        }
    }
}

@Composable
private fun SearchBodyContent(
    body: SearchBody,
    meaningAvailable: Boolean,
    searchMode: SearchMode,
    onNoteClick: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        when (body) {
            is SearchBody.Idle -> {
                // Empty state for idle
            }
            is SearchBody.Loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = Dimens.xl),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
            is SearchBody.Empty -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = Dimens.section),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(
                            width = Dimens.borderWidth,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(Dimens.xl),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(Dimens.md)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.SearchOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(28.dp)
                            )
                            Text(
                                text = stringResource(R.string.search_empty_body),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
            is SearchBody.Results -> {
                LazyColumn(
                    contentPadding = PaddingValues(
                        top = Dimens.sm,
                        bottom = Dimens.xl
                    ),
                    verticalArrangement = Arrangement.spacedBy(Dimens.md)
                ) {
                    items(
                        items = body.items,
                        key = { item -> item.noteId }
                    ) { item ->
                        SearchResultCard(
                            item = item,
                            meaningAvailable = meaningAvailable,
                            searchMode = searchMode,
                            onClick = { onNoteClick(item.noteId) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchResultCard(
    item: SearchItem,
    meaningAvailable: Boolean,
    searchMode: SearchMode,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dateString = item.createdAt.atZone(ZoneId.systemDefault()).toLocalDate().toFormattedMediumString()
    val wordString = pluralStringResource(R.plurals.search_item_words, item.wordCount, item.wordCount)
    val footerText = if (item.cosine > 0f && meaningAvailable && searchMode != SearchMode.WORDS) {
        stringResource(R.string.search_item_meaning_and_words, item.cosine, wordString)
    } else {
        wordString
    }

    Surface(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {},
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = Dimens.borderWidth,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
        )
    ) {
        Column(
            modifier = Modifier.padding(Dimens.lg),
            verticalArrangement = Arrangement.spacedBy(Dimens.sm)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(Dimens.md))
                Text(
                    text = dateString,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFeatureSettings = "tnum"
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = item.snippet,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = footerText,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFeatureSettings = "tnum"
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// Previews
@Preview(name = "Search Idle Light", device = "spec:width=390dp,height=884dp")
@Composable
private fun SearchIdlePreviewLight() {
    YaadTheme(darkTheme = false) {
        SearchContent(
            state = SearchUiState(body = SearchBody.Idle),
            onEvent = {},
            onBackClick = {},
            onNoteClick = {},
            onTestSearchClick = {}
        )
    }
}

@Preview(name = "Search Idle Dark", device = "spec:width=390dp,height=884dp", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun SearchIdlePreviewDark() {
    YaadTheme(darkTheme = true) {
        SearchContent(
            state = SearchUiState(body = SearchBody.Idle),
            onEvent = {},
            onBackClick = {},
            onNoteClick = {},
            onTestSearchClick = {}
        )
    }
}

@Preview(name = "Search Loading Light", device = "spec:width=390dp,height=884dp")
@Composable
private fun SearchLoadingPreviewLight() {
    YaadTheme(darkTheme = false) {
        SearchContent(
            state = SearchUiState(query = "electricity", body = SearchBody.Loading),
            onEvent = {},
            onBackClick = {},
            onNoteClick = {},
            onTestSearchClick = {}
        )
    }
}

@Preview(name = "Search Results Light", device = "spec:width=390dp,height=884dp")
@Composable
private fun SearchResultsPreviewLight() {
    val items = listOf(
        SearchItem(
            noteId = 1L,
            title = "BESCOM bill",
            createdAt = Instant.now(),
            snippet = "BESCOM Electricity Bill for Account 4920184712. Billing cycle 15 Nov – 15 Dec, 184 kWh consumed. Due date is 22 Dec; pay ₹1,480 via UPI before evening to avoid late fee.",
            cosine = 0.62f,
            wordCount = 2
        ),
        SearchItem(
            noteId = 2L,
            title = "Water bill — Nov",
            createdAt = Instant.now(),
            snippet = "BWSSB monthly water charges ₹420 for meter reading 1108. Payment due by 05 Dec at the neighborhood counter or through net banking.",
            cosine = 0.54f,
            wordCount = 1
        )
    )
    YaadTheme(darkTheme = false) {
        SearchContent(
            state = SearchUiState(query = "electricity due", body = SearchBody.Results(items)),
            onEvent = {},
            onBackClick = {},
            onNoteClick = {},
            onTestSearchClick = {}
        )
    }
}

@Preview(name = "Search Empty Light", device = "spec:width=390dp,height=884dp")
@Composable
private fun SearchEmptyPreviewLight() {
    YaadTheme(darkTheme = false) {
        SearchContent(
            state = SearchUiState(query = "unknown text", body = SearchBody.Empty),
            onEvent = {},
            onBackClick = {},
            onNoteClick = {},
            onTestSearchClick = {}
        )
    }
}

@Preview(name = "Search Indexing Light", device = "spec:width=390dp,height=884dp")
@Composable
private fun SearchIndexingPreviewLight() {
    val items = listOf(
        SearchItem(
            noteId = 1L,
            title = "BESCOM bill",
            createdAt = Instant.now(),
            snippet = "BESCOM Electricity Bill for Account 4920184712.",
            cosine = 0.62f,
            wordCount = 2
        )
    )
    YaadTheme(darkTheme = false) {
        SearchContent(
            state = SearchUiState(query = "electricity", isIndexing = true, body = SearchBody.Results(items)),
            onEvent = {},
            onBackClick = {},
            onNoteClick = {},
            onTestSearchClick = {}
        )
    }
}

@Preview(name = "Search Model Missing Light", device = "spec:width=390dp,height=884dp")
@Composable
private fun SearchModelMissingPreviewLight() {
    val items = listOf(
        SearchItem(
            noteId = 1L,
            title = "BESCOM bill",
            createdAt = Instant.now(),
            snippet = "BESCOM Electricity Bill for Account 4920184712.",
            cosine = 0f,
            wordCount = 2
        )
    )
    YaadTheme(darkTheme = false) {
        SearchContent(
            state = SearchUiState(query = "electricity", meaningAvailable = false, body = SearchBody.Results(items)),
            onEvent = {},
            onBackClick = {},
            onNoteClick = {},
            onTestSearchClick = {}
        )
    }
}
