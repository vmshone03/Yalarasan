package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.ArticleEntity
import com.example.data.local.SavedItemEntity
import com.example.data.local.YalarasanDatabase
import com.example.data.preferences.LaunchTab
import com.example.data.preferences.ReaderTextScale
import com.example.data.preferences.ThemeMode
import com.example.data.preferences.UserPreferences
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.remote.FeedFetchResult
import com.example.data.remote.YalarasanFeedService
import com.example.data.repository.YalarasanRepository
import com.example.model.YalarasanUrls
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface FeedStatus {
    data object Idle : FeedStatus
    data object Loading : FeedStatus
    data object Live : FeedStatus
    data class Unavailable(val message: String) : FeedStatus
}

data class FeedUiState(
    val articles: List<ArticleEntity> = emptyList(),
    val categories: List<String> = emptyList(),
    val selectedCategory: String? = null,
    val searchQuery: String = "",
    val status: FeedStatus = FeedStatus.Idle
)

data class PortalWebState(
    val requestedUrl: String = YalarasanUrls.BASE_URL,
    val requestNonce: Long = 0L,
    val currentUrl: String = YalarasanUrls.BASE_URL,
    val currentTitle: String = "Yalarasan",
    val progress: Int = 0,
    val isLoading: Boolean = true,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val hasError: Boolean = false,
    val errorMessage: String? = null
)

class YalarasanViewModel(application: Application) : AndroidViewModel(application) {
    private val database = YalarasanDatabase.getInstance(application)
    private val repository = YalarasanRepository(
        dao = database.yalarasanDao(),
        feedService = YalarasanFeedService()
    )
    private val preferencesRepository = UserPreferencesRepository(application)

    val preferences: StateFlow<UserPreferences> = preferencesRepository.preferencesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = UserPreferences()
        )

    val savedUrls: StateFlow<Set<String>> = repository.savedUrlsFlow
        .combine(MutableStateFlow(Unit)) { urls, _ -> urls.toSet() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptySet()
        )

    val cachedArticleCount: StateFlow<Int> = repository.cachedArticleCountFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = 0
        )

    private val _feedSearchQuery = MutableStateFlow("")
    private val _selectedCategory = MutableStateFlow<String?>(null)
    private val _feedStatus = MutableStateFlow<FeedStatus>(FeedStatus.Idle)

    val feedUiState: StateFlow<FeedUiState> = combine(
        repository.articlesFlow,
        _selectedCategory,
        _feedSearchQuery,
        _feedStatus
    ) { articles, selectedCat, query, status ->
        val categories = articles.map { it.category }.filter { it.isNotBlank() }.distinct()
        val filtered = articles.filter { article ->
            val matchesCat = selectedCat == null || article.category.equals(selectedCat, ignoreCase = true)
            val matchesQuery = query.isBlank() ||
                article.title.contains(query, ignoreCase = true) ||
                article.excerpt.contains(query, ignoreCase = true) ||
                article.category.contains(query, ignoreCase = true)
            matchesCat && matchesQuery
        }
        FeedUiState(
            articles = filtered,
            categories = categories,
            selectedCategory = selectedCat,
            searchQuery = query,
            status = status
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = FeedUiState()
    )

    private val _savedSearchQuery = MutableStateFlow("")
    val savedSearchQuery: StateFlow<String> = _savedSearchQuery.asStateFlow()

    val savedItems: StateFlow<List<SavedItemEntity>> = combine(
        repository.savedItemsFlow,
        _savedSearchQuery
    ) { items, query ->
        if (query.isBlank()) {
            items
        } else {
            items.filter {
                it.title.contains(query, ignoreCase = true) ||
                    it.url.contains(query, ignoreCase = true) ||
                    it.category.contains(query, ignoreCase = true)
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private val _portalState = MutableStateFlow(PortalWebState())
    val portalState: StateFlow<PortalWebState> = _portalState.asStateFlow()

    init {
        refreshFeed()
    }

    fun refreshFeed() {
        if (_feedStatus.value == FeedStatus.Loading) return
        viewModelScope.launch {
            _feedStatus.value = FeedStatus.Loading
            when (val result = repository.refreshFeed()) {
                is FeedFetchResult.Success -> _feedStatus.value = FeedStatus.Live
                is FeedFetchResult.Unavailable -> _feedStatus.value = FeedStatus.Unavailable(result.reason)
            }
        }
    }

    fun selectFeedCategory(category: String?) {
        _selectedCategory.value = category
    }

    fun updateFeedSearch(query: String) {
        _feedSearchQuery.value = query
    }

    fun updateSavedSearch(query: String) {
        _savedSearchQuery.value = query
    }

    fun observeArticleById(id: String): Flow<ArticleEntity?> = repository.observeArticleById(id)

    fun toggleArticleBookmark(article: ArticleEntity, onResult: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val saved = repository.toggleBookmarkForArticle(article)
            onResult(saved)
        }
    }

    fun toggleWebPageBookmark(url: String, title: String, onResult: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val saved = repository.toggleBookmarkForWebPage(url, title)
            onResult(saved)
        }
    }

    fun removeSavedItem(url: String) {
        viewModelScope.launch {
            repository.removeSavedItem(url)
        }
    }

    fun restoreSavedItem(item: SavedItemEntity) {
        viewModelScope.launch {
            repository.restoreSavedItem(item)
        }
    }

    fun clearArticleCache() {
        viewModelScope.launch {
            repository.clearArticleCache()
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            preferencesRepository.setThemeMode(mode)
        }
    }

    fun setReaderTextScale(scale: ReaderTextScale) {
        viewModelScope.launch {
            preferencesRepository.setReaderTextScale(scale)
        }
    }

    fun setLaunchTab(tab: LaunchTab) {
        viewModelScope.launch {
            preferencesRepository.setLaunchTab(tab)
        }
    }

    fun loadPortalUrl(url: String) {
        val normalized = YalarasanUrls.normalizeHttpsUrl(url)
        _portalState.update {
            it.copy(
                requestedUrl = normalized,
                requestNonce = System.nanoTime(),
                hasError = false,
                errorMessage = null,
                isLoading = true
            )
        }
    }

    fun updatePortalNavigationState(
        currentUrl: String? = null,
        currentTitle: String? = null,
        progress: Int? = null,
        isLoading: Boolean? = null,
        canGoBack: Boolean? = null,
        canGoForward: Boolean? = null,
        hasError: Boolean? = null,
        errorMessage: String? = null
    ) {
        _portalState.update { prev ->
            prev.copy(
                currentUrl = currentUrl?.takeIf { it.isNotBlank() } ?: prev.currentUrl,
                currentTitle = currentTitle?.takeIf { it.isNotBlank() } ?: prev.currentTitle,
                progress = progress ?: prev.progress,
                isLoading = isLoading ?: prev.isLoading,
                canGoBack = canGoBack ?: prev.canGoBack,
                canGoForward = canGoForward ?: prev.canGoForward,
                hasError = hasError ?: prev.hasError,
                errorMessage = errorMessage
            )
        }
    }
}
