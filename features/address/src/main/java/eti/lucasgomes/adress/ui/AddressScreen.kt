package eti.lucasgomes.adress.ui

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.google.android.gms.maps.model.CameraPosition
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.rememberCameraPositionState
import eti.lucasgomes.adress.ui.model.AddressAction
import eti.lucasgomes.adress.ui.model.AddressUiState
import eti.lucasgomes.makalu.components.appBars.ConfigureTopBar
import eti.lucasgomes.makalu.components.banners.ErrorBanner
import eti.lucasgomes.makalu.components.buttons.ExpressiveLoadingButton
import eti.lucasgomes.makalu.components.dsl.UiText
import eti.lucasgomes.makalu.features.adress.R

private val LOCATION_PERMISSIONS = arrayOf(
    Manifest.permission.ACCESS_FINE_LOCATION,
    Manifest.permission.ACCESS_COARSE_LOCATION
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun AddressScreen(uiState: AddressUiState, onAction: (AddressAction) -> Unit) {
    val permissionLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions()
        ) { grants ->
            onAction(AddressAction.GetCurrentLocationClicked(grants.values.any { it }))
        }

    val locationSettingsLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.StartIntentSenderForResult()
        ) { result ->
            onAction(AddressAction.LocationSettingsResult(result.resultCode == Activity.RESULT_OK))
        }

    val context = LocalContext.current
    val activity = LocalActivity.current

    val cameraPositionState = rememberCameraPositionState()

    LaunchedEffect(uiState.locationSettingsResolution) {
        uiState.locationSettingsResolution?.let { resolution ->
            onAction(AddressAction.LocationSettingsPromptShown)
            locationSettingsLauncher.launch(IntentSenderRequest.Builder(resolution).build())
        }
    }

    LaunchedEffect(uiState.location) {
        uiState.location?.let { location ->
            cameraPositionState.position = CameraPosition.fromLatLngZoom(location, 17f)
        }
    }

    ConfigureTopBar(stringResource(R.string.delivery_address))
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (uiState.generalError != UiText.Empty) {
            ErrorBanner(uiState.generalError.asString()) {
                onAction(AddressAction.DismissError)
            }
        }
        AnimatedVisibility(visible = uiState.isLocationProvided) {
            Text(stringResource(R.string.tap_do_get_current_location))
        }
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .height(192.dp)
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Crossfade(targetState = uiState.isLocationProvided) { showMap ->
                    if (showMap) {
                        GoogleMap(
                            modifier = Modifier.fillMaxSize(),
                            cameraPositionState = cameraPositionState,
                            properties = MapProperties(),
                            uiSettings = MapUiSettings(
                                compassEnabled = false,
                                indoorLevelPickerEnabled = false,
                                mapToolbarEnabled = false,
                                myLocationButtonEnabled = false,
                                rotationGesturesEnabled = false,
                                scrollGesturesEnabled = false,
                                scrollGesturesEnabledDuringRotateOrZoom = false,
                                tiltGesturesEnabled = false,
                                zoomControlsEnabled = false,
                                zoomGesturesEnabled = false
                            )
                        ) {
                            uiState.marker?.let { marker -> Marker(state = marker) }
                        }
                    } else {
                        Text(stringResource(R.string.tap_do_get_current_location))
                    }
                }
                val overlayColor by animateColorAsState(
                    if (uiState.isLocationLoading) {
                        Color.Black.copy(
                            alpha = .2f
                        )
                    } else {
                        Color.Transparent
                    }
                )
                Box(
                    Modifier
                        .matchParentSize()
                        .background(overlayColor)
                        .clickable(
                            enabled = uiState.isLoading.not() && uiState.isLocationLoading.not(),
                            role = Role.Button,
                            onClick = {
                                val isGranted = LOCATION_PERMISSIONS.any {
                                    ContextCompat.checkSelfPermission(context, it) ==
                                        PackageManager.PERMISSION_GRANTED
                                }
                                val shouldShowRationale =
                                    activity != null && LOCATION_PERMISSIONS.any {
                                        ActivityCompat.shouldShowRequestPermissionRationale(
                                            activity,
                                            it
                                        )
                                    }
                                when {
                                    isGranted -> onAction(
                                        AddressAction.GetCurrentLocationClicked(true)
                                    )

                                    shouldShowRationale -> onAction(
                                        AddressAction.PermissionRationaleRequested
                                    )

                                    else -> permissionLauncher.launch(LOCATION_PERMISSIONS)
                                }
                            }
                        )
                )
                if (uiState.isLocationLoading) {
                    LoadingIndicator()
                }
            }
        }
        AnimatedVisibility(visible = uiState.locationError != UiText.Empty) {
            Text(uiState.locationError.asString(), color = colorScheme.error)
        }
        TextField(
            label = { Text(stringResource(R.string.zip_code)) },
            modifier = Modifier.fillMaxWidth(),
            value = uiState.zipCode.text,
            onValueChange = { onAction(AddressAction.ZipCodeChanged(it)) },
            enabled = uiState.isLoading.not(),
            isError = uiState.zipCode.hasError,
            supportingText = if (uiState.zipCode.hasError) {
                { Text(uiState.zipCode.error.asString()) }
            } else {
                null
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.NumberPassword,
                imeAction = ImeAction.Next,
                capitalization = KeyboardCapitalization.Words
            )
        )
        TextField(
            label = { Text(stringResource(R.string.street)) },
            modifier = Modifier.fillMaxWidth(),
            value = uiState.street.text,
            onValueChange = { onAction(AddressAction.StreetChanged(it)) },
            enabled = uiState.isLoading.not(),
            isError = uiState.street.hasError,
            supportingText = if (uiState.street.hasError) {
                { Text(uiState.street.error.asString()) }
            } else {
                null
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Text,
                imeAction = ImeAction.Next,
                capitalization = KeyboardCapitalization.Words
            )
        )
        TextField(
            label = { Text(stringResource(R.string.number)) },
            modifier = Modifier.fillMaxWidth(),
            value = uiState.number.text,
            onValueChange = { onAction(AddressAction.NumberChanged(it)) },
            enabled = uiState.isLoading.not(),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Next,
                capitalization = KeyboardCapitalization.Words
            )
        )
        TextField(
            label = { Text(stringResource(R.string.complement)) },
            modifier = Modifier.fillMaxWidth(),
            value = uiState.complement.text,
            onValueChange = { onAction(AddressAction.ComplementChanged(it)) },
            enabled = uiState.isLoading.not(),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Text,
                imeAction = ImeAction.Done,
                capitalization = KeyboardCapitalization.Words
            ),
            keyboardActions = KeyboardActions(onDone = {
                onAction(AddressAction.SaveAddressClicked)
            })
        )
        ExpressiveLoadingButton(
            isLoading = uiState.isLoading,
            onClick = { onAction(AddressAction.SaveAddressClicked) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(stringResource(R.string.save_address))
        }
    }

    if (uiState.isPermissionDeniedDialogVisible) {
        LocationPermissionDeniedDialog(
            onDismissRequest = { onAction(AddressAction.PermissionDeniedDismissed) },
            onGoToSystemSettings = { onAction(AddressAction.GoToSystemSettingsClicked) }
        )
    }

    if (uiState.isPermissionRationaleDialogVisible) {
        LocationPermissionRationaleDialog(
            onDismissRequest = { onAction(AddressAction.PermissionRationaleDismissed) },
            onContinue = {
                onAction(AddressAction.PermissionRationaleDismissed)
                permissionLauncher.launch(LOCATION_PERMISSIONS)
            }
        )
    }
}

