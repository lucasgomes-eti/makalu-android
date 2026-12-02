package eti.lucasgomes.makalu.features.home.ui

import androidx.datastore.core.DataStore
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import eti.lucasgomes.makalu.components.dsl.UiText
import eti.lucasgomes.makalu.components.ext.withViewModelScope
import eti.lucasgomes.makalu.features.home.HomeClient
import eti.lucasgomes.makalu.features.home.R
import eti.lucasgomes.makalu.features.home.ui.model.CategoryUiState
import eti.lucasgomes.makalu.features.home.ui.model.HomeAction
import eti.lucasgomes.makalu.features.home.ui.model.HomeUiState
import eti.lucasgomes.makalu.features.home.ui.model.StoreUiState
import eti.lucasgomes.makalu.shared.navigation.Destination
import eti.lucasgomes.makalu.shared.navigation.Navigator
import eti.lucasgomes.makalu.shared.network.onError
import eti.lucasgomes.makalu.shared.network.onSuccess
import eti.lucasgomes.makalu.shared.settings.Settings
import eti.lucasgomes.makalu.shared.settings.addressLabel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal class HomeViewModel(
    private val navigator: Navigator,
    private val homeClient: HomeClient,
    private val dataStore: DataStore<Settings>
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState = _uiState.asStateFlow()

    private var storesJob: Job? = null

    init {
        startLoading()
        viewModelScope.launch { fetchAddress() }
        viewModelScope.launch { fetchCategories() }
        loadStores()
    }

    fun onAction(action: HomeAction) {
        when (action) {
            HomeAction.RefreshStores -> onRefreshStores()
            is HomeAction.StoreClicked -> onStoreClicked(action.id)
            HomeAction.AuthClicked -> onAuthClicked()
            HomeAction.AuthDialogDismissed -> onAuthDialogDismissed()
            is HomeAction.CategoryClicked -> onCategoryClicked(action.index)
            HomeAction.AddressClicked -> onAddressClicked()
        }
    }

    private suspend fun fetchAddress() {
        homeClient.getSelfAddress().onSuccess { response ->
            dataStore.updateData { settings ->
                settings.copy(
                    addressId = response.id,
                    addressName = addressLabel(response.street, response.number)
                )
            }
        }
        dataStore.data
            .map { it.addressName }
            .distinctUntilChanged()
            .collect { address ->
                if (address.isNullOrBlank()) {
                    _uiState.update { state ->
                        state.copy(
                            address = UiText.StringResource(R.string.add_a_delivery_address),
                            isAddressLoading = false
                        )
                    }
                } else {
                    _uiState.update { state ->
                        state.copy(isAddressLoading = false, address = UiText.PlainText(address))
                    }
                }
            }
    }

    private suspend fun fetchCategories() {
        homeClient.getCategories().onError {
            _uiState.update { state -> state.copy(isFiltersLoading = false) }
        }.onSuccess {
            _uiState.update { state ->
                state.copy(
                    isFiltersLoading = false,
                    categories = it.map { category ->
                        CategoryUiState(
                            category.id,
                            UiText.PlainText(category.description),
                            false
                        )
                    }
                )
            }
        }
    }

    private fun startLoading() {
        _uiState.update { state ->
            state.copy(
                isAddressLoading = true,
                isFiltersLoading = true,
                isStoresLoading = true,
                stores = listOf(StoreUiState.Loading)
            )
        }
    }

    private fun loadStores() {
        storesJob?.cancel()
        storesJob = viewModelScope.launch { fetchStores() }
    }

    private suspend fun fetchStores() {
        homeClient.getStores(_uiState.value.selectedCategoriesIds).onError {
            _uiState.update { state ->
                state.copy(
                    stores = listOf(StoreUiState.NoContent),
                    isStoresLoading = false
                )
            }
        }.onSuccess {
            if (it.isEmpty()) {
                _uiState.update { state ->
                    state.copy(
                        stores = listOf(StoreUiState.NoContent),
                        isStoresLoading = false
                    )
                }
                return@onSuccess
            }
            _uiState.update { state ->
                state.copy(
                    stores = it.map { store ->
                        StoreUiState.Data(
                            store.id,
                            store.name,
                            store.categories.joinToString(", ") { category ->
                                category.description
                            },
                            logoId = store.logoImageId,
                            coverId = store.coverImageId
                        )
                    },
                    isStoresLoading = false
                )
            }
        }
    }

    private fun onRefreshStores() {
        _uiState.update { state -> state.copy(isStoresLoading = true) }
        loadStores()
    }

    private fun onStoreClicked(id: Long) = withViewModelScope {
        navigator.navigate(Destination.Screen.Store(id))
    }

    private fun onAuthClicked() = withViewModelScope {
        _uiState.update { state -> state.copy(isAuthDialogVisible = false) }
        navigator.navigate(Destination.Screen.Login)
    }

    private fun onAuthDialogDismissed() = withViewModelScope {
        _uiState.update { state -> state.copy(isAuthDialogVisible = false) }
    }

    private fun onCategoryClicked(index: Int) {
        val list = _uiState.value.categories.toMutableList()
        list[index] = list[index].copy(isSelected = list[index].isSelected.not())
        _uiState.update { state -> state.copy(categories = list, isStoresLoading = true) }
        loadStores()
    }

    private fun onAddressClicked() = withViewModelScope {
        navigator.navigate(Destination.Screen.Address())
    }
}
