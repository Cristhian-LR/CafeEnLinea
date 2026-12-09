package com.example.cafeenlinea.ui.auth.view

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material.icons.outlined.MarkEmailUnread
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.cafeenlinea.R
import com.example.cafeenlinea.ui.auth.model.PASSWORD_MIN_LENGTH
import com.example.cafeenlinea.ui.auth.model.requisitosPassword
import com.example.cafeenlinea.ui.designsystem.BotonPrimario
import com.example.cafeenlinea.ui.designsystem.BotonTexto
import com.example.cafeenlinea.ui.designsystem.CargaBoton
import com.example.cafeenlinea.ui.designsystem.Espacio
import com.example.cafeenlinea.ui.designsystem.Formas
import com.example.cafeenlinea.ui.designsystem.estado
import com.example.cafeenlinea.ui.profile.view.PrivacyView
import com.example.cafeenlinea.ui.profile.view.TermsView
import kotlinx.coroutines.delay

private const val LARGO_CODIGO = 6

/** Segundos antes de poder pedir otro código. */
private const val ESPERA_REENVIO = 60

/**
 * Paso 2 del registro de alumno y de dueño, en su propia pantalla: ya no se
 * muestra el formulario, solo el correo al que se mandó el código, las 6
 * casillas y el botón para crear la cuenta. Atrás regresa a los datos.
 */
@Composable
internal fun VerificarCorreoPantalla(
    textoEnviado: String,
    codigo: String,
    codigoError: String?,
    error: String?,
    cargando: Boolean,
    textoBoton: String,
    botonActivo: Boolean,
    onCodigo: (String) -> Unit,
    onReenviar: () -> Unit,
    onEditarDatos: () -> Unit,
    onVerificar: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    BackHandler(enabled = !cargando, onBack = onEditarDatos)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Espacio.xxl, vertical = Espacio.l)
    ) {
        IconButton(onClick = onEditarDatos, enabled = !cargando) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.cd_back), tint = colors.onBackground)
        }
        IndicadorPaso(paso = 2)
        Spacer(Modifier.height(Espacio.xl))

        VerificarCorreoContenido(
            titulo = stringResource(R.string.verify_title),
            textoEnviado = textoEnviado,
            codigo = codigo,
            codigoError = codigoError,
            cargando = cargando,
            onCodigo = onCodigo,
            onReenviar = onReenviar,
            onEditarDatos = onEditarDatos,
            onListo = onVerificar
        )

        error?.let {
            Spacer(Modifier.height(Espacio.s))
            Text(it, color = colors.error, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        }

        Spacer(Modifier.height(Espacio.xl))
        BotonPrimario(
            onClick = onVerificar,
            enabled = botonActivo,
            colors = authButtonColors(),
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) {
            if (cargando) CargaBoton()
            else Text(textoBoton, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium)
        }
        Spacer(Modifier.height(Espacio.l))
    }
}

/**
 * Lo que comparten los tres registros (alumno, dueño y vendedor): ícono, título,
 * a qué correo se mandó, las 6 casillas del código y los botones de reenviar
 * (con espera) y de cambiar los datos.
 */
@Composable
internal fun VerificarCorreoContenido(
    titulo: String,
    textoEnviado: String,
    codigo: String,
    codigoError: String?,
    cargando: Boolean,
    onCodigo: (String) -> Unit,
    onReenviar: () -> Unit,
    onEditarDatos: () -> Unit,
    onListo: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    Column(modifier = modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(shape = CircleShape, color = colors.primaryContainer, modifier = Modifier.size(72.dp)) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Outlined.MarkEmailUnread,
                    contentDescription = null,
                    tint = colors.onPrimaryContainer,
                    modifier = Modifier.size(36.dp)
                )
            }
        }
        Spacer(Modifier.height(Espacio.l))
        Text(
            titulo,
            color = colors.onBackground,
            fontWeight = FontWeight.SemiBold,
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(Espacio.s))
        Text(
            textoEnviado,
            color = colors.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(Espacio.xl))

        CampoCodigo(
            codigo = codigo,
            onCodigo = onCodigo,
            conError = codigoError != null,
            enabled = !cargando,
            onListo = onListo
        )
        Spacer(Modifier.height(Espacio.s))
        Text(
            codigoError ?: stringResource(R.string.forgot_spam_hint),
            color = if (codigoError != null) colors.error else colors.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(Espacio.m))
        AccionesCodigo(cargando = cargando, onReenviar = onReenviar, onEditarDatos = onEditarDatos)
    }
}

