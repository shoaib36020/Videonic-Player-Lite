package com.videonic.lite

import androidx.compose.ui.draw.clipToBounds

import androidx.compose.ui.graphics.graphicsLayer

import android.Manifest
import android.content.ComponentName
import android.content.Intent
import android.app.Activity
import androidx.activity.result.IntentSenderRequest
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import android.os.storage.StorageManager
import android.content.ActivityNotFoundException
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.graphics.Color as AndroidColor
import androidx.compose.material3.ModalBottomSheet
import android.os.Environment
import android.os.StatFs
import android.provider.Settings
import android.net.Uri
import android.app.PictureInPictureParams
import android.media.AudioManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import android.provider.MediaStore
import android.content.ContentValues
import android.provider.DocumentsContract
import android.database.Cursor
import android.util.Rational
import android.widget.Toast
import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.luminance
import androidx.compose.foundation.Canvas
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.MediaItem
import androidx.media3.common.C
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.Player
import androidx.media3.common.PlaybackException
import androidx.media3.common.MimeTypes
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import com.videonic.lite.data.LocalLibrary
import com.videonic.lite.data.LocalVideo
import com.videonic.lite.data.LegacyRecycleBin
import com.videonic.lite.data.VideoRepository
import com.videonic.lite.ui.FeedbackScreen
import com.videonic.lite.player.VideonicPlaybackService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.util.Locale
import kotlin.math.abs

// VIDEONIC_PLAYER_V15_STABILITY_SHEETS_GESTURES
// VIDEONIC_UI_V7_PLAYLISTS_SETTINGS_FAVORITES_VAULT_TRASH
// VIDEONIC_QUALITY_UPDATE_V1
private val Accent: Color
    @Composable get() = MaterialTheme.colorScheme.primary
private val Pale = Color(0xFFF3F5FB)
private data class ThemeColorOption(
    val id:String,
    val label:String,
    val primary:Color,
    val darkPrimary:Color,
    val secondary:Color,
    val darkSecondary:Color,
    val swatchColors:List<Color> = listOf(primary,primary)
)
private val ThemeColorOptions = listOf(
    ThemeColorOption("red","Red",Color(0xFFE50914),Color(0xFFB91C1C),
        Color(0xFFB91C1C),Color(0xFFFF9A9E)),
    ThemeColorOption("blue","Blue",Color(0xFF2563EB),Color(0xFF82A9FF),
        Color(0xFF4F46E5),Color(0xFFA5B4FC)),
    ThemeColorOption("purple","Purple",Color(0xFF7C3AED),Color(0xFFC4A1FF),
        Color(0xFF9333EA),Color(0xFFD8B4FE)),
    ThemeColorOption("green","Green",Color(0xFF15803D),Color(0xFF63D88D),
        Color(0xFF0F766E),Color(0xFF5EEAD4)),
    ThemeColorOption("teal","Teal",Color(0xFF0F766E),Color(0xFF6DD6C9),
        Color(0xFF0369A1),Color(0xFF7DD3FC)),
    ThemeColorOption("sunset","Sunset",Color(0xFFE85D04),Color(0xFFFFAA6B),
        Color(0xFF9333EA),Color(0xFFCE9BFF),listOf(Color(0xFFF97316),Color(0xFF9333EA)))
)
private fun parseThemeHex(value:String):Int? {
    val digits=value.removePrefix("#")
    if(!digits.matches(Regex("[0-9A-Fa-f]{6}"))) return null
    return runCatching { AndroidColor.parseColor("#$digits") }.getOrNull()
}
private fun themeHex(color:Int):String=String.format(Locale.US,"#%06X",color and 0xFFFFFF)
private fun customThemeColorOption(hex:String):ThemeColorOption {
    val color=parseThemeHex(hex) ?: AndroidColor.parseColor("#F97316")
    val hsv=FloatArray(3)
    AndroidColor.colorToHSV(color,hsv)
    val darkPrimary=hsv.clone().apply {
        this[1]=(this[1]*.72f).coerceIn(.35f,.85f)
        this[2]=.88f
    }
    val secondary=hsv.clone().apply {
        this[0]=(this[0]+38f)%360f
        this[1]=(this[1]*.78f).coerceIn(.45f,.9f)
    }
    val darkSecondary=secondary.clone().apply {
        this[1]=(this[1]*.72f).coerceIn(.35f,.8f)
        this[2]=.84f
    }
    val primaryColor=Color(color)
    val secondaryColor=Color(AndroidColor.HSVToColor(secondary))
    return ThemeColorOption("custom","Custom",primaryColor,
        Color(AndroidColor.HSVToColor(darkPrimary)),secondaryColor,
        Color(AndroidColor.HSVToColor(darkSecondary)),listOf(primaryColor,secondaryColor))
}
// Text tones follow MaterialTheme, including System Dark mode.
private val Ink: Color
    @Composable get() = MaterialTheme.colorScheme.onBackground
private val Muted: Color
    @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant
private val Speeds = listOf(.25f,.5f,.75f,1f,1.25f,1.5f,1.75f,2f,2.5f,3f,4f)
// Only keep recently viewed thumbnail bitmaps; Android's MediaStore stays the
// authoritative source. This speeds subsequent scrolls without scanning files.
private object VideoThumbnailCache {
    private val cache=object: android.util.LruCache<String,Bitmap>(18*1024) {
        override fun sizeOf(key:String,value:Bitmap):Int=(value.byteCount/1024).coerceAtLeast(1)
    }
    fun get(key:String):Bitmap?=cache.get(key)?.takeUnless { it.isRecycled }
    fun put(key:String,bitmap:Bitmap) { if(!bitmap.isRecycled) cache.put(key,bitmap) }
}
private fun loadVideoThumbnail(context:Context,uri:Uri,width:Int,height:Int):Bitmap? {
    val resolver=context.contentResolver
    return if(Build.VERSION.SDK_INT>=Build.VERSION_CODES.Q) {
        resolver.loadThumbnail(uri,android.util.Size(width,height),null)
    } else {
        @Suppress("DEPRECATION")
        MediaStore.Video.Thumbnails.getThumbnail(
            resolver,
            android.content.ContentUris.parseId(uri),
            MediaStore.Video.Thumbnails.MINI_KIND,
            null
        )
    }
}
// A preference only: the active codec depends on the device, file, and available decoders.
private fun decoderModeLabel(mode:String):String=when(mode) {
    "hardware" -> "Hardware preferred"
    "software" -> "Software preferred"
    else -> "Automatic"
}

private fun appPrefsForFolderGrid(context:Context, fallback:Boolean):Boolean =
    context.getSharedPreferences("videonic",Context.MODE_PRIVATE).getBoolean("folder_grid_view",fallback)
// VIDEONIC_LIBRARY_POLISH_20261017
private fun resolutionLabel(width:Int,height:Int):String {
    if(width<=0 || height<=0) return "—"
    // Cinemascope video often has fewer than 1080 vertical pixels while
    // retaining 1920 pixels horizontally. Classify the stored frame by its
    // longer dimension rather than mislabelling a 1920×800 file as 720p.
    val longSide=maxOf(width,height)
    val shortSide=minOf(width,height)
    return when {
        longSide>=3800 || shortSide>=2160 -> "4K"
        longSide>=2500 || shortSide>=1440 -> "2K"
        longSide>=1900 || shortSide>=1080 -> "1080p"
        longSide>=1260 || shortSide>=720 -> "720p"
        longSide>=850 || shortSide>=480 -> "480p"
        else -> "${shortSide}p"
    }
}

// Resolution labels use the selected app accent consistently across screens.
@Composable
private fun qualityTint(width:Int,height:Int):Color = MaterialTheme.colorScheme.primary

@Composable
private fun QualityInline(width:Int,height:Int,fontSize: androidx.compose.ui.unit.TextUnit=12.sp) {
    Text(resolutionLabel(width,height),color=qualityTint(width,height),
        fontWeight=FontWeight.Bold,fontSize=fontSize,maxLines=1)
}

// Preserve the actual page hierarchy rather than dropping to the Me root.
private fun parentPage(page:String?):String?=when {
    page=="Theme" -> "Settings"
    page=="Decoder" -> "Settings"
    page?.startsWith("Playlist:")==true -> "Playlists"
    page in listOf("Privacy Policy","Terms of Use","Open Source Licenses","Permissions & Storage") -> "About"
    else -> null
}

private sealed class VideoFileMutation {
    data class Rename(val video:LocalVideo,val filename:String):VideoFileMutation()
    data class Delete(val videos:List<LocalVideo>):VideoFileMutation()
    data class Trash(val videos:List<LocalVideo>):VideoFileMutation()
}

private sealed class VideoMutationResult {
    data class Changed(val changedIds:Set<Long>):VideoMutationResult()
    data class ConsentRequired(val remaining:VideoFileMutation,val changedIds:Set<Long>):VideoMutationResult()
    data class Recoverable(val sender:android.content.IntentSender,val remaining:VideoFileMutation,
        val changedIds:Set<Long>):VideoMutationResult()
    data class DocumentPickerRequired(val rename:VideoFileMutation.Rename):VideoMutationResult()
    data class Failed(val error:Throwable,val changedIds:Set<Long>):VideoMutationResult()
}

private fun executeVideoMutation(context:Context,mutation:VideoFileMutation):VideoMutationResult {
    val resolver=context.contentResolver
    if(mutation is VideoFileMutation.Rename) {
        return try {
            val uri=mutation.video.uri
            val changed=when {
                DocumentsContract.isDocumentUri(context,uri) ->
                    DocumentsContract.renameDocument(resolver,uri,mutation.filename)!=null
                Build.VERSION.SDK_INT<=28 -> {
                    val source=java.io.File(mutation.video.legacyPath)
                    val parent=source.parentFile
                        ?: throw IOException("The original video folder is unavailable")
                    val destination=java.io.File(parent,mutation.filename)
                    if(!source.isFile) throw IOException("The original video file is unavailable")
                    if(source.absoluteFile==destination.absoluteFile) true
                    else if(destination.exists()) throw IOException("A video with that name already exists")
                    else if(!source.renameTo(destination)) throw IOException("Android could not rename the video")
                    else {
                        android.media.MediaScannerConnection.scanFile(context,
                            arrayOf(source.absolutePath,destination.absolutePath),arrayOf(null,null),null)
                        true
                    }
                }
                else -> resolver.update(uri,ContentValues().apply {
                    put(MediaStore.Video.Media.DISPLAY_NAME,mutation.filename)
                },null,null)>0
            }
            if(changed) VideoMutationResult.Changed(setOf(mutation.video.id))
            else if(Build.VERSION.SDK_INT>=30)
                VideoMutationResult.ConsentRequired(mutation,setOf())
            else VideoMutationResult.Failed(IOException("Android did not rename the selected video"),setOf())
        } catch(error:android.app.RecoverableSecurityException) {
            VideoMutationResult.Recoverable(error.userAction.actionIntent.intentSender,mutation,setOf())
        } catch(error:IllegalArgumentException) {
            if(Build.VERSION.SDK_INT>=29 && error.message.orEmpty()
                    .contains("Primary directory",ignoreCase=true))
                VideoMutationResult.DocumentPickerRequired(mutation)
            else VideoMutationResult.Failed(error,setOf())
        } catch(error:SecurityException) {
            if(Build.VERSION.SDK_INT>=30) VideoMutationResult.ConsentRequired(mutation,setOf())
            else VideoMutationResult.Failed(error,setOf())
        } catch(error:Exception) {
            VideoMutationResult.Failed(error,setOf())
        }
    }

    if(mutation is VideoFileMutation.Trash) {
        val changedIds=mutableSetOf<Long>()
        val bin=LegacyRecycleBin(context)
        mutation.videos.forEachIndexed { index,video ->
            var staged:LegacyRecycleBin.Entry?=null
            try {
                staged=bin.stage(video)
                val changed=if(DocumentsContract.isDocumentUri(context,video.uri))
                    DocumentsContract.deleteDocument(resolver,video.uri)
                else resolver.delete(video.uri,null,null)>0
                if(changed) changedIds+=video.id
                else {
                    if(Build.VERSION.SDK_INT>=30) {
                        return VideoMutationResult.ConsentRequired(
                            VideoFileMutation.Trash(mutation.videos.drop(index)),changedIds)
                    }
                    bin.remove(staged)
                    return VideoMutationResult.Failed(
                        IOException("Android did not move ${video.title} to Recycle Bin"),changedIds)
                }
            } catch(error:android.app.RecoverableSecurityException) {
                val remaining=mutation.videos.drop(index)
                return VideoMutationResult.Recoverable(error.userAction.actionIntent.intentSender,
                    VideoFileMutation.Trash(remaining),changedIds)
            } catch(error:Exception) {
                if(error is SecurityException && Build.VERSION.SDK_INT>=30 && staged!=null) {
                    return VideoMutationResult.ConsentRequired(
                        VideoFileMutation.Trash(mutation.videos.drop(index)),changedIds)
                }
                staged?.let { runCatching { bin.remove(it) }.onFailure(error::addSuppressed) }
                return VideoMutationResult.Failed(error,changedIds)
            }
        }
        return VideoMutationResult.Changed(changedIds)
    }

    val changedIds=mutableSetOf<Long>()
    val deleteMutation=mutation as VideoFileMutation.Delete
    deleteMutation.videos.forEachIndexed { index,video ->
        try {
            val uri=video.uri
            val changed=if(DocumentsContract.isDocumentUri(context,uri))
                DocumentsContract.deleteDocument(resolver,uri)
            else resolver.delete(uri,null,null)>0
            if(changed) changedIds+=video.id
            else if(Build.VERSION.SDK_INT>=30) {
                val remaining=deleteMutation.videos.drop(index).filter { it.id !in changedIds }
                return VideoMutationResult.ConsentRequired(VideoFileMutation.Delete(remaining),changedIds)
            } else return VideoMutationResult.Failed(
                IOException("Android did not delete ${video.title}"),changedIds)
        } catch(error:android.app.RecoverableSecurityException) {
            val remaining=deleteMutation.videos.drop(index).filter { it.id !in changedIds }
            return VideoMutationResult.Recoverable(error.userAction.actionIntent.intentSender,
                VideoFileMutation.Delete(remaining),changedIds)
        } catch(error:SecurityException) {
            val remaining=deleteMutation.videos.drop(index).filter { it.id !in changedIds }
            if(Build.VERSION.SDK_INT>=30)
                return VideoMutationResult.ConsentRequired(VideoFileMutation.Delete(remaining),changedIds)
            return VideoMutationResult.Failed(error,changedIds)
        } catch(error:Exception) {
            return VideoMutationResult.Failed(error,changedIds)
        }
    }
    return VideoMutationResult.Changed(changedIds)
}


