package eti.lucasgomes.features.store.ui

import androidx.lifecycle.ViewModel
import eti.lucasgomes.features.store.StoreClient
import eti.lucasgomes.features.store.model.MenuItemResponse
import eti.lucasgomes.features.store.ui.model.MenuItemUiState
import eti.lucasgomes.features.store.ui.model.StoreAction
import eti.lucasgomes.features.store.ui.model.StoreUiState
import eti.lucasgomes.makalu.components.dsl.UiText
import eti.lucasgomes.makalu.components.ext.withViewModelScope
import eti.lucasgomes.makalu.shared.model.StoreResponse
import eti.lucasgomes.makalu.shared.navigation.Destination
import eti.lucasgomes.makalu.shared.navigation.Navigator
import eti.lucasgomes.makalu.shared.network.MakaluError
import eti.lucasgomes.makalu.shared.network.Resource
import eti.lucasgomes.makalu.shared.network.onSuccess
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

internal class StoreViewModel(
    private val id: Long,
    private val client: StoreClient,
    private val navigator: Navigator
) : ViewModel() {

    private val _uiState = MutableStateFlow(StoreUiState(id))
    val uiState: StateFlow<StoreUiState> = _uiState.asStateFlow()

    init {
        onInitialFetch()
    }

    fun onAction(action: StoreAction) {
        when (action) {
            StoreAction.OnDismissError -> onDismissError()
            StoreAction.NavigateBackClicked -> onNavigateBackClicked()
            is StoreAction.MenuItemClicked -> onMenuItemClicked(action.id)
            StoreAction.CartClicked -> onCartClicked()
        }
    }

    private fun onInitialFetch() = withViewModelScope {
        _uiState.update { state -> state.copy(isLoading = true) }
        val error = coroutineScope {
            val storeError = async { client.getStore(id).onSuccess(::showStore).errorOrNull() }
            val menuError = async { client.getMenuItems(id).onSuccess(::showMenu).errorOrNull() }
            storeError.await() ?: menuError.await()
        }
        _uiState.update { state ->
            state.copy(
                isLoading = false,
                generalError = error?.let { UiText.PlainText(it.formatedMessage) }
                    ?: state.generalError
            )
        }
    }

    private fun showStore(response: StoreResponse) {
        _uiState.update { state ->
            state.copy(
                name = UiText.PlainText(response.name),
                coverImageId = response.coverImageId,
                deliveryFee = response.deliveryFee
            )
        }
    }

    private fun showMenu(response: List<MenuItemResponse>) {
        _uiState.update { state ->
            state.copy(
                menuItems = response.groupBy { it.category }.mapValues { (_, values) ->
                    values.map { itemResponse ->
                        MenuItemUiState(
                            id = itemResponse.id,
                            category = itemResponse.category,
                            name = itemResponse.name,
                            price = itemResponse.price,
                            imageId = itemResponse.imageId
                        )
                    }
                }
            )
        }
    }

    private fun Resource<*>.errorOrNull(): MakaluError? = (this as? Resource.Error)?.error

    private fun onDismissError() = withViewModelScope {
        _uiState.update { state -> state.copy(generalError = UiText.Empty) }
    }

    private fun onNavigateBackClicked() = withViewModelScope {
        navigator.navigateUp()
    }

    private fun onMenuItemClicked(menuItemId: Long) = withViewModelScope {
        navigator.navigate(Destination.Screen.MenuItem(storeId = id, menuItemId = menuItemId))
    }

    private fun onCartClicked() = withViewModelScope {
        navigator.navigate(Destination.Screen.Cart(storeId = id))
    }
}
