package eti.lucasgomes.makalu.features.auth.ui

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.foundation.text.input.maxLengthReject
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SecureTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import eti.lucasgomes.makalu.features.auth.R
import kotlinx.coroutines.flow.drop

@Composable
internal fun PasswordTextField(
    initialText: String,
    onTextChange: (String) -> Unit,
    label: String,
    isPasswordVisible: Boolean,
    onToggleVisibility: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    error: String? = null,
    imeAction: ImeAction = ImeAction.Done,
    maxLength: Int? = null,
    onDone: (() -> Unit)? = null
) {
    val state = rememberTextFieldState(initialText)
    val currentOnTextChange by rememberUpdatedState(onTextChange)
    val keyboardController = LocalSoftwareKeyboardController.current

    LaunchedEffect(state) {
        snapshotFlow { state.text.toString() }
            .drop(1)
            .collect { currentOnTextChange(it) }
    }

    SecureTextField(
        state = state,
        modifier = modifier,
        enabled = enabled,
        label = { Text(label) },
        leadingIcon = {
            Icon(
                painterResource(R.drawable.password),
                stringResource(R.string.accessibility_password_icon)
            )
        },
        trailingIcon = {
            IconButton(onClick = onToggleVisibility) {
                Crossfade(isPasswordVisible) { isVisible ->
                    if (isVisible) {
                        Icon(
                            painterResource(R.drawable.visibility_off),
                            stringResource(R.string.accessibility_hide_password_icon)
                        )
                    } else {
                        Icon(
                            painterResource(R.drawable.visibility),
                            stringResource(R.string.accessibility_show_password_icon)
                        )
                    }
                }
            }
        },
        supportingText = error?.let { { Text(it) } },
        isError = error != null,
        inputTransformation = maxLength?.let { InputTransformation.maxLengthReject(it) },
        textObfuscationMode = if (isPasswordVisible) {
            TextObfuscationMode.Visible
        } else {
            TextObfuscationMode.RevealLastTyped
        },
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Password,
            imeAction = imeAction
        ),
        onKeyboardAction = onDone?.let { done ->
            KeyboardActionHandler {
                keyboardController?.hide()
                done()
            }
        }
    )
}