class MainActivity : ComponentActivity() {
    companion object { const val ACTION_OPEN_CURRENT_VIDEO = "com.videonic.lite.action.OPEN_CURRENT_VIDEO" }
    var notificationOpenRequest by mutableIntStateOf(0)
        private set
    var sortResetSignal by mutableIntStateOf(0)
        private set
    private var future: ListenableFuture<MediaController>? = null
    private val controller = mutableStateOf<MediaController?>(null)
    private val pipActive = mutableStateOf(false)
    private lateinit var adMobConsentManager: AdMobConsentManager
    // Updated by Compose to avoid automatically entering PiP for file pickers or settings screens.
    var playerScreenVisible = false
    override fun onStart() {
        super.onStart()
        adMobConsentManager.onAppForegrounded()
        val prefs=getSharedPreferences("videonic",MODE_PRIVATE)
        val now=System.currentTimeMillis()
        val lastActive=prefs.getLong("app_last_active_at",0L)
        if(lastActive>0L && now-lastActive>=60L*60L*1000L) {
            prefs.edit().putString("video_sort","Newest")
                .putString("folder_video_sort","Newest")
                .putString("folder_sort_field","Name")
                .putBoolean("folder_sort_descending",false).apply()
            sortResetSignal++
        }
        prefs.edit().putLong("app_last_active_at",now).apply()
    }
    override fun onResume() {
        super.onResume()
        adMobConsentManager.onActivityResumed()
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        adMobConsentManager = AdMobConsentManager(this)
        if (intent?.action == ACTION_OPEN_CURRENT_VIDEO) notificationOpenRequest++
        val token = SessionToken(this, ComponentName(this, VideonicPlaybackService::class.java))
        future = MediaController.Builder(this, token).buildAsync().also { f ->
            f.addListener({ runCatching { controller.value = f.get() } }, MoreExecutors.directExecutor())
        }
        setContent {
            VideonicApp(
                controller.value,
                this,
                pipActive.value,
                adMobConsentManager.canRequestAds,
                adMobConsentManager.privacyOptionsRequired
            )
        }
        adMobConsentManager.requestConsent()
    }
    fun showAdPrivacyOptions() { adMobConsentManager.showPrivacyOptions() }
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.action == ACTION_OPEN_CURRENT_VIDEO) notificationOpenRequest++
    }
    fun finishNotificationOpen() { notificationOpenRequest = 0 }
    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: android.content.res.Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        pipActive.value = isInPictureInPictureMode
    }
    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        val headphones = getSharedPreferences("videonic", MODE_PRIVATE)
            .getBoolean("background_audio_enabled", false)
        // Ordinary video playback enters PiP on Home. Headphone mode retains background audio.
        if (!headphones && playerScreenVisible && controller.value?.isPlaying == true && !pipActive.value) {
            pictureInPicture()
        }
    }
    fun pictureInPicture() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
            !packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)) {
            Toast.makeText(this,"Picture-in-picture is not supported on this device",Toast.LENGTH_LONG).show()
            return
        }
        if (controller.value?.currentMediaItem == null) {
            Toast.makeText(this,"Play a video before entering PiP",Toast.LENGTH_SHORT).show()
            return
        }
        val videoSize=controller.value?.videoSize
        val w=(videoSize?.width ?: 16).coerceAtLeast(1)
        val h=(videoSize?.height ?: 9).coerceAtLeast(1)
        val ratio=(w.toFloat()/h).coerceIn(0.42f,2.39f)
        runCatching {
            val base=1000
            val params=PictureInPictureParams.Builder()
                .setAspectRatio(Rational((ratio*base).toInt().coerceAtLeast(1),base))
                .build()
            val entered=enterPictureInPictureMode(params)
            if(!entered) Toast.makeText(this,"Couldn't open picture-in-picture. Check Android app settings.",Toast.LENGTH_LONG).show()
        }.onFailure {
            Toast.makeText(this,"Picture-in-picture unavailable: ${it.localizedMessage}",Toast.LENGTH_LONG).show()
        }
    }
    fun captureFrame() {
        val dm=resources.displayMetrics
        val image=Bitmap.createBitmap(dm.widthPixels,dm.heightPixels,Bitmap.Config.ARGB_8888)
        PixelCopy.request(window,image,{ result ->
            if(result==PixelCopy.SUCCESS) {
                runCatching {
                    val values=ContentValues().apply {
                        put(MediaStore.Images.Media.DISPLAY_NAME,"Videonic_${System.currentTimeMillis()}.png")
                        put(MediaStore.Images.Media.MIME_TYPE,"image/png")
                        if(Build.VERSION.SDK_INT>=29)put(MediaStore.Images.Media.RELATIVE_PATH,"Pictures/Videonic")
                    }
                    if(Build.VERSION.SDK_INT>=29){
                        val uri=contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,values)
                            ?: error("Unable to create image")
                        contentResolver.openOutputStream(uri)?.use{ image.compress(Bitmap.CompressFormat.PNG,100,it) }
                            ?: error("Unable to save image")
                    }else{
                        val file=java.io.File(getExternalFilesDir(android.os.Environment.DIRECTORY_PICTURES),
                            "Videonic_${System.currentTimeMillis()}.png")
                        file.outputStream().use{ image.compress(Bitmap.CompressFormat.PNG,100,it) }
                    }
                }.onSuccess {Toast.makeText(this,"Snapshot saved",Toast.LENGTH_SHORT).show()}
                 .onFailure {Toast.makeText(this,"Snapshot failed: ${it.message}",Toast.LENGTH_SHORT).show()}
            } else Toast.makeText(this,"Snapshot unavailable for this video",Toast.LENGTH_SHORT).show()
            image.recycle()
        },Handler(Looper.getMainLooper()))
    }
    // When an MKV cannot seek at startup, its temporary playback at 00:00 must
    // never replace the user's saved bookmark. This guard also covers onStop.
    fun protectMkvResume(mediaId:Long, targetMs:Long, isMkv:Boolean) {
        val prefs=getSharedPreferences("videonic",MODE_PRIVATE)
        prefs.edit().apply {
            remove("mkv_resume_guard_id")
            remove("mkv_resume_guard_ms")
            if(isMkv && targetMs>0L) {
                putLong("mkv_resume_guard_id",mediaId)
                putLong("mkv_resume_guard_ms",targetMs)
            }
        }.apply()
    }
    fun clearMkvResumeGuard() {
        getSharedPreferences("videonic",MODE_PRIVATE).edit()
            .remove("mkv_resume_guard_id").remove("mkv_resume_guard_ms").apply()
    }
    fun canSavePlaybackPosition(mediaId:Long, actual:Long):Boolean {
        if(actual<=0L || actual==C.TIME_UNSET) return false
        val prefs=getSharedPreferences("videonic",MODE_PRIVATE)
        if(prefs.getLong("mkv_resume_guard_id",-1L)==mediaId) {
            val target=prefs.getLong("mkv_resume_guard_ms",0L)
            // A confirmed jump close to the bookmark releases the protection.
            if(actual+2500L<target) return false
            clearMkvResumeGuard()
        }
        return true
    }
    // Save the real Media3 position when Android backgrounds the Activity. The
    // Compose position display may be stale (or still zero) during a transition.
    private fun saveActivePlaybackPosition() {
        val player=controller.value ?: return
        val mediaId=player.currentMediaItem?.mediaId?.toLongOrNull() ?: return
        val actual=player.currentPosition
        if(canSavePlaybackPosition(mediaId,actual)) {
            getSharedPreferences("videonic",MODE_PRIVATE).edit()
                .putLong("pos_$mediaId", actual).apply()
        }
    }
    override fun onStop() {
        saveActivePlaybackPosition()
        getSharedPreferences("videonic",MODE_PRIVATE).edit()
            .putLong("app_last_active_at",System.currentTimeMillis()).apply()
        super.onStop()
        // Pause on Home unless the user explicitly enabled headphone background audio.
        val enabled = getSharedPreferences("videonic", MODE_PRIVATE)
            .getBoolean("background_audio_enabled", false)
        if (!enabled && !pipActive.value && !isChangingConfigurations) controller.value?.pause()
    }
    override fun onDestroy() {
        future?.let { MediaController.releaseFuture(it) }
        super.onDestroy()
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
private fun VideonicApp(
    controller: MediaController?,
    activity: MainActivity,
    inPip: Boolean,
    adsCanBeRequested: Boolean,
    privacyOptionsRequired: Boolean
) {
    val context = LocalContext.current
    val libraryStateHolder=rememberSaveableStateHolder()
    val library = remember { LocalLibrary(context) }
    val appPrefs=remember { context.getSharedPreferences("videonic", Context.MODE_PRIVATE) }
    // Android displays the sole native splash; Compose opens directly to real content.
    var videos by remember { mutableStateOf<List<LocalVideo>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var scanError by remember { mutableStateOf<String?>(null) }
    var tab by remember { mutableStateOf("Videos") }
    var folder by remember { mutableStateOf<String?>(null) }
    var subpage by remember { mutableStateOf<String?>(null) }
    var playing by remember { mutableStateOf<LocalVideo?>(null) }
    var playerExpanded by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var sort by remember { mutableStateOf(appPrefs.getString("video_sort", "Newest") ?: "Newest") }
    var folderVideoSort by remember { mutableStateOf(appPrefs.getString("folder_video_sort", "Newest") ?: "Newest") }
    var sortDialog by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var pendingTrash by remember { mutableStateOf<List<LocalVideo>>(emptyList()) }
    var pendingDelete by remember { mutableStateOf<List<LocalVideo>>(emptyList()) }
    var deleteChoices by remember { mutableStateOf<List<LocalVideo>>(emptyList()) }
    var detailTarget by remember { mutableStateOf<LocalVideo?>(null) }
    var importingPlaylist by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<LocalVideo?>(null) }
    var renameText by remember { mutableStateOf("") }
    var pendingDocumentRename by remember { mutableStateOf<VideoFileMutation.Rename?>(null) }
    var pendingVideoMutation by remember { mutableStateOf<VideoFileMutation?>(null) }
    var consentRetryMutation by remember { mutableStateOf<VideoFileMutation?>(null) }
    var retryVideoMutation by remember { mutableIntStateOf(0) }
    val mutationScope=rememberCoroutineScope()
    var mutationBusy by remember { mutableStateOf(false) }
    var bulkPlaylist by remember { mutableStateOf(false) }
    // All-or-none overrides for bulk memberships. Unmodified, partially selected
    // playlists remain untouched, preserving each video's original membership.
    var bulkPlaylistEdits by remember { mutableStateOf<Map<String,Boolean>>(emptyMap()) }
    var bulkPlaylistCreateReturn by remember { mutableStateOf(false) }
    var feedbackType by remember { mutableStateOf("Bug report") }
    var feedbackMessage by remember { mutableStateOf("") }
    var grid by remember { mutableStateOf(appPrefs.getBoolean("videos_grid_view",library.grid())) }
    var favoritesGrid by remember { mutableStateOf(appPrefs.getBoolean("favorites_grid_view",library.grid())) }
    var playlistGrid by remember { mutableStateOf(appPrefs.getBoolean("playlists_grid_view",library.grid())) }
    // Persist Folders and Videos independently; switching tabs cannot overwrite the other layout.
    var folderGrid by remember { mutableStateOf(appPrefsForFolderGrid(context,library.grid())) }
    var librarySearchVisible by remember { mutableStateOf(false) }
    var folderDescending by remember { mutableStateOf(appPrefs.getBoolean("folder_sort_descending", false)) }
    var folderSortField by remember { mutableStateOf(appPrefs.getString("folder_sort_field", "Name") ?: "Name") }
    LaunchedEffect(sort) { appPrefs.edit().putString("video_sort", sort).apply() }
    LaunchedEffect(folderVideoSort) { appPrefs.edit().putString("folder_video_sort", folderVideoSort).apply() }
    LaunchedEffect(folderSortField,folderDescending) {
        appPrefs.edit().putString("folder_sort_field",folderSortField)
            .putBoolean("folder_sort_descending",folderDescending).apply()
    }
    LaunchedEffect(activity.sortResetSignal) {
        if(activity.sortResetSignal>0) {
            sort="Newest"
            folderVideoSort="Newest"
            folderSortField="Name"
            folderDescending=false
        }
    }
    var themeMode by remember { mutableStateOf(appPrefs.getString("appearance_mode", "system") ?: "system") }
    var themeColor by remember {
        mutableStateOf(ThemeColorOptions.firstOrNull {
            it.id==appPrefs.getString("theme_color", "red")
        }?.id ?: "red")
    }
    var customThemeHex by remember {
        mutableStateOf(appPrefs.getString("custom_theme_color", "#F97316") ?: "#F97316")
    }
    var navigationStyle by remember { mutableStateOf(appPrefs.getString("navigation_style", "classic") ?: "classic") }
    var navigationStyleDialog by remember { mutableStateOf(false) }
    val systemDark=isSystemInDarkTheme()
    val dark=when(themeMode){"dark"->true;"light"->false;else->systemDark}
    val selectedThemeColor=if(themeColor=="custom") customThemeColorOption(customThemeHex)
        else ThemeColorOptions.firstOrNull { it.id==themeColor } ?: ThemeColorOptions.first()
    var resumePlayback by remember { mutableStateOf(library.resumePlayback()) }
    var autoPlayNext by remember { mutableStateOf(library.autoPlayNext()) }
    var autoRotate by remember { mutableStateOf(library.autoRotate()) }
    var keepScreenOn by remember { mutableStateOf(library.keepScreenOn()) }
    var defaultSpeed by remember { mutableFloatStateOf(library.defaultSpeed()) }
    var seekSeconds by remember { mutableIntStateOf(appPrefs.getInt("seek_seconds",10)) }
    var gestureLevelsEnabled by remember { mutableStateOf(appPrefs.getBoolean("gesture_levels_enabled",true)) }
    var doubleTapEnabled by remember { mutableStateOf(appPrefs.getBoolean("double_tap_seek_enabled",true)) }
    var longPressBoost by remember { mutableFloatStateOf(appPrefs.getFloat("long_press_boost",2f)) }
    var settingsSpeedDialog by remember { mutableStateOf<String?>(null) }
    var playlistCreateFor by remember { mutableStateOf<LocalVideo?>(null) }
    var confirmPlaylistDelete by remember { mutableStateOf<String?>(null) }
    var favorites by remember { mutableStateOf(library.favorites()) }
    // Only count favorite IDs for videos currently visible in the media library.
    // Preserve missing IDs in local storage: they may become available after permissions are restored.
    val availableFavorites = remember(favorites, videos) {
        favorites.intersect(videos.map { it.id.toString() }.toSet())
    }
    var recent by remember { mutableStateOf(library.recent()) }
    val recentVideos = remember(recent, videos) {
        recent.mapNotNull { id -> videos.firstOrNull { it.id.toString()==id } }
    }
    var playlistNames by remember { mutableStateOf(library.playlists()) }
    var playlistDialog by remember { mutableStateOf(false) }
    // Resume automatically from the saved position. Offer an optional bottom
    // action only after playback has reached that position.
    var restartPromptVideoId by remember { mutableStateOf<String?>(null) }
    var restartPromptTargetMs by remember { mutableLongStateOf(0L) }
    var restartPromptVisible by remember { mutableStateOf(false) }
    // Explicit Resume requests stay paused until Media3 confirms the saved
    // position. This must never run for a fresh "Start over" playback.
    var resumeStartRequest by remember { mutableStateOf<Pair<String,Long>?>(null) }
    var surfaceAttachRequest by remember { mutableStateOf<Pair<String,Long>?>(null) }
    var playlistPickerName by remember { mutableStateOf<String?>(null) }
    var playlistPickerIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var newPlaylistName by remember { mutableStateOf("") }
    var videoMenu by remember { mutableStateOf<LocalVideo?>(null) }
    var addToPlaylist by remember { mutableStateOf<LocalVideo?>(null) }
    // v25: Changes stay in this temporary selection until Done is pressed.
    // Cancel / Back discards them and leaves the real playlists untouched.
    var playlistSelection by remember { mutableStateOf<Set<String>>(emptySet()) }
    var confirmClear by remember { mutableStateOf(false) }
    var confirmRemove by remember { mutableStateOf<LocalVideo?>(null) }
    var notice by remember { mutableStateOf<String?>(null) }
    var playingNow by remember { mutableStateOf(false) }
    var position by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }
    var speed by remember { mutableFloatStateOf(library.defaultSpeed()) }
    var speedDialog by remember { mutableStateOf(false) }
    var aspectIndex by remember { mutableIntStateOf(0) }
    // Pinch zoom and two-finger panning are independent of aspect-ratio mode.
    var videoZoom by remember(playing?.id) { mutableFloatStateOf(1f) }
    var videoPanX by remember(playing?.id) { mutableFloatStateOf(0f) }
    var videoPanY by remember(playing?.id) { mutableFloatStateOf(0f) }
    // MX-style pinch zoom: 100% fills the whole player view; 200% is the maximum.
    // Zoom/pan state is keyed to the media item, not to fullscreen/miniplayer changes.
    var pinchZoomActive by remember(playing?.id) { mutableStateOf(false) }
    var zoomIndicatorVisible by remember(playing?.id) { mutableStateOf(false) }
    var zoomIndicatorTick by remember(playing?.id) { mutableIntStateOf(0) }
    LaunchedEffect(zoomIndicatorTick) {
        if (zoomIndicatorVisible) {
            delay(900L)
            zoomIndicatorVisible = false
        }
    }
    // A new full-screen surface must be attached for every mini-player -> player transition.
    // The mini-player itself intentionally never owns the active video output.
    var playerSurfaceEpoch by remember { mutableIntStateOf(0) }
    var miniSurfaceReady by remember { mutableStateOf(false) }
    // Wait until the expanded PlayerView has been disposed before attaching
    // a live preview; both screens must never own video output simultaneously.
    LaunchedEffect(playerExpanded) {
        miniSurfaceReady=false
        if(!playerExpanded) {
            delay(90)
            miniSurfaceReady=true
        }
    }
    var controlsVisible by remember { mutableStateOf(true) }
    var lockPlayer by remember { mutableStateOf(false) }
    // A locked player shows only a small unlock target, fading away after
    // three seconds. A tap on the picture reveals it again without playing,
    // pausing, seeking or activating any other playback gesture.
    var lockIconVisible by remember { mutableStateOf(false) }
    var lockIconTick by remember { mutableIntStateOf(0) }
    var controlTick by remember { mutableIntStateOf(0) }
    var repeatMode by remember { mutableIntStateOf(Player.REPEAT_MODE_OFF) }
    var shuffled by remember { mutableStateOf(false) }
    var trackDialog by remember { mutableStateOf<String?>(null) }
    var volumePopup by remember { mutableStateOf(false) }
    var brightnessPopup by remember { mutableStateOf(false) }
    var decoderInfo by remember { mutableStateOf(false) }
    var decoderPicker by remember { mutableStateOf(false) }
    var decoderMode by remember { mutableStateOf(appPrefs.getString("decoder_mode", "auto") ?: "auto") }
    var decoderFallback by remember { mutableStateOf(appPrefs.getBoolean("decoder_fallback", true)) }
    var decoderBusy by remember { mutableStateOf(false) }
    var playbackError by remember { mutableStateOf<String?>(null) }
    var resumePositionFailed by remember { mutableStateOf(false) }
    var scrubbing by remember { mutableStateOf(false) }
    var scrubFraction by remember { mutableFloatStateOf(0f) }
    var volumeLevel by remember { mutableFloatStateOf(.5f) }
    var brightnessLevel by remember { mutableFloatStateOf(.5f) }
    var gestureLabel by remember { mutableStateOf<String?>(null) }
    var gestureTick by remember { mutableIntStateOf(0) }
    var gestureMode by remember { mutableStateOf<String?>(null) }
    var cumulativeSeekSeconds by remember { mutableIntStateOf(0) }
    var lastDoubleTapSide by remember { mutableIntStateOf(0) }
    var lastDoubleTapTime by remember { mutableLongStateOf(0L) }
    val singleTapHandler = remember { android.os.Handler(android.os.Looper.getMainLooper()) }
    var controlsBeforeTapSequence by remember { mutableStateOf(true) }
    var fullscreenStretch by remember(playing?.id) { mutableStateOf(false) }
    LaunchedEffect(playerExpanded) {
        if (!playerExpanded) {
            fullscreenStretch=false
            aspectIndex=0
            pinchZoomActive=false
            videoZoom=1f
            videoPanX=0f
            videoPanY=0f
            zoomIndicatorVisible=false
        }
    }

    var isFullscreen by remember { mutableStateOf(false) }
    // A manual Fullscreen/Exit press must not be overridden by the accelerometer.
    var forcedPlayerOrientation by remember { mutableStateOf<String?>(null) }
    var holdSpeedActive by remember { mutableStateOf(false) }
    var holdSpeedSelected by remember { mutableFloatStateOf(2f) }
    // A long-press + upward swipe pins the chosen speed until explicitly unlocked.
    var speedLockedAt by remember { mutableStateOf<Float?>(null) }
    // Speed remains locked when the chip fades away. Tap the video to reveal
    // it again for three seconds; Reset explicitly returns to normal 1.0x.
    var speedLockChipVisible by remember { mutableStateOf(false) }
    var speedLockChipTick by remember { mutableIntStateOf(0) }
    // Both the speed sheet and the hold-to-lock gesture control ONE effective speed.
    // A temporary hold is also reflected in UI state; releasing it restores the
    // pre-hold rate. An explicit Reset clears the lock AND selects normal 1.0x.
    fun applyUnifiedSpeed(value:Float, keepGestureLock:Boolean=false) {
        speed=value
        controller?.setPlaybackSpeed(value)
        speedLockedAt=if(keepGestureLock) value else null
        speedLockChipVisible=keepGestureLock
        if(keepGestureLock) speedLockChipTick++
    }
    LaunchedEffect(speedLockedAt, speedLockChipTick, playerExpanded) {
        if (!playerExpanded || speedLockedAt == null) {
            speedLockChipVisible=false
        } else if (speedLockChipVisible) {
            delay(3000L)
            speedLockChipVisible=false
        }
    }
    var overflowOpen by remember { mutableStateOf(false) }
    var backgroundAudio by remember {
        mutableStateOf(appPrefs.getBoolean("background_audio_enabled", false))
    }
    var aspectDialog by remember { mutableStateOf(false) }
    val configuration = LocalConfiguration.current
    val landscape = configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
    // The actual display orientation controls the fullscreen icon, but it must not
    // silently change the user's selected aspect ratio when rotating or reopening.
    LaunchedEffect(landscape) {
        isFullscreen=landscape
        if (!landscape) {
            fullscreenStretch=false
            aspectIndex=0
            pinchZoomActive=false
            videoZoom=1f
            videoPanX=0f
            videoPanY=0f
            zoomIndicatorVisible=false
        }
    }
    LaunchedEffect(playing?.id) {
        aspectIndex=0
        videoZoom=1f
        videoPanX=0f
        videoPanY=0f
        pinchZoomActive=false
        zoomIndicatorVisible=false
    }
    LaunchedEffect(playerExpanded, landscape) {
        if (playerExpanded) {
            if (!landscape) {
                fullscreenStretch=false
                aspectIndex=0
                pinchZoomActive=false
                videoZoom=1f
                videoPanX=0f
                videoPanY=0f
                zoomIndicatorVisible=false
            }
            scrubbing=false
            playerSurfaceEpoch++
        }
    }
    // Rotation priority: playback Lock > manual Fullscreen/Exit > in-app Auto rotate.
    // Videonic Auto rotate ON follows the physical sensor, even if Android's
    // global Auto-rotate toggle is OFF. OFF freezes the current display angle.
    // Manual Fullscreen permits both landscape sides until Exit, but not portrait.
    // Exit holds portrait so the
    // phone cannot immediately bounce back when it is still held sideways.
    LaunchedEffect(playerExpanded,autoRotate,forcedPlayerOrientation,lockPlayer) {
        if(playerExpanded) {
            activity.requestedOrientation=when {
                lockPlayer -> ActivityInfo.SCREEN_ORIENTATION_LOCKED
                // Sensor-landscape rotates between LEFT and RIGHT landscape, but
                // will never enter portrait. Unlike plain LANDSCAPE it also works
                // when Android system Auto-rotate is disabled.
                forcedPlayerOrientation=="landscape" -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                forcedPlayerOrientation=="portrait" -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                autoRotate -> ActivityInfo.SCREEN_ORIENTATION_SENSOR
                else -> ActivityInfo.SCREEN_ORIENTATION_LOCKED
            }
        } else {
            activity.requestedOrientation=ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            forcedPlayerOrientation=null
        }
    }
    // Exit Fullscreen should first show portrait, NOT immediately bounce back
    // to landscape while the device is held sideways. Once the phone actually
    // returns upright, release that temporary portrait override so in-app
    // Auto rotate works again in either direction. Playback Lock takes priority.
    DisposableEffect(playerExpanded,autoRotate,forcedPlayerOrientation,lockPlayer) {
        val sensorListener=if(playerExpanded && autoRotate && !lockPlayer &&
            forcedPlayerOrientation=="portrait") {
            object: android.view.OrientationEventListener(context) {
                override fun onOrientationChanged(degrees:Int) {
                    if(degrees!=android.view.OrientationEventListener.ORIENTATION_UNKNOWN &&
                        (degrees<=35 || degrees>=325 || degrees in 145..215)) {
                        forcedPlayerOrientation=null
                    }
                }
            }
        } else null
        if(sensorListener?.canDetectOrientation()==true) sensorListener.enable()
        onDispose { sensorListener?.disable() }
    }
    // Keep the player edge-to-edge and immersive in portrait and landscape.
    // Android can still reveal the notification shade through a deliberate system gesture.
    val lifecycleOwner = LocalLifecycleOwner.current
    val orientation = LocalConfiguration.current.orientation
    val normalStatusBarUsesDarkIcons = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val shouldRemainInPlayerSession by rememberUpdatedState(playerExpanded && !inPip)
    val originalCutoutMode = remember(activity) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P)
            activity.window.attributes.layoutInDisplayCutoutMode else 0
    }
    DisposableEffect(playerExpanded, inPip, controlsVisible, orientation, lifecycleOwner,
        normalStatusBarUsesDarkIcons) {
        val window = activity.window
        val decor = window.decorView
        val insets = androidx.core.view.WindowCompat.getInsetsController(window, decor)
        val playerSession = playerExpanded && !inPip
        val hideBars = playerSession && !controlsVisible
        var effectActive = playerSession
        val focusListener = object : android.view.ViewTreeObserver.OnWindowFocusChangeListener {
            override fun onWindowFocusChanged(hasFocus: Boolean) {
                if (hasFocus && effectActive) {
                    decor.post {
                        if (effectActive) {
                            if (hideBars) insets.hide(androidx.core.view.WindowInsetsCompat.Type.systemBars())
                            else insets.show(androidx.core.view.WindowInsetsCompat.Type.systemBars())
                        }
                    }
                }
            }
        }
        val lifecycleObserver = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && effectActive) {
                decor.post {
                    if (effectActive) {
                        if (hideBars) insets.hide(androidx.core.view.WindowInsetsCompat.Type.systemBars())
                        else insets.show(androidx.core.view.WindowInsetsCompat.Type.systemBars())
                    }
                }
            }
        }

        if (playerSession) {
            androidx.core.view.WindowCompat.setDecorFitsSystemWindows(window, false)
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                val attrs = window.attributes
                attrs.layoutInDisplayCutoutMode = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R)
                    android.view.WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                else android.view.WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                window.attributes = attrs
            }
            insets.systemBarsBehavior =
                androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            insets.isAppearanceLightStatusBars = false
            if (hideBars) insets.hide(androidx.core.view.WindowInsetsCompat.Type.systemBars())
            else insets.show(androidx.core.view.WindowInsetsCompat.Type.systemBars())
            decor.viewTreeObserver.addOnWindowFocusChangeListener(focusListener)
            lifecycleOwner.lifecycle.addObserver(lifecycleObserver)
        } else {
            insets.show(androidx.core.view.WindowInsetsCompat.Type.systemBars())
            insets.isAppearanceLightStatusBars = normalStatusBarUsesDarkIcons
        }

        onDispose {
            if (playerSession) {
                effectActive = false
                lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
                if (decor.viewTreeObserver.isAlive) {
                    decor.viewTreeObserver.removeOnWindowFocusChangeListener(focusListener)
                }
                if (!shouldRemainInPlayerSession) {
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                        val attrs = window.attributes
                        attrs.layoutInDisplayCutoutMode = originalCutoutMode
                        window.attributes = attrs
                    }
                    androidx.core.view.WindowCompat.setDecorFitsSystemWindows(window, true)
                    insets.show(androidx.core.view.WindowInsetsCompat.Type.systemBars())
                    insets.isAppearanceLightStatusBars = normalStatusBarUsesDarkIcons
                }
            }
        }
    }
    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val maxVolume = remember { audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
    LaunchedEffect(Unit) {
        volumeLevel = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVolume
        brightnessLevel = activity.window.attributes.screenBrightness.takeIf { it >= 0f }
            ?: (Settings.System.getInt(context.contentResolver,Settings.System.SCREEN_BRIGHTNESS,128) / 255f)
    }
    fun setVolume(value: Float) {
        volumeLevel=value.coerceIn(0f,1f)
        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC,(volumeLevel*maxVolume).toInt(),0)
        gestureLabel="Volume ${(volumeLevel*maxVolume).toInt()}";gestureMode="Volume";gestureTick++
    }
    fun setBrightness(value: Float) {
        brightnessLevel=value.coerceIn(0f,1f)
        activity.window.attributes=activity.window.attributes.apply { screenBrightness=if(brightnessLevel<=0.01f) 0.01f else brightnessLevel }
        gestureLabel="Brightness ${(brightnessLevel*100).toInt()}%";gestureMode="Brightness";gestureTick++
    }
    // Send actual decoder preference to the player-owning service. On success Media3
    // swaps renderers without losing the current queue, playback position, or session.
    fun selectDecoder(mode:String, fallback:Boolean=decoderFallback) {
        if(decoderBusy) return
        val mediaController=controller
        if(mediaController==null) { notice="Player is connecting. Try again shortly.";return }
        decoderBusy=true
        val command=SessionCommand(VideonicPlaybackService.ACTION_SET_DECODER,Bundle.EMPTY)
        val extras=Bundle().apply {
            putString(VideonicPlaybackService.EXTRA_MODE,mode)
            putBoolean(VideonicPlaybackService.EXTRA_FALLBACK,fallback)
        }
        val result=runCatching { mediaController.sendCustomCommand(command,extras) }.getOrNull()
        if(result==null) { decoderBusy=false;notice="Could not connect to the playback service";return }
        result.addListener({
            decoderBusy=false
            val success=runCatching { result.get().resultCode==SessionResult.RESULT_SUCCESS }.getOrDefault(false)
            // MediaSession swaps the underlying ExoPlayer but the MediaController
            // instance stays the same. A PlayerView holding that controller can keep
            // the previous texture (black video with audible playback). Tear it
            // down and explicitly attach a fresh surface on both outcomes.
            playerSurfaceEpoch++
            aspectIndex=0
            if(success) {
                playbackError=null
                decoderMode=mode;decoderFallback=fallback
                decoderPicker=false;controlsVisible=true;controlTick++
            } else {
                playbackError=null
                decoderPicker=false;controlsVisible=true;controlTick++
            }
        },ContextCompat.getMainExecutor(context))
    }
    // All normal controls (swipe, double tap, seek buttons, timeline) use this.
    // Do not interrupt playback with a destructive MediaParser trial or show
    // warnings/toasts while a video lacks cues. Index local MKV clusters on a
    // worker; swap players only if a valid index was actually reconstructed.
    // Recovery is throttled instead of permanently disabled after one failure.
    var seekRecoveryBusy by remember { mutableStateOf(false) }
    // First-open seeks must wait for the source timeline to become ready.
    // Otherwise an empty timeline can be mistaken for an unseekable MKV.
    var queuedStartupSeek by remember { mutableStateOf<Long?>(null) }
    var pendingSeekTarget by remember { mutableStateOf<Long?>(null) }
    var pendingSeekDeadline by remember { mutableLongStateOf(0L) }
    var lastSeekRecoveryStartedAt by remember { mutableLongStateOf(0L) }
    // Any new player opening or manual seek invalidates earlier async recovery callbacks.
    var playerOpenEpoch by remember { mutableIntStateOf(0) }
    // A resume action appears briefly after the resumed media starts playing.
    // Epoch and item ID guard against a delayed banner from a previous video.
    LaunchedEffect(controller, restartPromptVideoId, playerOpenEpoch, playerExpanded) {
        val requestedId=restartPromptVideoId ?: return@LaunchedEffect
        val epoch=playerOpenEpoch
        restartPromptVisible=false
        if(!playerExpanded) return@LaunchedEffect
        // Give the async MKV seek index time to recover, but never show a
        // misleading Start from Beginning banner over a 00:00 restart.
        repeat(200) {
            if(epoch!=playerOpenEpoch || !playerExpanded ||
                restartPromptVideoId!=requestedId) return@LaunchedEffect
            val player=controller
            if(player?.currentMediaItem?.mediaId==requestedId &&
                player.playbackState==Player.STATE_READY && player.playWhenReady &&
                player.currentPosition+2500L>=restartPromptTargetMs) {
                restartPromptVisible=true
                delay(5000L)
                if(epoch==playerOpenEpoch && restartPromptVideoId==requestedId) {
                    restartPromptVisible=false
                    restartPromptVideoId=null
                }
                return@LaunchedEffect
            }
            delay(100L)
        }
        // Never show a resume action over a stalled or unrelated video.
        if(epoch==playerOpenEpoch && restartPromptVideoId==requestedId)
            restartPromptVideoId=null
    }
    var seekRequestEpoch by remember { mutableIntStateOf(0) }
    fun cancelOldSeekRecovery() {
        seekRequestEpoch++
        seekRecoveryBusy=false
        queuedStartupSeek=null
        pendingSeekTarget=null
        controller?.sendCustomCommand(
            SessionCommand(VideonicPlaybackService.ACTION_CANCEL_MKV_SEEK_RECOVERY,Bundle.EMPTY),
            Bundle.EMPTY)
    }
    LaunchedEffect(playing?.id) { seekRecoveryBusy=false }
    fun requestSeek(target:Long, resumeAttempt:Boolean=false, forceRecovery:Boolean=false) {
        val mediaController=controller ?: return
        // A user's manual seek overrides the old resume bookmark protection.
        if(!resumeAttempt) activity.clearMkvResumeGuard()
        val length=videoDurationFallback(mediaController,duration)
        val safeTarget=if(length>0L) target.coerceIn(0L,length) else target.coerceAtLeast(0L)
        val now=android.os.SystemClock.elapsedRealtime()
        val seekCommand=mediaController.isCommandAvailable(Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM)
        // A just-opened MKV may be buffering with no timeline/seek command yet.
        // Queue the LAST requested target and send it after Media3 reports READY.
        if(!seekCommand && mediaController.playbackState!=Player.STATE_READY) {
            queuedStartupSeek=safeTarget
            pendingSeekTarget=safeTarget
            pendingSeekDeadline=now+15000L
            position=safeTarget
            controlTick++
            return
        }
        pendingSeekTarget=safeTarget
        pendingSeekDeadline=now+if(seekCommand) 5000L else 9000L
        if(seekCommand && !forceRecovery) {
            if(decoderBusy) { pendingSeekTarget=null; return }
            if(seekRecoveryBusy) {
                // Stop an earlier unseekable-parser trial before a newer native
                // seek, so its candidate cannot replace the live session later.
                cancelOldSeekRecovery()
                pendingSeekTarget=safeTarget
                pendingSeekDeadline=now+5000L
            }
            seekRequestEpoch++
            android.util.Log.i("VideonicTimeline", "native seekTo=$safeTarget state=${mediaController.playbackState}")
            val wasPlaying=mediaController.playWhenReady
            mediaController.seekTo(safeTarget)
            if(wasPlaying) mediaController.play()
            position=safeTarget
            controlTick++
            return
        }
        // Coalesce quick repeated presses/drags: don't restart the costly MKV
        // scanner or cancel a candidate each time someone taps 10s forward.
        if(seekRecoveryBusy) {
            position=safeTarget
            controlTick++
            return
        }
        val mediaId=mediaController.currentMediaItem?.mediaId ?: playing?.id?.toString().orEmpty()
        val isMkv=playing?.title?.endsWith(".mkv",true)==true ||
            mediaController.currentMediaItem?.localConfiguration?.uri?.lastPathSegment?.endsWith(".mkv",true)==true
        if(!isMkv || decoderBusy) {
            pendingSeekTarget=null
            return
        }
        // A scan can fail on an unusual file. Allow later attempts after a
        // cooldown, rather than permanently disabling seeks for that video.
        if(now-lastSeekRecoveryStartedAt<5000L) {
            pendingSeekTarget=null
            position=mediaController.currentPosition.coerceAtLeast(0L)
            return
        }
        lastSeekRecoveryStartedAt=now
        android.util.Log.i("VideonicTimeline", "MKV recovery request target=$safeTarget")
        seekRecoveryBusy=true
        val requestToken=++seekRequestEpoch
        val openToken=playerOpenEpoch
        val request=runCatching {
            mediaController.sendCustomCommand(
                SessionCommand(VideonicPlaybackService.ACTION_BUILD_MKV_SEEK_INDEX,Bundle.EMPTY),
                Bundle().apply {
                    putLong(VideonicPlaybackService.EXTRA_RECOVERY_SEEK_MS,safeTarget)
                })
        }.getOrNull()
        if(request==null) {seekRecoveryBusy=false;pendingSeekTarget=null;return}
        request.addListener({
            if(seekRequestEpoch!=requestToken || playerOpenEpoch!=openToken) return@addListener
            seekRecoveryBusy=false
            val success=runCatching {request.get().resultCode==SessionResult.RESULT_SUCCESS}.getOrDefault(false)
            if(success && playing?.id?.toString()==mediaId) {
                aspectIndex=0
                playerSurfaceEpoch++
                // If the user pressed seek repeatedly while the index was being
                // built, only apply the most recent target after the new session is READY.
                val latest=pendingSeekTarget
                if(latest!=null && mediaController.currentMediaItem?.mediaId==mediaId &&
                    mediaController.isCommandAvailable(Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM) &&
                    kotlin.math.abs(mediaController.currentPosition-latest)>2500L) {
                    mediaController.seekTo(latest)
                }
                position=latest ?: mediaController.currentPosition.coerceAtLeast(0L)
                pendingSeekDeadline=android.os.SystemClock.elapsedRealtime()+5000L
                controlTick++
            } else {
                // A failed index scan must not leave a false seek position visible.
                pendingSeekTarget=null
                position=mediaController.currentPosition.coerceAtLeast(0L)
            }
        },ContextCompat.getMainExecutor(context))
    }
    // The startup seek is applied only when the timeline is ready. This avoids
    // triggering MKV index recovery just because Media3 is still buffering.
    LaunchedEffect(controller,queuedStartupSeek,playing?.id) {
        val wanted=queuedStartupSeek ?: return@LaunchedEffect
        val wantedId=playing?.id?.toString() ?: return@LaunchedEffect
        repeat(150) {
            val player=controller
            if(playing?.id?.toString()!=wantedId) {
                queuedStartupSeek=null
                return@LaunchedEffect
            }
            if(player?.currentMediaItem?.mediaId==wantedId &&
                player.playbackState==Player.STATE_READY) {
                queuedStartupSeek=null
                requestSeek(wanted)
                return@LaunchedEffect
            }
            delay(100L)
        }
        queuedStartupSeek=null
    }
    // Keep resumed playback paused until the requested position is confirmed.
    // This prevents a broken MKV cue table from briefly exposing 00:00 before
    // the indexed-seek recovery has a chance to run.
    LaunchedEffect(controller,resumeStartRequest,playerOpenEpoch) {
        val request=resumeStartRequest ?: return@LaunchedEffect
        val openEpoch=playerOpenEpoch
        val player=controller ?: return@LaunchedEffect
        suspend fun waitForPosition(timeoutMs:Long):Boolean {
            val deadline=android.os.SystemClock.elapsedRealtime()+timeoutMs
            while(android.os.SystemClock.elapsedRealtime()<deadline) {
                if(playerOpenEpoch!=openEpoch ||
                    playing?.id?.toString()!=request.first ||
                    player.currentMediaItem?.mediaId!=request.first) return false
                val actual=player.currentPosition
                if(player.playbackState==Player.STATE_READY &&
                    kotlin.math.abs(actual-request.second)<=1500L &&
                    !seekRecoveryBusy) return true
                delay(100L)
            }
            return false
        }
        val readyDeadline=android.os.SystemClock.elapsedRealtime()+10_000L
        var ready=false
        while(!ready && android.os.SystemClock.elapsedRealtime()<readyDeadline) {
            if(playerOpenEpoch!=openEpoch ||
                playing?.id?.toString()!=request.first) return@LaunchedEffect
            if(player.currentMediaItem?.mediaId==request.first &&
                player.playbackState==Player.STATE_READY) ready=true
            if(!ready) delay(100L)
        }
        if(!ready || playerOpenEpoch!=openEpoch ||
            player.currentMediaItem?.mediaId!=request.first) {
            resumePositionFailed=true
            playbackError="The video did not become ready at its saved position. Try opening it again."
            controlsVisible=true
            controlTick++
            resumeStartRequest=null
            return@LaunchedEffect
        }

        player.pause()
        val mkv=playing?.title?.endsWith(".mkv",ignoreCase=true)==true ||
            player.currentMediaItem?.localConfiguration?.uri
                ?.lastPathSegment?.endsWith(".mkv",ignoreCase=true)==true
        val alreadyAtTarget=kotlin.math.abs(player.currentPosition-request.second)<=1500L
        val nativeSeekAvailable=player.isCommandAvailable(Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM)
        if(mkv) {
            if(!alreadyAtTarget) requestSeek(request.second,resumeAttempt=true)
        } else if(player.isCommandAvailable(Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM) &&
            !alreadyAtTarget) {
            player.seekTo(request.second)
        }

        var reached=waitForPosition(if(mkv && !nativeSeekAvailable && !alreadyAtTarget) 8000L else 2500L)
        if(!reached && mkv && nativeSeekAvailable && playerOpenEpoch==openEpoch &&
            player.currentMediaItem?.mediaId==request.first) {
            android.util.Log.i("VideonicTimeline",
                "Native MKV resume seek failed; preparing index at ${request.second}ms")
            requestSeek(request.second,resumeAttempt=true,forceRecovery=true)
            reached=waitForPosition(8000L)
        }
        if(!reached && playerOpenEpoch==openEpoch &&
            player.currentMediaItem?.mediaId==request.first &&
            player.isCommandAvailable(Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM)) {
            player.seekTo(request.second)
            reached=waitForPosition(2500L)
        }
        if(playerOpenEpoch!=openEpoch ||
            player.currentMediaItem?.mediaId!=request.first) return@LaunchedEffect

        if(reached) {
            player.play()
            val playbackDeadline=android.os.SystemClock.elapsedRealtime()+2500L
            var startedAtTarget=false
            while(android.os.SystemClock.elapsedRealtime()<playbackDeadline) {
                if(playerOpenEpoch!=openEpoch ||
                    player.currentMediaItem?.mediaId!=request.first) return@LaunchedEffect
                if(player.isPlaying && player.currentPosition+1500L>=request.second) {
                    delay(250L)
                    startedAtTarget=playerOpenEpoch==openEpoch &&
                        player.currentMediaItem?.mediaId==request.first &&
                        player.isPlaying &&
                        kotlin.math.abs(player.currentPosition-request.second)<=1500L
                    break
                }
                delay(50L)
            }
            if(startedAtTarget) {
                resumeStartRequest=null
            } else {
                resumePositionFailed=true
                playbackError="Playback could not start at the saved position. It was kept hidden to avoid showing the beginning."
                controlsVisible=true
                controlTick++
                resumeStartRequest=null
            }
        } else {
            resumePositionFailed=true
            playbackError="Couldn't seek this video to its saved position. Playback was kept paused to avoid starting from the beginning."
            controlsVisible=true
            controlTick++
            resumeStartRequest=null
        }
    }
    LaunchedEffect(controller,surfaceAttachRequest,playerOpenEpoch) {
        val request=surfaceAttachRequest ?: return@LaunchedEffect
        val openEpoch=playerOpenEpoch
        val player=controller ?: return@LaunchedEffect
        val deadline=android.os.SystemClock.elapsedRealtime()+1500L
        while(android.os.SystemClock.elapsedRealtime()<deadline) {
            if(playerOpenEpoch!=openEpoch ||
                player.currentMediaItem?.mediaId!=request.first) return@LaunchedEffect
            if(player.isPlaying && player.currentPosition+1500L>=request.second) {
                delay(250L)
                if(playerOpenEpoch==openEpoch &&
                    player.currentMediaItem?.mediaId==request.first &&
                    player.isPlaying &&
                    player.currentPosition+1500L>=request.second) {
                    surfaceAttachRequest=null
                    return@LaunchedEffect
                }
            }
            delay(50L)
        }
        if(playerOpenEpoch==openEpoch &&
            player.currentMediaItem?.mediaId==request.first) {
            surfaceAttachRequest=null
            if(player.currentPosition+1500L<request.second)
                resumeStartRequest=request
        }
    }
    val permission = if(Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_VIDEO else Manifest.permission.READ_EXTERNAL_STORAGE
    var permitted by remember { mutableStateOf(ContextCompat.checkSelfPermission(context,permission) == PackageManager.PERMISSION_GRANTED) }
    val refreshPending=remember { mutableIntStateOf(0) }
    // Pull-to-refresh is independent of the initial library scan: existing videos
    // remain visible while a manual MediaStore refresh is running.
    val pullRefreshPending=remember { mutableIntStateOf(0) }
    var pullRefreshing by remember { mutableStateOf(false) }
    var pullDistancePx by remember { mutableFloatStateOf(0f) }
    val mutationConsentLauncher=rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        if(result.resultCode==Activity.RESULT_OK && pendingVideoMutation!=null) {
            pendingVideoMutation=consentRetryMutation ?: pendingVideoMutation
            consentRetryMutation=null
            retryVideoMutation++
        } else {
            (consentRetryMutation as? VideoFileMutation.Trash)?.videos?.forEach {
                LegacyRecycleBin(context).discard(it.id)
            }
            pendingVideoMutation=null
            consentRetryMutation=null
        }
    }
    val manageMediaPermissionLauncher=rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()) {
        if(pendingVideoMutation!=null) retryVideoMutation++
    }
    val documentRenameLauncher=rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()) { result ->
        val rename=pendingDocumentRename
        pendingDocumentRename=null
        val pickedUri=result.data?.data
        if(result.resultCode==Activity.RESULT_OK && rename!=null && pickedUri!=null) {
            mutationScope.launch {
                val renamed=withContext(Dispatchers.IO) { runCatching {
                    val cursor=context.contentResolver.query(pickedUri,
                        arrayOf(android.provider.OpenableColumns.DISPLAY_NAME,
                            android.provider.OpenableColumns.SIZE),null,null,null)
                        ?: throw IOException("Unable to read the selected video")
                    val (name,size)=cursor.use {
                        if(!it.moveToFirst()) throw IOException("Unable to read the selected video")
                        it.getString(0) to if(it.isNull(1)) -1L else it.getLong(1)
                    }
                    if(name!=rename.video.title ||
                        (size>=0L && size!=rename.video.size))
                        throw IOException("Select the original video to rename it")
                    DocumentsContract.renameDocument(context.contentResolver,pickedUri,rename.filename)
                        ?: throw IOException("The selected folder does not support renaming this video")
                } }
                renamed.onSuccess {
                    notice="Video renamed"
                    refreshPending.intValue++
                }.onFailure {
                    notice="Rename failed: ${it.localizedMessage ?: "unable to rename video"}"
                }
            }
        }
    }
    val legacyWritePermissionLauncher=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if(granted && pendingVideoMutation!=null) retryVideoMutation++
        else {
            pendingVideoMutation=null
            notice="Storage permission is required to change this video on this Android version"
        }
    }
    LaunchedEffect(pendingVideoMutation,retryVideoMutation) {
        val operation=pendingVideoMutation ?: return@LaunchedEffect
        if(mutationBusy) return@LaunchedEffect
        mutationBusy=true
        val usesSafPermission=when(operation) {
            is VideoFileMutation.Rename -> DocumentsContract.isDocumentUri(context,operation.video.uri)
            is VideoFileMutation.Delete -> operation.videos.all { DocumentsContract.isDocumentUri(context,it.uri) }
            is VideoFileMutation.Trash -> operation.videos.all { DocumentsContract.isDocumentUri(context,it.uri) }
        }
        if(Build.VERSION.SDK_INT>=31 && !usesSafPermission && !MediaStore.canManageMedia(context)) {
            val prefs=context.getSharedPreferences("videonic",Context.MODE_PRIVATE)
            if(!prefs.getBoolean("manage_media_access_requested",false)) {
                prefs.edit().putBoolean("manage_media_access_requested",true).apply()
                mutationBusy=false
                runCatching {
                    manageMediaPermissionLauncher.launch(Intent(Settings.ACTION_REQUEST_MANAGE_MEDIA,
                        Uri.parse("package:${context.packageName}")))
                }.onFailure { retryVideoMutation++ }
                return@LaunchedEffect
            }
        }
        if(Build.VERSION.SDK_INT<=28 && !usesSafPermission && ContextCompat.checkSelfPermission(
                context,Manifest.permission.WRITE_EXTERNAL_STORAGE)!=PackageManager.PERMISSION_GRANTED) {
            mutationBusy=false
            legacyWritePermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            return@LaunchedEffect
        }
        when(val result=withContext(Dispatchers.IO) { executeVideoMutation(context,operation) }) {
            is VideoMutationResult.Changed -> {
                if(operation is VideoFileMutation.Delete || operation is VideoFileMutation.Trash)
                    selectedIds=selectedIds-result.changedIds
                pendingVideoMutation=null
                refreshPending.intValue++
                mutationBusy=false
            }
            is VideoMutationResult.DocumentPickerRequired -> {
                mutationBusy=false
                pendingVideoMutation=null
                pendingDocumentRename=result.rename
                runCatching {
                    documentRenameLauncher.launch(Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                        addCategory(Intent.CATEGORY_OPENABLE)
                        type="video/*"
                        putExtra(DocumentsContract.EXTRA_INITIAL_URI,
                            DocumentsContract.buildDocumentUri(
                                "com.android.providers.media.documents",
                                "video:${result.rename.video.id}"))
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or
                            Intent.FLAG_GRANT_WRITE_URI_PERMISSION or
                            Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
                    })
                }.onFailure {
                    pendingDocumentRename=null
                    notice="Couldn't open video picker: ${it.localizedMessage ?: "unsupported location"}"
                }
            }
            is VideoMutationResult.ConsentRequired -> {
                mutationBusy=false
                if(result.changedIds.isNotEmpty()) {
                    selectedIds=selectedIds-result.changedIds
                    refreshPending.intValue++
                }
                if(Build.VERSION.SDK_INT>=30) {
                    runCatching {
                        val uris=when(val remaining=result.remaining) {
                            is VideoFileMutation.Rename -> listOf(remaining.video.uri)
                            is VideoFileMutation.Delete -> remaining.videos.map { it.uri }
                            is VideoFileMutation.Trash -> remaining.videos.map { it.uri }
                        }
                        val request=when(result.remaining) {
                            is VideoFileMutation.Rename -> MediaStore.createWriteRequest(context.contentResolver,uris)
                            is VideoFileMutation.Delete -> MediaStore.createDeleteRequest(context.contentResolver,uris)
                            is VideoFileMutation.Trash -> MediaStore.createDeleteRequest(
                                context.contentResolver,uris)
                        }
                        mutationConsentLauncher.launch(IntentSenderRequest.Builder(request.intentSender).build())
                        consentRetryMutation=result.remaining
                    }.onFailure {
                        (result.remaining as? VideoFileMutation.Trash)?.videos?.forEach {
                            LegacyRecycleBin(context).discard(it.id)
                        }
                        pendingVideoMutation=null
                        consentRetryMutation=null
                        notice="Couldn't request Android permission: ${it.localizedMessage ?: "unsupported video location"}"
                    }
                } else {
                    pendingVideoMutation=null
                    notice="Android did not authorize changing this video"
                }
            }
            is VideoMutationResult.Recoverable -> {
                mutationBusy=false
                if(result.changedIds.isNotEmpty()) {
                    selectedIds=selectedIds-result.changedIds
                    refreshPending.intValue++
                }
                runCatching {
                    mutationConsentLauncher.launch(IntentSenderRequest.Builder(result.sender).build())
                    consentRetryMutation=result.remaining
                }.onFailure {
                    (result.remaining as? VideoFileMutation.Trash)?.videos?.forEach {
                        LegacyRecycleBin(context).discard(it.id)
                    }
                    pendingVideoMutation=null
                    consentRetryMutation=null
                    notice="Couldn't open Android's permission request: ${it.localizedMessage}"
                }
            }
            is VideoMutationResult.Failed -> {
                mutationBusy=false
                pendingVideoMutation=null
                if(result.changedIds.isNotEmpty()) {
                    selectedIds=selectedIds-result.changedIds
                    refreshPending.intValue++
                }
                val action=when(operation) {
                    is VideoFileMutation.Rename -> "Rename"
                    is VideoFileMutation.Delete -> "Delete"
                    is VideoFileMutation.Trash -> "Move to Recycle Bin"
                }
                notice="$action failed: ${result.error.localizedMessage ?: "I/O error"}"
            }
        }
    }
    val deleteLauncher=rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        if(result.resultCode==Activity.RESULT_OK){
            pendingDelete=emptyList();selectedIds=emptySet();refreshPending.intValue++
            notice="Deleted permanently"
        } else pendingDelete=emptyList()
    }
    // Open the system Files picker (including supported Drive/cloud providers) and import
    // actual playable MediaStore entries, not transient document URIs that could expire.
    val playlistDocumentPicker=rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { picked ->
        val target=playlistPickerName
        playlistPickerName=null
        if(target!=null && picked.isNotEmpty()) {
            // Existing device videos belong in the playlist by ID (no duplicate copy).
            // Cloud/document URIs are copied into MediaStore for stable local playback.
            val existingIds=videos.map { it.id }.toSet()
            activity.lifecycleScope.launch {
                importingPlaylist=true
                val result=withContext(Dispatchers.IO) {
                    var copied=0
                    var failed=0
                    picked.distinct().forEach { source ->
                        val inserted=runCatching {
                            val resolver=context.contentResolver
                            val fromMediaProvider=when(source.authority) {
                                "media", "com.android.providers.media.documents" -> true
                                else -> false
                            }
                            val existingId=if(fromMediaProvider) runCatching {
                                if(DocumentsContract.isDocumentUri(context,source))
                                    DocumentsContract.getDocumentId(source).substringAfterLast(':').toLong()
                                else android.content.ContentUris.parseId(source)
                            }.getOrNull() else null
                            if(existingId!=null && existingId in existingIds) {
                                library.addToPlaylist(target,existingId)
                                return@runCatching existingId
                            }
                            val type=(resolver.getType(source) ?: "video/mp4")
                                .takeIf { it.startsWith("video/") } ?: "video/mp4"
                            val name=runCatching {
                                resolver.query(source,arrayOf(android.provider.OpenableColumns.DISPLAY_NAME),null,null,null)
                                    ?.use { cursor -> if(cursor.moveToFirst()) cursor.getString(0) else null }
                            }.getOrNull()?.takeIf { it.isNotBlank() } ?: "Videonic_${System.currentTimeMillis()}.mp4"
                            val values=ContentValues().apply {
                                put(MediaStore.Video.Media.DISPLAY_NAME,name)
                                put(MediaStore.Video.Media.MIME_TYPE,type)
                                if(Build.VERSION.SDK_INT>=29) {
                                    put(MediaStore.Video.Media.RELATIVE_PATH,Environment.DIRECTORY_MOVIES+"/Videonic")
                                    put(MediaStore.Video.Media.IS_PENDING,1)
                                }
                            }
                            val destination=resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI,values)
                                ?: throw IOException("MediaStore insert failed")
                            try {
                                resolver.openInputStream(source)?.use { input ->
                                    resolver.openOutputStream(destination)?.use { output ->
                                        input.copyTo(output,64*1024)
                                    } ?: throw IOException("Cannot open destination")
                                } ?: throw IOException("Cannot open chosen video")
                                if(Build.VERSION.SDK_INT>=29) {
                                    resolver.update(destination,ContentValues().apply {
                                        put(MediaStore.Video.Media.IS_PENDING,0)
                                    },null,null)
                                }
                                val id=android.content.ContentUris.parseId(destination)
                                library.addToPlaylist(target,id)
                                id
                            } catch (e:Exception) {
                                resolver.delete(destination,null,null)
                                throw e
                            }
                        }.getOrNull()
                        if(inserted!=null) copied++ else failed++
                    }
                    copied to failed
                }
                importingPlaylist=false
                refreshPending.intValue++
                notice=when {
                    result.first>0 && result.second==0 -> "${result.first} video${if(result.first==1) "" else "s"} imported to $target"
                    result.first>0 -> "${result.first} imported; ${result.second} failed. Check available storage."
                    else -> "No videos could be imported. Check access and available storage."
                }
            }
        }
    }
    val subtitlePicker=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if(uri!=null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            val player=controller
            val item=player?.currentMediaItem
            if(player!=null && item!=null) {
                val name=uri.lastPathSegment?.lowercase(Locale.ROOT).orEmpty()
                val type=when {
                    name.endsWith(".vtt") -> MimeTypes.TEXT_VTT
                    name.endsWith(".ass") || name.endsWith(".ssa") -> MimeTypes.TEXT_SSA
                    else -> MimeTypes.APPLICATION_SUBRIP
                }
                runCatching {
                    val subtitle=MediaItem.SubtitleConfiguration.Builder(uri)
                        .setMimeType(type).setLanguage("und").setSelectionFlags(C.SELECTION_FLAG_DEFAULT).build()
                    val existing=item.localConfiguration?.subtitleConfigurations.orEmpty()
                    val updated=item.buildUpon().setSubtitleConfigurations(existing+subtitle).build()
                    val index=player.currentMediaItemIndex
                    val currentPosition=player.currentPosition.coerceAtLeast(0L)
                    val wasPlaying=player.playWhenReady
                    player.replaceMediaItem(index,updated)
                    player.seekTo(index,currentPosition)
                    player.playWhenReady=wasPlaying
                    player.trackSelectionParameters=player.trackSelectionParameters.buildUpon()
                        .setTrackTypeDisabled(C.TRACK_TYPE_TEXT,false).build()
                    trackDialog=null;controlsVisible=true;controlTick++
                }.onFailure { notice="Could not attach subtitles: ${it.localizedMessage}" }
            }
        }
    }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { permitted=it }

    fun refresh() {
        // Used by Retry. The same effect also processes post-rename/import scans.
        refreshPending.intValue++
    }
    // A new request cancels a previous query; an older result cannot overwrite
    // the newest media list. Never blank the existing list for a manual refresh.
    LaunchedEffect(permitted,refreshPending.intValue,pullRefreshPending.intValue) {
        if(!permitted) {
            loading=false
            pullRefreshing=false
            return@LaunchedEffect
        }
        if(videos.isEmpty() && !pullRefreshing) loading=true
        scanError=null
        try {
            val result=withContext(Dispatchers.IO) { runCatching { VideoRepository(context).load() } }
            result.onSuccess { videos=it }
            result.onFailure { error ->
                if(videos.isEmpty()) scanError=error.localizedMessage ?: "MediaStore scan failed"
                else notice="Could not refresh videos. Try again."
            }
        } finally {
            loading=false
            pullRefreshing=false
        }
    }
    val pullEnabled=permitted && !loading && (tab=="Videos" || tab=="Folders") &&
        subpage==null && selectedIds.isEmpty()
    val pullThresholdPx=with(LocalDensity.current) { 65.dp.toPx() }
    // The nested-scroll child gets first chance to scroll. Only an unconsumed
    // downward drag at the TOP of a list or grid accumulates a refresh gesture.
    // Horizontal swipes, normal upward scrolling and playback gestures are unchanged.
    val pullConnection=remember(pullEnabled,pullRefreshing,pullThresholdPx) {
        object: NestedScrollConnection {
            override fun onPreScroll(available:Offset,source:NestedScrollSource):Offset {
                if(!pullEnabled || pullRefreshing || source!=NestedScrollSource.UserInput ||
                    available.y>=0f || pullDistancePx<=0f) return Offset.Zero
                val consumed=available.y.coerceAtLeast(-pullDistancePx)
                pullDistancePx=(pullDistancePx+consumed).coerceAtLeast(0f)
                return Offset(0f,consumed)
            }
            override fun onPostScroll(consumed:Offset,available:Offset,source:NestedScrollSource):Offset {
                if(!pullEnabled || pullRefreshing || source!=NestedScrollSource.UserInput ||
                    available.y<=0f) return Offset.Zero
                pullDistancePx=(pullDistancePx+available.y*.55f).coerceAtMost(pullThresholdPx*1.55f)
                return Offset(0f,available.y)
            }
            override suspend fun onPreFling(available:Velocity):Velocity {
                val shouldRefresh=pullEnabled && !pullRefreshing && pullDistancePx>=pullThresholdPx
                pullDistancePx=0f
                if(shouldRefresh) {
                    pullRefreshing=true
                    pullRefreshPending.intValue++
                }
                return Velocity.Zero
            }
        }
    }
    LaunchedEffect(tab,folder,subpage,playerExpanded) { pullDistancePx=0f }
    // Reconnect the player surface to the EXISTING Media3 session. Never start a second player.
    LaunchedEffect(controller, videos, activity.notificationOpenRequest) {
        if(activity.notificationOpenRequest <= 0) return@LaunchedEffect
        val item=controller?.currentMediaItem ?: return@LaunchedEffect
        val uri=item.localConfiguration?.uri
        val liveVideo = videos.firstOrNull { it.id.toString()==item.mediaId }
            ?: playing?.takeIf { it.id.toString()==item.mediaId }
            ?: uri?.takeIf { it.scheme=="content" }?.let { mediaUri ->
                LocalVideo(item.mediaId.toLongOrNull() ?: -1L, mediaUri,
                    android.net.Uri.decode(mediaUri.lastPathSegment ?: "Video"),
                    controller.duration.coerceAtLeast(0L),0L,"Media",System.currentTimeMillis())
            }
        if(liveVideo!=null) {
            surfaceAttachRequest=item.mediaId to controller.currentPosition.coerceAtLeast(0L)
            aspectIndex=0; scrubbing=false; playerSurfaceEpoch++
            playing=liveVideo;playerExpanded=true;controlsVisible=true;lockPlayer=false;controlTick++
            activity.finishNotificationOpen()
        } else if(!loading) {
            activity.finishNotificationOpen()
        }
    }
    fun startVideo(video: LocalVideo, startAt:Long) {
        if(controller==null) {
            notice="Player is connecting. Please try again."
            return
        }
        cancelOldSeekRecovery()
        playerOpenEpoch++
        surfaceAttachRequest=null
        lastSeekRecoveryStartedAt=0L
        queuedStartupSeek=null
        pendingSeekTarget=null
        val isMkv=video.title.endsWith(".mkv",ignoreCase=true)
        resumeStartRequest=if(startAt>0L) (video.id.toString() to startAt) else null
        restartPromptVideoId=if(startAt>=1000L) video.id.toString() else null
        restartPromptTargetMs=startAt.coerceAtLeast(0L)
        restartPromptVisible=false
        activity.protectMkvResume(video.id,startAt,video.title.endsWith(".mkv",ignoreCase=true))
        // Headphone mode must be deliberately enabled for each opened video.
        backgroundAudio=false
        appPrefs.edit().putBoolean("background_audio_enabled",false).apply()
        aspectIndex=0; scrubbing=false; playerSurfaceEpoch++
        // Clear the previous media item's displayed clock before the new player
        // timeline arrives. A stale progress value looks like a startup jump.
        position=startAt.coerceAtLeast(0L)
        duration=video.duration.coerceAtLeast(0L)
        scrubFraction=0f
        speedLockedAt=null;holdSpeedActive=false
        playing=video; playerExpanded=true; controlsVisible=true; lockPlayer=false; controlTick++
        playbackError=null;resumePositionFailed=false;decoderPicker=false;decoderInfo=false;trackDialog=null;speedDialog=false
        library.visited(video.id)
        recent=library.recent()
        val queue=if(autoPlayNext) videos.ifEmpty { listOf(video) } else listOf(video)
        val start=queue.indexOfFirst{it.id==video.id}.coerceAtLeast(0)
        android.util.Log.i("VideonicTimeline", "start videoId=${video.id} positionMs=$startAt")
        if(startAt>0L) controller?.pause()
        controller?.setMediaItems(queue.map{item->MediaItem.Builder().setUri(item.uri)
            .setMediaId(item.id.toString()).build()},start,
            // TIME_UNSET uses the file's natural default start. Forcing an
            // explicit 0ms seek before the first MKV timeline exists can cause
            // an apparent jump when its first timestamps/keyframes are later.
            if(startAt<=0L) C.TIME_UNSET else startAt)
        controller?.repeatMode=repeatMode
        controller?.shuffleModeEnabled=shuffled
        controller?.prepare()
        applyUnifiedSpeed(defaultSpeed)
        if(keepScreenOn) activity.window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        if(startAt<=0L) controller?.play()
        if(video.title.endsWith(".mkv", ignoreCase=true)) {
            // Wait until the first frames actually play before reading a large
            // local MKV to prepare a seek index. This scan must never trigger a seek.
            val openingToken=playerOpenEpoch
            activity.lifecycleScope.launch {
                delay(4500L)
                if(playerOpenEpoch==openingToken &&
                    controller?.currentMediaItem?.mediaId==video.id.toString() &&
                    controller?.playbackState==Player.STATE_READY) {
                    controller?.sendCustomCommand(
                        SessionCommand(VideonicPlaybackService.ACTION_PREPARE_MKV_SEEK_INDEX,Bundle.EMPTY),
                        Bundle.EMPTY)
                }
            }
        }
    }
    fun openVideo(video:LocalVideo) {
        // Opening the already-running video must reattach the surface instead
        // of replacing its MediaItems (which always resets the queue/position).
        if(playing?.id==video.id && controller?.currentMediaItem?.mediaId==video.id.toString()) {
            surfaceAttachRequest=video.id.toString() to
                (controller?.currentPosition?.coerceAtLeast(0L) ?: 0L)
            cancelOldSeekRecovery()
            aspectIndex=0; scrubbing=false; playerSurfaceEpoch++
            playerExpanded=true; controlsVisible=true;lockPlayer=false;controlTick++
            controller?.play()
            return
        }
        val saved=if(resumePlayback) library.position(video.id).coerceAtLeast(0L) else 0L
        // When the end of a video was already reached, start again naturally.
        val resumeAt=if(video.duration>0L && saved>=video.duration-1500L) 0L else saved
        startVideo(video,resumeAt)
    }
    fun resumeRecentVideo(video:LocalVideo) {
        if(playing?.id==video.id && controller?.currentMediaItem?.mediaId==video.id.toString()) {
            openVideo(video)
            return
        }
        // Recent always resumes: do not put the user through the generic resume/start-over dialog.
        val saved=library.position(video.id).coerceAtLeast(0L)
        val safeStart=if(video.duration>0L && saved>=video.duration-1500L) 0L else saved
        startVideo(video,safeStart)
    }
    fun closePlayer() {
        cancelOldSeekRecovery()
        playerOpenEpoch++
        resumeStartRequest=null
        restartPromptVideoId=null
        restartPromptVisible=false
        // Never overwrite a valid resume position with the stale UI clock.
        val liveId=controller?.currentMediaItem?.mediaId
        val livePosition=controller?.currentPosition ?: 0L
        playing?.takeIf { it.id.toString()==liveId }?.let { current ->
            if(activity.canSavePlaybackPosition(current.id,livePosition))
                library.savePosition(current.id,livePosition)
        }
        controller?.stop(); controller?.clearMediaItems()
        speedLockedAt=null;holdSpeedActive=false
        playing=null; playerExpanded=false; speedDialog=false; lockPlayer=false
        aspectIndex=0; scrubbing=false
        activity.requestedOrientation=ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        activity.window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }
    DisposableEffect(controller) {
        if(controller==null) onDispose {} else {
            val listener=object: Player.Listener {
                override fun onIsPlayingChanged(isPlaying:Boolean) {
                    playingNow=isPlaying
                    // Persist on pause too, not just from a periodic UI timer.
                    if(!isPlaying && resumeStartRequest==null) {
                        val id=controller.currentMediaItem?.mediaId?.toLongOrNull()
                        val actual=controller.currentPosition
                        if(id!=null && activity.canSavePlaybackPosition(id,actual))
                            library.savePosition(id,actual)
                    }
                }
                override fun onPositionDiscontinuity(oldPosition:Player.PositionInfo,
                    newPosition:Player.PositionInfo, reason:Int) {
                    android.util.Log.i("VideonicTimeline",
                        "reason=$reason old=${oldPosition.positionMs} new=${newPosition.positionMs} " +
                        "state=${controller.playbackState} seekPending=${pendingSeekTarget!=null}")
                }
                override fun onPlayerError(error:PlaybackException) {
                    if(!decoderBusy) {
                        resumePositionFailed=false
                        playbackError="${error.errorCodeName}: ${error.localizedMessage ?: "This file could not be decoded on this device."}"
                        controlsVisible=true;controlTick++
                    }
                }
                override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                    val item=videos.firstOrNull { it.id.toString()==mediaItem?.mediaId }
                    if(item!=null) {
                        playing=item
                        library.visited(item.id)
                        recent=library.recent()
                    }
                }
                override fun onPlaybackStateChanged(playbackState:Int) {
                    duration=controller.duration.coerceAtLeast(0)
                    if(pendingSeekTarget==null) position=controller.currentPosition.coerceAtLeast(0)
                }
                override fun onPlaybackParametersChanged(
                    playbackParameters:androidx.media3.common.PlaybackParameters) {
                    // Also track changes originating from the connected player session.
                    speed=playbackParameters.speed
                }
            }
            controller.addListener(listener)
            playingNow=controller.isPlaying
            speed=controller.playbackParameters.speed
            onDispose { controller.removeListener(listener) }
        }
    }
    LaunchedEffect(controller, playing?.id) {
        var lastPositionSaveAt=0L
        while(controller!=null && playing!=null) {
            val actual=controller.currentPosition.coerceAtLeast(0)
            val requested=pendingSeekTarget
            if(requested!=null) {
                val done=kotlin.math.abs(actual-requested)<=2500L ||
                    android.os.SystemClock.elapsedRealtime()>pendingSeekDeadline
                if(done) { pendingSeekTarget=null;position=actual }
                else position=requested
            } else position=actual
            duration=controller.duration.coerceAtLeast(0)
            // Persist the real Media3 position, only for the matching media item.
            // Throttle writes to keep playback/UI smooth during frequent position ticks.
            if(pendingSeekTarget==null && resumeStartRequest==null && actual>=1000L &&
                controller.currentMediaItem?.mediaId==playing?.id?.toString()) {
                val now=android.os.SystemClock.elapsedRealtime()
                if(now-lastPositionSaveAt>=2000L) {
                    playing?.let {
                        if(activity.canSavePlaybackPosition(it.id,actual))
                            library.savePosition(it.id,actual)
                    }
                    lastPositionSaveAt=now
                }
            }
            delay(400L)
        }
    }
    LaunchedEffect(lockPlayer,lockIconTick,playerExpanded,inPip) {
        if(lockPlayer && playerExpanded && !inPip) {
            delay(3000L)
            lockIconVisible=false
        } else {
            lockIconVisible=false
        }
    }
    LaunchedEffect(controlTick,playerExpanded,lockPlayer,speedDialog,trackDialog,volumePopup,brightnessPopup,decoderPicker,decoderInfo,overflowOpen,playbackError) {
        if(playerExpanded && !lockPlayer && !speedDialog && trackDialog==null && !volumePopup && !brightnessPopup && !decoderPicker && !decoderInfo && !overflowOpen && playbackError==null) {
            delay(5000)
            controlsVisible=false
        }
    }
    LaunchedEffect(gestureTick) { if(gestureLabel!=null){delay(1400);gestureLabel=null;gestureMode=null} }
    BackHandler(playerExpanded || folder!=null || subpage!=null || tab!="Videos") {
        when {
            playerExpanded -> { if(lockPlayer){lockPlayer=false;lockIconVisible=false;controlsVisible=true;controlTick++} else {
                val activeId=controller?.currentMediaItem?.mediaId
                val actual=controller?.currentPosition ?: 0L
                playing?.takeIf{it.id.toString()==activeId}?.let {
                    if(activity.canSavePlaybackPosition(it.id,actual))
                        library.savePosition(it.id,actual)
                }
                cancelOldSeekRecovery();playerExpanded=false; isFullscreen=false; speedDialog=false; aspectIndex=0; scrubbing=false
                restartPromptVideoId=null;restartPromptVisible=false
                activity.requestedOrientation=ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            } }
            subpage!=null -> subpage=parentPage(subpage)
            folder!=null -> { folder=null;query="";librarySearchVisible=false }
            else -> { tab="Videos";query="" }
        }
    }

    // Selection actions must never leak into Recent or other screens after navigation.
    LaunchedEffect(tab,folder,subpage) { selectedIds=emptySet() }
    SideEffect { activity.playerScreenVisible = playerExpanded && playing != null }
    var lastRootBackAt by remember { mutableLongStateOf(0L) }
    BackHandler(!playerExpanded && folder==null && subpage==null && tab=="Videos") {
        val now=android.os.SystemClock.elapsedRealtime()
        if(now-lastRootBackAt <= 2000L) activity.finish()
        else { lastRootBackAt=now; Toast.makeText(context,"Press Back again to exit",Toast.LENGTH_SHORT).show() }
    }

    val scheme=if(dark) darkColorScheme(
        primary=selectedThemeColor.darkPrimary,onPrimary=Color.White,
        primaryContainer=selectedThemeColor.darkPrimary.copy(alpha=.22f),onPrimaryContainer=Color.White,
        secondary=selectedThemeColor.darkSecondary,onSecondary=Color(0xFF202526),
        secondaryContainer=selectedThemeColor.darkSecondary.copy(alpha=.22f),onSecondaryContainer=Color(0xFFE1E6E5),
        background=Color(0xFF111213),onBackground=Color(0xFFF2F2EF),
        surface=Color(0xFF1A1C1D),onSurface=Color(0xFFF2F2EF),
        surfaceVariant=Color(0xFF292B2D),onSurfaceVariant=Color(0xFFBEC0C2),
        outline=Color(0xFF777A7C),outlineVariant=Color(0xFF444749),
        error=Color(0xFFFFB4AB)
    ) else lightColorScheme(
        primary=selectedThemeColor.primary,onPrimary=Color.White,
        primaryContainer=selectedThemeColor.primary.copy(alpha=.12f),
        onPrimaryContainer=selectedThemeColor.primary,
        secondary=selectedThemeColor.secondary,
        secondaryContainer=selectedThemeColor.secondary.copy(alpha=.12f),
        onSecondaryContainer=selectedThemeColor.secondary,
        background=Color.White,onBackground=Color(0xFF0F172A),
        surface=Color.White,onSurface=Color(0xFF0F172A),
        surfaceVariant=Color(0xFFF0F3F8),onSurfaceVariant=Color(0xFF64748B)
    )
    MaterialTheme(colorScheme=scheme) {
        val surface=MaterialTheme.colorScheme.background
        val textColor=MaterialTheme.colorScheme.onBackground
        if(playerExpanded && playing!=null) {
            val item=playing!!
            Box(Modifier.fillMaxSize().clipToBounds().background(Color.Black)) {
                // Only this expanded view may own Media3's video surface. The mini-player
                // below uses a static thumbnail; attaching two PlayerViews to one Player
                // can leave the new surface using stale scaling / video output.
                if(controller!=null) key(playerSurfaceEpoch, item.id, landscape) {
                    // Some MKV streams report inconsistent output dimensions after their
                    // TextureView is detached and reattached. In Original mode, constrain
                    // the ENTIRE video surface to the source's landscape/portrait ratio.
                    // This independent frame keeps a stale TextureView matrix from
                    // stretching the picture to the full portrait window.
                    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment=Alignment.Center) {
                        val videoSize = controller.videoSize
                        val videoRatio = if (videoSize.width > 0 && videoSize.height > 0) {
                            videoSize.width.toFloat() / videoSize.height.toFloat()
                        } else 16f / 9f

                        val videoFrame = if (!landscape && aspectIndex == 0) {
                            Modifier.fillMaxWidth().aspectRatio(videoRatio)
                        } else {
                            Modifier.fillMaxSize()
                        }
                        AndroidView(
                            factory={ ctx -> (android.view.LayoutInflater.from(ctx)
                                .inflate(R.layout.videonic_player_texture,null) as PlayerView).apply {
                                useController=false
                                setKeepContentOnPlayerReset(true)
                                resizeMode=AspectRatioFrameLayout.RESIZE_MODE_FIT
                                layoutParams=ViewGroup.LayoutParams(-1,-1)
                                player=controller
                                post { requestLayout() }
                            } },
                            update={ view ->
                                val targetMode = if (!landscape) {
                                    when(aspectIndex) {
                                        1 -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                                        2 -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                                        3 -> AspectRatioFrameLayout.RESIZE_MODE_FIXED_WIDTH
                                        else -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                                    }
                                } else if (fullscreenStretch) {
                                    AspectRatioFrameLayout.RESIZE_MODE_FILL
                                } else {
                                    when(aspectIndex) {
                                        1 -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                                        2 -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                                        3 -> AspectRatioFrameLayout.RESIZE_MODE_FIXED_WIDTH
                                        else -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                                    }
                                }
                                if (view.resizeMode != targetMode) {
                                    view.resizeMode = targetMode
                                }
                                view.scaleX = 1f
                                view.scaleY = 1f
                                if (view.player !== controller) {
                                    view.player = controller
                                }
                                view.requestLayout()
                                view.invalidate()
                            },
                            onRelease={ view -> view.player=null },
                            modifier=videoFrame.graphicsLayer {
                                scaleX = videoZoom
                                scaleY = videoZoom
                                translationX = videoPanX
                                translationY = videoPanY
                            }
                        )
                    }
                }
                if(resumeStartRequest?.first==item.id.toString() ||
                    surfaceAttachRequest?.first==item.id.toString() ||
                    (resumePositionFailed && playing?.id==item.id)) {
                    Box(
                        Modifier.fillMaxSize().background(Color.Black),
                        contentAlignment=Alignment.Center
                    ) {
                        CircularProgressIndicator(color=Color.White.copy(alpha=.82f))
                    }
                }
                if(!inPip) {
                    Box(Modifier.fillMaxSize()
                        .pointerInput(lockPlayer,doubleTapEnabled,gestureLevelsEnabled,seekSeconds,controller,speedLockedAt) {
                            if(lockPlayer) {
                                detectTapGestures(onTap={
                                    lockIconVisible=true
                                    lockIconTick++
                                })
                            } else {
                                var lastTapAt=0L
                                var lastTapX=0f
                                awaitEachGesture {
                                    val down=awaitFirstDown(requireUnconsumed=false)
                                    val systemBackEdge=32.dp.toPx()
                                    if(down.position.x <= systemBackEdge || down.position.x >= size.width-systemBackEdge) {
                                        while(true) {
                                            val edgeEvent=awaitPointerEvent()
                                            if(edgeEvent.changes.none { it.pressed }) break
                                        }
                                        return@awaitEachGesture
                                    }
                                    val startX=down.position.x
                                    var previous=down.position
                                    var dx=0f;var dy=0f
                                    var direction=0 // 1 seek, 2 brightness, 3 volume
                                    val origin=controller?.currentPosition?.coerceAtLeast(0L) ?: 0L
                                    var destination=origin
                                    var boosting=false
                                    var lockedDuringGesture=false
                                    val originalSpeed=controller?.playbackParameters?.speed ?: speed
                                    val controlsBeforeHold=controlsVisible
                                    val speedSteps=listOf(.5f,1f,1.5f,2f,2.5f,3f,4f)
                                    var chosenSpeed=longPressBoost
                                    var finished=false
                                    val dragThreshold=20.dp.toPx()
                                    val holdHandler=android.os.Handler(android.os.Looper.getMainLooper())
                                    val startHold=Runnable {
                                        if(!finished && !boosting && direction==0 && abs(dx)<dragThreshold && abs(dy)<dragThreshold) {
                                            gestureLabel=null;gestureMode=null
                                            val lockedSpeed=speedLockedAt
                                            if(lockedSpeed!=null) {
                                                applyUnifiedSpeed(lockedSpeed)
                                                speedLockChipVisible=false
                                                speedDialog=true
                                                controlsVisible=true
                                                controlTick++
                                            } else {
                                                boosting=true
                                                holdSpeedActive=true
                                                chosenSpeed=longPressBoost
                                                holdSpeedSelected=chosenSpeed
                                                applyUnifiedSpeed(chosenSpeed)
                                                controlsVisible=false;controlTick++
                                            }
                                        }
                                    }
                                    holdHandler.postDelayed(startHold,340L)
                                    try {
                                        while(!finished) {
                                            val event=awaitPointerEvent()
                                            val pressedPointers=event.changes.filter { it.pressed }

                                            if(pressedPointers.size >= 2) {
                                                holdHandler.removeCallbacks(startHold)
                                                val firstId=pressedPointers[0].id
                                                val secondId=pressedPointers[1].id
                                                var previousDistance:Float = run {
                                                    val pdx=pressedPointers[0].position.x-pressedPointers[1].position.x
                                                    val pdy=pressedPointers[0].position.y-pressedPointers[1].position.y
                                                    kotlin.math.sqrt((pdx*pdx+pdy*pdy).toDouble()).toFloat()
                                                }
                                                var previousCenterX=(pressedPointers[0].position.x+pressedPointers[1].position.x)/2f
                                                var previousCenterY=(pressedPointers[0].position.y+pressedPointers[1].position.y)/2f
                                                pressedPointers.forEach { it.consume() }
                                                var pinchActive=true

                                                while(pinchActive) {
                                                    val pinchEvent=awaitPointerEvent()
                                                    val first=pinchEvent.changes.firstOrNull { it.id==firstId }
                                                    val second=pinchEvent.changes.firstOrNull { it.id==secondId }

                                                    if(first==null || second==null || !first.pressed || !second.pressed) {
                                                        pinchEvent.changes.forEach { it.consume() }
                                                        pinchActive=false
                                                    } else {
                                                        val pdx=first.position.x-second.position.x
                                                        val pdy=first.position.y-second.position.y
                                                        val currentDistance=kotlin.math.sqrt((pdx*pdx+pdy*pdy).toDouble()).toFloat()
                                                        val currentCenterX=(first.position.x+second.position.x)/2f
                                                        val currentCenterY=(first.position.y+second.position.y)/2f

                                                        if(previousDistance>0f && currentDistance>0f) {
                                                            val factor=currentDistance/previousDistance
                                                            val nextZoom=videoZoom*factor
                                                            if(factor.isFinite() && factor>0f && nextZoom.isFinite() && nextZoom>0f) {
                                                                videoZoom=nextZoom.coerceIn(0.25f,2f)
                                                                pinchZoomActive=true
                                                                zoomIndicatorVisible=true
                                                                zoomIndicatorTick++
                                                            }
                                                        }
                                                        val maxPanX=(size.width.toFloat()*(videoZoom-1f)/2f).coerceAtLeast(0f)
                                                        val maxPanY=(size.height.toFloat()*(videoZoom-1f)/2f).coerceAtLeast(0f)
                                                        val nextPanX=videoPanX+(currentCenterX-previousCenterX)
                                                        val nextPanY=videoPanY+(currentCenterY-previousCenterY)
                                                        if(nextPanX.isFinite()) videoPanX=nextPanX.coerceIn(-maxPanX,maxPanX)
                                                        if(nextPanY.isFinite()) videoPanY=nextPanY.coerceIn(-maxPanY,maxPanY)

                                                        previousDistance=currentDistance
                                                        previousCenterX=currentCenterX
                                                        previousCenterY=currentCenterY
                                                        pinchEvent.changes.forEach { it.consume() }
                                                    }
                                                }
                                                finished=true
                                                continue
                                            }

                                            val change=event.changes.firstOrNull { it.id==down.id }
                                            if(change==null) { finished=true;continue }
                                            if(!change.pressed) {
                                                when {
                                                    direction==1 -> {
                                                        requestSeek(destination)
                                                    }
                                                    direction==2 || direction==3 -> Unit
                                                    boosting -> Unit
                                                    else -> {
                                                        val tapNow=down.uptimeMillis
                                                        val isCenter=startX in (size.width*.33f)..(size.width*.67f)
                                                        val side=if(startX>size.width/2f) 1 else -1
                                                        val isRapidTap=(tapNow-lastDoubleTapTime)<750L && side==lastDoubleTapSide
                                                        val isDoubleTap=(tapNow-lastTapAt) in 1L..360L && abs(startX-lastTapX)<95.dp.toPx() && (isCenter || doubleTapEnabled)

                                                        if(isRapidTap || isDoubleTap) {
                                                            singleTapHandler.removeCallbacksAndMessages(null)
                                                            val player=controller
                                                            if(player!=null) {
                                                                if(isCenter && !isRapidTap) {
                                                                    if(player.isPlaying) player.pause() else player.play()
                                                                    lastTapAt=0L
                                                                } else {
                                                                    val currentSec=if(isRapidTap) cumulativeSeekSeconds+seekSeconds else seekSeconds
                                                                    cumulativeSeekSeconds=currentSec
                                                                    lastDoubleTapSide=side
                                                                    lastDoubleTapTime=tapNow
                                                                    val delta=side*seekSeconds*1000L
                                                                    val max=videoDurationFallback(player,duration)
                                                                    val target=(player.currentPosition+delta).coerceAtLeast(0L)
                                                                    requestSeek(if(max>0L) target.coerceAtMost(max) else target)
                                                                    gestureLabel=if(side>0) "+${currentSec}s" else "-${currentSec}s"
                                                                    gestureMode="Seek"
                                                                    gestureTick++
                                                                    lastTapAt=tapNow
                                                                    // Preserve exact state before tap sequence: if controls were hidden, they stay hidden!
                                                                    controlsVisible=controlsBeforeTapSequence
                                                                    if(controlsVisible) controlTick++
                                                                }
                                                            }
                                                        } else {
                                                            controlsBeforeTapSequence=controlsVisible
                                                            lastTapAt=tapNow
                                                            lastTapX=startX
                                                            cumulativeSeekSeconds=0
                                                            lastDoubleTapSide=0
                                                            singleTapHandler.removeCallbacksAndMessages(null)
                                                            if(doubleTapEnabled && !isCenter) {
                                                                singleTapHandler.postDelayed({
                                                                    controlsVisible=!controlsVisible
                                                                    controlTick++
                                                                    if(speedLockedAt!=null) {
                                                                        speedLockChipVisible=true
                                                                        speedLockChipTick++
                                                                    }
                                                                }, 250L)
                                                            } else {
                                                                controlsVisible=!controlsVisible
                                                                controlTick++
                                                                if(speedLockedAt!=null) {
                                                                    speedLockChipVisible=true
                                                                    speedLockChipTick++
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                                finished=true
                                            } else {
                                                val delta=change.position-previous
                                                previous=change.position
                                                dx+=delta.x;dy+=delta.y
                                                if(boosting) {
                                                    change.consume()
                                                    if(!lockedDuringGesture) {
                                                        val originIndex=speedSteps.indices.minByOrNull { abs(speedSteps[it]-longPressBoost) } ?: 3
                                                        val movement=(dx / 18.dp.toPx()).toInt()
                                                        val newSpeed=speedSteps[(originIndex+movement).coerceIn(0,speedSteps.lastIndex)]
                                                        if(newSpeed!=chosenSpeed) {
                                                            chosenSpeed=newSpeed
                                                            holdSpeedSelected=chosenSpeed
                                                            applyUnifiedSpeed(chosenSpeed)
                                                        }
                                                        if(dy < -56.dp.toPx()) {
                                                            lockedDuringGesture=true
                                                            applyUnifiedSpeed(chosenSpeed, keepGestureLock=true)
                                                            holdSpeedActive=false
                                                        }
                                                    }
                                                } else {
                                                    if(direction==0) {
                                                        if(abs(dx)>dragThreshold && abs(dx)>abs(dy)*1.2f) {
                                                            holdHandler.removeCallbacks(startHold)
                                                            direction=1
                                                        } else if(gestureLevelsEnabled && abs(dy)>dragThreshold && abs(dy)>abs(dx)*1.2f) {
                                                            holdHandler.removeCallbacks(startHold)
                                                            direction=if(startX<size.width/2f) 2 else 3
                                                        }
                                                    }
                                                    if(direction!=0) {
                                                        change.consume()
                                                        when(direction) {
                                                            1 -> {
                                                                val player=controller
                                                                val range=player?.let { videoDurationFallback(it,duration) } ?: duration
                                                                if(range>0L && player!=null) {
                                                                    val pxPerSec=8.dp.toPx()
                                                                    val scrubSec=(dx / pxPerSec).toLong()
                                                                    destination=(origin+scrubSec*1000L).coerceIn(0L,range)
                                                                    lastDoubleTapSide=if(dx<0f)-1 else 1
                                                                    gestureLabel="${clock(destination)} / ${clock(range)}"
                                                                } else gestureLabel=null
                                                                gestureMode="SeekSwipe";gestureTick++
                                                            }
                                                            2 -> setBrightness((brightnessLevel-delta.y/size.height*1.5f).coerceIn(0f,1f))
                                                            3 -> setVolume((volumeLevel-delta.y/size.height*1.5f).coerceIn(0f,1f))
                                                        }
                                                        if(direction==1) {
                                                            controlsVisible=false
                                                        } else {
                                                            controlsVisible=true
                                                            controlTick++
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    } finally {
                                        holdHandler.removeCallbacks(startHold)
                                        if(boosting) {
                                            holdSpeedActive=false
                                            if(!lockedDuringGesture) {
                                                applyUnifiedSpeed(originalSpeed)
                                            }
                                            controlsVisible=controlsBeforeHold;controlTick++
                                        }
                                    }
                                }
                            }
                        }
                    )

                }
                if(!inPip && zoomIndicatorVisible) {
                    Surface(
                        modifier=Modifier.align(Alignment.Center),
                        shape=RoundedCornerShape(50),
                        color=Color(0xE91A2030),
                        border=BorderStroke(.8.dp,Color.White.copy(alpha=.28f)),
                        shadowElevation=5.dp
                    ) {
                        Text(
                            "${((videoZoom*100f)+0.5f).toInt()}%",
                            modifier=Modifier.padding(horizontal=20.dp,vertical=10.dp),
                            color=Color.White,fontSize=18.sp,fontWeight=FontWeight.Bold
                        )
                    }
                }
                if(!inPip && holdSpeedActive) {
                    // Keep the actual speed bar small and near the top. Explain
                    // the lock gesture in a separate, unobtrusive label below it.
                    Column(
                        modifier=Modifier.align(Alignment.TopCenter).statusBarsPadding()
                            .padding(top=if(landscape) 16.dp else 78.dp),
                        horizontalAlignment=Alignment.CenterHorizontally,
                        verticalArrangement=Arrangement.spacedBy(5.dp)
                    ) {
                        Surface(
                            modifier=Modifier.width(174.dp),
                            shape=RoundedCornerShape(50),
                            color=Color(0xE91A2030),
                            border=BorderStroke(.7.dp,Color.White.copy(alpha=.25f))
                        ) {
                            Row(Modifier.padding(horizontal=5.dp,vertical=4.dp),
                                verticalAlignment=Alignment.CenterVertically,
                                horizontalArrangement=Arrangement.spacedBy(5.dp)) {
                                Surface(color=Accent,shape=RoundedCornerShape(50)) {
                                    Text("» ${speedLabel(holdSpeedSelected)}x",color=Color.White,
                                        fontWeight=FontWeight.Bold,fontSize=10.sp,maxLines=1,
                                        modifier=Modifier.padding(horizontal=7.dp,vertical=4.dp))
                                }
                                Row(Modifier.weight(1f),horizontalArrangement=Arrangement.SpaceBetween,
                                    verticalAlignment=Alignment.CenterVertically) {
                                    listOf(.5f,1f,1.5f,2f,2.5f,3f,4f).forEach { option ->
                                        Box(Modifier.size(if(option==holdSpeedSelected)5.dp else 3.dp)
                                            .background(if(option==holdSpeedSelected)Accent else Color(0xFF9CA8C0),RoundedCornerShape(50)))
                                    }
                                }
                                Icon(Icons.Default.ArrowUpward,"Swipe up to lock",
                                    tint=Color(0xFFFFD4D4),modifier=Modifier.size(11.dp))
                            }
                        }
                        Surface(
                            shape=RoundedCornerShape(50),
                            color=Color(0xDC1A2030),
                            border=BorderStroke(.5.dp,Color.White.copy(alpha=.15f))
                        ) {
                            Text("Swipe up to lock • Release to reset",
                                color=Color(0xFFEAF2FF),fontSize=10.sp,maxLines=1,
                                modifier=Modifier.padding(horizontal=10.dp,vertical=4.dp))
                        }
                    }
                }
                if(!inPip && !lockPlayer && speedLockedAt!=null &&
                    !holdSpeedActive && speedLockChipVisible) {
                    // Short-lived, compact speed-lock chip. Playback speed is
                    // NOT changed by its 3-second auto-hide.
                    Surface(
                        modifier=Modifier.align(Alignment.TopCenter).statusBarsPadding()
                            .padding(top=if(landscape) 16.dp else 78.dp)
                            .clickable(onClickLabel="Reset speed to normal 1x") {
                                // Reset means 1.0x, not the possibly custom speed
                                // that was selected before the hold (e.g. 3.0x).
                                applyUnifiedSpeed(1f)
                                controlsVisible=true;controlTick++
                            },
                        shape=RoundedCornerShape(100),color=Color(0xEE1E293B),
                        border=BorderStroke(.7.dp,Accent.copy(alpha=.75f))
                    ) {
                        Row(Modifier.padding(horizontal=10.dp,vertical=6.dp),
                            verticalAlignment=Alignment.CenterVertically,
                            horizontalArrangement=Arrangement.spacedBy(5.dp)) {
                            Icon(Icons.Default.Lock,null,tint=Color(0xFF93C5FD),modifier=Modifier.size(12.dp))
                            Text("${speedLabel(speedLockedAt!!)}x · Reset to 1x",
                                color=Color.White,fontSize=10.sp,fontWeight=FontWeight.SemiBold,
                                maxLines=1)
                        }
                    }
                }
                if(!inPip && !lockPlayer && gestureLabel!=null) {
                    if (gestureMode == "Brightness" || gestureMode == "Volume") {
                        val isBright = gestureMode == "Brightness"
                        val level = if(isBright) brightnessLevel else volumeLevel
                        val tint = if(isBright) Color(0xFFFFB91D) else Accent
                        Surface(
                            modifier=Modifier.align(if(isBright) Alignment.CenterStart else Alignment.CenterEnd)
                                .padding(horizontal=9.dp),
                            shape=RoundedCornerShape(15.dp),
                            color=Color(0xE8181B26),
                            border=BorderStroke(1.dp,tint.copy(alpha=.55f))
                        ) {
                            Column(
                                Modifier.width(44.dp).padding(vertical=7.dp,horizontal=4.dp),
                                horizontalAlignment=Alignment.CenterHorizontally,
                                verticalArrangement=Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(if(isBright) Icons.Default.Brightness6 else Icons.Default.VolumeUp,null,tint=tint,modifier=Modifier.size(17.dp))
                                Text(if(isBright) "${(level*100).toInt()}%" else "${(level*maxVolume).toInt()}",color=Color.White,fontWeight=FontWeight.Bold,fontSize=10.sp,maxLines=1)
                                Box(Modifier.width(9.dp).height(58.dp).clip(RoundedCornerShape(14.dp)).background(Color(0xFF384254))) {
                                    Box(Modifier.fillMaxWidth().fillMaxHeight(level.coerceIn(0f,1f)).align(Alignment.BottomCenter).background(tint,RoundedCornerShape(20.dp)))
                                }
                                Text(if(isBright) "SUN" else "VOL",color=Color.LightGray,fontSize=8.sp)
                            }
                        }
                    } else if(gestureMode=="SeekSwipe") {
                        Surface(
                            modifier=Modifier.align(Alignment.Center),
                            shape=RoundedCornerShape(50),
                            color=Color.Black.copy(alpha=.72f)
                        ) {
                            Text(gestureLabel.orEmpty(),color=Color.White,
                                fontWeight=FontWeight.Bold,fontSize=16.sp,maxLines=1,
                                modifier=Modifier.padding(horizontal=16.dp,vertical=10.dp))
                        }
                    } else if (gestureMode == "Seek" && lastDoubleTapSide != 0) {
                        Row(
                            modifier=Modifier.align(
                                if(lastDoubleTapSide<0) Alignment.CenterStart else Alignment.CenterEnd
                            ).padding(horizontal=22.dp),
                            verticalAlignment=Alignment.CenterVertically,
                            horizontalArrangement=Arrangement.spacedBy(7.dp)
                        ) {
                            if(lastDoubleTapSide<0) {
                                Icon(Icons.Default.FastRewind,null,tint=Accent,modifier=Modifier.size(22.dp))
                                Text(gestureLabel.orEmpty(),color=Color.White,
                                    fontWeight=FontWeight.Bold,
                                    fontSize=19.sp,
                                    maxLines=1,overflow=TextOverflow.Ellipsis,
                                    modifier=Modifier.widthIn(max=130.dp))
                            } else {
                                Text(gestureLabel.orEmpty(),color=Color.White,
                                    fontWeight=FontWeight.Bold,
                                    fontSize=19.sp,
                                    maxLines=1,overflow=TextOverflow.Ellipsis,
                                    modifier=Modifier.widthIn(max=130.dp))
                                Icon(Icons.Default.FastForward,null,tint=Accent,modifier=Modifier.size(22.dp))
                            }
                        }
                    } else if(gestureMode!="Seek") Surface(modifier=Modifier.align(Alignment.Center).padding(top=80.dp),shape=RoundedCornerShape(50),color=Color.Black.copy(alpha=0.72f),border=BorderStroke(1.dp,Accent.copy(alpha=0.6f))) {
                        Text(gestureLabel!!,color=Color.White,modifier=Modifier.padding(horizontal=20.dp,vertical=12.dp),fontWeight=FontWeight.Bold)
                    }
                }
                if(!inPip && lockPlayer && lockIconVisible) {
                    // 38dp visual (down from 62dp), with a full 48dp touch area.
                    // No persistent banner or label: the picture stays unobstructed.
                    Box(Modifier.align(Alignment.CenterEnd).padding(end=18.dp)
                        .size(48.dp).clickable {
                            lockPlayer=false
                            lockIconVisible=false
                            controlsVisible=true
                            controlTick++
                        },contentAlignment=Alignment.Center) {
                        Surface(modifier=Modifier.size(38.dp),
                            shape=RoundedCornerShape(50),
                            color=Color(0xCC1D293B),
                            border=BorderStroke(1.dp,Color.White.copy(alpha=.45f))) {
                            Box(contentAlignment=Alignment.Center) {
                                Icon(Icons.Default.LockOpen,"Unlock playback",
                                    tint=Color.White,modifier=Modifier.size(19.dp))
                            }
                        }
                    }
                }
                if(!inPip && controlsVisible && !holdSpeedActive && !lockPlayer &&
                    gestureMode!="Brightness" && gestureMode!="Volume") {
                    Row(
                        Modifier.align(Alignment.TopCenter).fillMaxWidth()
                            .background(Color.Black.copy(alpha=.70f))
                            .statusBarsPadding()
                            .padding(horizontal=8.dp, vertical=if(landscape) 2.dp else 5.dp),
                        verticalAlignment=Alignment.CenterVertically
                    ) {
                        IconButton(onClick={cancelOldSeekRecovery();playerExpanded=false;isFullscreen=false;scrubbing=false;activity.requestedOrientation=ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED},modifier=Modifier.size(48.dp).clip(RoundedCornerShape(50))) {
                            Icon(Icons.Default.ArrowBack,"Back",tint=Color.White)
                        }
                        Text(item.title,Modifier.weight(1f),color=Color.White,maxLines=1,overflow=TextOverflow.Ellipsis,fontWeight=FontWeight.SemiBold)
                        IconButton(onClick={
                            backgroundAudio=!backgroundAudio
                            appPrefs.edit().putBoolean("background_audio_enabled",backgroundAudio).apply()
                            controlTick++
                        },modifier=Modifier.size(48.dp).clip(RoundedCornerShape(50))) {
                            Icon(Icons.Default.Headset,"Background audio ${if(backgroundAudio) "enabled" else "disabled"}",tint=if(backgroundAudio)Accent else Color.White)
                        }
                        IconButton(onClick={trackDialog="Subtitles";controlTick++},modifier=Modifier.size(48.dp).clip(RoundedCornerShape(50))) {
                            Icon(Icons.Default.Subtitles,"Subtitles",tint=Color.White)
                        }
                        Box {
                            IconButton(onClick={overflowOpen=true;controlTick++},modifier=Modifier.size(48.dp).clip(RoundedCornerShape(50))) {
                                Icon(Icons.Default.MoreVert,"More playback tools",tint=Color.White)
                            }
                            DropdownMenu(expanded=overflowOpen,onDismissRequest={overflowOpen=false},
                                modifier=Modifier.widthIn(min=240.dp).background(Color(0xFF211D2F))) {
                                androidx.compose.runtime.CompositionLocalProvider(LocalContentColor provides Color.White) {
                                DropdownMenuItem(text={Text("Audio tracks",color=Color.White)},leadingIcon={Icon(Icons.Default.Audiotrack,null,tint=Color.White)},onClick={trackDialog="Audio";overflowOpen=false;controlsVisible=true;controlTick++})
                                DropdownMenuItem(text={Text("Decoder",color=Color.White)},leadingIcon={Icon(Icons.Default.Tune,null,tint=Color.White)},
                                    onClick={decoderPicker=true;overflowOpen=false;controlsVisible=true;controlTick++})
                                DropdownMenuItem(text={Text("Decoder details",color=Color.White)},leadingIcon={Icon(Icons.Default.Memory,null,tint=Color.White)},
                                    onClick={decoderInfo=true;overflowOpen=false;controlsVisible=true;controlTick++})
                                DropdownMenuItem(text={Text("Repeat: "+when(repeatMode){Player.REPEAT_MODE_ONE->"One";Player.REPEAT_MODE_ALL->"All";else->"Off"},color=Color.White)},leadingIcon={Icon(Icons.Default.Repeat,null,tint=Color.White)},onClick={
                                    repeatMode=when(repeatMode){Player.REPEAT_MODE_OFF->Player.REPEAT_MODE_ONE;Player.REPEAT_MODE_ONE->Player.REPEAT_MODE_ALL;else->Player.REPEAT_MODE_OFF}
                                    controller?.repeatMode=repeatMode;overflowOpen=false;controlsVisible=true;controlTick++
                                })
                                DropdownMenuItem(text={Text(if(shuffled)"Shuffle: On" else "Shuffle: Off",color=Color.White)},leadingIcon={Icon(Icons.Default.Shuffle,null,tint=Color.White)},onClick={shuffled=!shuffled;controller?.shuffleModeEnabled=shuffled;overflowOpen=false;controlsVisible=true;controlTick++})
                                DropdownMenuItem(text={Text("Picture in picture",color=Color.White)},leadingIcon={Icon(Icons.Default.PictureInPictureAlt,null,tint=Color.White)},onClick={overflowOpen=false;controlsVisible=true;activity.pictureInPicture()})
                                DropdownMenuItem(text={Text("Save snapshot",color=Color.White)},leadingIcon={Icon(Icons.Default.CameraAlt,null,tint=Color.White)},onClick={overflowOpen=false;controlsVisible=true;activity.captureFrame();controlTick++})
                                }
                            }
                        }
                    }
                    Row(Modifier.align(Alignment.Center).fillMaxWidth().padding(horizontal=16.dp),
                        horizontalArrangement=Arrangement.SpaceEvenly,verticalAlignment=Alignment.CenterVertically) {
                        PlayerCircleControl(Icons.Default.SkipPrevious,"Previous") {
                            controller?.seekToPreviousMediaItem();controlTick++
                        }
                        PlayerCircleControl(Icons.Default.FastRewind,"Seek back") {
                            controller?.let {
                                requestSeek((it.currentPosition-seekSeconds*1000L).coerceAtLeast(0L))
                            }
                            controlTick++
                        }
                        Surface(shape=RoundedCornerShape(100),color=Accent,
                            shadowElevation=9.dp,modifier=Modifier.size(if(landscape) 62.dp else 72.dp).clip(RoundedCornerShape(100))
                                .combinedClickable(
                                    onClick={
                                        if(controller?.isPlaying==true)controller?.pause() else controller?.play()
                                        controlTick++
                                    },
                                    onDoubleClick={
                                        if(controller?.isPlaying==true)controller?.pause() else controller?.play()
                                        controlTick++
                                    }
                                )) {
                            Box(contentAlignment=Alignment.Center) {
                                Icon(if(playingNow) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    "Play or pause",tint=Color.White,modifier=Modifier.size(42.dp))
                            }
                        }
                        PlayerCircleControl(Icons.Default.FastForward,"Seek forward") {
                            controller?.let {
                                requestSeek((it.currentPosition+seekSeconds*1000L).coerceAtMost(duration.takeIf{d->d>0L}?:Long.MAX_VALUE))
                            }
                            controlTick++
                        }
                        PlayerCircleControl(Icons.Default.SkipNext,"Next") {
                            controller?.seekToNextMediaItem();controlTick++
                        }
                    }
                    val playerTimeFontSize=(12f/LocalDensity.current.fontScale.coerceAtLeast(1f))
                        .coerceAtLeast(9f).sp
                    val playerTimeWidth=if(LocalConfiguration.current.screenWidthDp<360)54.dp else 62.dp
                    Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                        .navigationBarsPadding().padding(horizontal=12.dp,vertical=if(landscape) 2.dp else 8.dp)) {
                        Row(verticalAlignment=Alignment.CenterVertically) {
                            Text(
                                text=clock(position),
                                color=Color.White,
                                fontSize=playerTimeFontSize,
                                fontWeight=FontWeight.SemiBold,
                                maxLines=1,
                                softWrap=false,
                                overflow=TextOverflow.Clip,
                                textAlign=androidx.compose.ui.text.style.TextAlign.Center,
                                modifier=Modifier.width(playerTimeWidth)
                            )
                            val progress=if(scrubbing) scrubFraction
                                else if(duration>0)(position.toFloat()/duration).coerceIn(0f,1f) else 0f
                            BoxWithConstraints(
                                Modifier.weight(1f).padding(horizontal=6.dp).height(40.dp)
                                    .semantics {
                                        contentDescription="Playback position"
                                        progressBarRangeInfo=ProgressBarRangeInfo(progress,0f..1f)
                                        setProgress { requested ->
                                            if(duration>0L && !decoderBusy) {
                                                requestSeek((requested.coerceIn(0f,1f)*duration)
                                                    .toLong().coerceIn(0L,duration))
                                                true
                                            } else false
                                        }
                                    }
                                    .pointerInput(duration,decoderBusy) {
                                        if(duration>0L && !decoderBusy) detectTapGestures { offset ->
                                            val value=(offset.x/size.width.coerceAtLeast(1)).coerceIn(0f,1f)
                                            scrubFraction=value
                                            requestSeek((value*duration).toLong().coerceIn(0L,duration))
                                            controlTick++
                                        }
                                    }
                                    .pointerInput(duration,decoderBusy) {
                                        if(duration>0L && !decoderBusy) detectDragGestures(
                                            onDragStart={ offset ->
                                                scrubbing=true
                                                scrubFraction=(offset.x/size.width.coerceAtLeast(1)).coerceIn(0f,1f)
                                                controlTick++
                                            },
                                            onDragEnd={
                                                requestSeek((scrubFraction*duration).toLong().coerceIn(0L,duration))
                                                scrubbing=false
                                                controlTick++
                                            },
                                            onDragCancel={scrubbing=false;controlTick++},
                                            onDrag={change,_ ->
                                                change.consume()
                                                scrubbing=true
                                                scrubFraction=(change.position.x/size.width.coerceAtLeast(1)).coerceIn(0f,1f)
                                                controlTick++
                                            }
                                        )
                                    }
                            ) {
                                val safeProgress=progress.coerceIn(0f,1f)
                                Box(Modifier.align(Alignment.CenterStart).fillMaxWidth()
                                    .height(4.dp).clip(RoundedCornerShape(50))
                                    .background(Color.White.copy(alpha=.32f)))
                                Box(Modifier.align(Alignment.CenterStart).fillMaxWidth(safeProgress)
                                    .height(4.dp).clip(RoundedCornerShape(50)).background(Accent))
                                Box(Modifier.align(Alignment.CenterStart)
                                    .offset(x=(maxWidth-8.dp).coerceAtLeast(0.dp)*safeProgress)
                                    .size(8.dp).clip(RoundedCornerShape(50)).background(Accent)
                                    .border(1.dp,Color.White,RoundedCornerShape(50)))
                            }
                            Text(
                                text=clock(duration),
                                color=Color.White,
                                fontSize=playerTimeFontSize,
                                fontWeight=FontWeight.SemiBold,
                                maxLines=1,
                                softWrap=false,
                                overflow=TextOverflow.Clip,
                                textAlign=androidx.compose.ui.text.style.TextAlign.Center,
                                modifier=Modifier.width(playerTimeWidth)
                            )
                        }
                        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceAround) {
                            PlayerAction(Icons.Default.Lock,"Lock",landscape){
                                // LOCKED freezes the current physical screen rotation, not
                                // merely the landscape/portrait orientation category.
                                lockPlayer=true;lockIconVisible=true;lockIconTick++
                                controlsVisible=false;controlTick++
                            }
                            PlayerAction(Icons.Default.Speed,"${speedLabel(speed)}x",landscape){speedDialog=true;controlTick++}
                            PlayerAction(Icons.Default.AspectRatio,listOf("Original","Crop","Stretch","Width")[aspectIndex],landscape){
                                pinchZoomActive=false;videoZoom=1f;videoPanX=0f;videoPanY=0f
                                fullscreenStretch=false;aspectIndex=(aspectIndex+1)%4
                                gestureLabel="Aspect: ${listOf("Original","Crop","Stretch","Width")[aspectIndex]}"
                                gestureMode="Aspect";gestureTick++;controlTick++
                            }
                            PlayerAction(if(landscape)Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                                if(landscape)"Exit fullscreen" else "Fullscreen",landscape){
                                // Rotate using actual window orientation; update icon after Android
                                // delivers the configuration change, not optimistically on click.
                                if(landscape) {
                                    fullscreenStretch=false
                                    aspectIndex=0
                                    pinchZoomActive=false
                                    videoZoom=1f
                                    videoPanX=0f
                                    videoPanY=0f
                                    zoomIndicatorVisible=false
                                } else {
                                    fullscreenStretch=true
                                }
                                forcedPlayerOrientation=if(landscape) "portrait" else "landscape"
                                controlTick++
                            }
                        }
                    }
                }
                // Small, non-blocking MX-style resume action. Video already plays
                // at the saved position while this is visible for five seconds.
                if(!inPip && !lockPlayer && restartPromptVisible &&
                    restartPromptVideoId==controller?.currentMediaItem?.mediaId) {
                    Surface(
                        modifier=Modifier.align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(start=16.dp,end=16.dp,bottom=if(landscape) 78.dp else 142.dp)
                            .widthIn(max=340.dp),
                        shape=RoundedCornerShape(16.dp),
                        color=Color(0xEF1B2333),
                        border=BorderStroke(.7.dp,Color.White.copy(alpha=.22f)),
                        shadowElevation=5.dp
                    ) {
                        Row(Modifier.padding(start=12.dp,end=4.dp,top=4.dp,bottom=4.dp),
                            horizontalArrangement=Arrangement.spacedBy(3.dp),
                            verticalAlignment=Alignment.CenterVertically) {
                            Icon(Icons.Default.Replay,null,tint=Color(0xFF93BDFF),modifier=Modifier.size(17.dp))
                            TextButton(onClick={
                                val video=playing
                                restartPromptVideoId=null
                                restartPromptVisible=false
                                resumeStartRequest=null
                                if(video!=null) {
                                    cancelOldSeekRecovery()
                                    activity.clearMkvResumeGuard()
                                    library.savePosition(video.id,0L)
                                    val player=controller
                                    if(player?.currentMediaItem?.mediaId==video.id.toString() &&
                                        player.isCommandAvailable(Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM)) {
                                        player.seekTo(0L)
                                        position=0L
                                    } else startVideo(video,0L)
                                }
                            },contentPadding=PaddingValues(horizontal=5.dp,vertical=4.dp)) {
                                Text("Start from Beginning",color=Color.White,
                                    fontWeight=FontWeight.SemiBold,fontSize=12.sp,maxLines=1)
                            }
                            IconButton(onClick={restartPromptVideoId=null;restartPromptVisible=false},
                                modifier=Modifier.size(32.dp)) {
                                Icon(Icons.Default.Close,"Dismiss",tint=Color(0xFFE4EAF5),modifier=Modifier.size(18.dp))
                            }
                        }
                    }
                }
                if(!inPip && volumePopup) PlayerLevelDialog("Volume",volumeLevel,{setVolume(it)},{volumePopup=false;controlTick++})
                if(!inPip && brightnessPopup) PlayerLevelDialog("Brightness",brightnessLevel,{setBrightness(it)},{brightnessPopup=false;controlTick++})
                if(!inPip && playbackError!=null && !decoderBusy) {
                    AlertDialog(
                        onDismissRequest={
                            val failedResume=resumePositionFailed
                            playbackError=null
                            resumePositionFailed=false
                            if(failedResume) closePlayer()
                        },
                        title={Text(if(resumePositionFailed) "Couldn't resume video" else "Playback needs another decoder")},
                        text={Text(if(resumePositionFailed) playbackError.orEmpty() else
                            "Videonic couldn't decode this video using the selected decoder. " +
                                "You can retry using the built-in Android decoder choices. " +
                                "Some codecs (including certain 10-bit formats) may not be supported by this phone. " +
                                playbackError.orEmpty())},
                        confirmButton={
                            if(resumePositionFailed) {
                                TextButton(onClick={
                                    val video=playing
                                    playbackError=null
                                    resumePositionFailed=false
                                    if(video!=null) startVideo(video,library.position(video.id))
                                }) { Text("Retry resume") }
                            } else Row(horizontalArrangement=Arrangement.spacedBy(4.dp)) {
                                TextButton(onClick={
                                    playbackError=null
                                    if(decoderMode=="software" && decoderFallback) {
                                        controller?.prepare()
                                        controller?.play()
                                    } else selectDecoder("software",true)
                                }) { Text("Try software") }
                                TextButton(onClick={
                                    playbackError=null
                                    if(decoderMode=="auto" && decoderFallback) {
                                        controller?.prepare()
                                        controller?.play()
                                    } else selectDecoder("auto",true)
                                }) { Text("Retry automatic") }
                            }
                        },
                        dismissButton={TextButton(onClick={
                            val failedResume=resumePositionFailed
                            playbackError=null
                            resumePositionFailed=false
                            if(failedResume) closePlayer()
                        }) {Text(if(resumePositionFailed) "Close player" else "Close")}}
                    )
                }
                if(!inPip && decoderPicker) DecoderChoiceSheet(
                    mode=decoderMode, fallback=decoderFallback, busy=decoderBusy,
                    onChoose={selectDecoder(it)},onDismiss={decoderPicker=false;controlTick++},
                    isPlayer=true)
                if(!inPip && decoderInfo) PlayerDecoderDetailsSheet(
                    controller=controller,
                    actualCodec=appPrefs.getString("active_video_decoder",null),
                    preference=decoderMode,
                    onDismiss={decoderInfo=false;controlTick++})
                if(!inPip && trackDialog!=null && controller!=null) {
                    PlayerTracksSheet(
                        controller=controller,
                        type=trackDialog!!,
                        onSelectSubtitleFile={subtitlePicker.launch(arrayOf("application/x-subrip","text/vtt","text/plain","application/octet-stream","*/*"))},
                        onDismiss={trackDialog=null;controlsVisible=true;controlTick++}
                    )
                }
                if(!inPip && speedDialog) PlayerSpeedSheet(
                    selected=speed,
                    onChoose={ value ->
                        // A manual selection replaces any hold-lock speed; the
                        // speed icon, player and next gesture now agree.
                        applyUnifiedSpeed(value)
                        speedDialog=false;controlsVisible=true;controlTick++
                    },
                    onDismiss={speedDialog=false;controlTick++}
                )
            }
        } else libraryStateHolder.SaveableStateProvider("library") {
            Scaffold(
                containerColor=if(dark)surface else if(tab=="Me")Pale else Color.White,
                topBar={
                    if(!inPip && !(folder==null && subpage==null && (tab=="Videos" || tab=="Folders"))) Column(Modifier.fillMaxWidth().background(
                        if(tab=="Me" && folder==null && subpage==null && !dark) Pale else surface
                    ).statusBarsPadding()) {
                        val root = subpage == null && folder == null
                        val label = when {
                            folder != null -> folder!!
                            subpage != null -> if(subpage!!.startsWith("Playlist:")) subpage!!.removePrefix("Playlist:") else subpage!!
                            else -> tab
                        }
                        Row(Modifier.fillMaxWidth()
                            .padding(start=20.dp,end=20.dp,top=44.dp,bottom=12.dp),
                            verticalAlignment=Alignment.CenterVertically) {
                            if(!root) {
                                Surface(Modifier.size(44.dp).clickable {
                                    when {
                                        folder!=null -> folder=null
                                        else -> subpage=parentPage(subpage)
                                    }
                                    query=""
                                },shape=RoundedCornerShape(50),color=MaterialTheme.colorScheme.surface) {
                                    Box(contentAlignment=Alignment.Center){Icon(Icons.Default.ArrowBack,"Back",tint=textColor)}
                                }
                                Spacer(Modifier.width(14.dp))
                            }
                            Text(label,Modifier.weight(1f),fontSize=if(root)32.sp else 29.sp,
                                fontWeight=FontWeight.Bold,color=textColor,maxLines=1,
                                overflow=TextOverflow.Ellipsis)
                            if(root && tab=="Videos") {
                                Image(painterResource(R.drawable.videonic_brand),"Videonic Player",
                                    Modifier.size(48.dp).clip(RoundedCornerShape(13.dp)))
                            }
                            if(subpage=="Playlists") {
                                Button(onClick={playlistDialog=true},shape=RoundedCornerShape(50)){
                                    Icon(Icons.Default.Add,null); Spacer(Modifier.width(4.dp)); Text("New")
                                }
                            }
                        }
                        if(root && tab=="Videos") {
                            OutlinedTextField(query,{query=it},modifier=Modifier.fillMaxWidth()
                                .padding(horizontal=20.dp,vertical=6.dp),singleLine=true,
                                shape=RoundedCornerShape(32.dp),placeholder={Text("Search videos",color=Muted)},
                                leadingIcon={Icon(Icons.Default.Search,null,tint=Muted)},
                                colors=OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor=Color.Transparent,
                                    unfocusedBorderColor=Color.Transparent,
                                    focusedContainerColor=MaterialTheme.colorScheme.surfaceVariant.copy(alpha=.65f),
                                    unfocusedContainerColor=MaterialTheme.colorScheme.surfaceVariant.copy(alpha=.65f)))
                            Row(Modifier.fillMaxWidth().padding(horizontal=20.dp,vertical=6.dp),
                                verticalAlignment=Alignment.CenterVertically) {
                                Row(Modifier.weight(1f).clickable{sortDialog=true}.padding(vertical=8.dp),
                                    verticalAlignment=Alignment.CenterVertically) {
                                    Icon(Icons.Default.Sort,"Sort",tint=textColor,modifier=Modifier.size(21.dp))
                                    Spacer(Modifier.width(9.dp))
                                    Text(sortDescription(sort),color=textColor,fontWeight=FontWeight.SemiBold,fontSize=14.sp,maxLines=1)
                                }
                                IconButton(onClick={grid=!grid;library.setGrid(grid);appPrefs.edit().putBoolean("videos_grid_view",grid).apply()}){
                                    Icon(if(grid)Icons.Default.ViewList else Icons.Default.GridView,
                                        "Change view",tint=Muted)
                                }
                            }
                        }
                        if(root && tab=="Folders") {
                            Text("${videos.map{it.folder}.distinct().size} folders",
                                color=Muted,modifier=Modifier.padding(start=22.dp,bottom=10.dp),fontSize=14.sp)
                        }
                        if(root && tab=="Recent") {
                            Row(Modifier.fillMaxWidth().padding(start=22.dp,end=22.dp,bottom=15.dp),
                                verticalAlignment=Alignment.CenterVertically) {
                                Text("${recentVideos.size} recently watched",Modifier.weight(1f),
                                    color=Muted,fontSize=14.sp)
                                if(recent.isNotEmpty()) Text("Clear",color=Color(0xFFD92D20),
                                    fontSize=14.sp,fontWeight=FontWeight.Bold,
                                    modifier=Modifier.clickable{confirmClear=true}.padding(8.dp))
                            }
                        }
                        if(folder!=null) {
                            Row(Modifier.fillMaxWidth().padding(horizontal=18.dp,vertical=5.dp),
                                verticalAlignment=Alignment.CenterVertically) {
                                Text("${videos.count { it.folder==folder }} videos",
                                    modifier=Modifier.weight(1f),color=Muted,fontSize=13.sp)
                                HomeCircleButton(Icons.Default.Search,"Search folder videos",{
                                    librarySearchVisible=!librarySearchVisible
                                    if(!librarySearchVisible)query=""
                                },40.dp)
                                Spacer(Modifier.width(7.dp))
                                HomeCircleButton(Icons.Default.Sort,"Sort folder videos",{sortDialog=true},40.dp)
                                Spacer(Modifier.width(7.dp))
                                HomeCircleButton(if(folderGrid) Icons.Default.ViewList else Icons.Default.GridView,
                                    if(folderGrid)"List view" else "Grid view",{
                                        folderGrid=!folderGrid
                                        appPrefs.edit().putBoolean("folder_grid_view",folderGrid).apply()
                                    },40.dp)
                            }
                        }
                        if((folder!=null && (librarySearchVisible || query.isNotBlank())) ||
                            subpage=="Favorites" || subpage?.startsWith("Playlist:")==true) {
                            OutlinedTextField(query,{query=it},modifier=Modifier.fillMaxWidth()
                                .padding(horizontal=20.dp,vertical=5.dp),singleLine=true,
                                placeholder={Text("Search videos")},leadingIcon={Icon(Icons.Default.Search,null)},
                                shape=RoundedCornerShape(22.dp))
                        }
                    }
                },

                bottomBar={
                    Column {
                        if(playing!=null) {
                            val item=playing!!
                            Surface(color=if(dark)Color(0xFF203047) else Color(0xFFE8F1FF),modifier=Modifier.fillMaxWidth()) {
                                Row(Modifier.fillMaxWidth().clickable{
                                    cancelOldSeekRecovery()
                                    playerOpenEpoch++
                                    scrubbing=false; playerSurfaceEpoch++
                                    playerExpanded=true; controlsVisible=true; controlTick++
                                }.padding(horizontal=12.dp,vertical=8.dp),verticalAlignment=Alignment.CenterVertically) {
                                    // Live mini-player: video continues in the small window.
                                    // The expanded PlayerView is already disposed; a short
                                    // attach delay prevents racing the old TextureView.
                                    Box(Modifier.size(width=88.dp,height=56.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color.Black),contentAlignment=Alignment.Center) {
                                        if(miniSurfaceReady && controller!=null) {
                                            key("mini",item.id,playerSurfaceEpoch) {
                                                AndroidView(
                                                    factory={ ctx ->
                                                        (android.view.LayoutInflater.from(ctx)
                                                            .inflate(R.layout.videonic_player_texture,null) as PlayerView).apply {
                                                            useController=false
                                                            setKeepContentOnPlayerReset(true)
                                                            resizeMode=AspectRatioFrameLayout.RESIZE_MODE_FIT
                                                            player=controller
                                                        }
                                                    },
                                                    update={ view ->
                                                        view.resizeMode=AspectRatioFrameLayout.RESIZE_MODE_FIT
                                                        view.scaleX=1f
                                                        view.scaleY=1f
                                                        if(view.player !== controller) view.player=controller
                                                        view.requestLayout()
                                                        view.invalidate()
                                                    },
                                                    onRelease={ view -> view.player=null },
                                                    modifier=Modifier.fillMaxSize()
                                                )
                                            }
                                        } else VideoThumb(item,Modifier.fillMaxSize())
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Text(item.title,Modifier.weight(1f),maxLines=1,overflow=TextOverflow.Ellipsis,fontWeight=FontWeight.Medium)
                                    IconButton(onClick={if(controller?.isPlaying==true)controller.pause() else controller?.play()},modifier=Modifier.clip(RoundedCornerShape(50))){Icon(if(playingNow)Icons.Default.Pause else Icons.Default.PlayArrow,"Play pause",tint=Accent)}
                                    IconButton(onClick={closePlayer()},modifier=Modifier.clip(RoundedCornerShape(50))){Icon(Icons.Default.Close,"Close player")}
                                }
                            }
                        }
                        if(!inPip && adsCanBeRequested) {
                            AdMobBanner(Modifier.padding(top=6.dp,bottom=4.dp))
                        }
                        VideonicBottomNavigation(tab,navigationStyle=="glass") { name ->
                            tab=name;folder=null;subpage=null;query=""
                        }

                    }
                }
            ) { padding ->
                Column(Modifier.fillMaxSize().padding(padding).nestedScroll(pullConnection)) {
                    val supportsSelection = tab=="Videos" || (tab=="Folders" && folder!=null) ||
                        (tab=="Me" && (subpage=="Favorites" || subpage?.startsWith("Playlist:")==true))
                    if(supportsSelection && selectedIds.isNotEmpty()) {
                        val chosen=videos.filter { it.id in selectedIds }
                        Surface(
                            color=MaterialTheme.colorScheme.surface,
                            shape=RoundedCornerShape(bottomStart=22.dp,bottomEnd=22.dp),
                            shadowElevation=3.dp,
                            modifier=Modifier.fillMaxWidth().padding(horizontal=12.dp)
                        ) {
                            Column(Modifier.fillMaxWidth().padding(horizontal=12.dp,vertical=11.dp),
                                verticalArrangement=Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment=Alignment.CenterVertically) {
                                    Surface(color=Accent.copy(alpha=.12f),shape=RoundedCornerShape(12.dp)) {
                                        Text("${selectedIds.size} selected",Modifier.padding(horizontal=12.dp,vertical=8.dp),
                                            color=MaterialTheme.colorScheme.primary,fontWeight=FontWeight.Bold,fontSize=13.sp)
                                    }
                                    Spacer(Modifier.weight(1f))
                                    TextButton(onClick={
                                        val visible=when {
                                            tab=="Me" && subpage=="Favorites" -> videos.filter{it.id.toString() in favorites}
                                            tab=="Me" && subpage?.startsWith("Playlist:")==true -> videos.filter {it.id.toString() in library.playlistItems(subpage!!.removePrefix("Playlist:"))}
                                            tab=="Folders" && folder!=null -> videos.filter{it.folder==folder}
                                            else -> videos
                                        }
                                        selectedIds=visible.map{it.id}.toSet()
                                    }){Text("Select all",fontSize=12.sp)}
                                    IconButton(onClick={selectedIds=emptySet()},modifier=Modifier.size(36.dp)) {
                                        Icon(Icons.Default.Close,"Exit selection",tint=Muted)
                                    }
                                }
                                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                                    SelectionAction("Favorite",Icons.Default.Favorite,Modifier.weight(1f)) {
                                        val already=favorites
                                        val added=chosen.count { it.id.toString() !in already }
                                        chosen.forEach { if(it.id.toString() !in already) library.toggleFavorite(it.id) }
                                        favorites=library.favorites();selectedIds=emptySet()
                                        // Confirmation must be visible without interrupting the library.
                                        val message=when {
                                            added==0 -> "Already in Favorites"
                                            added==1 -> "1 video added to Favorites"
                                            else -> "$added videos added to Favorites"
                                        }
                                        Toast.makeText(context,message,Toast.LENGTH_SHORT).show()
                                    }
                                    SelectionAction("Playlist",Icons.Default.PlaylistAdd,Modifier.weight(1f)) {
                                        playlistNames=library.playlists()
                                        bulkPlaylistEdits=emptyMap()
                                        bulkPlaylist=true
                                    }
                                }
                                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                                    SelectionAction("Share",Icons.Default.Share,Modifier.weight(1f)) {
                                        val send=Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                                            type="video/*"
                                            putParcelableArrayListExtra(Intent.EXTRA_STREAM,ArrayList(chosen.map{it.uri}))
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        context.startActivity(Intent.createChooser(send,"Share videos"))
                                    }
                                    SelectionAction("Delete",Icons.Default.DeleteOutline,Modifier.weight(1f),destructive=true) {
                                        deleteChoices=chosen
                                    }
                                }
                            }
                        }
                    }
                    if(pullEnabled && (pullRefreshing || pullDistancePx>10f)) {
                        Box(Modifier.fillMaxWidth().height(38.dp),contentAlignment=Alignment.Center) {
                            CircularProgressIndicator(
                                modifier=Modifier.size(21.dp),
                                color=Accent,strokeWidth=2.3.dp
                            )
                        }
                    }
                    if(!permitted && tab!="Me") {
                        EmptyState("Allow access to your videos","Videonic only reads your local media library.") {
                            Button(onClick={ask.launch(permission)}) { Text("Allow video access") }
                            TextButton(onClick={context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:${context.packageName}")))}) {Text("Open app settings")}
                        }
                    } else if(loading && tab!="Me") {
                        Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center){CircularProgressIndicator()}
                    } else if(scanError!=null && tab!="Me") {
                        EmptyState("Unable to scan videos",scanError.orEmpty()) {Button(onClick={refresh()}){Text("Retry")}}
                    } else if(tab=="Me") {
                        when(subpage) {
                            "Favorites" -> ReferenceFavoritesScreen(
                                videos=videos.filter{it.id.toString() in availableFavorites}.filter{it.title.contains(query,true)},
                                favorites=availableFavorites,grid=favoritesGrid,onOpen={openVideo(it)},onMenu={videoMenu=it},
                                onFavorite={video->library.toggleFavorite(video.id);favorites=library.favorites()},
                                selected=selectedIds,
                                onSelect={id->selectedIds=if(id in selectedIds)selectedIds-id else selectedIds+id}
                            )
                            "Playlists" -> {
                                if(playlistNames.isEmpty()) ReferenceEmptyPlaylist(onCreate={playlistDialog=true})
                                else ReferencePlaylistList(playlistNames,library,playlistGrid) { name ->subpage="Playlist:$name" }
                            }
                            "Decoder" -> ReferenceDecoderSettingsScreen(
                                mode=decoderMode,fallback=decoderFallback,busy=decoderBusy,
                                onMode={selectDecoder(it)},onFallback={selectDecoder(decoderMode,it)}
                            )
                            "Theme" -> ReferenceThemeScreen(
                                mode=themeMode,
                                selectedColor=themeColor,
                                customColor=customThemeHex,
                                onModeChange={choice->
                                    themeMode=choice
                                    appPrefs.edit().putString("appearance_mode",choice).apply()
                                },
                                onColorChange={choice->
                                    themeColor=choice
                                    appPrefs.edit().putString("theme_color",choice).apply()
                                },
                                onCustomColorChange={hex->
                                    customThemeHex=hex
                                    themeColor="custom"
                                    appPrefs.edit().putString("custom_theme_color",hex)
                                        .putString("theme_color","custom").apply()
                                }
                            )
                            "Recycle Bin" -> if(Build.VERSION.SDK_INT>=30)
                                RecycleBinScreen(onChanged={refreshPending.value++}) else Unit
                            "Privacy Policy", "Terms of Use", "Permissions & Storage", "Open Source Licenses" -> PolicyScreen(subpage!!)
                            "Support & Feedback" -> FeedbackScreen()
                            "Settings" -> ReferenceSettingsScreen(
                                resumePlayback=resumePlayback,
                                autoPlayNext=autoPlayNext,
                                defaultSpeed=defaultSpeed,
                                seekSeconds=seekSeconds,
                                autoRotate=autoRotate,
                                keepScreenOn=keepScreenOn,
                                gestureLevels=gestureLevelsEnabled,
                                doubleTap=doubleTapEnabled,
                                longPressBoost=longPressBoost,
                                themeMode=themeMode,
                                grid=grid,
                                navigationStyle=navigationStyle,
                                onResume={resumePlayback=it;library.setResumePlayback(it)},
                                onAutoPlay={autoPlayNext=it;library.setAutoPlayNext(it)},
                                onSpeed={settingsSpeedDialog="speed"},
                                onSeek={settingsSpeedDialog="seek"},
                                onAutoRotate={autoRotate=it;library.setAutoRotate(it);
                                    // The orientation effect applies this preference only
                                    // when neither Lock nor a manual Fullscreen override is active.
                                },
                                onKeepScreenOn={keepScreenOn=it;library.setKeepScreenOn(it);
                                    if(playerExpanded) {
                                        if(it) activity.window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                                        else activity.window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                                    }},
                                onGesture={gestureLevelsEnabled=it;appPrefs.edit().putBoolean("gesture_levels_enabled",it).apply()},
                                onDoubleTap={doubleTapEnabled=it;appPrefs.edit().putBoolean("double_tap_seek_enabled",it).apply()},
                                onBoost={settingsSpeedDialog="boost"},
                                onTheme={subpage="Theme"},
                                onGrid={requested ->
                                    grid=requested
                                    library.setGrid(requested)
                                    appPrefs.edit().putBoolean("videos_grid_view",requested).apply()
                                },
                                onNavigationStyle={navigationStyleDialog=true},
                                decoderMode=decoderMode,
                                onDecoderInfo={subpage="Decoder"}
                            )
                            "About" -> LazyColumn(
                                contentPadding=PaddingValues(horizontal=20.dp,vertical=20.dp),
                                verticalArrangement=Arrangement.spacedBy(15.dp),
                                horizontalAlignment=Alignment.CenterHorizontally) {
                                item {
                                    Column(horizontalAlignment=Alignment.CenterHorizontally) {
                                        Image(painterResource(R.drawable.videonic_brand),"Videonic Player",
                                            Modifier.size(100.dp).clip(RoundedCornerShape(22.dp)))
                                        Spacer(Modifier.height(16.dp))
                                        Text("Videonic Player",fontWeight=FontWeight.ExtraBold,fontSize=27.sp)
                                        Text("Version ${BuildConfig.VERSION_NAME}",color=Accent,modifier=Modifier.padding(8.dp))
                                    }
                                }
                                item {
                                    Surface(shape=RoundedCornerShape(22.dp),color=MaterialTheme.colorScheme.surface) {
                                        Text("Videonic Player helps you browse and play videos, organize favorites and playlists, resume watching, and customize playback. Available formats depend on your Android device.",
                                            modifier=Modifier.padding(20.dp),color=Muted,lineHeight=24.sp,
                                            fontSize=14.sp)
                                    }
                                }
                                item {
                                    Surface(shape=RoundedCornerShape(22.dp),color=MaterialTheme.colorScheme.surface) {
                                        Column {
                                            listOf("Privacy Policy","Terms of Use","Open Source Licenses","Permissions & Storage").forEachIndexed {index,name ->
                                                ReferenceMeRow(when(index){0->Icons.Default.Shield;1->Icons.Default.Description;2->Icons.Default.Code;else->Icons.Default.Storage},
                                                    name,"Read more",Accent,MaterialTheme.colorScheme.primaryContainer){subpage=name}
                                                if(index<3)HorizontalDivider(color=MaterialTheme.colorScheme.outline.copy(alpha=.22f))
                                            }
                                        }
                                    }
                                }
                                if(privacyOptionsRequired) item {
                                    TextButton(
                                        onClick={activity::showAdPrivacyOptions},
                                        modifier=Modifier.fillMaxWidth()
                                    ) {
                                        Text("Privacy options")
                                    }
                                }
                            }

                            else -> if(subpage?.startsWith("Playlist:")==true) {
                                val name=subpage!!.removePrefix("Playlist:")
                                val set=library.playlistItems(name)
                                FilledTonalButton(onClick={playlistPickerName=name;playlistDocumentPicker.launch(arrayOf("video/*"))},modifier=Modifier.padding(horizontal=16.dp)) {
                                    Icon(Icons.Default.Add,null);Spacer(Modifier.width(6.dp));Text("Add videos")
                                }
                                Row(Modifier.fillMaxWidth().padding(16.dp),verticalAlignment=Alignment.CenterVertically){Text("${set.size} videos",Modifier.weight(1f),color=Muted);TextButton(onClick={confirmPlaylistDelete=name}){Text("Delete playlist")}}
                                VideoList(set.mapNotNull{id->videos.find{it.id.toString()==id}}.filter{it.title.contains(query,true)},playlistGrid,library,{openVideo(it)},{videoMenu=it},favorites,"Playlist is empty",selectedIds,{id->selectedIds=if(id in selectedIds)selectedIds-id else selectedIds+id})
                            } else MeScreen(videos,availableFavorites,playlistNames,library,{destination -> query="";subpage=destination})
                        }
                     } else if(tab=="Folders" && folder==null) {
                        val grouped=videos.groupBy{it.folder}.toList()
                        val folderComparator=when(folderSortField) {
                            "Date added" -> compareBy<Pair<String,List<LocalVideo>>> { item -> item.second.maxOfOrNull{it.modified} ?: 0L }
                            "Size" -> compareBy<Pair<String,List<LocalVideo>>> { item -> item.second.sumOf{it.size} }
                            "Duration" -> compareBy<Pair<String,List<LocalVideo>>> { item -> item.second.sumOf{it.duration} }
                            else -> compareBy<Pair<String,List<LocalVideo>>> { item -> item.first.lowercase(Locale.US) }
                        }
                        val groups=grouped.filter{it.first.contains(query,true)}
                            .sortedWith(if(folderDescending) folderComparator.reversed() else folderComparator)
                        FolderLibraryHome(
                            folders=groups,grid=folderGrid,query=query,
                            showSearch=librarySearchVisible || query.isNotBlank(),
                            descending=folderDescending,adsCanBeRequested=adsCanBeRequested,
                            onToggleSearch={librarySearchVisible=!librarySearchVisible;if(!librarySearchVisible)query=""},
                            onToggleSort={sortDialog=true},
                            onToggleGrid={folderGrid=!folderGrid;appPrefs.edit().putBoolean("folder_grid_view",folderGrid).apply()},
                            onQueryChange={query=it},
                            onOpenFolder={name->folder=name;query="";librarySearchVisible=false}
                        )
                    } else {
                        val shown=when(tab){
                            "Recent"-> recentVideos
                            "Folders"-> videos.filter{it.folder==folder}
                            else-> videos
                        }.filter{it.title.contains(query,true)}.let { items ->
                            val activeSort=if(tab=="Folders" && folder!=null) folderVideoSort else sort
                            if(tab=="Recent") items // Recent order comes from watch history, never Videos sort.
                            else items.sortedWith(videoComparator(activeSort))
                        }


                        // Keep scroll states alive while toggling Videos list and grid.
                        key(tab,folder,subpage) {
                            if(tab=="Recent") ReferenceRecentScreen(shown,library,{resumeRecentVideo(it)}, {videoMenu=it})
                            else if(tab=="Videos" && folder==null) VideosLibraryHome(
                                videos=shown,grid=grid,sortLabel=sort,query=query,
                                showSearch=librarySearchVisible || query.isNotBlank(),
                                adsCanBeRequested=adsCanBeRequested,
                                library=library,selected=selectedIds,
                                onSelect={id->selectedIds=if(id in selectedIds)selectedIds-id else selectedIds+id},
                                onOpen={openVideo(it)},onMenu={videoMenu=it},
                                onToggleSearch={librarySearchVisible=!librarySearchVisible;if(!librarySearchVisible)query=""},
                                onResumeVideo={
                                    if(controller==null) {
                                        notice="Player is connecting. Please try again."
                                    } else if(playing!=null && controller.currentMediaItem!=null) {
                                        playerExpanded=true;controlsVisible=true;controlTick++
                                        controller.play()
                                    } else {
                                        val lastVideo=recent.firstNotNullOfOrNull { id ->
                                            videos.firstOrNull { it.id.toString()==id }
                                        }
                                        if(lastVideo==null) notice="No recently played video to resume"
                                        else startVideo(lastVideo,library.position(lastVideo.id).coerceAtLeast(0L))
                                    }
                                },
                                onToggleGrid={grid=!grid;library.setGrid(grid);appPrefs.edit().putBoolean("videos_grid_view",grid).apply()},
                                onOpenSort={sortDialog=true},onQueryChange={query=it}
                            )
                            else VideoList(shown,if(tab=="Folders")folderGrid else grid,library,{openVideo(it)},{videoMenu=it},favorites,
                                "No videos found",selectedIds,{id->selectedIds=if(id in selectedIds)selectedIds-id else selectedIds+id})
                        }
                    }
                }
            }
        }
        if(navigationStyleDialog) AlertDialog(
            onDismissRequest={navigationStyleDialog=false},shape=RoundedCornerShape(28.dp),
            title={Text("Bottom navigation style",fontWeight=FontWeight.Bold)},
            text={Column(verticalArrangement=Arrangement.spacedBy(9.dp)) {
                listOf("classic" to "Classic", "glass" to "Liquid glass").forEach { (value,label) ->
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).clickable {
                        navigationStyle=value
                        appPrefs.edit().putString("navigation_style",value).apply()
                        navigationStyleDialog=false
                    }.padding(horizontal=8.dp,vertical=12.dp),verticalAlignment=Alignment.CenterVertically) {
                        RadioButton(selected=navigationStyle==value,onClick={
                            navigationStyle=value
                            appPrefs.edit().putString("navigation_style",value).apply()
                            navigationStyleDialog=false
                        })
                        Spacer(Modifier.width(10.dp))
                        Text(label,modifier=Modifier.weight(1f),fontWeight=FontWeight.Medium)
                    }
                }
            }},confirmButton={TextButton(onClick={navigationStyleDialog=false}){Text("Done")}}
        )
        settingsSpeedDialog?.let { kind ->
            val values=when(kind) {
                "seek" -> listOf("5 sec","10 sec","15 sec","30 sec")
                "boost" -> listOf("1.5x","2.0x","2.5x","3.0x","4.0x")
                else -> Speeds.map { "${speedLabel(it)}x" }
            }
            AlertDialog(onDismissRequest={settingsSpeedDialog=null},shape=RoundedCornerShape(28.dp),
                title={Text(when(kind){"seek"->"Seek duration";"boost"->"Long-press speed boost";else->"Default speed"},fontWeight=FontWeight.Bold)},
                text={Column(Modifier.heightIn(max=370.dp).verticalScroll(rememberScrollState())){
                    values.forEach { value ->
                        val selected=when(kind) {
                            "seek" -> value.substringBefore(" ").toInt()==seekSeconds
                            "boost" -> value.removeSuffix("x").toFloat()==longPressBoost
                            else -> value.removeSuffix("x").toFloat()==defaultSpeed
                        }
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(13.dp)).clickable {
                            when(kind) {
                                "seek" -> {seekSeconds=value.substringBefore(" ").toInt();appPrefs.edit().putInt("seek_seconds",seekSeconds).apply()}
                                "boost" -> {longPressBoost=value.removeSuffix("x").toFloat();appPrefs.edit().putFloat("long_press_boost",longPressBoost).apply()}
                                else -> {defaultSpeed=value.removeSuffix("x").toFloat();library.setDefaultSpeed(defaultSpeed)}
                            }
                            settingsSpeedDialog=null
                        }.padding(11.dp),verticalAlignment=Alignment.CenterVertically) {
                            Text(value,Modifier.weight(1f),fontWeight=if(selected) FontWeight.Bold else FontWeight.Normal)
                            if(selected)Icon(Icons.Default.CheckCircle,"Selected",tint=Accent)
                        }
                    }
                }},confirmButton={TextButton(onClick={settingsSpeedDialog=null}){Text("Close")}})
        }
        renameTarget?.let { video -> AlertDialog(
            onDismissRequest={renameTarget=null},shape=RoundedCornerShape(28.dp),
            title={Text("Rename video",fontWeight=FontWeight.ExtraBold,fontSize=23.sp)},
            text={Column(verticalArrangement=Arrangement.spacedBy(12.dp)) {
                Text("Edit the file name. Android may request permission to save the change.",color=Muted,fontSize=13.sp)
                OutlinedTextField(renameText,{renameText=it.take(180)},label={Text("File name")},
                    leadingIcon={Icon(Icons.Default.Edit,null)},modifier=Modifier.fillMaxWidth(),
                    shape=RoundedCornerShape(16.dp),singleLine=true)
            }},confirmButton={Button(enabled=renameText.isNotBlank(),onClick={
                val filename=renameText.trim()
                renameTarget=null
                pendingVideoMutation=VideoFileMutation.Rename(video,filename)
            },shape=RoundedCornerShape(50.dp)){Text("Rename")}},dismissButton={TextButton(onClick={renameTarget=null}){Text("Cancel")}}
        ) }
        if(bulkPlaylist) AlertDialog(
            onDismissRequest={bulkPlaylist=false;bulkPlaylistEdits=emptyMap()},
            shape=RoundedCornerShape(28.dp),
            title={Text("Add to playlist",fontWeight=FontWeight.ExtraBold,fontSize=23.sp)},
            text={Column(Modifier.heightIn(max=390.dp).verticalScroll(rememberScrollState()),
                verticalArrangement=Arrangement.spacedBy(9.dp)) {
                Text("${selectedIds.size} selected videos",color=Muted,fontSize=13.sp)
                Text("Choose playlists, then tap Done to save.",fontSize=12.sp,color=Muted)
                Surface(shape=RoundedCornerShape(14.dp),
                    color=MaterialTheme.colorScheme.surfaceVariant.copy(alpha=.4f),
                    modifier=Modifier.fillMaxWidth().clickable {
                        // Use the same Create dialog as the single-video picker.
                        // Keep bulk edits in memory; do not save until Done.
                        bulkPlaylist=false
                        bulkPlaylistCreateReturn=true
                        playlistCreateFor=null
                        newPlaylistName=""
                        playlistDialog=true
                    }) {
                    Row(Modifier.padding(14.dp),verticalAlignment=Alignment.CenterVertically) {
                        Icon(Icons.Default.AddCircleOutline,"Create playlist",tint=Accent)
                        Spacer(Modifier.width(10.dp))
                        Text("Create new playlist",fontWeight=FontWeight.SemiBold)
                    }
                }
                playlistNames.forEach { name ->
                    val members=library.playlistItems(name)
                    val count=selectedIds.count { it.toString() in members }
                    // null means some but not all videos are currently members.
                    // An untouched mixed state is preserved on Done.
                    val state=bulkPlaylistEdits[name] ?: when {
                        count==selectedIds.size -> true
                        count==0 -> false
                        else -> null
                    }
                    Surface(shape=RoundedCornerShape(12.dp),
                        color=MaterialTheme.colorScheme.surfaceVariant.copy(alpha=.4f),
                        modifier=Modifier.fillMaxWidth().clickable {
                            bulkPlaylistEdits=bulkPlaylistEdits+(name to (state!=true))
                        }) {
                        Row(Modifier.padding(horizontal=13.dp,vertical=6.dp),
                            verticalAlignment=Alignment.CenterVertically) {
                            Icon(Icons.Default.PlaylistPlay,null,tint=Accent)
                            Spacer(Modifier.width(10.dp))
                            Text(name,Modifier.weight(1f),maxLines=1,overflow=TextOverflow.Ellipsis)
                            if(state==null) {
                                // Partial membership: tap to add all, then tap again
                                // to remove all. The initial state itself changes nothing.
                                Box(Modifier.size(48.dp),contentAlignment=Alignment.Center) {
                                    Icon(Icons.Default.Remove,"Some selected videos",tint=Accent)
                                }
                            } else Icon(
                                if(state) Icons.Default.CheckBox else Icons.Default.CheckBoxOutlineBlank,
                                if(state) "Selected" else "Not selected",
                                tint=Accent
                            )
                        }
                    }
                }
            }},
            confirmButton={TextButton(onClick={
                val ids=selectedIds.toList()
                bulkPlaylistEdits.forEach { (name, shouldInclude) ->
                    val members=library.playlistItems(name)
                    ids.forEach { id ->
                        val included=id.toString() in members
                        if(shouldInclude && !included) library.addToPlaylist(name,id)
                        if(!shouldInclude && included) library.removeFromPlaylist(name,id)
                    }
                }
                val count=ids.size
                selectedIds=emptySet()
                bulkPlaylistEdits=emptyMap()
                bulkPlaylist=false
                Toast.makeText(context,"Playlist selections saved for $count videos",Toast.LENGTH_SHORT).show()
            }){Text("Done")}},
            dismissButton={TextButton(onClick={
                bulkPlaylist=false
                bulkPlaylistEdits=emptyMap()
            }){Text("Cancel",color=Muted)}}
        )
        deleteChoices.takeIf{it.isNotEmpty()}?.let { chosen ->
            ModalBottomSheet(onDismissRequest={deleteChoices=emptyList()},
                shape=RoundedCornerShape(topStart=28.dp,topEnd=28.dp),
                containerColor=MaterialTheme.colorScheme.surface) {
                Column(Modifier.fillMaxWidth().padding(start=22.dp,end=22.dp,bottom=30.dp),
                    verticalArrangement=Arrangement.spacedBy(12.dp)) {
                    Text(if(chosen.size==1)"Delete video" else "Delete ${chosen.size} videos",
                        fontSize=23.sp,fontWeight=FontWeight.ExtraBold,color=Ink)
                    Text("Choose what happens to the selected ${if(chosen.size==1)"video" else "videos"}.",color=Muted,fontSize=14.sp)
                    if(Build.VERSION.SDK_INT>=30) DeleteOption(Icons.Default.RestoreFromTrash,
                        "Move to Recycle Bin","Can be restored while Android keeps it in Trash",
                        Color(0xFFE50914)) {
                            deleteChoices=emptyList();pendingTrash=chosen
                        }
                    DeleteOption(Icons.Default.DeleteForever,"Delete Permanently",
                        "Cannot be undone",Color(0xFFD92D20)) {
                        deleteChoices=emptyList();pendingDelete=chosen
                    }
                    OutlinedButton(onClick={deleteChoices=emptyList()},modifier=Modifier.fillMaxWidth(),
                        shape=RoundedCornerShape(18.dp)){Text("Cancel")}
                }
            }
        }
        pendingDelete.takeIf{it.isNotEmpty()}?.let { chosen ->
            AlertDialog(onDismissRequest={pendingDelete=emptyList()},shape=RoundedCornerShape(28.dp),
                title={Text("Permanently delete ${if(chosen.size==1)"this video" else "${chosen.size} videos"}?",fontWeight=FontWeight.ExtraBold)},
                text={Text("This cannot be undone. Android will ask you to authorize removal of the original ${if(chosen.size==1)"file" else "files"}.")},
                confirmButton={Button(onClick={
                    pendingDelete=emptyList()
                    pendingVideoMutation=VideoFileMutation.Delete(chosen)
                },colors=ButtonDefaults.buttonColors(containerColor=MaterialTheme.colorScheme.error),
                  shape=RoundedCornerShape(50.dp)){Text("Delete permanently")}},
                dismissButton={TextButton(onClick={pendingDelete=emptyList()}){Text("Cancel")}}
            )
        }
        pendingTrash.takeIf { it.isNotEmpty() }?.let { chosen -> AlertDialog(
            onDismissRequest={pendingTrash=emptyList()},shape=RoundedCornerShape(28.dp),
            title={Text(if(chosen.size==1)"Move video to Recycle Bin?" else "Move ${chosen.size} videos to Recycle Bin?",fontWeight=FontWeight.ExtraBold)},
            text={Text("A protected copy will be saved in Recycle Bin before Android removes the original video.")},
            confirmButton={Button(onClick={
                pendingVideoMutation=VideoFileMutation.Trash(chosen)
                pendingTrash=emptyList()
            },shape=RoundedCornerShape(50.dp)){Text("Move to Recycle Bin")}},
            dismissButton={TextButton(onClick={pendingTrash=emptyList()}){Text("Cancel")}}
        ) }
        detailTarget?.let{video->
            ModalBottomSheet(onDismissRequest={detailTarget=null},shape=RoundedCornerShape(topStart=28.dp,topEnd=28.dp),
                containerColor=MaterialTheme.colorScheme.surface) {
                Column(Modifier.fillMaxWidth().padding(horizontal=22.dp).padding(bottom=30.dp),
                    verticalArrangement=Arrangement.spacedBy(16.dp)) {
                    Row(verticalAlignment=Alignment.CenterVertically) {
                        VideoThumb(video,Modifier.size(width=114.dp,height=79.dp))
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text("VIDEO DETAILS",fontSize=11.sp,fontWeight=FontWeight.ExtraBold,
                                color=MaterialTheme.colorScheme.primary,letterSpacing=1.sp)
                            Spacer(Modifier.height(5.dp))
                            Text(video.title,fontSize=17.sp,fontWeight=FontWeight.ExtraBold,maxLines=3,
                                overflow=TextOverflow.Ellipsis)
                        }
                    }
                    HorizontalDivider(color=MaterialTheme.colorScheme.outline.copy(alpha=.18f))
                    DetailRow("Quality",resolutionLabel(video.width,video.height),Icons.Default.HighQuality)
                    DetailRow("Resolution",if(video.width>0 && video.height>0) "${video.width} × ${video.height}" else "Unknown",Icons.Default.AspectRatio)
                    DetailRow("File size",fileSize(video.size),Icons.Default.Storage)
                    DetailRow("Duration",clock(video.duration),Icons.Default.Schedule)
                    DetailRow("Folder",video.folder,Icons.Default.FolderOpen)
                    DetailRow("File name",video.title,Icons.Default.Description)
                    Button(onClick={detailTarget=null},shape=RoundedCornerShape(50.dp),modifier=Modifier.fillMaxWidth()) {
                        Text("Done",modifier=Modifier.padding(vertical=5.dp))
                    }
                }
            }
        }
        if(sortDialog) SortAndViewBottomSheet(
            isFolders=(tab=="Folders" && folder==null),
            videoSort=if(tab=="Folders" && folder!=null) folderVideoSort else sort,
            folderSort=folderSortField,
            folderDescending=folderDescending,
            grid=if(tab=="Folders") folderGrid else grid,
            onVideoSort={chosen ->
                if(tab=="Folders" && folder!=null) folderVideoSort=chosen
                else sort=chosen
            },
            onFolderSort={folderSortField=it},
            onFolderDescending={folderDescending=it},
            onGrid={requested ->
                if(tab=="Folders") {
                    folderGrid=requested
                    appPrefs.edit().putBoolean("folder_grid_view",requested).apply()
                } else {
                    grid=requested
                    library.setGrid(requested)
                    appPrefs.edit().putBoolean("videos_grid_view",requested).apply()
                }
            },
            onDismiss={sortDialog=false}
        )
        if(playlistDialog) AlertDialog(
            onDismissRequest={
                // Return to the originating bulk or single-video picker.
                if(bulkPlaylistCreateReturn) bulkPlaylist=true
                bulkPlaylistCreateReturn=false
                addToPlaylist=playlistCreateFor
                playlistCreateFor=null
                playlistDialog=false
                newPlaylistName=""
            },
            shape=RoundedCornerShape(30.dp),
            containerColor=MaterialTheme.colorScheme.surface,
            title={Text(if(playlistCreateFor==null) "New playlist" else "Create playlist",fontWeight=FontWeight.ExtraBold,fontSize=24.sp)},
            text={Column(verticalArrangement=Arrangement.spacedBy(18.dp)) {
                Text("Give your playlist a name.",color=Muted,fontSize=14.sp)
                OutlinedTextField(value=newPlaylistName,onValueChange={newPlaylistName=it.take(45)},
                    modifier=Modifier.fillMaxWidth(),singleLine=true,
                    placeholder={Text("Playlist name")},shape=RoundedCornerShape(17.dp))
            }},
            confirmButton={Button(enabled=newPlaylistName.trim().isNotEmpty(),onClick={
                val name=newPlaylistName.trim()
                if(library.createPlaylist(name)) {
                    val returnToPicker=playlistCreateFor
                    playlistNames=library.playlists()
                    // A newly created playlist is pre-checked, but video membership
                    // is not written until the user explicitly presses Done.
                    if(returnToPicker!=null) playlistSelection=playlistSelection+name
                    if(bulkPlaylistCreateReturn) {
                        bulkPlaylistEdits=bulkPlaylistEdits+(name to true)
                        bulkPlaylist=true
                    }
                    bulkPlaylistCreateReturn=false
                    newPlaylistName=""
                    playlistDialog=false
                    playlistCreateFor=null
                    addToPlaylist=returnToPicker
                } else notice="Choose a unique playlist name"
            },shape=RoundedCornerShape(50.dp)){Text("Create",modifier=Modifier.padding(horizontal=14.dp))}},
            dismissButton={TextButton(onClick={
                if(bulkPlaylistCreateReturn) bulkPlaylist=true
                bulkPlaylistCreateReturn=false
                addToPlaylist=playlistCreateFor
                playlistCreateFor=null
                playlistDialog=false
                newPlaylistName=""
            }){Text("Cancel",color=Muted)}})
        if(importingPlaylist) AlertDialog(
            onDismissRequest={},shape=RoundedCornerShape(26.dp),
            title={Text("Importing videos",fontWeight=FontWeight.Bold)},
            text={Row(verticalAlignment=Alignment.CenterVertically) {
                CircularProgressIndicator(Modifier.size(30.dp),strokeWidth=3.dp)
                Spacer(Modifier.width(16.dp))
                Text("Adding selected files to your device and playlist. Please wait.")
            }},confirmButton={}
        )
        videoMenu?.let { video ->
            ModalBottomSheet(onDismissRequest={videoMenu=null},
                shape=RoundedCornerShape(topStart=28.dp,topEnd=28.dp),
                containerColor=MaterialTheme.colorScheme.surface) {
                Column(Modifier.fillMaxWidth().padding(horizontal=20.dp).padding(bottom=20.dp)) {
                    Row(verticalAlignment=Alignment.CenterVertically) {
                        VideoThumb(video,Modifier.size(width=92.dp,height=65.dp))
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(video.title,fontWeight=FontWeight.Bold,maxLines=2,
                                overflow=TextOverflow.Ellipsis)
                            Text("${resolutionLabel(video.width,video.height)} · ${fileSize(video.size)}",
                                color=Muted,fontSize=12.sp)
                        }
                    }
                    HorizontalDivider(Modifier.padding(vertical=14.dp))
                    SheetAction(Icons.Default.PlayArrow,"Play",Accent){videoMenu=null;openVideo(video)}
                    SheetAction(if(video.id.toString() in favorites) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        if(video.id.toString() in favorites)"Remove from favorites" else "Add to favorites",
                        Color(0xFFE73559)) {
                        library.toggleFavorite(video.id);favorites=library.favorites()
                        // Keep the video-options bottom sheet open and show the new heart state.
                    }
                    SheetAction(Icons.Default.PlaylistAdd,"Add to playlist",Accent) {
                        // Close the options sheet first; do not stack a dialog over it.
                        // Precheck every playlist that already contains this video.
                        playlistNames=library.playlists()
                        playlistSelection=playlistNames.filter { name ->
                            video.id.toString() in library.playlistItems(name)
                        }.toSet()
                        videoMenu=null
                        addToPlaylist=video
                    }
                    SheetAction(Icons.Default.Share,"Share",Color(0xFF0D9488)) {
                        val share=Intent(Intent.ACTION_SEND).apply {
                            type="video/*";putExtra(Intent.EXTRA_STREAM,video.uri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(Intent.createChooser(share,"Share video"));videoMenu=null
                    }
                    if(Build.VERSION.SDK_INT>=30) SheetAction(Icons.Default.Edit,"Rename",
                        Color(0xFFD97706)) {
                            renameTarget=video;renameText=video.title;videoMenu=null
                        }
                    SheetAction(Icons.Default.Info,"Details",Muted) {
                        videoMenu=null;detailTarget=video
                    }
                    if(tab=="Recent") SheetAction(Icons.Default.History,"Remove from recent",Muted) {
                        confirmRemove=video;videoMenu=null
                    }
                    if(subpage?.startsWith("Playlist:")==true) SheetAction(Icons.Default.RemoveCircleOutline,"Remove from playlist",Muted) {
                        confirmRemove=video;videoMenu=null
                    }
                    SheetAction(Icons.Default.DeleteOutline,"Delete",Color(0xFFD92D20)) {
                        videoMenu=null;deleteChoices=listOf(video)
                    }
                }
            }
        }

        addToPlaylist?.let { video -> AlertDialog(
            onDismissRequest={addToPlaylist=null;playlistSelection=emptySet()},
            shape=RoundedCornerShape(28.dp),
            title={Text("Add to playlist",fontWeight=FontWeight.ExtraBold,fontSize=23.sp)},
            text={Column(Modifier.heightIn(max=390.dp).verticalScroll(rememberScrollState()),
                verticalArrangement=Arrangement.spacedBy(9.dp)) {
                Text(video.title,maxLines=2,overflow=TextOverflow.Ellipsis,color=Muted,fontSize=13.sp)
                Text("Select playlists, then tap Done to save.",fontSize=12.sp,color=Muted)
                Surface(shape=RoundedCornerShape(14.dp),color=MaterialTheme.colorScheme.surfaceVariant.copy(alpha=.4f),modifier=Modifier.fillMaxWidth().clickable{
                    playlistCreateFor=video
                    newPlaylistName=""
                    addToPlaylist=null
                    playlistDialog=true
                }) {
                    Row(Modifier.padding(14.dp),verticalAlignment=Alignment.CenterVertically) {
                        Icon(Icons.Default.AddCircleOutline,"Create playlist",tint=Accent)
                        Spacer(Modifier.width(10.dp));Text("Create new playlist",fontWeight=FontWeight.SemiBold)
                    }
                }
                playlistNames.forEach { name ->
                    val checked=name in playlistSelection
                    Surface(
                        shape=RoundedCornerShape(12.dp),
                        color=MaterialTheme.colorScheme.surfaceVariant.copy(alpha=.4f),
                        modifier=Modifier.fillMaxWidth().clickable {
                            playlistSelection=if(checked) playlistSelection-name else playlistSelection+name
                        }
                    ) {
                        Row(Modifier.padding(horizontal=13.dp,vertical=6.dp),verticalAlignment=Alignment.CenterVertically) {
                            Icon(Icons.Default.PlaylistPlay,null,tint=Accent)
                            Spacer(Modifier.width(10.dp))
                            Text(name,Modifier.weight(1f),maxLines=1,overflow=TextOverflow.Ellipsis)
                            // Checkbox visually reflects the temporary selection; its parent
                            // row handles clicks so one tap always toggles exactly once.
                            Icon(
                                if(checked) Icons.Default.CheckBox else Icons.Default.CheckBoxOutlineBlank,
                                if(checked) "Selected" else "Not selected",
                                tint=Accent
                            )
                        }
                    }
                }
            }},
            confirmButton={TextButton(onClick={
                // Atomically from the user's perspective: apply only on Done,
                // including removals from previously checked playlists.
                playlistNames.forEach { name ->
                    val isMember=video.id.toString() in library.playlistItems(name)
                    val shouldBeMember=name in playlistSelection
                    if(shouldBeMember && !isMember) library.addToPlaylist(name,video.id)
                    if(!shouldBeMember && isMember) library.removeFromPlaylist(name,video.id)
                }
                addToPlaylist=null
                playlistSelection=emptySet()
            }){Text("Done",color=Muted)}},
            dismissButton={TextButton(onClick={
                addToPlaylist=null
                playlistSelection=emptySet()
            }){Text("Cancel",color=Muted)}}
        ) }
        confirmPlaylistDelete?.let { name -> AlertDialog(
            onDismissRequest={confirmPlaylistDelete=null},shape=RoundedCornerShape(24.dp),
            title={Text("Delete playlist?")},
            text={Text("Delete '$name' from your collections? Your video files will remain on the device.")},
            confirmButton={TextButton(onClick={library.deletePlaylist(name);playlistNames=library.playlists();subpage="Playlists";confirmPlaylistDelete=null}){Text("Delete playlist")}},
            dismissButton={TextButton(onClick={confirmPlaylistDelete=null}){Text("Cancel")}}
        ) }
        if(confirmClear) AlertDialog(onDismissRequest={confirmClear=false},title={Text("Clear recent history?")},text={Text("This will not delete any video files.")},confirmButton={TextButton(onClick={library.clearRecent();recent=emptyList();confirmClear=false}){Text("Clear history")}},dismissButton={TextButton(onClick={confirmClear=false}){Text("Cancel")}})
        confirmRemove?.let{video->AlertDialog(
            onDismissRequest={confirmRemove=null},shape=RoundedCornerShape(28.dp),
            title={Text("Remove from collection?",fontSize=22.sp,fontWeight=FontWeight.ExtraBold)},
            text={Column(verticalArrangement=Arrangement.spacedBy(10.dp)) {
                Text(video.title,fontWeight=FontWeight.SemiBold,maxLines=2,overflow=TextOverflow.Ellipsis)
                Text("The original video file stays on your device.",color=Muted,fontSize=13.sp)
            }},confirmButton={Button(onClick={
                if(subpage?.startsWith("Playlist:")==true)
                    library.removeFromPlaylist(subpage!!.removePrefix("Playlist:"),video.id)
                else {library.removeRecent(video.id); recent=library.recent()}
                confirmRemove=null;notice="Removed from collection"
            },shape=RoundedCornerShape(50.dp)){Text("Remove")}},
            dismissButton={TextButton(onClick={confirmRemove=null}){Text("Cancel")}}
        )}
        notice?.let{message->AlertDialog(onDismissRequest={notice=null},
            shape=RoundedCornerShape(28.dp),
            title={Text("Videonic Player",fontWeight=FontWeight.ExtraBold,fontSize=22.sp)},
            text={Text(message,color=MaterialTheme.colorScheme.onSurfaceVariant,lineHeight=22.sp)},
            confirmButton={Button(onClick={notice=null},shape=RoundedCornerShape(50.dp)) {Text("OK")}})}
    }
}

