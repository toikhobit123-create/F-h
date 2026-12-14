package com.example.ui.components

import android.graphics.SurfaceTexture
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.view.Surface
import android.view.TextureView
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.model.UnitOnBoard
import com.example.ui.theme.AccentGold
import com.example.ui.theme.AccentIce
import com.example.ui.theme.BgDeep
import com.example.ui.theme.BorderGoldMuted
import com.example.ui.theme.CinzelFontFamily
import com.example.ui.theme.GameRadius
import com.example.ui.theme.GameSpacing
import com.example.ui.theme.PlusJakartaSansFamily
import com.example.ui.theme.SurfaceBase
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private class MordekaiserVideoPlayerHolder {
    var mediaPlayer: MediaPlayer? = null
    var surface: Surface? = null
    var isPrepared: Boolean = false
    var isDisposed: Boolean = false

    fun releasePlayer() {
        isPrepared = false
        val player = mediaPlayer
        mediaPlayer = null
        if (player != null) {
            runCatching { player.setOnPreparedListener(null) }
            runCatching { player.setOnCompletionListener(null) }
            runCatching { player.setOnErrorListener(null) }
            runCatching { player.setOnVideoSizeChangedListener(null) }
            runCatching {
                if (player.isPlaying) {
                    player.stop()
                }
            }
            runCatching { player.reset() }
            runCatching { player.release() }
        }
        val boundSurface = surface
        surface = null
        runCatching { boundSurface?.release() }
    }

    fun dispose() {
        isDisposed = true
        releasePlayer()
    }
}

internal fun mordekaiserLevelUpVideoRes(unit: UnitOnBoard): Int? {
    if (unit.template.id != "card_mordekaiser") return null
    return when {
        unit.isLevel3 -> R.raw.mordekaiser_lv3_up
        unit.isLeveledUp -> R.raw.mordekaiser_lv2_up
        else -> null
    }
}

internal fun shouldPlayMordekaiserLevelUpVideo(unit: UnitOnBoard): Boolean =
    mordekaiserLevelUpVideoRes(unit) != null

