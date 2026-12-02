package eti.lucasgomes.makalu.features.home.ui.model

internal sealed interface HomeAction {
    data object RefreshStores : HomeAction
    data class StoreClicked(val id: Long) : HomeAction
    data class CategoryClicked(val index: Int) : HomeAction

    data object AddressClicked : HomeAction
}
