package com.starto.android.designsystem.asset

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.starto.android.designsystem.R
import com.starto.protocol.card.MediaRef

enum class StartoIcon {
    SUN, CHAT, ARCHIVE, SPARK,
    SLIDERS, GEAR, SEARCH, BACK, PLUS, MIC, CROWN, NEW_FOLDER,
    BRIEFCASE, DOC, TARGET, BOOKMARK, BRANCH, WAVE,
    USER, GIFT, LOCK, CPU, CHART, REFRESH, SEND, CAP,
    EYE, CLOSE, UPLOAD, LINK, FOLDER, CAMERA, SPEAK
}

@DrawableRes
fun StartoIcon.toDrawableRes(): Int = when (this) {
    StartoIcon.SUN -> R.drawable.ic_starto_sun
    StartoIcon.CHAT -> R.drawable.ic_starto_chat
    StartoIcon.ARCHIVE -> R.drawable.ic_starto_book
    StartoIcon.SPARK -> R.drawable.ic_starto_spark
    StartoIcon.SLIDERS -> R.drawable.ic_starto_sliders
    StartoIcon.GEAR -> R.drawable.ic_starto_settings
    StartoIcon.SEARCH -> R.drawable.ic_starto_search
    StartoIcon.BACK -> R.drawable.ic_starto_back
    StartoIcon.PLUS -> R.drawable.ic_starto_plus
    StartoIcon.MIC -> R.drawable.ic_starto_mic
    StartoIcon.CROWN -> R.drawable.ic_starto_crown
    StartoIcon.NEW_FOLDER -> R.drawable.ic_starto_folder_plus
    StartoIcon.BRIEFCASE -> R.drawable.ic_starto_brief
    StartoIcon.DOC -> R.drawable.ic_starto_doc
    StartoIcon.TARGET -> R.drawable.ic_starto_target
    StartoIcon.BOOKMARK -> R.drawable.ic_starto_mark
    StartoIcon.BRANCH -> R.drawable.ic_starto_route
    StartoIcon.WAVE -> R.drawable.ic_starto_mic2
    StartoIcon.USER -> R.drawable.ic_starto_people
    StartoIcon.GIFT -> R.drawable.ic_starto_gift
    StartoIcon.LOCK -> R.drawable.ic_starto_lock
    StartoIcon.CPU -> R.drawable.ic_starto_cpu
    StartoIcon.CHART -> R.drawable.ic_starto_chart
    StartoIcon.REFRESH -> R.drawable.ic_starto_repeat
    StartoIcon.SEND -> R.drawable.ic_starto_up
    StartoIcon.CAP -> R.drawable.ic_starto_cap
    StartoIcon.EYE -> R.drawable.ic_starto_eye
    StartoIcon.CLOSE -> R.drawable.ic_starto_x
    StartoIcon.UPLOAD -> R.drawable.ic_starto_upload
    StartoIcon.LINK -> R.drawable.ic_starto_link
    StartoIcon.FOLDER -> R.drawable.ic_starto_folder
    StartoIcon.CAMERA -> R.drawable.ic_starto_camera
    StartoIcon.SPEAK -> R.drawable.ic_starto_speak
}

fun resolveStartoIcon(key: String?): StartoIcon = when (key) {
    "sun" -> StartoIcon.SUN
    "chat" -> StartoIcon.CHAT
    "book" -> StartoIcon.ARCHIVE
    "spark" -> StartoIcon.SPARK
    "sliders" -> StartoIcon.SLIDERS
    "settings" -> StartoIcon.GEAR
    "search" -> StartoIcon.SEARCH
    "back" -> StartoIcon.BACK
    "plus" -> StartoIcon.PLUS
    "mic" -> StartoIcon.MIC
    "crown" -> StartoIcon.CROWN
    "folderPlus" -> StartoIcon.NEW_FOLDER
    "brief" -> StartoIcon.BRIEFCASE
    "doc" -> StartoIcon.DOC
    "target" -> StartoIcon.TARGET
    "mark" -> StartoIcon.BOOKMARK
    "route" -> StartoIcon.BRANCH
    "mic2" -> StartoIcon.WAVE
    "people" -> StartoIcon.USER
    "gift" -> StartoIcon.GIFT
    "lock" -> StartoIcon.LOCK
    "cpu" -> StartoIcon.CPU
    "chart" -> StartoIcon.CHART
    "repeat" -> StartoIcon.REFRESH
    "cap" -> StartoIcon.CAP
    "eye" -> StartoIcon.EYE
    "x" -> StartoIcon.CLOSE
    "upload" -> StartoIcon.UPLOAD
    "link" -> StartoIcon.LINK
    "folder" -> StartoIcon.FOLDER
    "camera" -> StartoIcon.CAMERA
    "speak" -> StartoIcon.SPEAK
    else -> StartoIcon.SPARK
}

@Composable
fun StartoVectorIcon(
    icon: StartoIcon,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 20.dp,
    @Suppress("UNUSED_PARAMETER") strokeWidth: Dp = 1.65.dp
) {
    Icon(
        painter = painterResource(id = icon.toDrawableRes()),
        contentDescription = null,
        tint = tint,
        modifier = modifier.size(size)
    )
}

@DrawableRes
fun resolveStartoMediaRes(mediaKey: String): Int = when (mediaKey) {
    "mentor_banner" -> R.drawable.img_starto_mentor_banner
    "agent_avatar" -> R.drawable.img_starto_agent_avatar
    "cover_blog" -> R.drawable.img_starto_cover_blog
    "cover_course" -> R.drawable.img_starto_cover_course
    "task_cover" -> R.drawable.img_starto_task_cover
    else -> R.drawable.img_starto_task_cover
}

@Composable
fun StartoMediaImage(
    mediaKey: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    Image(
        painter = painterResource(id = resolveStartoMediaRes(mediaKey)),
        contentDescription = contentDescription,
        contentScale = contentScale,
        modifier = modifier
    )
}

@Composable
fun StartoMediaRefImage(
    media: MediaRef,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val key = when (media) {
        is MediaRef.Bundled -> media.key
        is MediaRef.Remote -> "cover_blog"
    }
    StartoMediaImage(
        mediaKey = key,
        contentDescription = contentDescription,
        modifier = modifier,
        contentScale = contentScale
    )
}
