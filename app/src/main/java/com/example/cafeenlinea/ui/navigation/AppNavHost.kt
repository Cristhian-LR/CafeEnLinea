package com.example.cafeenlinea.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.cafeenlinea.ui.auth.biometric.BiometricLockView
import com.example.cafeenlinea.ui.auth.biometric.BiometricOfferDialog
import com.example.cafeenlinea.ui.auth.biometric.canUseBiometrics
import com.example.cafeenlinea.ui.auth.data.SessionPreferences
import com.example.cafeenlinea.ui.auth.view.LoginScreenView
import com.example.cafeenlinea.ui.auth.view.ForgotPasswordScreen
import com.example.cafeenlinea.ui.main.MainScreen
import com.example.cafeenlinea.ui.onboarding.data.OnboardingPreferences
import com.example.cafeenlinea.ui.onboarding.view.OnboardingView
import com.example.cafeenlinea.ui.auth.view.RegisterScreenView
import com.example.cafeenlinea.data.remote.ApiClient
import com.example.cafeenlinea.data.remote.SesionEvents
import android.widget.Toast
import com.example.cafeenlinea.R
import com.example.cafeenlinea.ui.admin.AdminScreen
import com.example.cafeenlinea.fcm.PushTokenManager
import com.example.cafeenlinea.ui.auth.view.BusinessRegisterScreenView
import com.example.cafeenlinea.ui.auth.viewmodel.BusinessRegisterViewModel
import com.example.cafeenlinea.ui.owner.view.OwnerMainScreen
import com.example.cafeenlinea.ui.theme.CafeEnLineaTheme
import com.example.cafeenlinea.ui.vendor.VendorMainScreen


object NavRoutes {
    const val ONBOARDING = "onboarding"
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val REGISTER_BUSINESS = "register_business"
    const val FORGOT_PASSWORD = "forgot_password"
    const val BIOMETRIC_LOCK = "biometric_lock"
    const val HOME = "home"
}

