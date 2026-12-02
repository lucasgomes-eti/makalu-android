package eti.lucasgomes.makalu.features.auth.registration.ui

import android.net.Uri
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import eti.lucasgomes.makalu.components.CameraCaptureManager
import eti.lucasgomes.makalu.components.R as ComponentsR
import eti.lucasgomes.makalu.components.dsl.UiText
import eti.lucasgomes.makalu.components.ext.withViewModelScope
import eti.lucasgomes.makalu.features.auth.AuthClient
import eti.lucasgomes.makalu.features.auth.R
import eti.lucasgomes.makalu.features.auth.login.model.LoginRequest
import eti.lucasgomes.makalu.features.auth.registration.model.RegisterRequest
import eti.lucasgomes.makalu.features.auth.registration.model.RegistrationAction
import eti.lucasgomes.makalu.features.auth.registration.model.RegistrationUiState
import eti.lucasgomes.makalu.shared.MAX_PASSWORD_LENGTH
import eti.lucasgomes.makalu.shared.MIN_PASSWORD_LENGTH
import eti.lucasgomes.makalu.shared.PROFILE_PIC_TEMP_FILE_PREFIX
import eti.lucasgomes.makalu.shared.REGEX_EMAIL
import eti.lucasgomes.makalu.shared.REGEX_PASSWORD
import eti.lucasgomes.makalu.shared.navigation.Destination
import eti.lucasgomes.makalu.shared.navigation.NavOptions
import eti.lucasgomes.makalu.shared.navigation.Navigator
import eti.lucasgomes.makalu.shared.navigation.OSNavigation
import eti.lucasgomes.makalu.shared.navigation.PopUpToOptions
import eti.lucasgomes.makalu.shared.network.onError
import eti.lucasgomes.makalu.shared.network.onSuccess
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class RegistrationViewModel(
    private val navigator: Navigator,
    private val cameraCaptureManager: CameraCaptureManager,
    private val osNavigation: OSNavigation,
    private val authClient: AuthClient
) : ViewModel() {

    private val _uiState = MutableStateFlow(RegistrationUiState())
    val uiState = _uiState.asStateFlow()

    fun onAction(action: RegistrationAction) {
        when (action) {
            RegistrationAction.ProfileImageClicked -> onProfileImageClicked()

            RegistrationAction.ImagePickerDismissed -> onImagePickerDismissed()

            is RegistrationAction.GalleryImageObtained -> onGalleryImageObtained(action.uri)

            is RegistrationAction.CameraImageTaken -> onCameraImageTaken(action.isImageSaved)

            is RegistrationAction.PermissionLauncherResultReceived ->
                onPermissionLauncherResultReceived(action.isGranted, action.launchCamera)

            RegistrationAction.GoToSystemSettingsClicked -> onGoToSystemSettingsClicked()

            RegistrationAction.PermissionDeniedDialogDismissed ->
                onPermissionDeniedDialogDismissed()

            is RegistrationAction.EmailChanged -> onEmailChanged(action.text)

            is RegistrationAction.NameChanged -> onNameChanged(action.text)

            is RegistrationAction.PhoneNumberChanged -> onPhoneNumberChanged(action.text)

            is RegistrationAction.PasswordChanged -> onPasswordChanged(action.text)

            RegistrationAction.ShowPasswordClicked -> onShowPasswordClicked()

            is RegistrationAction.PasswordConfirmationChanged -> onPasswordConfirmationChanged(
                action.text
            )

            RegistrationAction.CreateAccountClicked -> onCreateAccountClicked()

            RegistrationAction.DismissError -> onDismissError()

            is RegistrationAction.CroppedImageReceived -> onCroppedImageReceived(action.uri)
        }
    }

    private fun onProfileImageClicked() = withViewModelScope {
        _uiState.update { state -> state.copy(isImagePickerVisible = true) }
    }

    private fun onImagePickerDismissed() = withViewModelScope {
        _uiState.update { state -> state.copy(isImagePickerVisible = false) }
    }

    private fun onGalleryImageObtained(uri: Uri?) = withViewModelScope {
        if (uri != null) openImagePreview(uri.toString())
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

    private suspend fun openImagePreview(uri: String) {
        _uiState.update { state -> state.copy(isImagePickerVisible = false) }
        navigator.navigate(Destination.Screen.ImagePreview(uri))
    }

    private fun onCroppedImageReceived(uri: Uri) = withViewModelScope {
        _uiState.update { state -> state.copy(profileImage = uri) }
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

    private fun onGoToSystemSettingsClicked() = withViewModelScope {
        _uiState.update { state -> state.copy(isPermissionDeniedDialogVisible = false) }
        osNavigation.openApplicationSettings()
    }

    private fun onPermissionDeniedDialogDismissed() = withViewModelScope {
        _uiState.update { state -> state.copy(isPermissionDeniedDialogVisible = false) }
    }

    private fun onNameChanged(text: String) = withViewModelScope {
        if (text.length > MAX_NAME_LENGTH) {
            return@withViewModelScope
        }

        _uiState.update { state ->
            state.copy(
                name = state.name.copy(
                    text = text,
                    error = UiText.Empty
                )
            )
        }
    }

    private fun onEmailChanged(text: String) = withViewModelScope {
        if (text.length > MAX_EMAIL_LENGTH) {
            return@withViewModelScope
        }

        _uiState.update { state ->
            state.copy(
                email = state.email.copy(
                    text = text,
                    error = UiText.Empty
                )
            )
        }
    }

    private fun onPhoneNumberChanged(text: String) = withViewModelScope {
        if (text.length > MAX_PHONE_NUMBER_LENGTH) {
            return@withViewModelScope
        }

        _uiState.update { state ->
            state.copy(
                phoneNumber = state.phoneNumber.copy(
                    text = text,
                    error = UiText.Empty
                )
            )
        }
    }

    private fun onPasswordChanged(text: String) = withViewModelScope {
        if (text.length > MAX_PASSWORD_LENGTH) {
            return@withViewModelScope
        }

        _uiState.update { state ->
            state.copy(
                password = state.password.copy(
                    text = text,
                    error = UiText.Empty
                ),
                passwordConfirmation = state.passwordConfirmation.copy(error = UiText.Empty)
            )
        }
    }

    private fun onShowPasswordClicked() = withViewModelScope {
        _uiState.update { state -> state.copy(isPasswordVisible = state.isPasswordVisible.not()) }
    }

    private fun onPasswordConfirmationChanged(text: String) = withViewModelScope {
        if (text.length > MAX_PASSWORD_LENGTH) {
            return@withViewModelScope
        }

        _uiState.update { state ->
            state.copy(
                passwordConfirmation = state.passwordConfirmation.copy(
                    text = text,
                    error = UiText.Empty
                ),
                password = state.password.copy(error = UiText.Empty)
            )
        }
    }

    private fun onCreateAccountClicked() = withViewModelScope {
        if (_uiState.value.isLoading) return@withViewModelScope
        _uiState.update { state -> state.copy(isLoading = true) }
        withValidUiState {
            register(it)
        }
    }

    private fun onDismissError() = withViewModelScope {
        _uiState.update { state -> state.copy(generalError = UiText.Empty) }
    }

    private suspend fun register(request: RegisterRequest) {
        authClient.register(request).onError {
            _uiState.update { state ->
                state.assignFieldErrors(it.fieldErrors)
                    .copy(generalError = UiText.PlainText(it.formatedMessage), isLoading = false)
            }
        }.onSuccess {
            onRegisterSuccess(request)
        }
    }

    private suspend fun onRegisterSuccess(request: RegisterRequest) {
        authClient.login(LoginRequest(request.email, request.password)).onError {
            _uiState.update { state ->
                state.copy(
                    generalError = UiText.StringResource(R.string.account_created_but_login_failed),
                    isLoading = false
                )
            }
            delay(5.seconds)
            navigator.navigateUp()
        }.onSuccess {
            _uiState.value.profileImage?.let { uri ->
                _uiState.update { state -> state.copy(imageUploadLoading = true) }
                authClient.uploadImage(uri).onError {
                    _uiState.update { state ->
                        state.copy(
                            generalError = UiText.StringResource(
                                R.string.profile_image_upload_failed,
                                listOf(it.formatedMessage)
                            ),
                            imageUploadLoading = false
                        )
                    }
                    delay(5.seconds)
                    navigateToHome()
                }.onSuccess {
                    _uiState.update { state -> state.copy(imageUploadLoading = false) }
                    navigateToHome()
                }
            } ?: navigateToHome()
        }
    }

    private suspend fun navigateToHome() {
        _uiState.update { state -> state.copy(generalError = UiText.Empty, isLoading = false) }
        navigator.navigate(
            Destination.Graph.Root,
            NavOptions(
                popUpTo = PopUpToOptions(
                    Destination.Graph.Auth,
                    inclusive = true
                )
            )
        )
    }

    private suspend fun withValidUiState(block: suspend (RegisterRequest) -> Unit) {
        val state = uiState.value
        val isStateValid =
            isNameValid(state.name.text) and
                isEmailValid(state.email.text.trim()) and
                isPhoneNumberValid(state.phoneNumber.text) and
                isPasswordValid(
                    state.password.text,
                    state.passwordConfirmation.text
                )

        if (isStateValid) {
            block(buildRegisterRequest(state))
        } else {
            _uiState.update { state -> state.copy(isLoading = false) }
        }
    }

    private fun isNameValid(name: String): Boolean {
        if (name.isBlank()) {
            _uiState.update { state ->
                state.copy(
                    isLoading = false,
                    name = state.name.copy(error = UiText.StringResource(R.string.name_is_required))
                )
            }
            return false
        }
        return true
    }

    private fun isEmailValid(email: String): Boolean {
        if (email.isBlank()) {
            _uiState.update { state ->
                state.copy(
                    isLoading = false,
                    email = state.email.copy(
                        error = UiText.StringResource(R.string.email_is_required)
                    )
                )
            }
            return false
        }
        if (email.matches(REGEX_EMAIL).not()) {
            _uiState.update { state ->
                state.copy(
                    isLoading = false,
                    email = state.email.copy(
                        error = UiText.StringResource(R.string.email_must_have_valid_format)
                    )
                )
            }
            return false
        }
        return true
    }

    private fun isPhoneNumberValid(phoneNumber: String): Boolean {
        if (phoneNumber.isBlank()) {
            _uiState.update { state ->
                state.copy(
                    isLoading = false,
                    phoneNumber = state.phoneNumber.copy(
                        error = UiText.StringResource(R.string.phone_number_is_required)
                    )
                )
            }
            return false
        }

        return true
    }

    private fun isPasswordValid(password: String, passwordConfirmation: String): Boolean {
        if (password.isBlank()) {
            _uiState.update { state ->
                state.copy(
                    isLoading = false,
                    password = state.password.copy(
                        error = UiText.StringResource(R.string.password_is_required)
                    )
                )
            }
            return false
        }
        if (password.length < MIN_PASSWORD_LENGTH) {
            _uiState.update { state ->
                state.copy(
                    isLoading = false,
                    password = state.password.copy(
                        error = UiText.StringResource(
                            R.string.password_must_have_at_least_characters,
                            listOf(MIN_PASSWORD_LENGTH)
                        )
                    )
                )
            }
            return false
        }
        if (password.matches(REGEX_PASSWORD).not()) {
            _uiState.update { state ->
                state.copy(
                    isLoading = false,
                    password = state.password.copy(
                        error = UiText.StringResource(
                            R.string.password_must_have_letters_and_numbers
                        )
                    )
                )
            }
            return false
        }

        if (password != passwordConfirmation) {
            val error = UiText.StringResource(R.string.passwords_do_not_match)
            _uiState.update { state ->
                state.copy(
                    isLoading = false,
                    password = state.password.copy(error = error),
                    passwordConfirmation = state.passwordConfirmation.copy(error = error)
                )
            }
            return false
        }

        return true
    }

    private fun buildRegisterRequest(state: RegistrationUiState): RegisterRequest = RegisterRequest(
        name = state.name.text,
        email = state.email.text.trim(),
        phoneNumber = state.phoneNumber.text,
        password = state.password.text
    )

    companion object {
        private const val MAX_NAME_LENGTH = 120
        private const val MAX_EMAIL_LENGTH = 120
        private const val MAX_PHONE_NUMBER_LENGTH = 15
    }
}
