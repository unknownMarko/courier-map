package sk.couriermap.ui.login

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import sk.couriermap.R
import sk.couriermap.data.auth.LoginError
import sk.couriermap.ui.common.BrandMark
import sk.couriermap.ui.theme.Corner
import sk.couriermap.ui.theme.DarkColors
import sk.couriermap.ui.theme.CourierMapTheme
import sk.couriermap.ui.theme.LightColors

private val SHEET_SHAPE = RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp)

@Composable
fun LoginScreen(viewModel: LoginViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val server by viewModel.server.collectAsStateWithLifecycle()
    val mapServer by viewModel.mapServer.collectAsStateWithLifecycle()
    LoginContent(
        state = state,
        email = viewModel.email,
        password = viewModel.password,
        canSubmit = viewModel.canSubmit(),
        server = server,
        mapServer = mapServer,
        onChangeServers = viewModel::changeServers,
        onSubmit = viewModel::submit,
    )
}

@Composable
private fun LoginContent(
    state: LoginUiState,
    email: TextFieldState,
    password: TextFieldState,
    canSubmit: Boolean,
    server: String?,
    mapServer: String?,
    onChangeServers: (String, String) -> ServerCheck,
    onSubmit: () -> Unit,
) {
    var showPassword by rememberSaveable { mutableStateOf(false) }
    var editingServer by rememberSaveable { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.inverseSurface),
    ) {
        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(SHEET_SHAPE)
                .background(MaterialTheme.colorScheme.background)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding()
                    .verticalScroll(rememberScrollState()),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .widthIn(max = 400.dp)
                        .padding(horizontal = 28.dp, vertical = 24.dp),
                ) {
                    BrandMark(size = 56.dp)
                    Spacer(Modifier.height(20.dp))
                    Text(
                        stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(40.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            state = email,
                            label = { Text(stringResource(R.string.login_email)) },
                            lineLimits = TextFieldLineLimits.SingleLine,
                            enabled = !state.submitting,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Email,
                                imeAction = ImeAction.Next,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .semantics { contentType = ContentType.Username + ContentType.EmailAddress },
                        )

                        OutlinedSecureTextField(
                            state = password,
                            label = { Text(stringResource(R.string.login_password)) },
                            enabled = !state.submitting,
                            textObfuscationMode = if (showPassword) TextObfuscationMode.Visible else TextObfuscationMode.RevealLastTyped,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Done,
                            ),
                            onKeyboardAction = { onSubmit() },
                            trailingIcon = {
                                IconButton(onClick = { showPassword = !showPassword }) {
                                    Icon(
                                        if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                        contentDescription = stringResource(
                                            if (showPassword) R.string.login_hide_password else R.string.login_show_password,
                                        ),
                                    )
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .semantics { contentType = ContentType.Password },
                        )

                        state.error?.let { error ->
                            Row(verticalAlignment = Alignment.Top) {
                                Icon(
                                    Icons.Outlined.ErrorOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(20.dp),
                                )
                                Text(
                                    loginErrorText(error),
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(start = 8.dp),
                                )
                            }
                        }

                        Button(
                            onClick = onSubmit,
                            enabled = canSubmit,
                            shape = Corner.control,
                            modifier = Modifier
                                .padding(top = 8.dp)
                                .fillMaxWidth()
                                .height(52.dp),
                        ) {
                            if (state.submitting) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.size(12.dp))
                                Text(stringResource(R.string.login_submitting))
                            } else {
                                Text(stringResource(R.string.login_submit), fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }

            IconButton(
                onClick = { editingServer = true },
                enabled = !state.submitting,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp),
            ) {
                Icon(Icons.Outlined.Dns, contentDescription = stringResource(R.string.login_change_server))
            }
        }

        ServerFooter(
            text = when {
                server == null -> ""
                server.isBlank() -> stringResource(R.string.error_not_configured)
                else -> stringResource(R.string.login_server, server.substringAfter("://"))
            },
            error = server?.isBlank() == true,
        )
    }

    if (editingServer) {
        ServerDialog(
            server = server.orEmpty(),
            mapServer = mapServer.orEmpty(),
            onSave = { api, map -> onChangeServers(api, map).also { if (it.valid) editingServer = false } },
            onDismiss = { editingServer = false },
        )
    }
}

