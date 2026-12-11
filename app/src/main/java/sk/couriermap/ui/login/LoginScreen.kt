package sk.couriermap.ui.login

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import sk.couriermap.R
import sk.couriermap.data.auth.LoginError
import sk.couriermap.ui.common.BrandMark
import sk.couriermap.ui.theme.Corner
import sk.couriermap.ui.theme.CourierMapTheme

/** Room kept free under the form for the server line, so a short screen does not put one over the other. */
private val SERVER_LINE_SPACE = 80.dp

private val BRACKET_HEIGHT = 14.dp
private val BRACKET_RADIUS = 8.dp
private val BRACKET_STROKE = 1.5.dp

@Composable
fun LoginScreen(viewModel: LoginViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LoginContent(
        state = state,
        email = viewModel.email,
        password = viewModel.password,
        canSubmit = viewModel.canSubmit(),
        server = viewModel.server,
        onSubmit = viewModel::submit,
    )
}

@Composable
private fun LoginContent(
    state: LoginUiState,
    email: TextFieldState,
    password: TextFieldState,
    canSubmit: Boolean,
    server: String,
    onSubmit: () -> Unit,
) {
    var showPassword by rememberSaveable { mutableStateOf(false) }

    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(bottom = SERVER_LINE_SPACE),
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

        // Pinned to the bottom of the screen rather than the form: the keyboard covers it while typing.
        ServerFooter(
            text = if (server.isBlank()) stringResource(R.string.error_not_configured)
            else stringResource(R.string.login_server, server.substringAfter("://")),
            color = if (server.isBlank()) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 28.dp, vertical = 20.dp),
        )
    }
}

/** The server line under a rounded bracket that runs a little wider than the text and turns up at both ends. */
@Composable
private fun ServerFooter(text: String, color: Color, modifier: Modifier = Modifier) {
    val line = MaterialTheme.colorScheme.onSurface
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.width(IntrinsicSize.Max),
    ) {
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(BRACKET_HEIGHT),
        ) {
            val stroke = BRACKET_STROKE.toPx()
            val radius = BRACKET_RADIUS.toPx()
            val left = stroke / 2
            val right = size.width - stroke / 2
            val bottom = size.height - stroke / 2
            val bracket = Path().apply {
                moveTo(left, 0f)
                lineTo(left, bottom - radius)
                arcTo(Rect(left, bottom - 2 * radius, left + 2 * radius, bottom), 180f, -90f, false)
                lineTo(right - radius, bottom)
                arcTo(Rect(right - 2 * radius, bottom - 2 * radius, right, bottom), 90f, -90f, false)
                lineTo(right, 0f)
            }
            drawPath(bracket, line, style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        Text(
            text,
            style = MaterialTheme.typography.bodySmall,
            color = color,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 20.dp),
        )
    }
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
            email = TextFieldState("dispatcher@example.com"),
            password = TextFieldState(),
            canSubmit = true,
            server = "https://api.example.com",
            onSubmit = {},
        )
    }
}