@Composable
fun AppNavHost(
    navController: NavHostController = rememberNavController()
) {
    val context = LocalContext.current
    val onboardingPreferences = remember { OnboardingPreferences(context) }
    val sessionPreferences = remember { SessionPreferences(context) }

    // Si el servidor ya no acepta la sesión (venció o se cerró al cambiar la
    // contraseña), se borra del teléfono y se regresa al login con un aviso.
    LaunchedEffect(Unit) {
        SesionEvents.expirada.collect {
            if (navController.currentDestination?.route == NavRoutes.LOGIN) return@collect
            sessionPreferences.clearSession()
            Toast.makeText(context, R.string.session_expired_toast, Toast.LENGTH_LONG).show()
            navController.navigate(NavRoutes.LOGIN) {
                popUpTo(navController.graph.id) { inclusive = true }
            }
        }
    }


    // El candado solo aplica si hay sesión, el usuario lo activó y el teléfono
    // todavía tiene biometría (si borró sus huellas, no se queda atrapado).
    val startDestination = when {
        sessionPreferences.isLoggedIn() &&
            sessionPreferences.isBiometricEnabled() &&
            canUseBiometrics(context) -> NavRoutes.BIOMETRIC_LOCK
        sessionPreferences.isLoggedIn() -> NavRoutes.HOME
        onboardingPreferences.hasCompletedOnboarding() -> NavRoutes.LOGIN
        else -> NavRoutes.ONBOARDING
    }

    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        composable(NavRoutes.ONBOARDING) {
            // El onboarding conserva su paleta original (no la clarita de adentro)
            CafeEnLineaTheme(softLight = false) {
                OnboardingView(
                    onFinishOnboarding = {
                        navController.navigate(NavRoutes.LOGIN) {
                            popUpTo(NavRoutes.ONBOARDING) { inclusive = true }
                        }
                    }
                )
            }
        }

        composable(NavRoutes.BIOMETRIC_LOCK) {
            BiometricLockView(
                onUnlocked = {
                    navController.navigate(NavRoutes.HOME) {
                        popUpTo(NavRoutes.BIOMETRIC_LOCK) { inclusive = true }
                    }
                },
                onUsePassword = {
                    navController.navigate(NavRoutes.LOGIN) {
                        popUpTo(NavRoutes.BIOMETRIC_LOCK) { inclusive = true }
                    }
                }
            )
        }

        // Login y registro terminan igual: ofrecer biometría (una vez) y entrar al Home.
        // popUpTo(LOGIN) saca del historial al login y, si venía de ahí, al registro.
        val goHome = {
            navController.navigate(NavRoutes.HOME) {
                popUpTo(NavRoutes.LOGIN) { inclusive = true }
            }
        }

        composable(NavRoutes.LOGIN) {
            AfterAuthentication(sessionPreferences, onDone = goHome) { onAuthenticated ->
                LoginScreenView(
                    onLoginSuccess = onAuthenticated,
                    onNavigateToRegister = { navController.navigate(NavRoutes.REGISTER) },
                    onForgotPassword = { navController.navigate(NavRoutes.FORGOT_PASSWORD) }
                )
            }
        }

        composable(NavRoutes.FORGOT_PASSWORD) {
            ForgotPasswordScreen(
                onBack = { navController.popBackStack() },
                onDone = {
                    Toast.makeText(context, R.string.forgot_done_toast, Toast.LENGTH_LONG).show()
                    navController.popBackStack()
                }
            )
        }

        composable(NavRoutes.REGISTER) {
            AfterAuthentication(sessionPreferences, onDone = goHome) { onAuthenticated ->
                RegisterScreenView(
                    onRegisterSuccess = onAuthenticated,
                    onBack = { navController.popBackStack() },
                    onRegisterBusiness = { navController.navigate(NavRoutes.REGISTER_BUSINESS) }
                )
            }
        }

        // El dueño registra su cafetería (queda en revisión hasta que la plataforma la aprueba)
        composable(NavRoutes.REGISTER_BUSINESS) {
            val businessViewModel: BusinessRegisterViewModel = viewModel(
                factory = viewModelFactory {
                    initializer {
                        BusinessRegisterViewModel(
                            cargarEscuelas = ApiClient::escuelas,
                            registrar = ApiClient::registrarMiCafeteria,
                            guardarSesion = { s -> sessionPreferences.saveSession(s.token, s.expiraEn, s.usuario) }
                        )
                    }
                }
            )
            AfterAuthentication(sessionPreferences, onDone = goHome) { onAuthenticated ->
                BusinessRegisterScreenView(
                    viewModel = businessViewModel,
                    onRegistered = onAuthenticated,
                    onBack = { navController.popBackStack() }
                )
            }
        }

        composable(NavRoutes.HOME) {
            // Con sesión: este teléfono recibe los push de la cuenta (se renueva en cada entrada)
            LaunchedEffect(Unit) { PushTokenManager.registrar(context) }
            val onLogout = {
                navController.navigate(NavRoutes.LOGIN) {
                    popUpTo(NavRoutes.HOME) { inclusive = true }
                }
            }
            // Cada rol ve su pantalla: el vendedor su tablero, el dueño su negocio,
            // la plataforma las cafeterías por aprobar y los alumnos el menú para pedir
            when {
                sessionPreferences.isPlatformAdmin() -> AdminScreen(onLogout = onLogout)
                sessionPreferences.isOwner() -> OwnerMainScreen(onLogout = onLogout)
                sessionPreferences.isVendor() -> VendorMainScreen(onLogout = onLogout)
                else -> MainScreen(onLogout = onLogout)
            }
        }
    }
}

/**
 * Envuelve una pantalla que inicia sesión (login o registro). Tras el primer
 * acceso con contraseña ofrece la biometría una sola vez y luego llama a [onDone].
 */
@Composable
private fun AfterAuthentication(
    sessionPreferences: SessionPreferences,
    onDone: () -> Unit,
    content: @Composable (onAuthenticated: () -> Unit) -> Unit
) {
    val context = LocalContext.current
    var showBiometricOffer by remember { mutableStateOf(false) }

    fun finishBiometricOffer(enable: Boolean) {
        sessionPreferences.markBiometricOffered()
        sessionPreferences.setBiometricEnabled(enable)
        showBiometricOffer = false
        onDone()
    }

    content {
        if (canUseBiometrics(context) && !sessionPreferences.wasBiometricOffered()) {
            showBiometricOffer = true
        } else {
            onDone()
        }
    }

    if (showBiometricOffer) {
        BiometricOfferDialog(
            onAccept = { finishBiometricOffer(enable = true) },
            onDecline = { finishBiometricOffer(enable = false) }
        )
    }
}
