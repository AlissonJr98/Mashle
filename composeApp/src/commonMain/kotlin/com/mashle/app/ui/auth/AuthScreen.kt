package com.mashle.app.ui.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mashle.app.domain.security.GoogleSignInController
import com.mashle.app.domain.security.UnavailableGoogleSignInController
import com.mashle.app.ui.components.MashleLogoMark
import org.koin.compose.viewmodel.koinViewModel

// Paleta exata extraída da logo oficial do Mashle (Logo.jfif)
private val LogoBgSlate = Color(0xFF293237)
private val LogoBgDeep = Color(0xFF1D2428)
private val LogoCardSurface = Color(0xFF21292E)
private val LogoMintNeon = Color(0xFF7CE7AA)
private val LogoMintSoft = Color(0xFFC4FADF)
private val LogoTextPrimary = Color(0xFFF2F7F5)
private val LogoTextMuted = Color(0xFFA7B7B2)
private val LogoOnMint = Color(0xFF0E241A)

/**
 * Tela de autenticação obrigatória do Mashle, estilizada fielmente com as cores e a logo oficial:
 * fundo grafite-ardósia (#293237) integrado à logo e destaques em verde menta luminoso (#7CE7AA).
 */
@Composable
fun AuthScreen(
    onAuthSuccess: (onboardingCompleted: Boolean) -> Unit,
    googleSignInController: GoogleSignInController = UnavailableGoogleSignInController,
    viewModel: AuthViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.isAuthenticated) {
        if (state.isAuthenticated) {
            onAuthSuccess(viewModel.isOnboardingCompleted())
        }
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = LogoMintNeon,
        unfocusedBorderColor = LogoTextMuted.copy(alpha = 0.45f),
        focusedLabelColor = LogoMintNeon,
        unfocusedLabelColor = LogoTextMuted,
        cursorColor = LogoMintNeon,
        focusedTextColor = LogoTextPrimary,
        unfocusedTextColor = LogoTextPrimary,
        focusedPlaceholderColor = LogoTextMuted.copy(alpha = 0.7f),
        unfocusedPlaceholderColor = LogoTextMuted.copy(alpha = 0.7f),
        focusedSupportingTextColor = LogoTextMuted,
        unfocusedSupportingTextColor = LogoTextMuted,
        errorSupportingTextColor = Color(0xFFFFB4AB)
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(LogoBgSlate, LogoBgDeep)
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Spacer(modifier = Modifier.height(6.dp))

            // Logo oficial integrada sem borda ao fundo #293237
            MashleLogoMark(size = 116.dp, cornerRadius = 28.dp)

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Mashle",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = LogoTextPrimary
                )
                Text(
                    text = "Peso, medidas e conquistas em um só lugar — privado e sincronizado.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = LogoTextMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
            }

            // Cartão escuro elegante com borda sutil em menta
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = LogoCardSurface,
                border = BorderStroke(1.dp, LogoMintNeon.copy(alpha = 0.22f)),
                tonalElevation = 4.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Botão Google em destaque
                    OutlinedButton(
                        onClick = { viewModel.onGoogleSignInClick(googleSignInController) },
                        enabled = !state.isLoading,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, LogoMintNeon.copy(alpha = 0.55f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = LogoMintSoft
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AccountCircle,
                            contentDescription = null,
                            tint = LogoMintNeon
                        )
                        Spacer(modifier = Modifier.padding(horizontal = 5.dp))
                        Text(
                            text = "Continuar com Google",
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    // Divisor visual
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        HorizontalDivider(
                            modifier = Modifier.weight(1f),
                            color = LogoTextMuted.copy(alpha = 0.25f)
                        )
                        Text(
                            text = "ou com e-mail",
                            style = MaterialTheme.typography.labelMedium,
                            color = LogoTextMuted
                        )
                        HorizontalDivider(
                            modifier = Modifier.weight(1f),
                            color = LogoTextMuted.copy(alpha = 0.25f)
                        )
                    }

                    // Alternador Entrar / Criar conta
                    val chipColors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = LogoMintNeon.copy(alpha = 0.2f),
                        selectedLabelColor = LogoMintSoft,
                        labelColor = LogoTextMuted
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = state.mode == AuthMode.SIGN_IN,
                            onClick = { viewModel.onModeChange(AuthMode.SIGN_IN) },
                            label = { Text("Entrar") },
                            colors = chipColors,
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = state.mode == AuthMode.SIGN_IN,
                                selectedBorderColor = LogoMintNeon,
                                borderColor = LogoTextMuted.copy(alpha = 0.35f)
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = state.mode == AuthMode.SIGN_UP,
                            onClick = { viewModel.onModeChange(AuthMode.SIGN_UP) },
                            label = { Text("Criar conta") },
                            colors = chipColors,
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = state.mode == AuthMode.SIGN_UP,
                                selectedBorderColor = LogoMintNeon,
                                borderColor = LogoTextMuted.copy(alpha = 0.35f)
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (state.mode == AuthMode.SIGN_UP) {
                        OutlinedTextField(
                            value = state.nameInput,
                            onValueChange = viewModel::onNameChange,
                            label = { Text("Seu nome") },
                            placeholder = { Text("Ex.: Alisson") },
                            isError = state.nameError != null,
                            supportingText = state.nameError?.let { { Text(it) } },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = fieldColors,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Words,
                                imeAction = ImeAction.Next
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    OutlinedTextField(
                        value = state.emailInput,
                        onValueChange = viewModel::onEmailChange,
                        label = { Text("E-mail") },
                        placeholder = { Text("voce@exemplo.com") },
                        isError = state.emailError != null,
                        supportingText = state.emailError?.let { { Text(it) } },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Next
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = state.passwordInput,
                        onValueChange = viewModel::onPasswordChange,
                        label = { Text("Senha") },
                        isError = state.passwordError != null,
                        supportingText = state.passwordError?.let { { Text(it) } }
                            ?: if (state.mode == AuthMode.SIGN_UP) {
                                { Text("Mínimo de 6 caracteres") }
                            } else null,
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors,
                        visualTransformation = if (state.isPasswordVisible) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        trailingIcon = {
                            IconButton(onClick = viewModel::onTogglePasswordVisibility) {
                                Icon(
                                    imageVector = if (state.isPasswordVisible) {
                                        Icons.Filled.VisibilityOff
                                    } else {
                                        Icons.Filled.Visibility
                                    },
                                    contentDescription = if (state.isPasswordVisible) "Ocultar senha" else "Mostrar senha",
                                    tint = LogoTextMuted
                                )
                            }
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = if (state.mode == AuthMode.SIGN_UP) ImeAction.Next else ImeAction.Done
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (state.mode == AuthMode.SIGN_UP) {
                        OutlinedTextField(
                            value = state.confirmPasswordInput,
                            onValueChange = viewModel::onConfirmPasswordChange,
                            label = { Text("Confirmar senha") },
                            isError = state.confirmPasswordError != null,
                            supportingText = state.confirmPasswordError?.let { { Text(it) } },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = fieldColors,
                            visualTransformation = if (state.isPasswordVisible) {
                                VisualTransformation.None
                            } else {
                                PasswordVisualTransformation()
                            },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Done
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (state.mode == AuthMode.SIGN_IN) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(
                                enabled = !state.isLoading,
                                onClick = viewModel::onForgotPasswordClick,
                                colors = ButtonDefaults.textButtonColors(contentColor = LogoMintNeon)
                            ) {
                                Text("Esqueci minha senha")
                            }
                        }
                    }

                    state.infoMessage?.let { msg ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = LogoMintNeon.copy(alpha = 0.16f)
                            )
                        ) {
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodyMedium,
                                color = LogoMintSoft,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    state.generalError?.let { err ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = Color(0xFF5C1E22)
                            )
                        ) {
                            Text(
                                text = err,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFFFDAD6),
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    Button(
                        onClick = viewModel::onSubmitEmailAuth,
                        enabled = !state.isLoading,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = LogoMintNeon,
                            contentColor = LogoOnMint
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        if (state.isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = LogoOnMint
                            )
                        } else {
                            Text(
                                text = if (state.mode == AuthMode.SIGN_IN) "Entrar no Mashle" else "Criar minha conta",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