/** Seis casillas para el código; por dentro es un solo campo numérico (se puede pegar). */
@Composable
private fun CampoCodigo(
    codigo: String,
    onCodigo: (String) -> Unit,
    conError: Boolean,
    enabled: Boolean,
    onListo: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val foco = remember { FocusRequester() }
    var enfocado by remember { mutableStateOf(false) }
    val descripcion = stringResource(R.string.forgot_code_label)
    LaunchedEffect(Unit) { runCatching { foco.requestFocus() } }

    BasicTextField(
        value = codigo,
        onValueChange = { onCodigo(it.filter(Char::isDigit).take(LARGO_CODIGO)) },
        enabled = enabled,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onListo() }),
        modifier = Modifier
            .fillMaxWidth()
            .focusRequester(foco)
            .onFocusChanged { enfocado = it.isFocused }
            .semantics { contentDescription = descripcion },
        decorationBox = {
            Row(horizontalArrangement = Arrangement.spacedBy(Espacio.s)) {
                repeat(LARGO_CODIGO) { i ->
                    val digito = codigo.getOrNull(i)
                    val actual = enfocado && i == codigo.length.coerceAtMost(LARGO_CODIGO - 1)
                    val borde = when {
                        conError -> colors.error
                        actual -> colors.primary
                        digito != null -> colors.onSurfaceVariant
                        else -> colors.outline
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                            .border(if (actual || conError) 2.dp else 1.dp, borde, Formas.mediana),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = digito?.toString() ?: "",
                            color = colors.onBackground,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    )
}

/** "Reenviar en 0:45" hasta que pase la espera, y "Cambiar correo o datos" debajo. */
@Composable
private fun AccionesCodigo(cargando: Boolean, onReenviar: () -> Unit, onEditarDatos: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    var restante by rememberSaveable { mutableIntStateOf(ESPERA_REENVIO) }
    LaunchedEffect(restante) {
        if (restante > 0) {
            delay(1000)
            restante--
        }
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        BotonTexto(
            onClick = {
                onReenviar()
                restante = ESPERA_REENVIO
            },
            enabled = !cargando && restante == 0
        ) {
            Text(
                if (restante > 0) stringResource(R.string.verify_resend_in, "%d:%02d".format(restante / 60, restante % 60))
                else stringResource(R.string.forgot_resend),
                color = if (restante > 0) colors.onSurfaceVariant else colors.primary
            )
        }
        BotonTexto(onClick = onEditarDatos, enabled = !cargando) {
            Text(stringResource(R.string.register_edit_data), color = colors.primary)
        }
    }
}

/** "Paso 1 de 2" arriba del título del registro. */
@Composable
internal fun IndicadorPaso(paso: Int, total: Int = 2) {
    Text(
        stringResource(R.string.register_step, paso, total),
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Medium,
        style = MaterialTheme.typography.labelLarge
    )
}

/** Requisitos de la contraseña: se ponen en verde con palomita conforme se cumplen. */
@Composable
internal fun RequisitosPasswordVista(password: String) {
    val r = requisitosPassword(password)
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Requisito(stringResource(R.string.password_req_length, PASSWORD_MIN_LENGTH), r.largo)
        Requisito(stringResource(R.string.password_req_letter), r.letra)
        Requisito(stringResource(R.string.password_req_number), r.numero)
    }
}

@Composable
private fun Requisito(texto: String, cumple: Boolean) {
    val color = if (cumple) MaterialTheme.estado.exito else MaterialTheme.colorScheme.onSurfaceVariant
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            if (cumple) Icons.Filled.CheckCircle else Icons.Outlined.Circle,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(14.dp)
        )
        Spacer(Modifier.width(Espacio.xs))
        Text(texto, color = color, style = MaterialTheme.typography.bodySmall)
    }
}

/**
 * Casilla obligatoria "He leído y acepto los Términos y condiciones y el Aviso de
 * privacidad", como en cualquier app: sin marcarla no se puede crear la cuenta.
 * Los dos nombres se pueden tocar y abren el texto completo.
 */
@Composable
internal fun CasillaTerminos(
    aceptado: Boolean,
    onAceptadoChange: (Boolean) -> Unit,
    mostrarError: Boolean,
    enabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .toggleable(
                    value = aceptado,
                    enabled = enabled,
                    role = Role.Checkbox,
                    onValueChange = onAceptadoChange
                )
        ) {
            // El Row ya cambia el valor: la casilla solo se dibuja
            Checkbox(checked = aceptado, onCheckedChange = null, enabled = enabled)
            Spacer(Modifier.width(Espacio.s))
            AceptarTerminos(texto = R.string.legal_accept_checkbox, alineacion = TextAlign.Start)
        }
        if (mostrarError && !aceptado) {
            Text(
                stringResource(R.string.legal_accept_required),
                color = colors.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(start = Espacio.xl)
            )
        }
    }
}

/**
 * "Al continuar, aceptas los Términos y condiciones y el Aviso de privacidad":
 * los dos nombres se pueden tocar y abren el texto completo encima del registro.
 */
@Composable
internal fun AceptarTerminos(
    texto: Int = R.string.legal_accept,
    modifier: Modifier = Modifier,
    alineacion: TextAlign = TextAlign.Center
) {
    val colors = MaterialTheme.colorScheme
    var abierto by remember { mutableStateOf<String?>(null) }
    val terminos = stringResource(R.string.profile_terms)
    val aviso = stringResource(R.string.profile_privacy)
    val completo = stringResource(texto, terminos, aviso)
    val estiloEnlace = TextLinkStyles(
        SpanStyle(color = colors.primary, fontWeight = FontWeight.SemiBold, textDecoration = TextDecoration.Underline)
    )
    val anotado = buildAnnotatedString {
        append(completo)
        listOf(terminos to "terminos", aviso to "privacidad").forEach { (parte, cual) ->
            val inicio = completo.indexOf(parte)
            if (inicio >= 0) {
                addLink(LinkAnnotation.Clickable(cual, estiloEnlace) { abierto = cual }, inicio, inicio + parte.length)
            }
        }
    }
    Text(
        anotado,
        color = colors.onSurfaceVariant,
        style = MaterialTheme.typography.bodySmall,
        textAlign = alineacion,
        modifier = modifier.fillMaxWidth()
    )

    abierto?.let { cual ->
        Dialog(
            onDismissRequest = { abierto = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(modifier = Modifier.fillMaxSize(), color = colors.background) {
                if (cual == "terminos") TermsView(onBack = { abierto = null })
                else PrivacyView(onBack = { abierto = null })
            }
        }
    }
}