@Composable
fun MordekaiserLevelUpVideoOverlay(
    unit: UnitOnBoard,
    onDismiss: () -> Unit,
    onVideoError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnDismiss by rememberUpdatedState(onDismiss)
    val currentOnVideoError by rememberUpdatedState(onVideoError)
    val isLevel3 = unit.isLevel3
    val videoResId = mordekaiserLevelUpVideoRes(unit) ?: R.raw.mordekaiser_lv2_up

    val revealAlpha = remember(unit.instanceId, isLevel3) { Animatable(0f) }
    var videoAspectRatio by remember(unit.instanceId, isLevel3) {
        mutableFloatStateOf(if (isLevel3) 852f / 480f else 1920f / 886f)
    }
    var isVideoPlaying by remember(unit.instanceId, isLevel3) { mutableStateOf(false) }

    val holder = remember(unit.instanceId, isLevel3) { MordekaiserVideoPlayerHolder() }

    LaunchedEffect(unit.instanceId, isLevel3) {
        revealAlpha.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 220)
        )
    }

    DisposableEffect(lifecycleOwner, holder) {
        val observer = LifecycleEventObserver { _, event ->
            val player = holder.mediaPlayer ?: return@LifecycleEventObserver
            when (event) {
                Lifecycle.Event.ON_PAUSE -> {
                    runCatching {
                        if (holder.isPrepared && player.isPlaying) {
                            player.pause()
                        }
                    }
                }
                Lifecycle.Event.ON_RESUME -> {
                    runCatching {
                        if (holder.isPrepared && !holder.isDisposed && !player.isPlaying) {
                            player.start()
                        }
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            holder.dispose()
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .zIndex(88f)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        BgDeep.copy(alpha = 0.96f),
                        Color(0xFF040D10).copy(alpha = 0.98f),
                        BgDeep.copy(alpha = 0.96f)
                    )
                )
            )
            .safeDrawingPadding()
            .graphicsLayer { alpha = revealAlpha.value }
            .testTag("champion_level_up_overlay")
            .clickable(onClick = { currentOnDismiss() }),
        contentAlignment = Alignment.Center
    ) {
        val safeRatio = videoAspectRatio.coerceIn(0.6f, 3.0f)
        val availWidth = (maxWidth - 20.dp).coerceAtLeast(220.dp)
        val availHeight = (maxHeight - 168.dp).coerceAtLeast(140.dp)
        val videoWidth = if (availWidth / availHeight > safeRatio) {
            availHeight * safeRatio
        } else {
            availWidth
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = GameSpacing.sm),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(GameSpacing.md)
        ) {
            Surface(
                shape = RoundedCornerShape(GameRadius.badge),
                color = SurfaceElevated,
                border = BorderStroke(1.dp, BorderGoldMuted)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = GameSpacing.md, vertical = GameSpacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(GameSpacing.xs)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.StarOutline,
                        contentDescription = null,
                        tint = AccentGold,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = stringResource(
                            if (isLevel3) R.string.mordekaiser_level_up_lv3_badge
                            else R.string.mordekaiser_level_up_badge
                        ),
                        fontFamily = PlusJakartaSansFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = AccentGold
                    )
                }
            }

            Box(
                modifier = Modifier
                    .width(videoWidth)
                    .aspectRatio(safeRatio)
                    .clip(RoundedCornerShape(GameRadius.panel))
                    .background(SurfaceBase)
                    .border(1.5.dp, AccentGold, RoundedCornerShape(GameRadius.panel))
                    .testTag("mordekaiser_level_up_video_overlay"),
                contentAlignment = Alignment.Center
            ) {
                if (!isVideoPlaying) {
                    AsyncDrawableImage(
                        resId = if (isLevel3) R.drawable.img_mordekaiser_lv3 else R.drawable.img_mordekaiser_lv2,
                        contentDescription = stringResource(
                            if (isLevel3) R.string.mordekaiser_level_up_lv3_video_desc
                            else R.string.mordekaiser_level_up_video_desc
                        ),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer { alpha = 0.45f }
                    )
                }

                AndroidView(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("mordekaiser_level_up_video_surface"),
                    factory = { viewContext ->
                        TextureView(viewContext).apply {
                            isOpaque = false
                            surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                                override fun onSurfaceTextureAvailable(
                                    surfaceTexture: SurfaceTexture,
                                    width: Int,
                                    height: Int
                                ) {
                                    if (holder.isDisposed) return
                                    try {
                                        holder.surface?.release()
                                        val videoSurface = Surface(surfaceTexture)
                                        holder.surface = videoSurface

                                        val player = MediaPlayer().apply {
                                            setAudioAttributes(
                                                AudioAttributes.Builder()
                                                    .setContentType(AudioAttributes.CONTENT_TYPE_MOVIE)
                                                    .setUsage(AudioAttributes.USAGE_GAME)
                                                    .build()
                                            )
                                            val afd = context.resources.openRawResourceFd(videoResId)
                                            afd.use { descriptor ->
                                                setDataSource(
                                                    descriptor.fileDescriptor,
                                                    descriptor.startOffset,
                                                    descriptor.length
                                                )
                                            }
                                            setSurface(videoSurface)
                                            isLooping = false
                                            setOnVideoSizeChangedListener { _, vw, vh ->
                                                if (vw > 0 && vh > 0) {
                                                    videoAspectRatio = vw.toFloat() / vh.toFloat()
                                                }
                                            }
                                            setOnPreparedListener { mp ->
                                                if (holder.isDisposed) return@setOnPreparedListener
                                                holder.isPrepared = true
                                                isVideoPlaying = true
                                                mp.start()
                                            }
                                            setOnCompletionListener {
                                                if (!holder.isDisposed) {
                                                    currentOnDismiss()
                                                }
                                            }
                                            setOnErrorListener { _, _, _ ->
                                                if (!holder.isDisposed) {
                                                    currentOnVideoError()
                                                }
                                                true
                                            }
                                            prepareAsync()
                                        }
                                        holder.mediaPlayer = player
                                    } catch (_: Throwable) {
                                        holder.releasePlayer()
                                        currentOnVideoError()
                                    }
                                }

                                override fun onSurfaceTextureSizeChanged(
                                    surfaceTexture: SurfaceTexture,
                                    width: Int,
                                    height: Int
                                ) = Unit

                                override fun onSurfaceTextureDestroyed(surfaceTexture: SurfaceTexture): Boolean {
                                    holder.releasePlayer()
                                    return true
                                }

                                override fun onSurfaceTextureUpdated(surfaceTexture: SurfaceTexture) = Unit
                            }
                        }
                    }
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = unit.template.name,
                    fontFamily = CinzelFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = TextPrimary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = if (isLevel3) {
                        "Vương Quốc Linh Hồn (Lv3) — Miễn Nhiễm Mọi Loại Sát Thương"
                    } else {
                        "Ác Quỷ Thiết Giáp Thức Tỉnh"
                    },
                    fontFamily = PlusJakartaSansFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.sp,
                    color = AccentIce,
                    textAlign = TextAlign.Center
                )
            }

            Surface(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(GameRadius.control))
                    .clickable(onClick = { currentOnDismiss() })
                    .testTag("mordekaiser_level_up_skip_button"),
                shape = RoundedCornerShape(GameRadius.control),
                color = SurfaceElevated.copy(alpha = 0.9f),
                border = BorderStroke(1.dp, BorderGoldMuted)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = GameSpacing.md, vertical = GameSpacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(GameSpacing.xs)
                ) {
                    Text(
                        text = stringResource(R.string.mordekaiser_level_up_skip),
                        fontFamily = PlusJakartaSansFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        color = TextSecondary
                    )
                    Icon(
                        imageVector = Icons.Outlined.SkipNext,
                        contentDescription = stringResource(R.string.mordekaiser_level_up_skip),
                        tint = AccentGold,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}
