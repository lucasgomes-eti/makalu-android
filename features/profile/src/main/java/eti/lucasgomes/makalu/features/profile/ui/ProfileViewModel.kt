package eti.lucasgomes.makalu.features.profile.ui

import android.net.Uri
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import eti.lucasgomes.makalu.components.CameraCaptureManager
import eti.lucasgomes.makalu.components.R as ComponentsR
import eti.lucasgomes.makalu.components.dsl.UiText
import eti.lucasgomes.makalu.components.ext.withViewModelScope
import eti.lucasgomes.makalu.features.profile.ProfileClient
import eti.lucasgomes.makalu.features.profile.model.ProfileAction
import eti.lucasgomes.makalu.shared.PROFILE_PIC_TEMP_FILE_PREFIX
import eti.lucasgomes.makalu.shared.navigation.Destination
import eti.lucasgomes.makalu.shared.navigation.Navigator
import eti.lucasgomes.makalu.shared.navigation.OSNavigation
import eti.lucasgomes.makalu.shared.network.LogoutUseCase
import eti.lucasgomes.makalu.shared.network.onError
import eti.lucasgomes.makalu.shared.network.onSuccess
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class ProfileViewModel(
    private val logoutUseCase: LogoutUseCase,
    private val profileClient: ProfileClient,
    private val navigator: Navigator,
    private val cameraCaptureManager: CameraCaptureManager,
    private val osNavigation: OSNavigation
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState = _uiState.asStateFlow()

    init {
        onInitialFetch()
    }

    fun onAction(action: ProfileAction) {
        when (action) {
            ProfileAction.LogoutClicked -> onLogoutClicked()

            ProfileAction.ErrorDismiss -> onErrorDismiss()

            ProfileAction.LogoutDialogDismissed -> onLogoutDialogDismissed()

            ProfileAction.LogoutConfirmed -> onLogoutConfirmed()

            ProfileAction.ProfileImageClicked -> onProfileImageClicked()

            is ProfileAction.CameraImageTaken -> onCameraImageTaken(action.isImageSaved)

            is ProfileAction.GalleryImageObtained -> onGalleryImageObtained(action.uri)

            ProfileAction.GoToSystemSettingsClicked -> onGoToSystemSettingsClicked()

            ProfileAction.ImagePickerDismissed -> onImagePickerDismissed()

            ProfileAction.PermissionDeniedDialogDismissed -> onPermissionDeniedDialogDismissed()

            is ProfileAction.PermissionLauncherResultReceived -> onPermissionLauncherResultReceived(
                action.isGranted,
                action.launchCamera
            )

            is ProfileAction.CroppedImageReceived -> onCroppedImageReceived(action.uri)
        }
    }

    private fun onLogoutClicked() = withViewModelScope {
        _uiState.update { state -> state.copy(isLogoutDialogVisible = true) }
    }

    private fun onErrorDismiss() = withViewModelScope {
        _uiState.update { state -> state.copy(generalError = UiText.Empty) }
    }

    private fun onInitialFetch() = withViewModelScope {
        _uiState.update { state -> state.copy(isLoading = true) }
        profileClient.getSelfProfile().onError {
            _uiState.update { state ->
                state.copy(
                    isLoading = false,
                    generalError = UiText.PlainText(it.formatedMessage)
                )
            }
        }.onSuccess { response ->
            _uiState.update { state ->
                state.copy(
                    isLoading = false,
                    name = response.name,
                    email = response.email,
                    phoneNumber = response.phoneNumber,
                    imageId = response.profileImageId
                )
            }
        }
    }

    private fun onLogoutDialogDismissed() = withViewModelScope {
        _uiState.update { state -> state.copy(isLogoutDialogVisible = false) }
    }

    private fun onLogoutConfirmed() = withViewModelScope {
        _uiState.update { state -> state.copy(isLogoutDialogVisible = false) }
        logoutUseCase()
    }

    private fun onProfileImageClicked() = withViewModelScope {
        _uiState.update { state -> state.copy(isImagePickerVisible = true) }
    }

    private fun onCameraImageTaken(isImageSaved: Boolean) = withViewModelScope {
        if (!isImageSaved) return@withViewModelScope
        val uri = cameraCaptureManager.imageUri
        if (uri == null) {
            showCameraError(ComponentsR.string.camera_photo_lost)
        } else {
            openImagePreview(uri.toString())
        }
    }

    private fun showCameraError(@StringRes message: Int) {
        _uiState.update { state ->
            state.copy(isImagePickerVisible = false, generalError = UiText.StringResource(message))
        }
    }

    private fun onGalleryImageObtained(uri: Uri?) = withViewModelScope {
        if (uri != null) openImagePreview(uri.toString())
    }

    private suspend fun openImagePreview(uri: String) {
        _uiState.update { state -> state.copy(isImagePickerVisible = false) }
        navigator.navigate(Destination.Screen.ImagePreview(uri))
    }

    private fun onCroppedImageReceived(uri: Uri) = withViewModelScope {
        _uiState.update { state -> state.copy(imageUploadLoading = true) }
        uploadImage(uri)
    }

    private suspend fun uploadImage(outUri: Uri) {
        profileClient.uploadImage(outUri).onError {
            _uiState.update { state ->
                state.copy(
                    imageUploadLoading = false,
                    generalError = UiText.PlainText(it.formatedMessage)
                )
            }
        }.onSuccess {
            _uiState.update { state ->
                state.copy(
                    imageUploadLoading = false,
                    imageId = it.id
                )
            }
        }
    }

    private fun onGoToSystemSettingsClicked() = withViewModelScope {
        _uiState.update { state -> state.copy(isPermissionDeniedDialogVisible = false) }
        osNavigation.openApplicationSettings()
    }

    private fun onImagePickerDismissed() = withViewModelScope {
        _uiState.update { state -> state.copy(isImagePickerVisible = false) }
    }

    private fun onPermissionDeniedDialogDismissed() = withViewModelScope {
        _uiState.update { state -> state.copy(isPermissionDeniedDialogVisible = false) }
    }

    private fun onPermissionLauncherResultReceived(
        isGranted: Boolean,
        launchCamera: (Uri) -> Unit
    ) = withViewModelScope {
        if (isGranted) {
            val isCameraLaunched = cameraCaptureManager.capture(PROFILE_PIC_TEMP_FILE_PREFIX) {
                launchCamera(it)
            }
            if (!isCameraLaunched) showCameraError(ComponentsR.string.camera_unavailable)
        } else {
            _uiState.update { state -> state.copy(isPermissionDeniedDialogVisible = true) }
        }
    }
}