// VIDEONIC_SORT_AND_OPTIONS_SHEET_V3_20261019
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SortAndViewBottomSheet(
    isFolders:Boolean,
    videoSort:String,
    folderSort:String,
    folderDescending:Boolean,
    grid:Boolean,
    onVideoSort:(String)->Unit,
    onFolderSort:(String)->Unit,
    onFolderDescending:(Boolean)->Unit,
    onGrid:(Boolean)->Unit,
    onDismiss:()->Unit
) {
    val field = if(isFolders) folderSort else when(videoSort) {
        "Name A-Z", "Name Z-A" -> "Name"
        "Largest", "Smallest" -> "Size"
        "Longest", "Shortest" -> "Duration"
        else -> "Date added"
    }
    val descending = if(isFolders) folderDescending else when(videoSort) {
        "Name A-Z", "Smallest", "Shortest", "Oldest" -> false
        else -> true
    }
    fun update(fieldName:String,desc:Boolean) {
        if(isFolders) {
            onFolderSort(fieldName)
            onFolderDescending(desc)
        } else {
            onVideoSort(when(fieldName) {
                "Name" -> if(desc) "Name Z-A" else "Name A-Z"
                "Size" -> if(desc) "Largest" else "Smallest"
                "Duration" -> if(desc) "Longest" else "Shortest"
                else -> if(desc) "Newest" else "Oldest"
            })
        }
    }
    ModalBottomSheet(
        onDismissRequest=onDismiss,
        shape=RoundedCornerShape(topStart=30.dp,topEnd=30.dp),
        containerColor=MaterialTheme.colorScheme.surface,
        dragHandle={BottomSheetDefaults.DragHandle()}
    ) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal=24.dp).navigationBarsPadding()
                .verticalScroll(rememberScrollState()).padding(bottom=22.dp)
        ) {
            Text("Sort by",fontSize=26.sp,fontWeight=FontWeight.ExtraBold,
                color=MaterialTheme.colorScheme.onSurface,modifier=Modifier.padding(bottom=12.dp))
            listOf("Name","Date added","Size","Duration").forEach { option ->
                Row(Modifier.fillMaxWidth().height(51.dp).clickable{update(option,descending)},
                    verticalAlignment=Alignment.CenterVertically) {
                    Text(option,Modifier.weight(1f),fontWeight=if(field==option)FontWeight.Bold else FontWeight.Normal,
                        color=if(field==option)Accent else MaterialTheme.colorScheme.onSurface,fontSize=16.sp)
                    if(field==option) Icon(Icons.Default.Check,"Selected",tint=Accent,modifier=Modifier.size(23.dp))
                }
            }
            Spacer(Modifier.height(18.dp))
            Text("ORDER",color=Muted,fontWeight=FontWeight.Bold,fontSize=12.sp)
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant).padding(5.dp)) {
                listOf(false to "Ascending",true to "Descending").forEach { (desc,label) ->
                    Surface(shape=RoundedCornerShape(16.dp),
                        color=if(descending==desc)MaterialTheme.colorScheme.surface else Color.Transparent,
                        shadowElevation=if(descending==desc)2.dp else 0.dp,
                        modifier=Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).clickable{update(field,desc)}) {
                        Box(Modifier.height(45.dp),contentAlignment=Alignment.Center) {
                            Text(label,fontWeight=FontWeight.Bold,fontSize=14.sp,
                                color=if(descending==desc)Ink else Muted)
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
            Text("VIEW",color=Muted,fontWeight=FontWeight.Bold,fontSize=12.sp)
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant).padding(5.dp)) {
                listOf(false to "List",true to "Grid").forEach { (isGrid,label) ->
                    Surface(shape=RoundedCornerShape(16.dp),
                        color=if(grid==isGrid)MaterialTheme.colorScheme.surface else Color.Transparent,
                        shadowElevation=if(grid==isGrid)2.dp else 0.dp,
                        modifier=Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).clickable{onGrid(isGrid)}) {
                        Box(Modifier.height(45.dp),contentAlignment=Alignment.Center) {
                            Text(label,fontWeight=FontWeight.Bold,fontSize=14.sp,
                                color=if(grid==isGrid)Ink else Muted)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SheetAction(icon:androidx.compose.ui.graphics.vector.ImageVector,label:String,
    tint:Color,onClick:()->Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(17.dp)).clickable(onClick=onClick)
        .padding(vertical=12.dp,horizontal=8.dp),verticalAlignment=Alignment.CenterVertically) {
        Box(Modifier.size(44.dp).clip(RoundedCornerShape(12.dp))
            .background(tint.copy(alpha=.12f)),contentAlignment=Alignment.Center) {
            Icon(icon,null,tint=tint)
        }
        Spacer(Modifier.width(16.dp))
        Text(label,fontSize=16.sp,fontWeight=FontWeight.SemiBold)
    }
}
@Composable
private fun SelectionAction(label:String,icon:androidx.compose.ui.graphics.vector.ImageVector,
    modifier:Modifier=Modifier,destructive:Boolean=false,onClick:()->Unit) {
    FilledTonalButton(onClick=onClick,modifier=modifier.height(46.dp),
        shape=RoundedCornerShape(14.dp),contentPadding=PaddingValues(horizontal=8.dp),
        colors=ButtonDefaults.filledTonalButtonColors(
            containerColor=if(destructive) MaterialTheme.colorScheme.error.copy(alpha=.10f)
                else MaterialTheme.colorScheme.primary.copy(alpha=.09f),
            contentColor=if(destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)) {
        Icon(icon,null,Modifier.size(17.dp));Spacer(Modifier.width(5.dp))
        Text(label,maxLines=1,overflow=TextOverflow.Ellipsis,fontSize=12.sp,fontWeight=FontWeight.Bold)
    }
}
@Composable
private fun DeleteOption(icon:androidx.compose.ui.graphics.vector.ImageVector,title:String,subtitle:String,
    tint:Color,onClick:()->Unit) {
    Surface(onClick=onClick,shape=RoundedCornerShape(19.dp),
        color=MaterialTheme.colorScheme.surfaceVariant.copy(alpha=.45f)) {
        Row(Modifier.fillMaxWidth().padding(16.dp),verticalAlignment=Alignment.CenterVertically) {
            Surface(shape=RoundedCornerShape(14.dp),color=tint.copy(alpha=.12f),modifier=Modifier.size(47.dp)) {
                Box(contentAlignment=Alignment.Center) {Icon(icon,null,tint=tint)}
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title,fontSize=15.sp,fontWeight=FontWeight.ExtraBold,color=Ink)
                Text(subtitle,color=Muted,fontSize=12.sp,lineHeight=17.sp)
            }
            Icon(Icons.Default.ChevronRight,null,tint=Muted)
        }
    }
}
@Composable
private fun DetailRow(label:String,value:String,icon:androidx.compose.ui.graphics.vector.ImageVector) {
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
        Icon(icon,null,tint=MaterialTheme.colorScheme.primary,modifier=Modifier.size(22.dp))
        Spacer(Modifier.width(14.dp))
        Text(label,color=Muted,fontSize=13.sp,modifier=Modifier.weight(.46f))
        Text(value,color=Ink,fontSize=13.sp,fontWeight=FontWeight.SemiBold,
            modifier=Modifier.weight(.54f),maxLines=3,overflow=TextOverflow.Ellipsis)
    }
}

private fun sortDescription(sort:String):String=when(sort){
    "Newest"->"Date added · Newest";"Oldest"->"Date added · Oldest";
    "Name A-Z"->"Name · A–Z";"Name Z-A"->"Name · Z–A";
    "Largest"->"Size · Largest";"Smallest"->"Size · Smallest";
    "Longest"->"Duration · Longest";"Shortest"->"Duration · Shortest";
    else->sort
}
@Composable
private fun ReferenceEmptyPlaylist(onCreate:()->Unit) {
    Box(Modifier.fillMaxSize().padding(horizontal=24.dp,vertical=18.dp),contentAlignment=Alignment.Center) {
        Column(horizontalAlignment=Alignment.CenterHorizontally) {
            Box(Modifier.size(width=215.dp,height=169.dp),contentAlignment=Alignment.Center) {
                Box(Modifier.size(154.dp,130.dp).offset(x=(-29).dp,y=(-8).dp)
                    .clip(RoundedCornerShape(28.dp)).background(Color(0xFFFFD4D4)))
                Box(Modifier.size(162.dp,140.dp).offset(x=24.dp,y=(-18).dp)
                    .clip(RoundedCornerShape(28.dp)).background(Color(0xFFFFB3B3)))
                Box(Modifier.size(155.dp,120.dp).offset(y=18.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFFE50914),Color(0xFF990000)))),
                    contentAlignment=Alignment.Center) {
                    Icon(Icons.Default.PlaylistPlay,null,tint=Color.White,modifier=Modifier.size(57.dp))
                }
            }
            Spacer(Modifier.height(32.dp))
            Text("No playlists yet",fontSize=25.sp,fontWeight=FontWeight.ExtraBold)
            Spacer(Modifier.height(11.dp))
            Text("Group videos into a playlist and play them back to back.",
                color=Muted,fontSize=15.sp,textAlign=androidx.compose.ui.text.style.TextAlign.Center,lineHeight=23.sp)
            Spacer(Modifier.height(26.dp))
            Button(onClick=onCreate,shape=RoundedCornerShape(100),modifier=Modifier.height(52.dp)) {
                Text("Create playlist",modifier=Modifier.padding(horizontal=18.dp),fontWeight=FontWeight.Bold)
            }
        }
    }
}

