package com.gai.assistant.ui.components

import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.gai.assistant.R
import com.gai.assistant.speech.VoiceInput
import com.gai.assistant.ui.glass.GlassSurface
import com.gai.assistant.ui.theme.LocalDesign
import com.gai.assistant.util.AppIcons

/** The app logo, rendered from the same layers as the launcher icon. */
@Composable
fun GAiLogo(variant: String, size: Dp, modifier: Modifier = Modifier) {
    val v = AppIcons.byId(variant)
    Box(
        modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.3f)),
        contentAlignment = Alignment.Center,
    ) {
        Image(painterResource(v.bg), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        // Adaptive icon layers are 108dp with a 72dp visible area → scale up 1.5×.
        Image(painterResource(v.fg), null, Modifier.requiredSize(size * 1.45f))
    }
}

@Composable
fun rememberHaptic(enabled: Boolean): () -> Unit {
    val view = LocalView.current
    val on by rememberUpdatedState(enabled)
    return remember(view) {
        fun() {
            if (on) {
                view.performHapticFeedback(
                    if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.CONFIRM
                    else HapticFeedbackConstants.KEYBOARD_TAP
                )
            }
        }
    }
}

/** Text field + mic + send, with live transcription while listening. */
@Composable
fun AskBar(
    text: String,
    onTextChange: (String) -> Unit,
    onSend: () -> Unit,
    voice: VoiceInput,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester = remember { FocusRequester() },
) {
    val speech = voice.controller
    val listening = speech.listening
    val cs = MaterialTheme.colorScheme
    GlassSurface(modifier, shape = LocalDesign.current.bar) {
        Column(Modifier.animateContentSize()) {
            AnimatedVisibility(visible = listening) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 20.dp, top = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    VoiceLevel(speech.level)
                    Spacer(Modifier.width(12.dp))
                    val heard = speech.partial
                    Text(
                        heard.ifBlank { stringResource(R.string.listening) },
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (heard.isBlank()) cs.onSurfaceVariant else cs.onSurface,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Row(Modifier.padding(6.dp), verticalAlignment = Alignment.Bottom) {
                TextField(
                    value = text,
                    onValueChange = {
                        // Typing instead of speaking: drop the voice session.
                        if (speech.listening) speech.cancel()
                        onTextChange(it)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(focusRequester)
                        .onFocusChanged { if (it.isFocused && speech.listening) speech.cancel() },
                    placeholder = { Text(stringResource(R.string.ask_hint)) },
                    maxLines = 6,
                    textStyle = MaterialTheme.typography.bodyLarge,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Send,
                    ),
                    keyboardActions = KeyboardActions(onSend = { onSend() }),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        disabledContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        disabledIndicatorColor = Color.Transparent,
                    ),
                )
                MicButton(listening, speech.level, onClick = voice.toggle)
                AnimatedVisibility(
                    visible = text.isNotBlank() && !listening,
                    enter = scaleIn() + fadeIn(),
                    exit = scaleOut() + fadeOut(),
                ) {
                    FilledIconButton(
                        onClick = onSend,
                        modifier = Modifier
                            .padding(start = 2.dp)
                            .size(48.dp),
                    ) {
                        Icon(Icons.Rounded.ArrowUpward, stringResource(R.string.send))
                    }
                }
            }
        }
    }
}

@Composable
fun MicButton(listening: Boolean, level: Float, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val pulse by animateFloatAsState(if (listening) 1f + level * 0.45f else 1f, label = "pulse")
    Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
        if (listening) {
            Box(
                Modifier
                    .size(48.dp)
                    .graphicsLayer {
                        scaleX = pulse
                        scaleY = pulse
                    }
                    .background(cs.primary.copy(alpha = 0.22f), CircleShape)
            )
        }
        IconButton(
            onClick = onClick,
            colors = if (listening) IconButtonDefaults.filledIconButtonColors()
            else IconButtonDefaults.iconButtonColors(),
        ) {
            Icon(
                if (listening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                stringResource(if (listening) R.string.stop else R.string.voice_input),
            )
        }
    }
}

@Composable
fun VoiceLevel(level: Float) {
    val l by animateFloatAsState(level, label = "level")
    val color = MaterialTheme.colorScheme.primary
    Row(
        Modifier.height(20.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        listOf(0.55f, 1f, 0.75f, 0.9f).forEach { k ->
            Box(
                Modifier
                    .width(4.dp)
                    .fillMaxHeight(0.25f + 0.75f * (l * k).coerceIn(0f, 1f))
                    .background(color, CircleShape)
            )
        }
    }
}

@Composable
fun GlassChip(text: String, icon: ImageVector? = null, onClick: () -> Unit) {
    GlassSurface(shape = LocalDesign.current.chip) {
        Row(
            Modifier
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                Icon(icon, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 240.dp),
            )
        }
    }
}