@Composable
private fun ServerDialog(
    server: String,
    mapServer: String,
    onSave: (String, String) -> ServerCheck,
    onDismiss: () -> Unit,
) {
    val address = rememberTextFieldState(server)
    val mapAddress = rememberTextFieldState(mapServer)
    var refused by rememberSaveable { mutableStateOf<String?>(null) }
    var refusedMap by rememberSaveable { mutableStateOf<String?>(null) }
    val invalid = refused != null && refused == address.text.toString()
    val invalidMap = refusedMap != null && refusedMap == mapAddress.text.toString()
    val canSave = address.text.isNotBlank() && mapAddress.text.isNotBlank()
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }

    fun save() {
        if (!canSave) return
        val api = address.text.toString()
        val map = mapAddress.text.toString()
        val check = onSave(api, map)
        refused = api.takeUnless { check.api }
        refusedMap = map.takeUnless { check.map }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.server_dialog_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ServerField(
                    state = address,
                    label = stringResource(R.string.server_dialog_address),
                    invalid = invalid,
                    imeAction = ImeAction.Next,
                    onDone = {},
                    modifier = Modifier.focusRequester(focus),
                )
                ServerField(
                    state = mapAddress,
                    label = stringResource(R.string.server_dialog_map),
                    invalid = invalidMap,
                    imeAction = ImeAction.Done,
                    onDone = ::save,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = ::save, enabled = canSave, shape = Corner.control) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, shape = Corner.control) { Text(stringResource(R.string.action_cancel)) }
        },
        shape = Corner.surface,
    )
}

@Composable
private fun ServerField(
    state: TextFieldState,
    label: String,
    invalid: Boolean,
    imeAction: ImeAction,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        state = state,
        label = { Text(label) },
        placeholder = { Text(stringResource(R.string.server_dialog_placeholder)) },
        isError = invalid,
        supportingText = if (invalid) {
            { Text(stringResource(R.string.server_dialog_invalid)) }
        } else {
            null
        },
        lineLimits = TextFieldLineLimits.SingleLine,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.None,
            autoCorrectEnabled = false,
            keyboardType = KeyboardType.Uri,
            imeAction = imeAction,
        ),
        onKeyboardAction = { performDefault -> if (imeAction == ImeAction.Done) onDone() else performDefault() },
        modifier = modifier.fillMaxWidth(),
    )
}

@Composable
private fun ServerFooter(text: String, error: Boolean) {
    val errorColor = if (CourierMapTheme.dark) LightColors.error else DarkColors.error
    Text(
        text,
        style = MaterialTheme.typography.bodySmall,
        color = if (error) errorColor else MaterialTheme.colorScheme.inverseOnSurface.copy(alpha = 0.8f),
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 28.dp, vertical = 18.dp),
    )
}

@Composable
private fun loginErrorText(error: LoginError): String = when (error) {
    LoginError.NotConfigured -> stringResource(R.string.error_not_configured)
    LoginError.Unavailable -> stringResource(R.string.error_login_unavailable)
    LoginError.BadCredentials -> stringResource(R.string.error_bad_credentials)
    is LoginError.Failed -> stringResource(R.string.error_login_failed, error.status)
    LoginError.Unexpected -> stringResource(R.string.error_login_unexpected)
    is LoginError.ProfileFailed -> stringResource(R.string.error_profile_failed, error.status)
    LoginError.NoAccess -> stringResource(R.string.error_no_access)
    LoginError.NoDepot -> stringResource(R.string.error_no_depot)
}

@Preview
@Composable
private fun LoginPreview() {
    CourierMapTheme {
        LoginContent(
            state = LoginUiState(error = LoginError.BadCredentials),
            email = TextFieldState("dispecer@example.com"),
            password = TextFieldState(),
            canSubmit = true,
            server = "https://example.com",
            mapServer = "https://example.com",
            onChangeServers = { _, _ -> ServerCheck(api = true, map = true) },
            onSubmit = {},
        )
    }
}