// VIDEONIC V7: Reference Favorites, Playlists, Settings, and Theme screens.
@Composable
private fun ReferencePlaylistList(names:List<String>,library:LocalLibrary,grid:Boolean,onOpen:(String)->Unit) {
    if(grid) {
        LazyVerticalGrid(columns=GridCells.Adaptive(minSize=165.dp),
            contentPadding=PaddingValues(horizontal=20.dp,vertical=18.dp),
            horizontalArrangement=Arrangement.spacedBy(12.dp),
            verticalArrangement=Arrangement.spacedBy(12.dp)) {
            gridItems(names,key={it}) { name ->
                Surface(shape=RoundedCornerShape(23.dp),color=MaterialTheme.colorScheme.surface,
                    shadowElevation=2.dp,modifier=Modifier.fillMaxWidth().clip(RoundedCornerShape(23.dp)).clickable{onOpen(name)}) {
                    Column(Modifier.padding(18.dp)) {
                        Box(Modifier.size(55.dp).clip(RoundedCornerShape(17.dp))
                            .background(Brush.linearGradient(listOf(Color(0xFFE50914),Color(0xFF990000)))),
                            contentAlignment=Alignment.Center) {
                            Icon(Icons.Default.PlaylistPlay,null,tint=Color.White,modifier=Modifier.size(28.dp))
                        }
                        Spacer(Modifier.height(16.dp))
                        Text(name,fontWeight=FontWeight.ExtraBold,fontSize=16.sp,
                            maxLines=2,overflow=TextOverflow.Ellipsis)
                        Text("${library.playlistItems(name).size} videos",color=Muted,fontSize=13.sp)
                    }
                }
            }
        }
        return
    }
    LazyColumn(contentPadding=PaddingValues(horizontal=20.dp,vertical=22.dp),
        verticalArrangement=Arrangement.spacedBy(14.dp)) {
        items(names,key={it}) { name ->
            Surface(shape=RoundedCornerShape(24.dp),color=MaterialTheme.colorScheme.surface,
                shadowElevation=2.dp,modifier=Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).clickable{onOpen(name)}) {
                Row(Modifier.padding(18.dp),verticalAlignment=Alignment.CenterVertically) {
                    Box(Modifier.size(57.dp).clip(RoundedCornerShape(18.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFFE50914),Color(0xFF990000)))),
                        contentAlignment=Alignment.Center) {
                        Icon(Icons.Default.PlaylistPlay,null,tint=Color.White,modifier=Modifier.size(31.dp))
                    }
                    Spacer(Modifier.width(15.dp))
                    Column(Modifier.weight(1f)) {
                        Text(name,fontWeight=FontWeight.ExtraBold,fontSize=16.sp,maxLines=2,overflow=TextOverflow.Ellipsis)
                        Text("${library.playlistItems(name).size} videos",color=Muted,fontSize=13.sp)
                    }
                    Icon(Icons.Default.ChevronRight,"Open playlist",tint=Muted)
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ReferenceFavoritesScreen(videos:List<LocalVideo>,favorites:Set<String>,grid:Boolean,
    onOpen:(LocalVideo)->Unit,onMenu:(LocalVideo)->Unit,onFavorite:(LocalVideo)->Unit,
    selected:Set<Long>,onSelect:(Long)->Unit) {
    if(videos.isEmpty()) {
        EmptyState("No favorites yet","Use a video's heart or options menu to save it here."){}
        return
    }
    if(!grid) {
        LazyColumn(contentPadding=PaddingValues(horizontal=20.dp,vertical=14.dp),
            verticalArrangement=Arrangement.spacedBy(10.dp)) {
            items(videos,key={it.id}) { video ->
                Surface(shape=RoundedCornerShape(20.dp),color=MaterialTheme.colorScheme.surface,
                    modifier=Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).combinedClickable(
                        onClick={if(selected.isNotEmpty())onSelect(video.id) else onOpen(video)},
                        onLongClick={onSelect(video.id)})) {
                    Row(Modifier.padding(9.dp),verticalAlignment=Alignment.CenterVertically) {
                        Box(Modifier.size(width=112.dp,height=78.dp)) {
                            RecentVideoArtwork(video,Modifier.fillMaxSize())
                            if(video.id in selected) Icon(Icons.Default.CheckCircle,"Selected",tint=Accent,
                                modifier=Modifier.align(Alignment.TopEnd).padding(5.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(video.title,maxLines=2,overflow=TextOverflow.Ellipsis,
                                fontWeight=FontWeight.Bold,fontSize=14.sp)
                            Spacer(Modifier.height(5.dp))
                            QualityInline(video.width,video.height,11.sp)
                            Text(fileSize(video.size),color=Muted,fontSize=11.sp)
                        }
                        IconButton(onClick={onFavorite(video)},modifier=Modifier.size(38.dp)) {
                            Icon(Icons.Default.Favorite,"Remove favorite",tint=Color(0xFFE73559))
                        }
                        IconButton(onClick={onMenu(video)},modifier=Modifier.size(38.dp)) {
                            Icon(Icons.Default.MoreVert,"More options",tint=Muted)
                        }
                    }
                }
            }
        }
        return
    }
    LazyVerticalGrid(columns=GridCells.Fixed(2),
        contentPadding=PaddingValues(start=20.dp,end=20.dp,top=18.dp,bottom=36.dp),
        horizontalArrangement=Arrangement.spacedBy(13.dp),
        verticalArrangement=Arrangement.spacedBy(15.dp)) {
        gridItems(videos,key={it.id}) { video ->
            Surface(shape=RoundedCornerShape(24.dp),color=MaterialTheme.colorScheme.surface,
                shadowElevation=3.dp,modifier=Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).combinedClickable(
                    onClick={if(selected.isNotEmpty())onSelect(video.id) else onOpen(video)},
                    onLongClick={onSelect(video.id)})) {
                Column(Modifier.padding(9.dp)) {
                    Box(Modifier.fillMaxWidth().aspectRatio(1.32f)) {
                        RecentVideoArtwork(video,Modifier.fillMaxSize())
                        if(video.id in selected) Icon(Icons.Default.CheckCircle,"Selected",tint=Accent,
                            modifier=Modifier.align(Alignment.TopStart).padding(7.dp))
                        Surface(shape=RoundedCornerShape(30.dp),color=Color.White,
                            modifier=Modifier.align(Alignment.TopEnd).padding(8.dp).size(38.dp)) {
                            IconButton(onClick={onFavorite(video)},modifier=Modifier.fillMaxSize()) {
                                Icon(if(video.id.toString() in favorites) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                    if(video.id.toString() in favorites)"Remove favorite" else "Add favorite",
                                    tint=Color(0xFFE73559),modifier=Modifier.size(21.dp))
                            }
                        }
                        Surface(shape=RoundedCornerShape(12.dp),color=Color(0xAA101827),
                            modifier=Modifier.align(Alignment.BottomStart).padding(10.dp)) {
                            Text(clock(video.duration),color=Color.White,fontSize=12.sp,fontWeight=FontWeight.Bold,
                                modifier=Modifier.padding(horizontal=9.dp,vertical=4.dp))
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(video.title,modifier=Modifier.fillMaxWidth(),fontSize=14.sp,
                        fontWeight=FontWeight.ExtraBold,maxLines=1,overflow=TextOverflow.Ellipsis)
                    Spacer(Modifier.height(7.dp))
                    Row(verticalAlignment=Alignment.CenterVertically) {
                        Surface(shape=RoundedCornerShape(100),color=qualityTint(video.width,video.height).copy(alpha=.13f)) {
                            Text(resolutionLabel(video.width,video.height),color=qualityTint(video.width,video.height),
                                modifier=Modifier.padding(horizontal=9.dp,vertical=4.dp),fontSize=11.sp,fontWeight=FontWeight.Bold)
                        }
                        Spacer(Modifier.width(7.dp))
                        Text(fileSize(video.size),color=Muted,fontSize=11.sp,maxLines=1,overflow=TextOverflow.Ellipsis,
                            modifier=Modifier.weight(1f))
                        IconButton(onClick={onMenu(video)},modifier=Modifier.size(25.dp)) {
                            Icon(Icons.Default.MoreVert,"More options",tint=Muted,modifier=Modifier.size(19.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReferenceSectionCard(content:@Composable ColumnScope.()->Unit) {
    Surface(shape=RoundedCornerShape(25.dp),color=MaterialTheme.colorScheme.surface,
        shadowElevation=2.dp,modifier=Modifier.fillMaxWidth()) { Column(content=content) }
}

@Composable
private fun ReferenceSettingEntry(icon:androidx.compose.ui.graphics.vector.ImageVector,title:String,
    tint:Color,bg:Color,description:String?=null,checked:Boolean?=null,value:String?=null,
    onClick:()->Unit={},onChecked:((Boolean)->Unit)?=null) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable {
        if(checked!=null) onChecked?.invoke(!checked) else onClick()
    }.padding(start=17.dp,end=17.dp,top=12.dp,bottom=12.dp),
        verticalAlignment=Alignment.CenterVertically) {
        Box(Modifier.size(45.dp).clip(RoundedCornerShape(14.dp)).background(
            if(MaterialTheme.colorScheme.background.luminance()<.22f) tint.copy(alpha=.19f) else bg),
            contentAlignment=Alignment.Center) { Icon(icon,null,tint=tint,modifier=Modifier.size(23.dp)) }
        Spacer(Modifier.width(13.dp))
        Column(Modifier.weight(1f)) {
            Text(title,fontWeight=FontWeight.SemiBold,fontSize=15.sp)
            if(description!=null)Text(description,fontSize=11.sp,color=Muted,maxLines=2)
        }
        if(checked!=null) Switch(checked=checked,onCheckedChange=onChecked,
            modifier=Modifier.height(38.dp))
        else if(value!=null) Text(value,color=Accent,fontWeight=FontWeight.Bold,fontSize=14.sp)
    }
}

@Composable
private fun ReferenceSettingsScreen(
    resumePlayback:Boolean,autoPlayNext:Boolean,defaultSpeed:Float,seekSeconds:Int,
    autoRotate:Boolean,keepScreenOn:Boolean,gestureLevels:Boolean,doubleTap:Boolean,longPressBoost:Float,
    themeMode:String,grid:Boolean,navigationStyle:String,decoderMode:String,
    onResume:(Boolean)->Unit,onAutoPlay:(Boolean)->Unit,onSpeed:()->Unit,onSeek:()->Unit,
    onAutoRotate:(Boolean)->Unit,onKeepScreenOn:(Boolean)->Unit,onGesture:(Boolean)->Unit,
    onDoubleTap:(Boolean)->Unit,onBoost:()->Unit,onTheme:()->Unit,onGrid:(Boolean)->Unit,
    onNavigationStyle:()->Unit,onDecoderInfo:()->Unit
) {
    LazyColumn(contentPadding=PaddingValues(horizontal=20.dp,vertical=12.dp),
        verticalArrangement=Arrangement.spacedBy(12.dp)) {
        item {Text("PLAYBACK",color=Muted,letterSpacing=1.sp,fontWeight=FontWeight.Bold,fontSize=13.sp,
            modifier=Modifier.padding(top=2.dp,start=5.dp))}
        item {
            ReferenceSectionCard {
                ReferenceSettingEntry(Icons.Default.PlayArrow,"Resume playback",Accent,MaterialTheme.colorScheme.primaryContainer,
                    checked=resumePlayback,onChecked=onResume)
                HorizontalDivider(color=MaterialTheme.colorScheme.outline.copy(alpha=.12f))
                ReferenceSettingEntry(Icons.Default.SkipNext,"Auto-play next",Accent,MaterialTheme.colorScheme.primaryContainer,
                    checked=autoPlayNext,onChecked=onAutoPlay)
                HorizontalDivider(color=MaterialTheme.colorScheme.outline.copy(alpha=.12f))
                ReferenceSettingEntry(Icons.Default.Speed,"Default speed",Accent,MaterialTheme.colorScheme.primaryContainer,
                    value="${speedLabel(defaultSpeed)}x",onClick=onSpeed)
                HorizontalDivider(color=MaterialTheme.colorScheme.outline.copy(alpha=.12f))
                ReferenceSettingEntry(Icons.Default.Restore,"Seek duration",Accent,MaterialTheme.colorScheme.primaryContainer,
                    value="$seekSeconds sec",onClick=onSeek)
                HorizontalDivider(color=MaterialTheme.colorScheme.outline.copy(alpha=.12f))
                ReferenceSettingEntry(Icons.Default.Memory,"Decoder",Accent,MaterialTheme.colorScheme.primaryContainer,
                    value=decoderModeLabel(decoderMode),onClick=onDecoderInfo)
            }
        }
        item {Text("GESTURES",color=Muted,letterSpacing=1.sp,fontWeight=FontWeight.Bold,fontSize=13.sp,
            modifier=Modifier.padding(top=11.dp,start=5.dp))}
        item {
            ReferenceSectionCard {
                ReferenceSettingEntry(Icons.Default.Tune,"Volume & brightness",Color(0xFF7C3AED),Color(0xFFEDE2FC),
                    checked=gestureLevels,onChecked=onGesture)
                HorizontalDivider(color=MaterialTheme.colorScheme.outline.copy(alpha=.12f))
                ReferenceSettingEntry(Icons.Default.TouchApp,"Double-tap to seek",Color(0xFF7C3AED),Color(0xFFEDE2FC),
                    checked=doubleTap,onChecked=onDoubleTap)
                HorizontalDivider(color=MaterialTheme.colorScheme.outline.copy(alpha=.12f))
                ReferenceSettingEntry(Icons.Default.Speed,"Long-press speed boost",Color(0xFF7C3AED),Color(0xFFEDE2FC),
                    value="${speedLabel(longPressBoost)}x",onClick=onBoost)
            }
        }
        item {Text("APPEARANCE",color=Muted,letterSpacing=1.sp,fontWeight=FontWeight.Bold,fontSize=13.sp,
            modifier=Modifier.padding(top=11.dp,start=5.dp))}
        item {
            ReferenceSectionCard {
                ReferenceSettingEntry(Icons.Default.DarkMode,"Theme",Color(0xFFD97706),Color(0xFFFFEDCA),
                    value=themeMode.replaceFirstChar { it.uppercaseChar().toString() },onClick=onTheme)
                HorizontalDivider(color=MaterialTheme.colorScheme.outline.copy(alpha=.12f))
                ReferenceSettingEntry(Icons.Default.GridView,"Grid view",Color(0xFFD97706),Color(0xFFFFEDCA),
                    checked=grid,onChecked=onGrid)
                HorizontalDivider(color=MaterialTheme.colorScheme.outline.copy(alpha=.12f))
                ReferenceSettingEntry(Icons.Default.AutoAwesome,"Bottom navigation",Accent,MaterialTheme.colorScheme.primaryContainer,
                    value=if(navigationStyle=="glass")"Liquid glass" else "Classic",onClick=onNavigationStyle)
                HorizontalDivider(color=MaterialTheme.colorScheme.outline.copy(alpha=.12f))
                ReferenceSettingEntry(Icons.Default.ScreenRotation,"Auto rotate",Accent,MaterialTheme.colorScheme.primaryContainer,
                    checked=autoRotate,onChecked=onAutoRotate)
                HorizontalDivider(color=MaterialTheme.colorScheme.outline.copy(alpha=.12f))
                ReferenceSettingEntry(Icons.Default.LightMode,"Keep screen awake",Accent,MaterialTheme.colorScheme.primaryContainer,
                    checked=keepScreenOn,onChecked=onKeepScreenOn)
            }
        }
        item {Text("Changes are saved automatically.",color=Muted,fontSize=12.sp,modifier=Modifier.padding(start=8.dp,bottom=20.dp))}
    }
}

@Composable
private fun ReferenceThemeScreen(
    mode:String,
    selectedColor:String,
    customColor:String,
    onModeChange:(String)->Unit,
    onColorChange:(String)->Unit,
    onCustomColorChange:(String)->Unit
) {
    var showCustomColorPicker by remember { mutableStateOf(false) }
    val paletteColumns=if(LocalConfiguration.current.screenWidthDp<360)2 else 3
    Column(Modifier.fillMaxSize().padding(horizontal=20.dp,vertical=16.dp)
        .verticalScroll(rememberScrollState())) {
        Text("Choose how Videonic Player looks. System follows your phone setting.",
            color=Muted,fontSize=14.sp,lineHeight=23.sp)
        Spacer(Modifier.height(23.dp))
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(11.dp)) {
            listOf("light","dark","system").forEach { option ->
                val active=mode==option
                Column(Modifier.weight(1f).clip(RoundedCornerShape(20.dp)).clickable{onModeChange(option)},horizontalAlignment=Alignment.CenterHorizontally) {
                    val light=Color(0xFFF4F6FA)
                    val night=Color(0xFF0F172A)
                    Surface(shape=RoundedCornerShape(20.dp),color=if(option=="dark")night else light,
                        border=BorderStroke(if(active)2.dp else 1.dp,if(active)Accent else Color(0xFFDDE2EA)),
                        modifier=Modifier.fillMaxWidth().aspectRatio(.58f)) {
                        Box {
                            Row(Modifier.fillMaxSize()) {
                                if(option=="system") {
                                    Box(Modifier.weight(1f).fillMaxHeight().background(light))
                                    Box(Modifier.weight(1f).fillMaxHeight().background(night))
                                }
                            }
                            Column(Modifier.fillMaxWidth().padding(horizontal=7.dp,vertical=15.dp),
                                verticalArrangement=Arrangement.spacedBy(9.dp)) {
                                Box(Modifier.fillMaxWidth(.53f).height(9.dp).clip(RoundedCornerShape(100)).background(
                                    if(option=="dark")Color(0xFFD6D9E3) else Color(0xFF424A60)))
                                repeat(3) {
                                    Box(Modifier.fillMaxWidth().height(38.dp).clip(RoundedCornerShape(12.dp)).background(
                                        if(option=="dark")Color(0xFF273247) else if(option=="system")Color(0xFFD0D7E4) else Color.White))
                                }
                            }
                            if(active) {
                                Box(Modifier.align(Alignment.TopEnd).padding(7.dp).size(24.dp)
                                    .clip(RoundedCornerShape(100)).background(Accent),contentAlignment=Alignment.Center) {
                                    Icon(Icons.Default.Check,"Selected",tint=Color.White,modifier=Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(11.dp))
                    Text(option.replaceFirstChar{it.uppercaseChar().toString()},fontWeight=FontWeight.ExtraBold,fontSize=15.sp)
                }
            }
        }
        Spacer(Modifier.height(26.dp))
        Text("Theme color",fontWeight=FontWeight.Bold,fontSize=18.sp)
        Text("Choose an accent for buttons, selections and highlights.",
            color=Muted,fontSize=13.sp,lineHeight=20.sp)
        Spacer(Modifier.height(12.dp))
        ThemeColorOptions.chunked(paletteColumns).forEach { row ->
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                row.forEach { option ->
                    val active=selectedColor==option.id
                    Surface(
                        modifier=Modifier.weight(1f).clip(RoundedCornerShape(16.dp))
                            .clickable(onClickLabel="Use ${option.label} theme color") {
                                onColorChange(option.id)
                            },
                        shape=RoundedCornerShape(16.dp),
                        color=MaterialTheme.colorScheme.surface,
                        border=BorderStroke(
                            if(active)2.dp else 1.dp,
                            if(active)MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outline.copy(alpha=.25f)
                        )
                    ) {
                        Column(
                            Modifier.padding(vertical=12.dp,horizontal=8.dp),
                            horizontalAlignment=Alignment.CenterHorizontally,
                            verticalArrangement=Arrangement.spacedBy(7.dp)
                        ) {
                            Box(
                                Modifier.size(34.dp).clip(RoundedCornerShape(100))
                                    .background(Brush.linearGradient(option.swatchColors)),
                                contentAlignment=Alignment.Center
                            ) {
                                if(active) Icon(Icons.Default.Check,"Selected",tint=Color.White,
                                    modifier=Modifier.size(18.dp))
                            }
                            Text(option.label,fontWeight=if(active)FontWeight.Bold else FontWeight.Medium,
                                fontSize=12.sp,maxLines=1)
                        }
                    }
                }
                repeat(paletteColumns-row.size) { Spacer(Modifier.weight(1f)) }
            }
            Spacer(Modifier.height(9.dp))
        }
        val customActive=selectedColor=="custom"
        val customSwatch=Color(parseThemeHex(customColor) ?: AndroidColor.parseColor("#F97316"))
        Surface(
            modifier=Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                .clickable {
                    onColorChange("custom")
                    showCustomColorPicker=true
                },
            shape=RoundedCornerShape(16.dp),
            color=MaterialTheme.colorScheme.surface,
            border=BorderStroke(if(customActive)2.dp else 1.dp,
                if(customActive)MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.outline.copy(alpha=.25f))
        ) {
            Row(Modifier.padding(13.dp),verticalAlignment=Alignment.CenterVertically,
                horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                Box(Modifier.size(38.dp).clip(RoundedCornerShape(100)).background(customSwatch),
                    contentAlignment=Alignment.Center) {
                    if(customActive) Icon(Icons.Default.Check,"Selected",tint=Color.White,
                        modifier=Modifier.size(19.dp))
                }
                Column(Modifier.weight(1f)) {
                    Text("Custom",fontWeight=if(customActive)FontWeight.Bold else FontWeight.Medium)
                    Text(customColor,color=Muted,fontSize=12.sp)
                }
                Icon(Icons.Default.Colorize,"Choose custom color",tint=Accent,
                    modifier=Modifier.size(21.dp))
            }
        }
    }
    if(showCustomColorPicker) CustomThemeColorDialog(
        initialColor=customColor,
        onDismiss={showCustomColorPicker=false},
        onApply={hex->
            onCustomColorChange(hex)
            showCustomColorPicker=false
        }
    )
}

@Composable
private fun CustomThemeColorDialog(initialColor:String,onDismiss:()->Unit,onApply:(String)->Unit) {
    val startingColor=parseThemeHex(initialColor) ?: AndroidColor.parseColor("#F97316")
    var red by remember(initialColor) { mutableFloatStateOf(AndroidColor.red(startingColor).toFloat()) }
    var green by remember(initialColor) { mutableFloatStateOf(AndroidColor.green(startingColor).toFloat()) }
    var blue by remember(initialColor) { mutableFloatStateOf(AndroidColor.blue(startingColor).toFloat()) }
    var hex by remember(initialColor) { mutableStateOf(themeHex(startingColor)) }
    val previewColor=Color(AndroidColor.rgb(red.toInt(),green.toInt(),blue.toInt()))
    fun updateChannel(channel:Int,value:Float) {
        when(channel) {
            0 -> red=value
            1 -> green=value
            else -> blue=value
        }
        hex=themeHex(AndroidColor.rgb(red.toInt(),green.toInt(),blue.toInt()))
    }
    AlertDialog(
        onDismissRequest=onDismiss,
        shape=RoundedCornerShape(24.dp),
        title={Text("Custom theme color",fontWeight=FontWeight.Bold)},
        text={Column(Modifier.heightIn(max=460.dp).verticalScroll(rememberScrollState()),
            verticalArrangement=Arrangement.spacedBy(10.dp)) {
            Surface(shape=RoundedCornerShape(13.dp),color=previewColor,
                modifier=Modifier.fillMaxWidth().height(40.dp)) {}
            OutlinedTextField(
                value=hex,
                onValueChange={value->
                    val cleaned=value.filter { it=='#' || it.isDigit() || it.lowercaseChar() in 'a'..'f' }
                        .take(7).uppercase(Locale.US)
                    hex=cleaned
                    parseThemeHex(cleaned)?.let { color ->
                        red=AndroidColor.red(color).toFloat()
                        green=AndroidColor.green(color).toFloat()
                        blue=AndroidColor.blue(color).toFloat()
                    }
                },
                label={Text("Hex color")},
                placeholder={Text("#RRGGBB")},
                singleLine=true,
                shape=RoundedCornerShape(13.dp),
                modifier=Modifier.fillMaxWidth()
            )
            listOf("Red" to red,"Green" to green,"Blue" to blue).forEachIndexed { index,(label,value) ->
                Column {
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,
                        verticalAlignment=Alignment.CenterVertically) {
                        Text(label,fontWeight=FontWeight.Medium)
                        Text(value.toInt().toString(),color=Muted,fontSize=12.sp)
                    }
                    Slider(value=value,valueRange=0f..255f,
                        onValueChange={updateChannel(index,it)},
                        colors=SliderDefaults.colors(thumbColor=previewColor,activeTrackColor=previewColor))
                }
            }
        }},
        confirmButton={Button(enabled=parseThemeHex(hex)!=null,
            onClick={onApply(themeHex(AndroidColor.parseColor(hex)))}) {Text("Use color")}},
        dismissButton={TextButton(onClick=onDismiss){Text("Cancel")}}
    )
}

// VIDEONIC_RECENT_ME_V5_20261019
@Composable
private fun RecentVideoArtwork(video:LocalVideo,modifier:Modifier=Modifier) {
    val context=LocalContext.current
    val thumbnailKey="recent:${video.id}"
    var thumbnail by remember(video.id) { mutableStateOf(VideoThumbnailCache.get(thumbnailKey)) }
    LaunchedEffect(video.id) {
        if(thumbnail==null) thumbnail=withContext(Dispatchers.IO) {
            VideoThumbnailCache.get(thumbnailKey) ?: runCatching {
                loadVideoThumbnail(context,video.uri,600,500)
            }.getOrNull()?.also { VideoThumbnailCache.put(thumbnailKey,it) }
        }
    }
    Box(modifier.clip(RoundedCornerShape(20.dp)).background(Color(0xFF323341)),contentAlignment=Alignment.Center) {
        if(thumbnail!=null) {
            Image(thumbnail!!.asImageBitmap(),contentDescription=null,modifier=Modifier.fillMaxSize(),contentScale=ContentScale.Crop)
        } else {
            Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xFFB28D78),Color(0xFF443945)))))
            Icon(Icons.Default.Movie,null,tint=Color.White.copy(alpha=.48f),modifier=Modifier.size(33.dp))
        }
    }
}

@Composable
private fun RecentWatchRing(progress:Float,modifier:Modifier=Modifier) {
    val safeProgress=progress.coerceIn(0f,1f)
    val accent=Accent
    Box(modifier.size(52.dp).clip(RoundedCornerShape(100)).background(Color.White),contentAlignment=Alignment.Center) {
        Canvas(Modifier.fillMaxSize().padding(4.dp)) {
            val lineWidth=4.dp.toPx()
            drawArc(color=Color(0xFFE1E5EC),startAngle=-90f,sweepAngle=360f,
                useCenter=false,style=Stroke(width=lineWidth,cap=StrokeCap.Round))
            if(safeProgress>0f) drawArc(color=accent,startAngle=-90f,
                sweepAngle=360f*safeProgress,useCenter=false,
                style=Stroke(width=lineWidth,cap=StrokeCap.Round))
        }
        Box(Modifier.size(32.dp).clip(RoundedCornerShape(100)).background(Color(0xFFF8FAFF)),
            contentAlignment=Alignment.Center) {
            Icon(Icons.Default.PlayArrow,"Resume video",tint=Accent,modifier=Modifier.size(20.dp))
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ReferenceRecentScreen(videos:List<LocalVideo>,library:LocalLibrary,
    onOpen:(LocalVideo)->Unit,onMenu:(LocalVideo)->Unit) {
    if(videos.isEmpty()) {
        EmptyState("Nothing watched yet","Videos you watch will appear here."){}
        return
    }
    val hero=videos.first()
    val heroDuration=hero.duration.coerceAtLeast(0L)
    val heroWatched=library.position(hero.id).coerceIn(0L,heroDuration)
    val heroRatio=if(heroDuration>0L) heroWatched.toFloat()/heroDuration else 0f
    LazyColumn(
        contentPadding=PaddingValues(start=20.dp,end=20.dp,top=10.dp,bottom=28.dp),
        verticalArrangement=Arrangement.spacedBy(20.dp)
    ) {
        item(key="continue") {
            Box(Modifier.fillMaxWidth().aspectRatio(1.065f).clip(RoundedCornerShape(32.dp))
                .clickable { onOpen(hero) }) {
                RecentVideoArtwork(hero,Modifier.fillMaxSize())
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(
                    Color(0x553A241B),Color(0x66534240),Color(0xE921222A)))))
                Column(Modifier.fillMaxSize().padding(20.dp),verticalArrangement=Arrangement.SpaceBetween) {
                    Surface(shape=RoundedCornerShape(100),color=Color.White.copy(alpha=.23f)) {
                        Text("CONTINUE WATCHING",modifier=Modifier.padding(horizontal=13.dp,vertical=8.dp),
                            fontSize=11.sp,color=Color.White,fontWeight=FontWeight.ExtraBold)
                    }
                    Column {
                        Text(hero.title,color=Color.White,fontSize=20.sp,fontWeight=FontWeight.ExtraBold,
                            maxLines=2,overflow=TextOverflow.Ellipsis,lineHeight=25.sp)
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment=Alignment.CenterVertically) {
                            QualityInline(hero.width,hero.height,12.sp)
                            Text(" · ${fileSize(hero.size)} · ${clock(hero.duration)}",
                                color=Color.White.copy(alpha=.85f),fontSize=12.sp,maxLines=1,
                                overflow=TextOverflow.Ellipsis)
                        }
                        Spacer(Modifier.height(14.dp))
                        Row(verticalAlignment=Alignment.Bottom) {
                            Column(Modifier.weight(1f)) {
                                // A simple rounded line has no Material3 end/stop dot.
                                Box(Modifier.fillMaxWidth().height(5.dp)
                                    .clip(RoundedCornerShape(100))
                                    .background(Color.White.copy(alpha=.34f))) {
                                    Box(Modifier.fillMaxWidth(heroRatio.coerceIn(0f,1f))
                                        .fillMaxHeight().background(Color.White))
                                }
                                Spacer(Modifier.height(8.dp))
                                Text("${clock((heroDuration-heroWatched).coerceAtLeast(0L))} left",
                                    color=Color.White.copy(alpha=.93f),fontSize=12.sp)
                            }
                            Spacer(Modifier.width(14.dp))
                            Surface(shape=RoundedCornerShape(100),color=Color.White,modifier=Modifier.size(60.dp)) {
                                Box(contentAlignment=Alignment.Center) {
                                    Icon(Icons.Default.PlayArrow,"Continue watching",tint=Accent,
                                        modifier=Modifier.size(31.dp))
                                }
                            }
                        }
                    }
                }
                // Visible options menu, independent of the card's Play gesture.
                IconButton(
                    onClick={onMenu(hero)},
                    modifier=Modifier.align(Alignment.TopEnd).padding(top=12.dp,end=12.dp)
                        .background(Color.Black.copy(alpha=.28f),RoundedCornerShape(100))
                ) {
                    Icon(Icons.Default.MoreVert,"Video options",tint=Color.White)
                }
            }
        }
        if(videos.size>1) {
            item(key="earlier-label") {
                Text("EARLIER",color=Color(0xFF9BA8BA),fontWeight=FontWeight.Bold,
                    letterSpacing=1.sp,fontSize=13.sp,
                    modifier=Modifier.padding(top=4.dp))
            }
            items(videos.drop(1),key={it.id}) { video ->
                val videoDuration=video.duration.coerceAtLeast(0L)
                val watched=library.position(video.id).coerceIn(0L,videoDuration)
                val watchFraction=if(videoDuration>0L) watched.toFloat()/videoDuration else 0f
                val percent=(watchFraction*100).toInt().coerceIn(0,100)
                val leftSeconds=((videoDuration-watched).coerceAtLeast(0L)+999L)/1000L
                val remaining=if(leftSeconds<60L) "${leftSeconds}s left" else "${clock(videoDuration-watched)} left"
                Row(Modifier.fillMaxWidth().combinedClickable(onClick={onOpen(video)},
                    onLongClick={onMenu(video)}).padding(bottom=6.dp),
                    verticalAlignment=Alignment.CenterVertically) {
                    Box(Modifier.size(94.dp)) {
                        RecentVideoArtwork(video,Modifier.size(84.dp).align(Alignment.TopStart))
                        RecentWatchRing(watchFraction,Modifier.align(Alignment.BottomEnd))
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(5.dp)) {
                        Text(video.title,color=MaterialTheme.colorScheme.onBackground,
                            fontSize=15.sp,fontWeight=FontWeight.ExtraBold,maxLines=2,
                            overflow=TextOverflow.Ellipsis,lineHeight=20.sp)
                        Row(verticalAlignment=Alignment.CenterVertically) {
                            QualityInline(video.width,video.height,12.sp)
                            Text(" · ${fileSize(video.size)} · ${clock(video.duration)}",
                                color=Muted,fontSize=12.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
                        }
                        Text("${percent}% watched · $remaining",color=MaterialTheme.colorScheme.primary,fontSize=12.sp,
                            fontWeight=FontWeight.SemiBold,maxLines=1,
                            overflow=TextOverflow.Ellipsis)
                    }
                    IconButton(onClick={onMenu(video)},modifier=Modifier.size(36.dp)) {
                        Icon(Icons.Default.MoreVert,"Video options",tint=Muted)
                    }
                }
            }
        }
    }
}

// Whole-bar Liquid Glass navigation: the entire floating menu is glass, not just the active tab.
// Uses Compose gradients, reflections and alpha; no false claim of device backdrop-blur support.
@Composable
private fun VideonicBottomNavigation(selectedTab:String,glass:Boolean,onSelect:(String)->Unit) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < .22f
    val barShape = RoundedCornerShape(38.dp)
    val labels = listOf("Videos", "Folders", "Recent", "Me")
    val navigationIconSize=when {
        LocalConfiguration.current.screenWidthDp<350 -> 18.dp
        LocalConfiguration.current.screenWidthDp<400 -> 19.dp
        else -> 20.dp
    }

    // Preserve the pre-v10 Classic navigation exactly: this is not a visual redesign
    // of the normal navigation bar.
    if (!glass) {
        Surface(
            modifier = Modifier.fillMaxWidth()
                .padding(start=16.dp,end=16.dp,top=5.dp,bottom=10.dp),
            shape=barShape,
            color=MaterialTheme.colorScheme.surface,
            border=BorderStroke(.5.dp,MaterialTheme.colorScheme.outline.copy(alpha=.08f)),
            shadowElevation=8.dp
        ) {
            Row(Modifier.fillMaxWidth().padding(6.dp),
                verticalAlignment=Alignment.CenterVertically) {
                labels.forEach { name ->
                    val selected=selectedTab==name
                    Row(Modifier.weight(if(selected)1.5f else .75f)
                        .clip(RoundedCornerShape(32.dp))
                        .background(if(selected) Accent else Color.Transparent)
                        .clickable { onSelect(name) }
                        .padding(vertical=11.dp,horizontal=7.dp),
                        horizontalArrangement=Arrangement.Center,
                        verticalAlignment=Alignment.CenterVertically) {
                        Icon(when(name) {"Videos"->Icons.Default.VideoLibrary;
                            "Folders"->Icons.Default.Folder;
                            "Recent"->Icons.Default.History;
                            else->Icons.Default.Person},name,
                            tint=if(selected)Color.White else Color(0xFF94A3B8),
                            modifier=Modifier.size(navigationIconSize))
                        if(selected) {
                            Spacer(Modifier.width(6.dp))
                            Text(name,color=Color.White,fontWeight=FontWeight.Bold,fontSize=13.sp,
                                maxLines=1,overflow=TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
        return
    }

    // iPhone-inspired CLEAR glass. The entire pill is translucent and icons sit
    // directly on it; inactive buttons have no separate colored backgrounds.
    // Total bar content height is the original 62dp (24dp icon + 26dp tap
    // padding + 12dp inner padding), not the taller v10 treatment.
    val frosted = if(isDark)
        Brush.verticalGradient(listOf(
            Color(0x724B5566), Color(0x53303C50), Color(0x4B202C42)))
    else
        Brush.verticalGradient(listOf(
            Color(0x9AFFFFFF), Color(0x72F8FAFD), Color(0x4CE9EFF8)))
    val edge=if(isDark) Color.White.copy(alpha=.34f)
        else Color.White.copy(alpha=.87f)
    val selectedTint=if(isDark) Color(0xFFA9CDFF) else Accent

    Box(
        Modifier.fillMaxWidth()
            .padding(start=16.dp,end=16.dp,top=5.dp,bottom=10.dp)
            .height(58.dp)
            .shadow(9.dp,barShape)
            .clip(barShape)
            .background(frosted)
            .border(1.dp,edge,barShape)
    ) {
        // Reflected light across the whole bar, not a solid blue wash.
        Box(Modifier.fillMaxWidth().height(17.dp).align(Alignment.TopCenter)
            .background(Brush.verticalGradient(listOf(
                Color.White.copy(alpha=if(isDark).14f else .34f),Color.Transparent))))
        Box(Modifier.fillMaxWidth(.80f).height(1.dp).align(Alignment.TopCenter)
            .background(Brush.horizontalGradient(listOf(Color.Transparent,
                Color.White.copy(alpha=if(isDark).42f else .80f),Color.Transparent))))

        Row(Modifier.fillMaxSize().padding(horizontal=6.dp,vertical=5.dp),
            verticalAlignment=Alignment.CenterVertically) {
            labels.forEach { name ->
                val selected=selectedTab==name
                val pill=RoundedCornerShape(30.dp)
                val selectionColor=if(isDark) Color.White.copy(alpha=.14f)
                    else Color.White.copy(alpha=.53f)
                Row(
                    Modifier.weight(if(selected)1.5f else .82f)
                        .fillMaxHeight()
                        .clip(pill)
                        .background(if(selected) selectionColor else Color.Transparent)
                        .then(if(selected) Modifier.border(.8.dp,
                            Color.White.copy(alpha=if(isDark).24f else .70f),pill)
                            else Modifier)
                        .clickable { onSelect(name) }
                        .padding(horizontal=if(selected)6.dp else 0.dp),
                    horizontalArrangement=Arrangement.Center,
                    verticalAlignment=Alignment.CenterVertically
                ) {
                    Icon(when(name) {"Videos"->Icons.Default.VideoLibrary;
                        "Folders"->Icons.Default.Folder;
                        "Recent"->Icons.Default.History;
                        else->Icons.Default.Person},name,
                        tint=if(selected) selectedTint
                            else if(isDark) Color(0xFFD5DFEA) else Color(0xFF6C788A),
                        modifier=Modifier.size(navigationIconSize))
                    if(selected) {
                        Spacer(Modifier.width(6.dp))
                        Text(name,color=selectedTint,fontWeight=FontWeight.SemiBold,
                            fontSize=13.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayerCircleControl(
    icon: androidx.compose.ui.graphics.vector.ImageVector,label:String,onClick:()->Unit
) {
    Surface(shape=RoundedCornerShape(100),color=Color.White.copy(alpha=.11f),
        modifier=Modifier.size(47.dp)) {
        IconButton(onClick=onClick,modifier=Modifier.clip(RoundedCornerShape(50))) {
            Icon(icon,label,tint=Color.White,modifier=Modifier.size(25.dp))
        }
    }
}

@Composable
private fun PlayerAction(icon: androidx.compose.ui.graphics.vector.ImageVector,label:String,compact:Boolean=false,onClick:()->Unit) {
    Column(horizontalAlignment=Alignment.CenterHorizontally) {
        IconButton(onClick=onClick,modifier=Modifier.size(if(compact) 40.dp else 44.dp)) {
            Icon(icon,label,tint=Color.White,modifier=Modifier.size(if(compact) 16.dp else 18.dp))
        }
        if(!compact) Text(label,color=Color.White,fontSize=10.sp,maxLines=1,
            softWrap=false,overflow=TextOverflow.Ellipsis,modifier=Modifier.padding(top=5.dp))
    }
}

@Composable
private fun VideoThumb(video:LocalVideo,modifier:Modifier=Modifier) {
    Box(modifier.clip(RoundedCornerShape(11.dp)).background(MaterialTheme.colorScheme.surfaceVariant),contentAlignment=Alignment.Center) {
        // MediaStore thumbnail is loaded by the OS. A placeholder remains when thumbnails are unavailable.
        val context=LocalContext.current
        val thumbnailKey="video:${video.id}"
        var thumbnail by remember(video.id) { mutableStateOf(VideoThumbnailCache.get(thumbnailKey)) }
        LaunchedEffect(video.id) {
            if(thumbnail==null) thumbnail=withContext(Dispatchers.IO) {
                VideoThumbnailCache.get(thumbnailKey) ?: runCatching {
                    loadVideoThumbnail(context,video.uri,240,160)
                }.getOrNull()?.also { VideoThumbnailCache.put(thumbnailKey,it) }
            }
        }
        if(thumbnail!=null) Image(bitmap=thumbnail!!.asImageBitmap(),contentDescription=null,modifier=Modifier.fillMaxSize(),contentScale=ContentScale.Crop)
        else Icon(Icons.Default.Movie,null,tint=Accent,modifier=Modifier.size(29.dp))
        Box(Modifier.align(Alignment.BottomEnd).padding(4.dp).background(Color.Black.copy(alpha=.46f),RoundedCornerShape(5.dp)).padding(horizontal=4.dp,vertical=2.dp)) {Text(clock(video.duration),color=Color.White,fontSize=10.sp)}
    }
}

// VIDEONIC_VIDEOS_FOLDERS_UI_V2_REPAIR_20261019
// VIDEONIC_VIDEOS_HOME_V4_20261019
private fun dateHeading(timeMillis:Long):String {
    val zone=java.time.ZoneId.systemDefault()
    val date=java.time.Instant.ofEpochMilli(timeMillis.coerceAtLeast(0L))
        .atZone(zone).toLocalDate()
    val today=java.time.LocalDate.now(zone)
    return when {
        date == today -> "TODAY"
        date == today.minusDays(1) -> "YESTERDAY"
        date.year == today.year -> date.format(
            java.time.format.DateTimeFormatter.ofPattern("EEE, MMM d",Locale.US)
        ).uppercase(Locale.US)
        else -> date.format(
            java.time.format.DateTimeFormatter.ofPattern("MMM d, yyyy",Locale.US)
        ).uppercase(Locale.US)
    }
}

@Composable
private fun HomeCircleButton(icon:androidx.compose.ui.graphics.vector.ImageVector, description:String,
    onClick:()->Unit,size:androidx.compose.ui.unit.Dp=50.dp) {
    Surface(onClick=onClick,shape=RoundedCornerShape(100),color=MaterialTheme.colorScheme.surfaceVariant,modifier=Modifier.size(size)) {
        Box(contentAlignment=Alignment.Center){Icon(icon,description,tint=Ink,modifier=Modifier.size(22.dp))}
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun VideosLibraryHome(
    videos:List<LocalVideo>,
    grid:Boolean,
    sortLabel:String,
    query:String,
    showSearch:Boolean,
    adsCanBeRequested:Boolean,
    library:LocalLibrary,
    selected:Set<Long>,
    onSelect:(Long)->Unit,
    onOpen:(LocalVideo)->Unit,
    onMenu:(LocalVideo)->Unit,
    onToggleSearch:()->Unit,
    onResumeVideo:()->Unit,
    onToggleGrid:()->Unit,
    onOpenSort:()->Unit,
    onQueryChange:(String)->Unit
) {
    val sortDescription=when(sortLabel) {
        "Newest" -> "Newest first"
        "Oldest" -> "Oldest first"
        "Name A-Z" -> "Name A-Z"
        "Name Z-A" -> "Name Z-A"
        "Largest" -> "Largest first"
        "Smallest" -> "Smallest first"
        "Longest" -> "Longest first"
        "Shortest" -> "Shortest first"
        else -> sortLabel
    }
    val columns=when {LocalConfiguration.current.screenWidthDp<360 -> 1; LocalConfiguration.current.screenWidthDp>=720 -> 3;else -> 2}
    val listState=androidx.compose.foundation.lazy.rememberLazyListState()
    val gridState=androidx.compose.foundation.lazy.grid.rememberLazyGridState()
    var lastViewGrid by remember { mutableStateOf(grid) }
    LaunchedEffect(grid) {
        if(lastViewGrid!=grid) {
            val sourceIndex=if(lastViewGrid) gridState.firstVisibleItemIndex*columns
                else listState.firstVisibleItemIndex
            val sourceOffset=if(lastViewGrid) gridState.firstVisibleItemScrollOffset
                else listState.firstVisibleItemScrollOffset
            if(grid) gridState.scrollToItem(sourceIndex/columns,sourceOffset)
            else listState.scrollToItem(sourceIndex,sourceOffset)
            lastViewGrid=grid
        }
    }
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            // Extra top breathing room; Scaffold already provides system-bar insets.
            Row(
                Modifier.fillMaxWidth().padding(start=18.dp,end=18.dp,top=22.dp,bottom=14.dp),
                verticalAlignment=Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Videos",fontSize=32.sp,fontWeight=FontWeight.Bold,color=Ink,maxLines=1)
                    Spacer(Modifier.height(3.dp))
                    Text("${videos.size} videos · $sortDescription",color=Muted,fontSize=13.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
                }
                Spacer(Modifier.width(8.dp))
                Row(horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.CenterVertically) {
                    IconButton(onClick=onToggleSearch,modifier=Modifier.size(38.dp)) {
                        Icon(Icons.Default.Search,"Search videos",tint=Ink,modifier=Modifier.size(22.dp))
                    }
                    HomeCircleButton(Icons.Default.Sort,"Sort videos",onOpenSort,44.dp)
                    HomeCircleButton(if(grid)Icons.Default.ViewList else Icons.Default.GridView,"Change view",onToggleGrid,44.dp)
                }
            }
            if(showSearch) {
                OutlinedTextField(
                    value=query,onValueChange=onQueryChange,
                    placeholder={Text("Search videos",color=Muted)},
                    leadingIcon={Icon(Icons.Default.Search,null)},singleLine=true,
                    shape=RoundedCornerShape(24.dp),
                    modifier=Modifier.fillMaxWidth().padding(start=20.dp,end=20.dp,bottom=8.dp)
                )
            }
            if(videos.isEmpty()) {
                EmptyState("No videos found","Your local videos will appear here."){}
            } else if(grid) {
                // Videos-only media cards; distinct from Favorites and folder layouts.
                LazyVerticalGrid(
                    state=gridState,
                    columns=GridCells.Fixed(columns),
                    contentPadding=PaddingValues(start=16.dp,end=16.dp,top=6.dp,bottom=86.dp),
                    horizontalArrangement=Arrangement.spacedBy(10.dp),
                    verticalArrangement=Arrangement.spacedBy(11.dp)
                ) {
                    videos.forEachIndexed { index, video ->
                        if(adsCanBeRequested && videos.size>VIDEO_FEED_AD_AFTER &&
                            index==VIDEO_FEED_AD_AFTER) {
                            item(
                                key="videonic-native-video-ad",
                                span={androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan)}
                            ) {
                                NativeVideoAdCard()
                            }
                        }
                        item(key=video.id) {
                        Surface(shape=RoundedCornerShape(20.dp),
                            color=MaterialTheme.colorScheme.surface,
                            tonalElevation=if(MaterialTheme.colorScheme.background.luminance()<.22f) 2.dp else 0.dp,
                            shadowElevation=1.dp,
                            modifier=Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).combinedClickable(
                                onClick={if(selected.isNotEmpty())onSelect(video.id) else onOpen(video)},
                                onLongClick={onSelect(video.id)})) {
                            Column {
                                Box(Modifier.fillMaxWidth()) {
                                    VideoThumb(video,Modifier.fillMaxWidth().aspectRatio(1.43f)
                                        .clip(RoundedCornerShape(topStart=20.dp,topEnd=20.dp)))
                                    if(video.id in selected) {
                                        Icon(Icons.Default.CheckCircle,"Selected",tint=Color.White,
                                            modifier=Modifier.align(Alignment.TopStart).padding(9.dp)
                                                .background(Accent,RoundedCornerShape(50)).size(25.dp))
                                    }
                                    Surface(shape=RoundedCornerShape(9.dp),color=Color.Black.copy(alpha=.48f),
                                        modifier=Modifier.align(Alignment.BottomEnd).padding(8.dp)) {
                                        Text(clock(video.duration),color=Color.White,fontSize=11.sp,
                                            fontWeight=FontWeight.Bold,modifier=Modifier.padding(horizontal=7.dp,vertical=4.dp))
                                    }
                                    Surface(shape=RoundedCornerShape(100),color=Color.Black.copy(alpha=.38f),
                                        modifier=Modifier.align(Alignment.TopEnd).padding(6.dp).size(34.dp)) {
                                        IconButton(onClick={onMenu(video)},modifier=Modifier.size(34.dp)) {
                                            Icon(Icons.Default.MoreVert,"Video options",tint=Color.White,
                                                modifier=Modifier.size(21.dp))
                                        }
                                    }
                                }
                                Column(Modifier.fillMaxWidth().padding(start=10.dp,end=10.dp,top=7.dp,bottom=8.dp),
                                    verticalArrangement=Arrangement.spacedBy(5.dp)) {
                                    Text(video.title,color=Ink,fontSize=13.sp,fontWeight=FontWeight.SemiBold,
                                        maxLines=2,lineHeight=17.sp,overflow=TextOverflow.Ellipsis,
                                        modifier=Modifier.heightIn(min=34.dp))
                                    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                                        QualityInline(video.width,video.height,11.sp)
                                        Spacer(Modifier.width(6.dp))
                                        Text(fileSize(video.size),color=Muted,fontSize=11.sp,maxLines=1,
                                            overflow=TextOverflow.Ellipsis,modifier=Modifier.weight(1f))
                                    }
                                }
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    state=listState,
                    contentPadding=PaddingValues(start=18.dp,end=18.dp,top=2.dp,bottom=84.dp),
                    verticalArrangement=Arrangement.spacedBy(4.dp)
                ) {
                    videos.forEachIndexed { index, video ->
                        if(adsCanBeRequested && videos.size>VIDEO_FEED_AD_AFTER &&
                            index==VIDEO_FEED_AD_AFTER) {
                            item(key="videonic-native-video-ad") {
                                NativeVideoAdCard()
                            }
                        }
                        item(key=video.id) {
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).combinedClickable(
                                onClick={if(selected.isNotEmpty())onSelect(video.id) else onOpen(video)},
                                onLongClick={onSelect(video.id)}
                            ).padding(vertical=6.dp),
                            verticalAlignment=Alignment.CenterVertically
                        ) {
                            Box {
                                VideoThumb(video,Modifier.size(width=116.dp,height=70.dp))
                                if(video.id in selected) Icon(Icons.Default.CheckCircle,"Selected",tint=Accent,modifier=Modifier.align(Alignment.TopEnd).padding(4.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(video.title,maxLines=2,overflow=TextOverflow.Ellipsis,fontSize=14.sp,
                                    fontWeight=FontWeight.SemiBold,lineHeight=19.sp,color=Ink)
                                Spacer(Modifier.height(4.dp))
                                Row(verticalAlignment=Alignment.CenterVertically) {
                                    QualityInline(video.width,video.height,12.sp)
                                    Text(" · ${fileSize(video.size)}",color=Muted,fontSize=12.sp)
                                }
                            }
                            IconButton(onClick={onMenu(video)},modifier=Modifier.size(40.dp)) {
                                Icon(Icons.Default.MoreVert,"Options",tint=Muted,modifier=Modifier.size(22.dp))
                            }
                        }
                        HorizontalDivider(color=MaterialTheme.colorScheme.outline.copy(alpha=.13f))
                        }
                    }
                }
            }
        }
        Surface(
            shape=RoundedCornerShape(100),color=Accent,shadowElevation=10.dp,
            modifier=Modifier.align(Alignment.BottomEnd).padding(end=18.dp,bottom=18.dp)
                .size(56.dp).clip(RoundedCornerShape(100)).clickable(onClick=onResumeVideo)
        ) {
            Box(contentAlignment=Alignment.Center) { Icon(Icons.Default.PlayArrow,"Resume latest video",tint=Color.White,modifier=Modifier.size(31.dp)) }
        }
    }
}

private const val VIDEO_FEED_AD_AFTER=4

@Composable
private fun ColorFolderArt(accent:Color,pale:Color,modifier:Modifier=Modifier) {
    // A drawn folder illustration: intentionally does NOT load any video thumbnails.
    // Keep the same colorful folder artwork in light and dark themes.
    val folderBody=pale
    Box(modifier) {
        Box(
            Modifier.align(Alignment.TopStart).padding(start=2.dp,top=3.dp)
                .fillMaxWidth(.38f).fillMaxHeight(.34f)
                .clip(RoundedCornerShape(topStart=15.dp,topEnd=13.dp,bottomEnd=2.dp,bottomStart=2.dp))
                .background(accent.copy(alpha=.77f))
        )
        Box(
            Modifier.fillMaxWidth().fillMaxHeight(.83f).align(Alignment.BottomCenter)
                .clip(RoundedCornerShape(24.dp))
                .background(androidx.compose.ui.graphics.Brush.linearGradient(
                    listOf(folderBody,accent.copy(alpha=if(folderBody==pale) .63f else .35f))
                ))
        ) {
            Box(
                Modifier.fillMaxWidth().fillMaxHeight(.48f).align(Alignment.TopCenter)
                    .background(Color.White.copy(alpha=.13f))
            )
        }
    }
}

@Composable
private fun FolderLibraryHome(
    folders:List<Pair<String,List<LocalVideo>>>,
    grid:Boolean,
    query:String,
    showSearch:Boolean,
    descending:Boolean,
    adsCanBeRequested:Boolean,
    onToggleSearch:()->Unit,
    onToggleSort:()->Unit,
    onToggleGrid:()->Unit,
    onQueryChange:(String)->Unit,
    onOpenFolder:(String)->Unit
) {
    val palette=listOf(
        Color(0xFFDDE7FA) to Color(0xFF2D6AE3),
        Color(0xFFE9DDFB) to Color(0xFF8A52E8),
        Color(0xFFD7F0EB) to Color(0xFF2AA594),
        Color(0xFFF7E9C8) to Color(0xFFD88608),
        Color(0xFFF7DDE6) to Color(0xFFEA476C),
        Color(0xFFE2F2D5) to Color(0xFF66A83B),
        Color(0xFFE0E9FA) to Color(0xFF5B81E4),
        Color(0xFFE8DDF8) to Color(0xFF9967E8)
    )
    fun colorsFor(name:String):Pair<Color,Color> {
        val index=((name.hashCode().toLong() and 0x7fffffffL) % palette.size).toInt()
        return palette[index]
    }
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(start=18.dp,end=18.dp,top=22.dp,bottom=14.dp),
            verticalAlignment=Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text("Folders",fontSize=32.sp,fontWeight=FontWeight.Bold,color=Ink,maxLines=1)
                Spacer(Modifier.height(3.dp))
                Text(if(grid)"${folders.size} folders · ${if(descending) "Z-A" else "A-Z"}" else "${folders.size} folders",color=Muted,fontSize=13.sp)
            }
            Spacer(Modifier.width(8.dp))
            Row(horizontalArrangement=Arrangement.spacedBy(7.dp)) {
                HomeCircleButton(Icons.Default.Search,"Search folders",onToggleSearch,40.dp)
                HomeCircleButton(Icons.Default.Sort,"Sort folders",onToggleSort,40.dp)
                HomeCircleButton(if(grid)Icons.Default.ViewList else Icons.Default.GridView,
                    if(grid)"Folders list view" else "Folders grid view",onToggleGrid,40.dp)
            }
        }
        if(showSearch) {
            OutlinedTextField(
                value=query,onValueChange=onQueryChange,
                placeholder={Text("Search folders",color=Muted)},leadingIcon={Icon(Icons.Default.Search,null)},
                singleLine=true,shape=RoundedCornerShape(24.dp),
                modifier=Modifier.fillMaxWidth().padding(start=20.dp,end=20.dp,bottom=8.dp)
            )
        }
        if(grid) {
            LazyVerticalGrid(
                columns=GridCells.Adaptive(minSize=152.dp),
                contentPadding=PaddingValues(start=18.dp,end=18.dp,top=8.dp,bottom=76.dp),
                horizontalArrangement=Arrangement.spacedBy(10.dp),verticalArrangement=Arrangement.spacedBy(10.dp)
            ) {
                if(adsCanBeRequested && folders.isNotEmpty()) {
                    item(
                        key="videonic-native-folders-ad",
                        span={androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan)}
                    ) {
                        NativeVideoAdCard()
                    }
                }
                gridItems(folders) { entry ->
                    val (pale,accent)=colorsFor(entry.first)
                    Surface(
                        shape=RoundedCornerShape(22.dp),
                        color=pale,
                        modifier=Modifier.fillMaxWidth().aspectRatio(1.12f)
                            .clip(RoundedCornerShape(22.dp)).clickable{onOpenFolder(entry.first)}
                    ) {
                        Column(Modifier.fillMaxSize().padding(13.dp)) {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement=Arrangement.SpaceBetween,
                                verticalAlignment=Alignment.CenterVertically
                            ) {
                                Surface(shape=RoundedCornerShape(100),color=Color.White.copy(alpha=.94f),modifier=Modifier.size(44.dp)) {
                                    Box(contentAlignment=Alignment.Center) {
                                        Icon(Icons.Default.FolderOpen,null,tint=accent,modifier=Modifier.size(22.dp))
                                    }
                                }
                                Icon(Icons.Default.FolderOpen,null,tint=accent.copy(alpha=.25f),modifier=Modifier.size(43.dp))
                            }
                            Spacer(Modifier.weight(1f))
                            Text(entry.first,color=Color(0xFF101828),fontWeight=FontWeight.SemiBold,fontSize=14.sp,lineHeight=18.sp,maxLines=3,overflow=TextOverflow.Ellipsis)
                            Spacer(Modifier.height(7.dp))
                            Text("${entry.second.size} video${if(entry.second.size==1)"" else "s"}",color=accent,fontWeight=FontWeight.SemiBold,fontSize=13.sp)
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                contentPadding=PaddingValues(start=18.dp,end=18.dp,top=6.dp,bottom=76.dp),
                verticalArrangement=Arrangement.spacedBy(6.dp)
            ) {
                if(adsCanBeRequested && folders.isNotEmpty()) {
                    item(key="videonic-native-folders-ad") {
                        NativeVideoAdCard()
                    }
                }
                items(folders) { entry ->
                    val (pale,accent)=colorsFor(entry.first)
                    Column {
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).clickable{onOpenFolder(entry.first)}.padding(vertical=5.dp),
                            verticalAlignment=Alignment.CenterVertically
                        ) {
                            ColorFolderArt(accent,pale,Modifier.size(width=99.dp,height=70.dp))
                            Spacer(Modifier.width(18.dp))
                            Column(Modifier.weight(1f)) {
                                Text(entry.first,fontWeight=FontWeight.SemiBold,color=Ink,fontSize=15.sp,lineHeight=19.sp,maxLines=2,overflow=TextOverflow.Ellipsis)
                                Spacer(Modifier.height(5.dp))
                                Text("${entry.second.size} video${if(entry.second.size==1)"" else "s"}",color=Muted,fontSize=13.sp)
                            }
                            Icon(Icons.Default.ChevronRight,"Open folder",tint=Color(0xFFD0D6E0))
                        }
                        HorizontalDivider(color=MaterialTheme.colorScheme.outline.copy(alpha=.13f))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun VideoList(videos:List<LocalVideo>,grid:Boolean,library:LocalLibrary,onOpen:(LocalVideo)->Unit,onMenu:(LocalVideo)->Unit,favorites:Set<String>,empty:String, selected:Set<Long> = emptySet(),onSelect:(Long)->Unit = {}) {
    if(videos.isEmpty()) {EmptyState(empty,"Your local videos will appear here."){};return}
    if(grid) {
        LazyVerticalGrid(columns=GridCells.Adaptive(minSize=156.dp),contentPadding=PaddingValues(horizontal=20.dp,vertical=12.dp),horizontalArrangement=Arrangement.spacedBy(12.dp),verticalArrangement=Arrangement.spacedBy(14.dp)) {
            gridItems(videos,key={it.id}) {video->
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(17.dp)).background(if(video.id in selected) Accent.copy(alpha=.20f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha=.5f))
                    .combinedClickable(onClick={if(selected.isNotEmpty())onSelect(video.id) else onOpen(video)},onLongClick={onSelect(video.id)}).padding(8.dp)) {
                    Box {
                        VideoThumb(video,Modifier.fillMaxWidth().aspectRatio(1.5f))
                        if(video.id in selected) Icon(Icons.Default.CheckCircle,"Selected",tint=Accent,modifier=Modifier.align(Alignment.TopEnd).padding(5.dp))
                    }
                    Spacer(Modifier.height(7.dp))
                    Box(Modifier.fillMaxWidth().height(42.dp),contentAlignment=Alignment.TopStart) {
                        Text(video.title,maxLines=2,overflow=TextOverflow.Ellipsis,fontSize=13.sp,fontWeight=FontWeight.Medium,lineHeight=18.sp)
                    }
                    Row(verticalAlignment=Alignment.CenterVertically) {
                        Row(Modifier.weight(1f),verticalAlignment=Alignment.CenterVertically) {
                            QualityInline(video.width,video.height,11.sp)
                            Text(" · ${fileSize(video.size)}",maxLines=1,overflow=TextOverflow.Ellipsis,fontSize=11.sp,color=Muted)
                        }
                        IconButton(onClick={onMenu(video)},modifier=Modifier.size(30.dp)){Icon(Icons.Default.MoreVert,"Video options",modifier=Modifier.size(19.dp))}
                    }
                }
            }
        }
    } else LazyColumn(contentPadding=PaddingValues(horizontal=13.dp,vertical=7.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
        items(videos,key={it.id}){video->
            Surface(shape=RoundedCornerShape(19.dp),color=MaterialTheme.colorScheme.surface,modifier=Modifier.fillMaxWidth().clip(RoundedCornerShape(19.dp))
                .combinedClickable(onClick={if(selected.isNotEmpty())onSelect(video.id) else onOpen(video)},onLongClick={onSelect(video.id)})) {
                Row(Modifier.padding(8.dp),verticalAlignment=Alignment.CenterVertically) {
                    Box {
                        VideoThumb(video,Modifier.size(width=128.dp,height=88.dp))
                        if(video.id in selected) Icon(Icons.Default.CheckCircle,"Selected",tint=Accent,modifier=Modifier.align(Alignment.TopEnd))
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(video.title,maxLines=2,overflow=TextOverflow.Ellipsis,fontSize=14.sp,fontWeight=FontWeight.SemiBold)
                        Spacer(Modifier.height(5.dp))
                        Row(verticalAlignment=Alignment.CenterVertically) {
                            QualityInline(video.width,video.height,11.sp)
                            Text(" · ${fileSize(video.size)} · ${clock(video.duration)}",fontSize=11.sp,color=Muted,maxLines=1,overflow=TextOverflow.Ellipsis)
                        }
                        val progress=library.position(video.id)
                        if(progress>0 && video.duration>0){
                            Spacer(Modifier.height(6.dp))
                            val ratio=(progress.toFloat()/video.duration.coerceAtLeast(1)).coerceIn(0f,1f)
                            Box(Modifier.fillMaxWidth().height(3.dp).background(Accent.copy(alpha=.15f),RoundedCornerShape(2.dp))) {
                                Box(Modifier.fillMaxWidth(ratio).fillMaxHeight().background(Accent,RoundedCornerShape(2.dp)))
                            }
                        }
                    }
                    IconButton(onClick={onMenu(video)}){Icon(Icons.Default.MoreVert,"Video options")}
                }
            }
        }
    }
}

@Composable
private fun EmptyState(title:String,detail:String,actions:@Composable ()->Unit) {
    Box(Modifier.fillMaxSize().padding(24.dp),contentAlignment=Alignment.Center) {
        Column(horizontalAlignment=Alignment.CenterHorizontally) {
            Icon(Icons.Default.VideoLibrary,null,tint=Accent,modifier=Modifier.size(52.dp))
            Spacer(Modifier.height(14.dp));Text(title,fontWeight=FontWeight.SemiBold,fontSize=18.sp)
            Spacer(Modifier.height(5.dp));Text(detail,color=Muted,fontSize=13.sp)
            Spacer(Modifier.height(12.dp));actions()
        }
    }
}

@Composable
private fun SettingsHeading(title:String,subtitle:String) {
    Column(Modifier.fillMaxWidth().padding(top=10.dp,bottom=6.dp)) {
        Text(title.uppercase(Locale.US),fontWeight=FontWeight.Bold,fontSize=13.sp,color=Muted)
    }
}
@Composable
private fun SettingsToggle(icon:androidx.compose.ui.graphics.vector.ImageVector,title:String,
    subtitle:String,checked:Boolean,onChange:(Boolean)->Unit) {
    Surface(shape=RoundedCornerShape(20.dp),color=MaterialTheme.colorScheme.surface) {
        Row(Modifier.fillMaxWidth().clickable{onChange(!checked)}.padding(horizontal=15.dp,vertical=12.dp),
            verticalAlignment=Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.primary.copy(alpha=.17f)),contentAlignment=Alignment.Center) {
                Icon(icon,null,tint=Accent)
            }
            Spacer(Modifier.width(13.dp))
            Column(Modifier.weight(1f)) {
                Text(title,fontWeight=FontWeight.SemiBold,fontSize=15.sp)
                if(subtitle.isNotBlank())Text(subtitle,color=Muted,fontSize=11.sp,maxLines=2)
            }
            Switch(checked,onCheckedChange=onChange)
        }
    }
}

@Composable
private fun MeScreen(videos:List<LocalVideo>,favorites:Set<String>,playlists:List<String>,library:LocalLibrary,open:(String)->Unit) {
    val storage=remember { deviceStorageInfo() }
    val themePrimary=MaterialTheme.colorScheme.primary
    val themeSecondary=MaterialTheme.colorScheme.secondary
    LazyColumn(contentPadding=PaddingValues(horizontal=20.dp,vertical=12.dp),
        verticalArrangement=Arrangement.spacedBy(15.dp)) {
        item {
            Surface(shape=RoundedCornerShape(28.dp),color=Color.Transparent) {
                Column(Modifier.fillMaxWidth().background(
                    Brush.linearGradient(listOf(themePrimary,themeSecondary)),
                    RoundedCornerShape(28.dp)).padding(20.dp)) {
                    Row(verticalAlignment=Alignment.CenterVertically) {
                        Box(Modifier.size(58.dp).clip(RoundedCornerShape(14.dp))
                            .background(Brush.linearGradient(listOf(themePrimary,themeSecondary))),
                            contentAlignment=Alignment.Center) {
                            Icon(Icons.Default.PlayArrow,"Videonic Player",tint=Color.White,
                                modifier=Modifier.size(42.dp))
                        }
                        Spacer(Modifier.width(14.dp))
                        Column {
                            Text("Videonic Player",color=Color.White,fontSize=24.sp,fontWeight=FontWeight.Bold)
                            Text("Version ${BuildConfig.VERSION_NAME}",color=Color.White.copy(alpha=.8f),fontSize=13.sp)
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
                        .background(Color.White.copy(alpha=.16f)).padding(vertical=16.dp),
                        horizontalArrangement=Arrangement.SpaceEvenly) {
                        WhiteMetric("Videos","${videos.size}")
                        WhiteMetric("Used of ${fileSize(storage.second)}","${fileSize(storage.first)}")
                        WhiteMetric("Favorites","${favorites.size}")
                    }
                }
            }
        }
        item { Text("Collections",fontWeight=FontWeight.ExtraBold,fontSize=22.sp,
            color=MaterialTheme.colorScheme.onBackground) }
        item {
            Column(verticalArrangement=Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                    CollectionTile("Favorites","${favorites.size} videos",Icons.Default.Favorite,
                        Color(0xFFFCE2E9),Color(0xFFE73559),Modifier.weight(1f)){open("Favorites")}
                    CollectionTile("Playlists","${playlists.size} lists",Icons.Default.PlaylistPlay,
                        MaterialTheme.colorScheme.primaryContainer,Accent,Modifier.weight(1f)){open("Playlists")}
                }
                if(Build.VERSION.SDK_INT>=30) Row(horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                    CollectionTile("Recycle Bin","Trashed videos",Icons.Default.DeleteOutline,
                        Color(0xFFFFEAC5),Color(0xFFD97706),Modifier.fillMaxWidth()){open("Recycle Bin")}
                }
            }
        }
        item { Text("Preferences",fontWeight=FontWeight.ExtraBold,fontSize=22.sp,
            modifier=Modifier.padding(top=4.dp)) }
        item {
            Surface(shape=RoundedCornerShape(24.dp),color=MaterialTheme.colorScheme.surface,
                shadowElevation=3.dp) {
                Column {
                    ReferenceMeRow(Icons.Default.Settings,"Settings","Appearance and preferences",
                        Accent,MaterialTheme.colorScheme.primaryContainer){open("Settings")}
                    HorizontalDivider(color=MaterialTheme.colorScheme.outline.copy(alpha=.22f))
                    ReferenceMeRow(Icons.Default.Info,"About","App information and legal",
                        Color(0xFF0D9488),Color(0xFFD6F5EE)){open("About")}
                }
            }
        }
        item { ReferenceMeRow(Icons.Default.Email,"Support & Feedback","Get help or share an idea",
            Accent,MaterialTheme.colorScheme.primaryContainer){open("Support & Feedback")} }
    }
}
@Composable
private fun WhiteMetric(label:String,value:String) {
    Column(horizontalAlignment=Alignment.CenterHorizontally) {
        Text(value,color=Color.White,fontWeight=FontWeight.ExtraBold,fontSize=19.sp,maxLines=1)
        Text(label,color=Color.White.copy(alpha=.8f),fontSize=12.sp)
    }
}
@Composable
private fun CollectionTile(title:String,subtitle:String,icon:androidx.compose.ui.graphics.vector.ImageVector,
    bg:Color,tint:Color,modifier:Modifier=Modifier,onClick:()->Unit) {
    Surface(modifier.height(133.dp).clickable(onClick=onClick),shape=RoundedCornerShape(25.dp),
        color=MaterialTheme.colorScheme.surface,shadowElevation=3.dp) {
        Column(Modifier.padding(15.dp),verticalArrangement=Arrangement.SpaceBetween) {
            Box(Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(
                if(MaterialTheme.colorScheme.background.luminance()<.22f) tint.copy(alpha=.23f) else bg),
                contentAlignment=Alignment.Center){Icon(icon,null,tint=tint)}
            Column {
                Text(title,fontWeight=FontWeight.Bold,fontSize=15.sp,maxLines=1,
                    overflow=TextOverflow.Ellipsis)
                Text(subtitle,color=Muted,fontSize=12.sp,maxLines=1)
            }
        }
    }
}
@Composable
private fun ReferenceMeRow(icon:androidx.compose.ui.graphics.vector.ImageVector,title:String,
    subtitle:String,tint:Color,bg:Color,onClick:()->Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick=onClick).padding(16.dp),
        verticalAlignment=Alignment.CenterVertically) {
        Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(
            if(MaterialTheme.colorScheme.background.luminance()<.22f) tint.copy(alpha=.23f) else bg),
            contentAlignment=Alignment.Center){Icon(icon,null,tint=tint)}
        Spacer(Modifier.width(13.dp))
        Column(Modifier.weight(1f)) {
            Text(title,fontSize=16.sp,fontWeight=FontWeight.SemiBold)
            Text(subtitle,fontSize=12.sp,color=Muted)
        }
        Icon(Icons.Default.ChevronRight,null,tint=Color(0xFFCBD5E1))
    }
}
@Composable
private fun MeEntry(icon:androidx.compose.ui.graphics.vector.ImageVector,title:String,subtitle:String,onClick:()->Unit) {
    ReferenceMeRow(icon,title,subtitle,Accent,MaterialTheme.colorScheme.primaryContainer,onClick)
}


private fun videoDurationFallback(player:MediaController, known:Long):Long = player.duration.takeIf { it>0L } ?: known
private fun clock(ms:Long):String {val s=ms.coerceAtLeast(0)/1000;return if(s>=3600)String.format(Locale.US,"%d:%02d:%02d",s/3600,(s/60)%60,s%60) else String.format(Locale.US,"%02d:%02d",s/60,s%60)}
private fun fileSize(bytes:Long):String=if(bytes>=1024L*1024*1024)String.format(Locale.US,"%.1f GB",bytes.toDouble()/(1024*1024*1024)) else String.format(Locale.US,"%.1f MB",bytes.toDouble()/(1024*1024))
private fun speedLabel(value:Float)=if(value==value.toInt().toFloat())"${value.toInt()}.0" else value.toString()
private fun videoComparator(sort: String): Comparator<LocalVideo> = when (sort){"Oldest"->compareBy{it.modified};"Name A-Z"->compareBy{it.title.lowercase()};"Name Z-A"->compareByDescending{it.title.lowercase()};"Largest"->compareByDescending{it.size};"Smallest"->compareBy{it.size};"Longest"->compareByDescending{it.duration};"Shortest"->compareBy{it.duration};else->compareByDescending{it.modified}}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlayerAspectSheet(selected:Int,onChoose:(Int)->Unit,onDismiss:()->Unit) {
    ModalBottomSheet(
        onDismissRequest=onDismiss,
        shape=RoundedCornerShape(topStart=28.dp,topEnd=28.dp),
        containerColor=Color(0xFF191622),contentColor=Color.White,
        dragHandle={BottomSheetDefaults.DragHandle(color=Color(0xFF566073))}
    ) {
        Column(Modifier.fillMaxWidth().padding(bottom=25.dp)) {
            Text("Aspect ratio",fontWeight=FontWeight.Bold,fontSize=22.sp,color=Color.White,
                modifier=Modifier.padding(start=24.dp,end=24.dp,top=10.dp,bottom=14.dp))
            listOf("Original","Fit","Crop","Stretch").forEachIndexed { index,label ->
                PlayerTrackEntry(label,null,selected==index,true) {onChoose(index)}
            }
        }
    }
}

// VIDEONIC_PLAYER_SHEETS_V15: Dark player-native sheets shared by audio, subtitle, speed.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlayerSpeedSheet(selected:Float,onChoose:(Float)->Unit,onDismiss:()->Unit) {
    ModalBottomSheet(
        onDismissRequest=onDismiss,
        shape=RoundedCornerShape(topStart=28.dp,topEnd=28.dp),
        containerColor=Color(0xFF191622),contentColor=Color.White,
        dragHandle={BottomSheetDefaults.DragHandle(color=Color(0xFF566073))}
    ) {
        Column(Modifier.fillMaxWidth().padding(bottom=14.dp)) {
            Text("Playback speed",fontWeight=FontWeight.Bold,fontSize=22.sp,color=Color.White,
                modifier=Modifier.padding(start=24.dp,end=24.dp,top=12.dp,bottom=12.dp))
            Column(Modifier.fillMaxWidth().heightIn(max=430.dp).verticalScroll(rememberScrollState())) {
            Speeds.forEach { option ->
                val chosen=abs(option-selected)<.001f
                Row(
                    Modifier.fillMaxWidth()
                        .background(if(chosen)Color(0xFF1D3568) else Color.Transparent)
                        .clickable {onChoose(option)}.padding(horizontal=24.dp,vertical=15.dp),
                    verticalAlignment=Alignment.CenterVertically
                ) {
                    Text("${speedLabel(option)}x",color=if(chosen) Color.White else Color(0xFFD2DBEC),
                        fontWeight=if(chosen)FontWeight.Bold else FontWeight.Normal,fontSize=16.sp,
                        modifier=Modifier.weight(1f))
                    if(chosen) Icon(Icons.Default.Check,"Selected speed",tint=Color.White,modifier=Modifier.size(21.dp))
                }
            }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlayerTracksSheet(
    controller:MediaController,type:String,onSelectSubtitleFile:()->Unit,onDismiss:()->Unit
) {
    val subtitles=type=="Subtitles"
    val kind=if(subtitles) C.TRACK_TYPE_TEXT else C.TRACK_TYPE_AUDIO
    val groups=controller.currentTracks.groups.filter { it.type==kind }
    val disabled=controller.trackSelectionParameters.disabledTrackTypes.contains(kind)
    ModalBottomSheet(
        onDismissRequest=onDismiss,
        shape=RoundedCornerShape(topStart=28.dp,topEnd=28.dp),
        containerColor=Color(0xFF191622),contentColor=Color.White,
        dragHandle={BottomSheetDefaults.DragHandle(color=Color(0xFF566073))}
    ) {
        Column(Modifier.fillMaxWidth().padding(bottom=25.dp)) {
            Text(if(subtitles)"Subtitles" else "Audio tracks",fontWeight=FontWeight.Bold,fontSize=22.sp,
                color=Color.White,modifier=Modifier.padding(start=24.dp,end=24.dp,top=12.dp,bottom=12.dp))
            Column(Modifier.fillMaxWidth().heightIn(max=470.dp).verticalScroll(rememberScrollState())) {
                PlayerTrackEntry(
                    title=if(subtitles)"Off" else "Disable audio",
                    subtitle=null,
                    selected=disabled,
                    enabled=true,
                    onClick={
                        controller.trackSelectionParameters=controller.trackSelectionParameters.buildUpon()
                            .setTrackTypeDisabled(kind,true).clearOverridesOfType(kind).build()
                        onDismiss()
                    }
                )
                var trackCount=0
                groups.forEachIndexed { groupIndex,group ->
                    for(i in 0 until group.length) {
                        trackCount++
                        val fmt=group.getTrackFormat(i)
                        val language=fmt.language?.takeIf { it.isNotBlank() && it!="und" }
                        // Display the track language alone: no codec, channel-count,
                        // subtitle MIME type or other technical metadata in this sheet.
                        val localizedLanguage=language?.let {
                            Locale.forLanguageTag(it).getDisplayLanguage(Locale.ENGLISH)
                                .takeIf { name -> name.isNotBlank() && name != it }
                        }
                        val name=localizedLanguage ?: fmt.label?.takeIf { it.isNotBlank() }
                            ?.substringBefore('·')?.substringBefore('(')?.trim()
                            ?.takeIf { it.isNotBlank() } ?: "Unknown language"
                        PlayerTrackEntry(
                            title=name,
                            subtitle=null,
                            selected=!disabled && group.isTrackSelected(i),
                            enabled=group.isTrackSupported(i),
                            onClick={
                                controller.trackSelectionParameters=controller.trackSelectionParameters.buildUpon()
                                    .setTrackTypeDisabled(kind,false)
                                    .clearOverridesOfType(kind)
                                    .addOverride(TrackSelectionOverride(group.mediaTrackGroup,listOf(i)))
                                    .build()
                                onDismiss()
                            }
                        )
                    }
                }
                if(trackCount==0) {
                    Text(if(subtitles)"No embedded subtitles" else "No selectable audio tracks",
                        fontSize=13.sp,color=Color(0xFF9AAAC3),modifier=Modifier.padding(horizontal=24.dp,vertical=14.dp))
                }
                if(subtitles) {
                    PlayerTrackEntry("Add subtitle file…",null,false,true) {
                        onDismiss();onSelectSubtitleFile()
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayerTrackEntry(
    title:String,subtitle:String?,selected:Boolean,enabled:Boolean,onClick:()->Unit
) {
    Row(
        modifier=Modifier.fillMaxWidth()
            .background(if(selected)Color(0xFF1C3565) else Color.Transparent)
            .clickable(enabled=enabled,onClick=onClick)
            .padding(horizontal=24.dp,vertical=16.dp),
        verticalAlignment=Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title,color=if(enabled)Color.White else Color(0xFF798296),fontSize=16.sp,
                fontWeight=if(selected)FontWeight.Bold else FontWeight.Medium)
            if(!subtitle.isNullOrBlank()) Text(subtitle,fontSize=12.sp,color=Color(0xFF9AAAC3),
                modifier=Modifier.padding(top=3.dp))
        }
        if(selected) Icon(Icons.Default.Check,"Selected",tint=Color.White)
    }
}

// VIDEONIC_DECODER_PLAYER_V14: These are preference choices supported by the installed
// Media3 codec selector; HW+ and per-codec overrides from other players are not exposed.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DecoderChoiceSheet(
    mode:String, fallback:Boolean, busy:Boolean,
    onChoose:(String)->Unit,onDismiss:()->Unit,isPlayer:Boolean
) {
    val surfaceColor=if(isPlayer) Color(0xFF1A1725) else MaterialTheme.colorScheme.surface
    val contentColor=if(isPlayer) Color.White else MaterialTheme.colorScheme.onSurface
    ModalBottomSheet(
        onDismissRequest=onDismiss,
        shape=RoundedCornerShape(topStart=28.dp,topEnd=28.dp),
        containerColor=surfaceColor,
        contentColor=contentColor,
        dragHandle={BottomSheetDefaults.DragHandle(color=if(isPlayer) Color(0xFF636C80) else MaterialTheme.colorScheme.onSurfaceVariant)}
    ) {
        Column(Modifier.fillMaxWidth().padding(start=20.dp,end=20.dp,bottom=26.dp)) {
            Text("Decoder",fontWeight=FontWeight.ExtraBold,fontSize=21.sp,color=contentColor)
            Text("Choose how this device prioritizes available video decoders.",
                fontSize=12.sp,color=if(isPlayer)Color(0xFF9DABC3) else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier=Modifier.padding(top=4.dp,bottom=14.dp))
            listOf(
                Triple("auto","Automatic","Device default · recommended"),
                Triple("hardware","Hardware preferred","Prioritize hardware; fallback if enabled"),
                Triple("software","Software preferred","Prioritize software; may use more battery")
            ).forEach { (choice,name,description) ->
                val selected=choice==mode
                Surface(
                    modifier=Modifier.fillMaxWidth().padding(vertical=4.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(enabled=!busy) { onChoose(choice) },
                    shape=RoundedCornerShape(16.dp),
                    color=if(selected) MaterialTheme.colorScheme.primary.copy(alpha=if(isPlayer).26f else .10f)
                        else if(isPlayer) Color(0xFF282535) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha=.55f)
                ) {
                    Row(Modifier.fillMaxWidth().padding(horizontal=15.dp,vertical=16.dp),
                        verticalAlignment=Alignment.CenterVertically) {
                        Icon(Icons.Default.Memory,null,tint=if(selected)MaterialTheme.colorScheme.primary else contentColor.copy(alpha=.65f))
                        Spacer(Modifier.width(13.dp))
                        Column(Modifier.weight(1f)) {
                            Text(name,color=contentColor,fontWeight=if(selected)FontWeight.Bold else FontWeight.Medium,fontSize=15.sp)
                            Text(description,color=if(isPlayer)Color(0xFF9DABC3) else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize=11.sp,lineHeight=15.sp)
                        }
                        if(selected) Icon(Icons.Default.Check,"Selected",tint=if(isPlayer)Color(0xFF85B0FF) else Accent)
                    }
                }
            }
            if(busy) LinearProgressIndicator(Modifier.fillMaxWidth().padding(top=12.dp))
            Text(if(fallback) "If the preferred decoder fails, compatible alternatives are allowed."
                else "Decoder fallback is off. Unsupported videos may fail to play.",
                fontSize=11.sp,color=if(isPlayer)Color(0xFF9DABC3) else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier=Modifier.padding(top=12.dp))
        }
    }
}

@Composable
private fun ReferenceDecoderSettingsScreen(
    mode:String,fallback:Boolean,busy:Boolean,
    onMode:(String)->Unit,onFallback:(Boolean)->Unit
) {
    LazyColumn(
        contentPadding=PaddingValues(horizontal=20.dp,vertical=16.dp),
        verticalArrangement=Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("VIDEO DECODING",fontSize=13.sp,fontWeight=FontWeight.Bold,
                color=Muted,letterSpacing=1.sp,modifier=Modifier.padding(start=5.dp))
        }
        item {
            ReferenceSectionCard {
                listOf(
                    Triple("auto","Automatic","Use Android's normal decoder selection (recommended)"),
                    Triple("hardware","Hardware preferred","Put available hardware decoders first"),
                    Triple("software","Software preferred","Put software decoders first; potentially higher battery use")
                ).forEachIndexed { index,(choice,title,description) ->
                    if(index>0) HorizontalDivider(color=MaterialTheme.colorScheme.outline.copy(alpha=.12f))
                    Row(Modifier.fillMaxWidth().clickable(enabled=!busy){onMode(choice)}
                        .padding(horizontal=18.dp,vertical=13.dp),verticalAlignment=Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(title,fontWeight=FontWeight.SemiBold,fontSize=15.sp)
                            Text(description,fontSize=11.sp,color=Muted,lineHeight=15.sp)
                        }
                        RadioButton(selected=mode==choice,onClick=null,enabled=!busy)
                    }
                }
            }
        }
        item {
            Text("RELIABILITY",fontSize=13.sp,fontWeight=FontWeight.Bold,
                color=Muted,letterSpacing=1.sp,modifier=Modifier.padding(top=8.dp,start=5.dp))
        }
        item {
            ReferenceSectionCard {
                Row(Modifier.fillMaxWidth().clickable(enabled=!busy){onFallback(!fallback)}
                    .padding(17.dp),verticalAlignment=Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Try another decoder if needed",fontWeight=FontWeight.SemiBold,fontSize=15.sp)
                        Text("Attempt a lower-priority compatible decoder if the first fails.",
                            color=Muted,fontSize=11.sp,lineHeight=16.sp)
                    }
                    Switch(checked=fallback,onCheckedChange=if(busy)null else onFallback)
                }
            }
        }
        if(busy) item { LinearProgressIndicator(Modifier.fillMaxWidth().padding(horizontal=16.dp)) }
        item {
            Text("Decoder changes rebuild the playback renderer while retaining the current video and playback position. " +
                "The actual decoder depends on your phone and video format. " +
                "MX Player's HW+ codec overrides and CPU-core limits are not Media3 settings.",
                fontSize=12.sp,lineHeight=18.sp,color=Muted,
                modifier=Modifier.padding(horizontal=8.dp,vertical=12.dp))
        }
    }
}

@Composable
private fun PlayerDecoderInfoRow(label:String,value:String) {
    Row(Modifier.fillMaxWidth().padding(horizontal=22.dp,vertical=12.dp),
        horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
        Text(label,color=Color(0xFF9AABC6),fontSize=14.sp,modifier=Modifier.weight(.36f))
        Text(value,color=Color.White,fontWeight=FontWeight.SemiBold,fontSize=14.sp,
            modifier=Modifier.weight(.64f),textAlign=androidx.compose.ui.text.style.TextAlign.End)
    }
    HorizontalDivider(color=Color.White.copy(alpha=.09f))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlayerDecoderDetailsSheet(
    controller:MediaController?, actualCodec:String?, preference:String,onDismiss:()->Unit
) {
    val fmt=controller?.currentTracks?.groups?.firstOrNull { it.type==C.TRACK_TYPE_VIDEO }
        ?.let { group -> (0 until group.length).firstOrNull { group.isTrackSelected(it) }
            ?.let { group.getTrackFormat(it) } }
    val audioFmt=controller?.currentTracks?.groups?.firstOrNull { it.type==C.TRACK_TYPE_AUDIO }
        ?.let { group -> (0 until group.length).firstOrNull { group.isTrackSelected(it) }
            ?.let { group.getTrackFormat(it) } }
    val dimensions=fmt?.let { if(it.width>0 && it.height>0) "${it.width} × ${it.height}" else null }
        ?: controller?.videoSize?.let { if(it.width>0 && it.height>0) "${it.width} × ${it.height}" else "Unknown" } ?: "Unknown"
    ModalBottomSheet(
        onDismissRequest=onDismiss,
        shape=RoundedCornerShape(topStart=28.dp,topEnd=28.dp),
        containerColor=Color(0xFF1A1725),contentColor=Color.White,
        dragHandle={BottomSheetDefaults.DragHandle(color=Color(0xFF636C80))}
    ) {
        Column(Modifier.fillMaxWidth().padding(bottom=24.dp)) {
            Text("Decoder details",fontSize=21.sp,fontWeight=FontWeight.Bold,
                color=Color.White,modifier=Modifier.padding(horizontal=22.dp,vertical=12.dp))
            PlayerDecoderInfoRow("Preference",decoderModeLabel(preference))
            PlayerDecoderInfoRow("Active decoder",actualCodec?.takeIf{it.isNotBlank()} ?: "Not yet reported")
            PlayerDecoderInfoRow("Video",listOfNotNull(fmt?.sampleMimeType?.substringAfter('/'),dimensions).joinToString(" · "))
            PlayerDecoderInfoRow("Audio",listOfNotNull(audioFmt?.sampleMimeType?.substringAfter('/'),
                audioFmt?.channelCount?.takeIf{it>0}?.let { "$it channels" }).joinToString(" · ").ifBlank { "Unknown" })
            Text("Codec availability depends on the file and Android device.",
                color=Color(0xFF9AABC6),fontSize=11.sp,
                modifier=Modifier.padding(horizontal=22.dp,vertical=14.dp))
        }
    }
}

@Composable
private fun PlayerLevelDialog(title:String,value:Float,onChange:(Float)->Unit,onDismiss:()->Unit){
    AlertDialog(
        onDismissRequest=onDismiss,
        shape=RoundedCornerShape(24.dp),
        title={Text(title,fontWeight=FontWeight.Bold)},
        text={Column {
            Text("${(value*100).toInt()}%",fontSize=22.sp,color=Accent,fontWeight=FontWeight.Bold)
            Slider(value=value.coerceIn(0f,1f),onValueChange=onChange)
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
                TextButton(onClick={onChange((value-.1f).coerceAtLeast(0f))}) {Icon(Icons.Default.Remove,null);Text("Lower")}
                TextButton(onClick={onChange((value+.1f).coerceAtMost(1f))}) {Icon(Icons.Default.Add,null);Text("Higher")}
            }
        }},
        confirmButton={TextButton(onClick=onDismiss){Text("Done")}}
    )
}

private fun deviceStorageInfo():Pair<Long,Long> = runCatching {
    val fs=StatFs(Environment.getDataDirectory().absolutePath)
    val total=fs.totalBytes
    val used=(total-fs.availableBytes).coerceAtLeast(0L)
    used to total
}.getOrDefault(0L to 0L)

@Composable
private fun AppearanceModePicker(mode:String,onChange:(String)->Unit) {
    Surface(shape=RoundedCornerShape(18.dp),color=MaterialTheme.colorScheme.surfaceVariant.copy(alpha=.4f)) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Text("App appearance",fontWeight=FontWeight.Bold,fontSize=17.sp)
            Text("Choose a theme for the library and settings",fontSize=12.sp,color=Muted)
            Spacer(Modifier.height(9.dp))
            listOf("system" to "Follow device settings","light" to "Light","dark" to "Dark").forEach { (value,label) ->
                Row(Modifier.fillMaxWidth().clickable{onChange(value)}.padding(vertical=7.dp),verticalAlignment=Alignment.CenterVertically) {
                    RadioButton(selected=mode==value,onClick={onChange(value)})
                    Spacer(Modifier.width(8.dp))
                    Text(label,modifier=Modifier.weight(1f))
                }
            }
        }
    }
}

private data class TrashedClip(val uri:Uri,val name:String,val size:Long,
    val duration:Long,val expiresSeconds:Long?,val legacyEntry:LegacyRecycleBin.Entry?=null)

@Composable
private fun TrashedClipArtwork(clip:TrashedClip,modifier:Modifier=Modifier) {
    val context=LocalContext.current
    var thumbnail by remember(clip.uri) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(clip.uri) {
        thumbnail=withContext(Dispatchers.IO) {
            runCatching { loadVideoThumbnail(context,clip.uri,220,140) }.getOrNull()
        }
    }
    Box(modifier.clip(RoundedCornerShape(17.dp))
        .background(Brush.linearGradient(listOf(Color(0xFF343747),Color(0xFFBC9882)))),
        contentAlignment=Alignment.Center) {
        if(thumbnail!=null) Image(thumbnail!!.asImageBitmap(),null,Modifier.fillMaxSize(),contentScale=ContentScale.Crop)
        else Icon(Icons.Default.Movie,null,tint=Color.White.copy(alpha=.55f),modifier=Modifier.size(30.dp))
        Surface(shape=RoundedCornerShape(12.dp),color=Color(0xB0111727),
            modifier=Modifier.align(Alignment.BottomStart).padding(6.dp)) {
            Text(clock(clip.duration),color=Color.White,fontSize=11.sp,fontWeight=FontWeight.Bold,
                modifier=Modifier.padding(horizontal=8.dp,vertical=3.dp))
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RecycleBinScreen(onChanged:()->Unit={}) {
    val context=LocalContext.current
    val scope=rememberCoroutineScope()
    var clips by remember { mutableStateOf<List<TrashedClip>>(emptyList()) }
    var busy by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var restoreTargets by remember { mutableStateOf<List<TrashedClip>>(emptyList()) }
    var pendingLegacyRestore by remember { mutableStateOf<List<TrashedClip>>(emptyList()) }
    var deleteTargets by remember { mutableStateOf<List<TrashedClip>>(emptyList()) }
    var pendingLegacyDelete by remember { mutableStateOf<List<TrashedClip>>(emptyList()) }
    var confirmEmpty by remember { mutableStateOf(false) }
    var selectionMode by remember { mutableStateOf(false) }
    var selectedUris by remember { mutableStateOf<Set<String>>(emptySet()) }
    var reload by remember { mutableIntStateOf(0) }
    val selectedClips=clips.filter { it.uri.toString() in selectedUris }

    fun restoreLegacyTargets(targets:List<TrashedClip>) {
        scope.launch {
            val result=withContext(Dispatchers.IO) { runCatching {
                targets.forEach { clip ->
                    LegacyRecycleBin(context).restore(clip.legacyEntry
                        ?: error("Recycle Bin entry is no longer available"))
                }
            } }
            result.onSuccess {
                error=null
                onChanged()
                selectedUris=emptySet()
                selectionMode=false
            }.onFailure { error=it.localizedMessage ?: "Restore failed" }
            pendingLegacyRestore=emptyList()
            reload++
        }
    }
    val legacyRestorePermissionLauncher=rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()) { granted ->
        val targets=pendingLegacyRestore
        pendingLegacyRestore=emptyList()
        if(granted) restoreLegacyTargets(targets)
        else {
            error="Storage permission is required to restore videos on this Android version"
            reload++
        }
    }

    val restoreLauncher=rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        if(result.resultCode!=Activity.RESULT_OK) error="Android did not approve the restore request"
        else {
            onChanged()
            selectedUris=emptySet()
            selectionMode=false
        }
        restoreTargets=emptyList()
        reload++
    }
    val deleteLauncher=rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        if(result.resultCode!=Activity.RESULT_OK) {
            pendingLegacyDelete=emptyList()
            error="Permanent deletion was cancelled or denied"
            reload++
        } else {
            val localTargets=pendingLegacyDelete
            pendingLegacyDelete=emptyList()
            if(localTargets.isNotEmpty()) {
                scope.launch {
                    val localResult=withContext(Dispatchers.IO) { runCatching {
                        localTargets.forEach { clip ->
                            LegacyRecycleBin(context).remove(clip.legacyEntry
                                ?: error("Recycle Bin entry is no longer available"))
                        }
                    } }
                    localResult.onSuccess { error=null }
                        .onFailure { error=it.localizedMessage }
                    onChanged()
                    selectedUris=emptySet()
                    selectionMode=false
                    reload++
                }
            } else {
                onChanged()
                selectedUris=emptySet()
                selectionMode=false
                reload++
            }
        }
        deleteTargets=emptyList()
        confirmEmpty=false
    }
    LaunchedEffect(reload) {
        busy=true
        error=null
        if(Build.VERSION.SDK_INT>=30) {
            val result=withContext(Dispatchers.IO) { runCatching {
                val args=Bundle().apply { putInt(MediaStore.QUERY_ARG_MATCH_TRASHED,MediaStore.MATCH_ONLY) }
                val found=mutableListOf<TrashedClip>()
                val projection=arrayOf(MediaStore.Video.Media._ID,MediaStore.Video.Media.DISPLAY_NAME,
                    MediaStore.Video.Media.SIZE,MediaStore.Video.Media.DURATION,MediaStore.MediaColumns.DATE_EXPIRES)
                context.contentResolver.query(MediaStore.Video.Media.EXTERNAL_CONTENT_URI,projection,args,null)?.use { c ->
                    val id=c.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                    val name=c.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
                    val size=c.getColumnIndex(MediaStore.Video.Media.SIZE)
                    val duration=c.getColumnIndex(MediaStore.Video.Media.DURATION)
                    val expires=c.getColumnIndex(MediaStore.MediaColumns.DATE_EXPIRES)
                    while(c.moveToNext()) {
                        found.add(TrashedClip(
                            android.content.ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI,c.getLong(id)),
                            c.getString(name)?:"Video",if(size>=0&&!c.isNull(size))c.getLong(size) else 0L,
                            if(duration>=0&&!c.isNull(duration))c.getLong(duration) else 0L,
                            if(expires>=0&&!c.isNull(expires))c.getLong(expires) else null
                        ))
                    }
                }
                val appManaged=LegacyRecycleBin(context).entries().map { entry ->
                    TrashedClip(Uri.fromFile(entry.file),entry.name,entry.size,
                        entry.duration,null,entry)
                }
                found+appManaged
            } }
            clips=result.getOrDefault(emptyList())
            error=result.exceptionOrNull()?.localizedMessage
            selectedUris=selectedUris.intersect(clips.map{it.uri.toString()}.toSet())
        } else {
            val result=withContext(Dispatchers.IO) { runCatching {
                LegacyRecycleBin(context).entries().map { entry ->
                    TrashedClip(Uri.fromFile(entry.file),entry.name,entry.size,
                        entry.duration,null,entry)
                }
            } }
            clips=result.getOrDefault(emptyList())
            error=result.exceptionOrNull()?.localizedMessage
            selectedUris=selectedUris.intersect(clips.map{it.uri.toString()}.toSet())
        }
        busy=false
    }
    Column(Modifier.fillMaxSize().padding(horizontal=20.dp,vertical=12.dp),
        verticalArrangement=Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.End,verticalAlignment=Alignment.CenterVertically) {
            IconButton(onClick={reload++},enabled=!busy) {
                Icon(Icons.Default.Refresh,"Refresh bin",tint=Muted)
            }
            if(clips.isNotEmpty()) {
                IconButton(onClick={
                    selectionMode=!selectionMode
                    selectedUris=emptySet()
                },enabled=!busy) {
                    Icon(if(selectionMode) Icons.Default.Close else Icons.Default.CheckCircleOutline,
                        if(selectionMode) "Cancel selection" else "Select videos",tint=Accent)
                }
            }
            Surface(shape=RoundedCornerShape(100),color=Color(0xFFFCE4E1),
                modifier=Modifier.clickable(enabled=!busy && clips.isNotEmpty()) {confirmEmpty=true}) {
                Text("Empty",color=Color(0xFFD92D20),fontWeight=FontWeight.ExtraBold,fontSize=14.sp,
                    modifier=Modifier.padding(horizontal=18.dp,vertical=10.dp))
            }
        }
        if(selectionMode && clips.isNotEmpty()) {
            Surface(shape=RoundedCornerShape(20.dp),color=MaterialTheme.colorScheme.surfaceVariant.copy(alpha=.65f)) {
                Column(Modifier.fillMaxWidth().padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment=Alignment.CenterVertically,modifier=Modifier.fillMaxWidth()) {
                        Text("${selectedClips.size} selected",fontWeight=FontWeight.Bold,modifier=Modifier.weight(1f))
                        TextButton(onClick={
                            selectedUris=if(selectedClips.size==clips.size) emptySet()
                                else clips.map{it.uri.toString()}.toSet()
                        }) {
                            Text(if(selectedClips.size==clips.size) "Deselect all" else "Select all")
                        }
                    }
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                        Button(onClick={restoreTargets=selectedClips},enabled=selectedClips.isNotEmpty(),
                            modifier=Modifier.weight(1f),contentPadding=PaddingValues(horizontal=8.dp,vertical=10.dp)) {
                            Icon(Icons.Default.Restore,"Restore selected",modifier=Modifier.size(17.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Restore",maxLines=1,fontSize=12.sp)
                        }
                        Button(onClick={deleteTargets=selectedClips},enabled=selectedClips.isNotEmpty(),
                            modifier=Modifier.weight(1f),
                            colors=ButtonDefaults.buttonColors(containerColor=MaterialTheme.colorScheme.error),
                            contentPadding=PaddingValues(horizontal=8.dp,vertical=10.dp)) {
                            Icon(Icons.Default.DeleteForever,"Delete selected",modifier=Modifier.size(17.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Delete",maxLines=1,fontSize=12.sp)
                        }
                    }
                }
            }
        }
        when {
            busy -> Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center){CircularProgressIndicator()}
            error!=null -> Column(Modifier.fillMaxWidth().padding(20.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                Icon(Icons.Default.ErrorOutline,null,tint=MaterialTheme.colorScheme.error,modifier=Modifier.size(38.dp))
                Text("Unable to load Recycle Bin",fontWeight=FontWeight.Bold)
                Text(error.orEmpty(),color=Muted)
                OutlinedButton(onClick={reload++}){Text("Retry")}
            }
            clips.isEmpty() -> Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center) {
                Column(horizontalAlignment=Alignment.CenterHorizontally) {
                    Icon(Icons.Default.DeleteSweep,null,tint=Accent,modifier=Modifier.size(60.dp))
                    Spacer(Modifier.height(12.dp))
                    Text("Recycle Bin is empty",fontWeight=FontWeight.ExtraBold,fontSize=20.sp)
                    Text("Your trashed videos will appear here.",color=Muted,fontSize=13.sp)
                }
            }
            else -> LazyColumn(modifier=Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(12.dp),
                contentPadding=PaddingValues(bottom=24.dp)) {
                items(clips,key={it.uri.toString()}) { clip ->
                    val checked=clip.uri.toString() in selectedUris
                    val rowColor=MaterialTheme.colorScheme.surface
                    Surface(shape=RoundedCornerShape(22.dp),color=rowColor,shadowElevation=2.dp) {
                        Row(Modifier.fillMaxWidth().combinedClickable(
                            onClick={
                                if(selectionMode) {
                                    selectedUris=if(checked) selectedUris-clip.uri.toString()
                                        else selectedUris+clip.uri.toString()
                                }
                            },
                            onLongClick={
                                selectionMode=true
                                selectedUris=if(checked) selectedUris-clip.uri.toString()
                                    else selectedUris+clip.uri.toString()
                            }).padding(11.dp),verticalAlignment=Alignment.CenterVertically) {
                            Box {
                                TrashedClipArtwork(clip,Modifier.size(width=88.dp,height=72.dp))
                                if(checked) {
                                    Surface(shape=RoundedCornerShape(100),color=Accent,
                                        modifier=Modifier.align(Alignment.TopEnd).padding(4.dp)) {
                                        Icon(Icons.Default.Check,"Selected",tint=Color.White,
                                            modifier=Modifier.padding(2.dp).size(17.dp))
                                    }
                                }
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(clip.name,fontWeight=FontWeight.Bold,fontSize=13.sp,
                                    maxLines=2,overflow=TextOverflow.Ellipsis)
                                val remaining=clip.expiresSeconds?.let { seconds ->
                                    val days=(((seconds-System.currentTimeMillis()/1000L).coerceAtLeast(0L)+86399L)/86400L)
                                    "$days days left"
                                } ?: "In device trash"
                                Text("${fileSize(clip.size)} · $remaining",color=Muted,fontSize=11.sp,maxLines=2,
                                    overflow=TextOverflow.Ellipsis)
                                if(!selectionMode) Row(verticalAlignment=Alignment.CenterVertically) {
                                    TextButton(onClick={restoreTargets=listOf(clip)},
                                        contentPadding=PaddingValues(horizontal=4.dp,vertical=0.dp)) {
                                        Icon(Icons.Default.Restore,"Restore ${clip.name}",
                                            modifier=Modifier.size(17.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Restore",fontSize=12.sp)
                                    }
                                    IconButton(onClick={deleteTargets=listOf(clip)},
                                        modifier=Modifier.size(34.dp)) {
                                        Icon(Icons.Default.DeleteForever,"Permanently delete ${clip.name}",
                                            tint=MaterialTheme.colorScheme.error,
                                            modifier=Modifier.size(19.dp))
                                    }
                                }
                            }
                            if(selectionMode) {
                                IconButton(onClick={
                                    val value=!checked
                                    selectedUris=if(value) selectedUris+clip.uri.toString()
                                        else selectedUris-clip.uri.toString()
                                },modifier=Modifier.size(40.dp)) {
                                    Icon(if(checked) Icons.Default.CheckBox else Icons.Default.CheckBoxOutlineBlank,
                                        if(checked) "Selected" else "Not selected",tint=Accent)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    if(restoreTargets.isNotEmpty()) AlertDialog(onDismissRequest={restoreTargets=emptyList()},
        shape=RoundedCornerShape(26.dp),
        title={Text(if(restoreTargets.size==1) "Restore this video?" else "Restore ${restoreTargets.size} videos?")},
        text={Text(if(Build.VERSION.SDK_INT>=30)
            "Restore selected videos to their original locations? Android may ask for approval."
            else "Restore selected videos to their original locations in Movies/Videonic.")},
        confirmButton={Button(onClick={
            val targets=restoreTargets
            val (localTargets,nativeTargets)=targets.partition { it.legacyEntry!=null }
            if(localTargets.isNotEmpty() && Build.VERSION.SDK_INT<=28 &&
                ContextCompat.checkSelfPermission(context,Manifest.permission.WRITE_EXTERNAL_STORAGE)
                    !=PackageManager.PERMISSION_GRANTED) {
                pendingLegacyRestore=localTargets
                legacyRestorePermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                restoreTargets=emptyList()
            } else {
                scope.launch {
                    val result=withContext(Dispatchers.IO) { runCatching {
                        localTargets.forEach { clip ->
                            LegacyRecycleBin(context).restore(clip.legacyEntry
                                ?: error("Recycle Bin entry is no longer available"))
                        }
                    } }
                    if(result.isFailure) {
                        error=result.exceptionOrNull()?.localizedMessage ?: "Restore failed"
                        restoreTargets=emptyList()
                        reload++
                        return@launch
                    }
                    onChanged()
                    if(nativeTargets.isNotEmpty()) runCatching {
                        val pending=MediaStore.createTrashRequest(context.contentResolver,
                            nativeTargets.map{it.uri},false)
                        restoreLauncher.launch(IntentSenderRequest.Builder(pending.intentSender).build())
                    }.onFailure {
                        error=it.localizedMessage
                        restoreTargets=emptyList()
                        reload++
                    } else {
                        error=null
                        selectedUris=emptySet()
                        selectionMode=false
                        restoreTargets=emptyList()
                        reload++
                    }
                }
            }
        }){Text("Restore")}},
        dismissButton={TextButton(onClick={restoreTargets=emptyList()}){Text("Cancel")}})

    if(deleteTargets.isNotEmpty() || confirmEmpty) {
        val requested=if(confirmEmpty) clips else deleteTargets
        AlertDialog(onDismissRequest={confirmEmpty=false;deleteTargets=emptyList()},
            shape=RoundedCornerShape(26.dp),
            title={Text(if(confirmEmpty) "Empty Recycle Bin?" else if(requested.size==1)
                "Permanently delete this video?" else "Permanently delete ${requested.size} videos?")},
            text={Text(if(Build.VERSION.SDK_INT>=30)
                "This permanently deletes ${requested.size} video${if(requested.size==1) "" else "s"}. It cannot be undone. Android will ask you to approve deletion."
                else "This permanently deletes ${requested.size} video${if(requested.size==1) "" else "s"} from this device. It cannot be undone.")},
            confirmButton={Button(onClick={
                val (localTargets,nativeTargets)=requested.partition { it.legacyEntry!=null }
                if(nativeTargets.isNotEmpty()) runCatching {
                    pendingLegacyDelete=localTargets
                    val pending=MediaStore.createDeleteRequest(context.contentResolver,nativeTargets.map{it.uri})
                    deleteLauncher.launch(IntentSenderRequest.Builder(pending.intentSender).build())
                    confirmEmpty=false
                    deleteTargets=emptyList()
                }.onFailure{
                    pendingLegacyDelete=emptyList()
                    error=it.localizedMessage;confirmEmpty=false;deleteTargets=emptyList()
                } else scope.launch {
                    val result=withContext(Dispatchers.IO) { runCatching {
                        localTargets.forEach { clip ->
                            LegacyRecycleBin(context).remove(clip.legacyEntry
                                ?: error("Recycle Bin entry is no longer available"))
                        }
                    } }
                    result.onSuccess {
                        error=null
                        onChanged()
                        selectedUris=emptySet()
                        selectionMode=false
                    }.onFailure { error=it.localizedMessage }
                    confirmEmpty=false
                    deleteTargets=emptyList()
                    reload++
                }
            },colors=ButtonDefaults.buttonColors(containerColor=MaterialTheme.colorScheme.error)) {
                Text("Delete permanently")
            }},dismissButton={TextButton(onClick={confirmEmpty=false;deleteTargets=emptyList()}){Text("Cancel")}})
    }
}

@Composable
private fun PolicyScreen(page:String) {
    val sections:List<Pair<String,String>> = when(page) {
        "Privacy Policy" -> listOf(
            "Overview" to "Videonic Player is a local video player. This description applies to this Android build. It is not a substitute for the developer's published Google Play privacy policy.",
            "Media library" to "If you allow video access, the app reads filenames, durations, file sizes and media locations through Android MediaStore to display videos and play the files you choose. The app does not upload your videos as part of normal playback.",
            "Preferences and history" to "Favorites, playlists, watch positions, view preferences and playback settings are stored on your device in application storage. They may be erased if you clear app data or uninstall the app.",
            "Ads and consent" to "Google Mobile Ads may collect and process device identifiers, IP address, app and device information, and ad interaction data to provide, measure and protect advertising. Google's User Messaging Platform is used to request or update consent where required. When available, you can revisit your choices from About > Privacy options. Review Google's privacy information at https://policies.google.com/privacy.",
            "Sharing and feedback" to "Sharing uses Android's chooser. Feedback opens an email application so you can review and send your message. Emails you send may contain the issue description and basic device details. Your email provider handles delivery under its own privacy practices.",
            "Permission control" to "You can revoke media access in Android Settings. Renaming, trashing or deleting other apps' media may require Android's separate consent dialog. The app does not request unrestricted all-files access.",
            "Security and changes" to "A device can still be accessed by other apps with their own permissions. Do not use a collection marked unavailable as a secure vault. Keep this summary, the published privacy policy and the Google Play Data safety form accurate as the app and its services change."
        )
        "Terms of Use" -> listOf(
            "Purpose" to "Use Videonic Player to browse and play media that you own or are authorized to access.",
            "Your files" to "You are responsible for protecting important files. Android may ask you to confirm file operations. Back up media before permanently deleting it.",
            "Media compatibility" to "Playback depends on device decoding capabilities, file condition and Android Media3 support. Not every audio, video or subtitle format is available on every device.",
            "Third-party services" to "When you share media or send feedback, you choose an external app and its own terms apply.",
            "Limitations" to "The player is offered without a guarantee that every media file will play or that device data cannot be lost. Applicable consumer rights remain unaffected."
        )
        "Permissions & Storage" -> listOf(
            "Video access" to "Android asks for access to local videos so you can see them in Videos and Folders. The app uses the Android media library rather than unrestricted file-system scanning.",
            "File changes" to "On supported Android versions, moving videos to trash requires a system approval dialog. Other file management may need its own approval. Granting video-read access does not authorize automatic deletion or rename.",
            "Notifications" to "Media playback may use a notification when a foreground playback service runs. Notification permission rules vary by Android version.",
            "Device storage" to "The Me page shows device internal storage usage and total capacity, which includes other apps and files, not just videos.",
            "Your choices" to "You can revoke permissions or clear locally saved history and preferences in Android settings. Revoke access if you no longer want the app to see local videos."
        )
        else -> listOf(
            "Android Jetpack Compose" to "The application interface uses Jetpack Compose and Material components from AndroidX.",
            "AndroidX Media3" to "Video playback is powered by AndroidX Media3, including ExoPlayer and media sessions.",
            "Other libraries" to "The app also uses Kotlin, Kotlin coroutines, AndroidX Activity and lifecycle components, and Guava types used by Media3. Consult the matching dependency versions' licenses in the project before publication.",
            "License notices" to "This in-app summary is not a complete reproduction of all third-party license notices. Generate and ship the actual dependency license texts before a public release."
        )
    }
    LazyColumn(contentPadding=PaddingValues(20.dp),verticalArrangement=Arrangement.spacedBy(16.dp)) {
        item {Text(page,fontWeight=FontWeight.Bold,style=MaterialTheme.typography.headlineSmall)}
        items(sections){section->Column {
            Text(section.first,fontWeight=FontWeight.Bold,style=MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            Text(section.second,style=MaterialTheme.typography.bodyMedium)
        }}
    }
}
