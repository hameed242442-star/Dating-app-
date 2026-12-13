package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Mood
import androidx.compose.material.icons.rounded.MoodBad
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.SentimentDissatisfied
import androidx.compose.material.icons.rounded.SentimentSatisfied
import androidx.compose.material.icons.rounded.SentimentVerySatisfied
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.EmotionalMood
import com.example.ui.theme.CoralRose
import com.example.ui.theme.MoodCalmSage
import com.example.ui.theme.MoodExcitedViolet
import com.example.ui.theme.MoodHappyGold
import com.example.ui.theme.MoodLonelyRose
import com.example.ui.theme.MoodSadBlue
import com.example.ui.theme.MoodStressedCoral
import com.example.ui.theme.SageMint
import com.example.ui.theme.TerracottaAmber

@Composable
fun CompanionAvatar(
    avatarKey: String,
    displayName: String,
    gender: String,
    size: Dp = 64.dp,
    modifier: Modifier = Modifier
) {
    val drawableRes = when (avatarKey) {
        "girl_maya" -> R.drawable.img_girl_maya_1797146101650
        "boy_leo" -> R.drawable.img_boy_leo_1797146102151
        "girl_zoe" -> R.drawable.img_girl_zoe_1797146101709
        "boy_arjun" -> R.drawable.img_boy_arjun_1797146103693
        else -> null
    }

    if (drawableRes != null) {
        Image(
            painter = painterResource(id = drawableRes),
            contentDescription = "$displayName companion portrait",
            contentScale = ContentScale.Crop,
            modifier = modifier
                .size(size)
                .clip(CircleShape)
        )
    } else {
        val gradientColors = if (gender.equals("Boy", ignoreCase = true)) {
            listOf(SageMint, Color(0xFF457B9D))
        } else {
            listOf(CoralRose, TerracottaAmber)
        }
        val initial = displayName.firstOrNull()?.uppercase() ?: "P"
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .size(size)
                .clip(CircleShape)
                .background(Brush.linearGradient(gradientColors))
        ) {
            Text(
                text = initial,
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun GenderBadge(gender: String, modifier: Modifier = Modifier) {
    val isBoy = gender.equals("Boy", ignoreCase = true)
    val containerColor = if (isBoy) {
        MaterialTheme.colorScheme.tertiaryContainer
    } else {
        MaterialTheme.colorScheme.primaryContainer
    }
    val contentColor = if (isBoy) {
        MaterialTheme.colorScheme.onTertiaryContainer
    } else {
        MaterialTheme.colorScheme.onPrimaryContainer
    }

    Surface(
        color = containerColor,
        contentColor = contentColor,
        shape = RoundedCornerShape(50),
        modifier = modifier
    ) {
        Text(
            text = if (isBoy) "Boy Companion" else "Girl Companion",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun RegistrationFeePassChip(modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        shape = RoundedCornerShape(50),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Verified,
                contentDescription = null,
                modifier = Modifier.size(14.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = "Rs. 500 Pass Active",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

fun EmotionalMood.accentColor(): Color = when (this) {
    EmotionalMood.HAPPY -> MoodHappyGold
    EmotionalMood.EXCITED -> MoodExcitedViolet
    EmotionalMood.CALM -> MoodCalmSage
    EmotionalMood.STRESSED -> MoodStressedCoral
    EmotionalMood.LONELY -> MoodLonelyRose
    EmotionalMood.SAD -> MoodSadBlue
    EmotionalMood.ANXIOUS -> TerracottaAmber
}

fun EmotionalMood.icon(): ImageVector = when (this) {
    EmotionalMood.HAPPY -> Icons.Rounded.SentimentVerySatisfied
    EmotionalMood.EXCITED -> Icons.Rounded.AutoAwesome
    EmotionalMood.CALM -> Icons.Rounded.Spa
    EmotionalMood.STRESSED -> Icons.Rounded.MoodBad
    EmotionalMood.LONELY -> Icons.Rounded.Favorite
    EmotionalMood.SAD -> Icons.Rounded.SentimentDissatisfied
    EmotionalMood.ANXIOUS -> Icons.Rounded.Psychology
}

@Composable
fun MoodPill(
    moodLabel: String,
    toneLabel: String? = null,
    modifier: Modifier = Modifier
) {
    val mood = EmotionalMood.fromLabel(moodLabel)
    val accent = mood.accentColor()
    Surface(
        color = accent.copy(alpha = 0.14f),
        contentColor = accent,
        shape = RoundedCornerShape(50),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        ) {
            Icon(
                imageVector = mood.icon(),
                contentDescription = null,
                modifier = Modifier.size(14.dp)
            )
            Spacer(Modifier.width(5.dp))
            val text = if (toneLabel.isNullOrBlank()) {
                mood.label
            } else {
                "${mood.label} • $toneLabel"
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        shape = RoundedCornerShape(24.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 32.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}
