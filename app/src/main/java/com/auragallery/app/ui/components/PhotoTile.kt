package com.auragallery.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BrokenImage
import androidx.compose.material.icons.rounded.PlayCircleFilled
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.auragallery.app.R
import com.auragallery.app.domain.model.Photo
import com.auragallery.app.domain.model.EmbeddingState

@Composable
fun PhotoTile(
    photo: Photo,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val request = remember(photo.id) {
        ImageRequest.Builder(context)
            .data(photo.uri)
            .crossfade(true)
            .build()
    }
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(4.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
    ) {
        AsyncImage(
            model = request,
            contentDescription = photo.displayName,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )

        // Video play badge
        if (photo.isVideo) {
            Icon(
                imageVector = Icons.Rounded.PlayCircleFilled,
                contentDescription = stringResource(R.string.cd_play),
                tint = Color.White.copy(alpha = 0.9f),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
                    .size(22.dp),
            )
        }

        // Embedding state badge — small dot at top-left.
        when (photo.embeddingState) {
            EmbeddingState.Indexing -> StatusDot(MaterialTheme.colorScheme.tertiary)
            EmbeddingState.Failed -> StatusDot(MaterialTheme.colorScheme.error)
            EmbeddingState.Pending -> StatusDot(MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), size = 4)
            else -> Unit
        }
    }
}

@Composable
private fun StatusDot(color: Color, size: Int = 6) {
    Box(
        modifier = Modifier
            .padding(6.dp)
            .size(size.dp)
            .clip(RoundedCornerShape(50))
            .background(color)
    )
}

@Composable
fun DateHeader(dateLabel: String, count: Int, modifier: Modifier = Modifier) {
    androidx.compose.foundation.layout.Row(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = dateLabel,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = "  ·  $count",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 12.sp,
        )
    }
}