@Composable
fun LocationPermissionDeniedDialog(onDismissRequest: () -> Unit, onGoToSystemSettings: () -> Unit) {
    AlertDialog(
        icon = {
            Icon(painterResource(eti.lucasgomes.makalu.components.R.drawable.close), null)
        },
        title = {
            Text(stringResource(R.string.location_permission_denied))
        },
        text = {
            Text(stringResource(R.string.please_grant_the_location_permission))
        },
        onDismissRequest = onDismissRequest,
        confirmButton = {
            TextButton(onClick = onGoToSystemSettings) {
                Text(
                    stringResource(eti.lucasgomes.makalu.components.R.string.go_to_system_settings)
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismissRequest,
                colors = ButtonDefaults.textButtonColors(contentColor = colorScheme.onSurface)
            ) {
                Text(stringResource(eti.lucasgomes.makalu.components.R.string.dismiss))
            }
        }
    )
}

@Composable
private fun LocationPermissionRationaleDialog(
    onDismissRequest: () -> Unit,
    onContinue: () -> Unit
) {
    AlertDialog(
        title = {
            Text(stringResource(R.string.location_permission_rationale_title))
        },
        text = {
            Text(stringResource(R.string.location_permission_rationale_text))
        },
        onDismissRequest = onDismissRequest,
        confirmButton = {
            TextButton(onClick = onContinue) {
                Text(stringResource(R.string.continue_label))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismissRequest,
                colors = ButtonDefaults.textButtonColors(contentColor = colorScheme.onSurface)
            ) {
                Text(stringResource(eti.lucasgomes.makalu.components.R.string.dismiss))
            }
        }
    )
}
