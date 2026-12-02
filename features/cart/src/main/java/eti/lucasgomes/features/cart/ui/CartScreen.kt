package eti.lucasgomes.features.cart.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import eti.lucasgomes.features.cart.R
import eti.lucasgomes.makalu.components.CardItem
import eti.lucasgomes.makalu.components.ItemCard
import eti.lucasgomes.makalu.components.appBars.ConfigureTopBar
import eti.lucasgomes.makalu.components.appBars.TopBarAction
import eti.lucasgomes.makalu.components.banners.ErrorBanner
import eti.lucasgomes.makalu.components.buttons.ExpressiveLoadingButton
import eti.lucasgomes.makalu.components.buttons.ExpressiveLoadingTextButton
import eti.lucasgomes.makalu.components.dsl.UiText
import eti.lucasgomes.makalu.components.format.formatMoney

@Composable
internal fun CartScreen(uiState: CartUiState, onAction: (CartAction) -> Unit) {
    ConfigureTopBar(
        stringResource(R.string.cart_title),
        navigationActions = listOf(
            TopBarAction(
                painterResource(R.drawable.delete),
                contentDescription = stringResource(R.string.cart_delete_all_items)
            ) {
                onAction(CartAction.DeleteAllItemsClicked)
            }
        )
    )

    when (uiState) {
        CartUiState.Empty -> EmptyCart()

        is CartUiState.Error -> ErrorBanner(uiState.generalError.asString())

        CartUiState.Loading -> LoadingState()

        is CartUiState.Data -> CartList(
            uiState,
            onRemoveClicked = { onAction(CartAction.RemoveItemClicked(it)) },
            onMakeOrderClicked = { onAction(CartAction.MakeOrderClicked) },
            onDismissError = { onAction(CartAction.DismissError) }
        )
    }
}

@Composable
private fun CartList(
    uiState: CartUiState.Data,
    onRemoveClicked: (cartItemId: Long) -> Unit,
    onMakeOrderClicked: () -> Unit,
    onDismissError: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (uiState.generalError != UiText.Empty) {
            item { ErrorBanner(uiState.generalError.asString(), onDismissError) }
        }
        item { Text(stringResource(R.string.cart_items), style = typography.titleLarge) }
        items(uiState.items) { item ->
            CartItem(item, isRemoveEnabled = !uiState.isMakingOrder) { onRemoveClicked(item.id) }
        }
        item { Text(stringResource(R.string.cart_address), style = typography.titleLarge) }
        item {
            CardItem(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(80.dp),
                headlineContent = {
                    Text(uiState.address.asString(), style = typography.bodyLarge)
                },
                trailingContent = {
                    Row {
                        Spacer(Modifier.width(16.dp))
                        Icon(
                            painterResource(R.drawable.location),
                            contentDescription = stringResource(R.string.cart_location_icon),
                            modifier = Modifier
                                .size(40.dp)
                                .background(Color(0xFFE1F5FE), CircleShape)
                                .padding(8.dp),
                            tint = Color(0xFF01579B)
                        )
                    }
                }
            )
        }
        item { Text(stringResource(R.string.cart_total), style = typography.titleLarge) }
        item {
            CardItem(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(80.dp),
                headlineContent = {
                    Text(
                        formatMoney(uiState.totalPrice),
                        style = typography.bodyLarge
                    )
                },
                supportingContent = {
                    Text(
                        stringResource(
                            R.string.cart_delivery_fee,
                            formatMoney(uiState.deliveryFee)
                        ),
                        style = typography.labelMedium
                    )
                },
                trailingContent = {
                    Row {
                        Spacer(Modifier.width(16.dp))
                        Icon(
                            painterResource(R.drawable.money),
                            contentDescription = stringResource(R.string.cart_money_icon),
                            modifier = Modifier
                                .size(40.dp)
                                .background(Color(0xFFE8F5E9), CircleShape)
                                .padding(8.dp),
                            tint = Color(0xFF1B5E20)
                        )
                    }
                }
            )
        }
        item {
            ExpressiveLoadingButton(
                modifier = Modifier
                    .fillMaxWidth(),
                onClick = onMakeOrderClicked,
                isLoading = uiState.isMakingOrder,
                enabled = !uiState.isRemovingAnyItem
            ) {
                Text(stringResource(R.string.cart_make_order, formatMoney(uiState.totalPrice)))
            }
        }
    }
}

@Composable
private fun EmptyCart() {
    Column(
        modifier = Modifier
            .fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column {
            Icon(
                painterResource(R.drawable.shopping_cart_off),
                contentDescription = stringResource(R.string.cart_empty_icon),
                modifier = Modifier.size(128.dp),
                tint = colorScheme.primary
            )
            Text(stringResource(R.string.cart_empty))
        }
    }
}

@Composable
private fun LoadingState() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center
    ) {
        CircularProgressIndicator()
    }
}

@Composable
private fun LazyItemScope.CartItem(
    uiState: CartItemUiState,
    isRemoveEnabled: Boolean,
    onRemoveClicked: () -> Unit
) {
    ItemCard(
        name = uiState.name,
        imageUrl = uiState.imageUrl,
        price = uiState.price,
        notes = uiState.notes,
        configurations = uiState.configurations,
        modifier = Modifier.animateItem()
    ) {
        ExpressiveLoadingTextButton(
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.textButtonColors(contentColor = colorScheme.error),
            onClick = onRemoveClicked,
            isLoading = uiState.isRemoving,
            enabled = isRemoveEnabled
        ) {
            Text(stringResource(R.string.cart_remove_item))
        }
    }
}
