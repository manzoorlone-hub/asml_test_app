package com.example.ui.components

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Biotech
import androidx.compose.material.icons.filled.Bloodtype
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.BookingStatus
import com.example.data.CenterBranding
import com.example.data.ResultFlag
import com.example.ui.theme.ClinicalMonoStyle
import com.example.ui.theme.StatusApprovedBg
import com.example.ui.theme.StatusApprovedFg
import com.example.ui.theme.StatusCollectedBg
import com.example.ui.theme.StatusCollectedFg
import com.example.ui.theme.StatusDispatchedBg
import com.example.ui.theme.StatusDispatchedFg
import com.example.ui.theme.StatusPendingBg
import com.example.ui.theme.StatusPendingFg
import com.example.ui.theme.StatusReadyBg
import com.example.ui.theme.StatusReadyFg
import com.example.ui.theme.StatusRejectedBg
import com.example.ui.theme.StatusRejectedFg
import com.example.ui.theme.StatusTestingBg
import com.example.ui.theme.StatusTestingFg

@Composable
fun CenterLogoImage(
  branding: CenterBranding,
  size: Dp = 48.dp,
  modifier: Modifier = Modifier,
) {
  val shape = RoundedCornerShape(14.dp)
  Surface(
    modifier = modifier.size(size),
    shape = shape,
    color = MaterialTheme.colorScheme.primaryContainer,
    tonalElevation = 2.dp,
  ) {
    if (!branding.customLogoUri.isNullOrBlank()) {
      AsyncImage(
        model = branding.customLogoUri,
        contentDescription = "${branding.centerName} custom logo",
        modifier = Modifier.fillMaxSize().clip(shape),
        contentScale = ContentScale.Crop,
      )
    } else {
      when (branding.presetLogoIndex) {
        1 -> Box(
          modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.primary),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Filled.Biotech,
            contentDescription = "${branding.centerName} biotech emblem",
            tint = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.size(size * 0.56f),
          )
        }
        2 -> Box(
          modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.tertiary),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Filled.Bloodtype,
            contentDescription = "${branding.centerName} blood emblem",
            tint = MaterialTheme.colorScheme.onTertiary,
            modifier = Modifier.size(size * 0.56f),
          )
        }
        3 -> Box(
          modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.secondary),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Filled.MedicalServices,
            contentDescription = "${branding.centerName} medical emblem",
            tint = MaterialTheme.colorScheme.onSecondary,
            modifier = Modifier.size(size * 0.56f),
          )
        }
        else -> Image(
          painter = painterResource(id = R.drawable.img_center_logo),
          contentDescription = "${branding.centerName} logo",
          modifier = Modifier.fillMaxSize().clip(shape),
          contentScale = ContentScale.Crop,
        )
      }
    }
  }
}

@Composable
fun UserAvatarImage(
  avatarUri: String?,
  fullName: String,
  size: Dp = 48.dp,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier
      .size(size)
      .border(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f), CircleShape),
    shape = CircleShape,
    color = MaterialTheme.colorScheme.primaryContainer,
  ) {
    if (!avatarUri.isNullOrBlank()) {
      AsyncImage(
        model = avatarUri,
        contentDescription = "$fullName profile photo",
        modifier = Modifier.fillMaxSize().clip(CircleShape),
        contentScale = ContentScale.Crop,
      )
    } else {
      Image(
        painter = painterResource(id = R.drawable.img_patient_avatar),
        contentDescription = "$fullName profile avatar",
        modifier = Modifier.fillMaxSize().clip(CircleShape),
        contentScale = ContentScale.Crop,
      )
    }
  }
}

@Composable
fun BookingStatusChip(status: BookingStatus, modifier: Modifier = Modifier) {
  val (bg, fg) = statusColors(status)
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(50),
    color = bg,
  ) {
    Text(
      text = status.shortLabel,
      style = MaterialTheme.typography.labelMedium,
      fontWeight = FontWeight.SemiBold,
      color = fg,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
    )
  }
}

@Composable
fun ResultFlagChip(flag: ResultFlag, modifier: Modifier = Modifier) {
  val (bg, fg) = when (flag) {
    ResultFlag.NORMAL -> StatusReadyBg to StatusReadyFg
    ResultFlag.HIGH, ResultFlag.LOW -> StatusRejectedBg to StatusRejectedFg
    ResultFlag.BORDERLINE -> StatusPendingBg to StatusPendingFg
  }
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(6.dp),
    color = bg,
  ) {
    Text(
      text = flag.label,
      style = MaterialTheme.typography.labelSmall,
      fontWeight = FontWeight.Bold,
      color = fg,
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
    )
  }
}

fun statusColors(status: BookingStatus): Pair<Color, Color> =
  when (status) {
    BookingStatus.PENDING_APPROVAL -> StatusPendingBg to StatusPendingFg
    BookingStatus.APPROVED -> StatusApprovedBg to StatusApprovedFg
    BookingStatus.PHLEBOTOMIST_DISPATCHED -> StatusDispatchedBg to StatusDispatchedFg
    BookingStatus.SAMPLE_COLLECTED -> StatusCollectedBg to StatusCollectedFg
    BookingStatus.IN_LAB_TESTING -> StatusTestingBg to StatusTestingFg
    BookingStatus.REPORT_READY -> StatusReadyBg to StatusReadyFg
    BookingStatus.REJECTED -> StatusRejectedBg to StatusRejectedFg
  }

@Composable
fun BookingTimelineBar(status: BookingStatus, modifier: Modifier = Modifier) {
  if (status == BookingStatus.REJECTED) {
    Surface(
      modifier = modifier.fillMaxWidth(),
      shape = RoundedCornerShape(10.dp),
      color = StatusRejectedBg,
    ) {
      Row(
        modifier = Modifier.padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          imageVector = Icons.Filled.Close,
          contentDescription = null,
          tint = StatusRejectedFg,
          modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
          text = "This booking was declined by the lab admin.",
          style = MaterialTheme.typography.bodySmall,
          color = StatusRejectedFg,
          fontWeight = FontWeight.Medium,
        )
      }
    }
    return
  }

  val steps = listOf(
    "Booked",
    "Approved",
    "En Route",
    "Collected",
    "In Lab",
    "PDF Ready",
  )
  val currentIdx = status.stepIndex

  Row(
    modifier = modifier.fillMaxWidth(),
    verticalAlignment = Alignment.Top,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    steps.forEachIndexed { idx, label ->
      val reached = idx <= currentIdx
      val isCurrent = idx == currentIdx
      Column(
        modifier = Modifier.weight(1f),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Box(
          modifier = Modifier
            .size(22.dp)
            .clip(CircleShape)
            .background(
              when {
                reached -> MaterialTheme.colorScheme.primary
                else -> MaterialTheme.colorScheme.surfaceVariant
              }
            )
            .then(
              if (isCurrent) {
                Modifier.border(2.dp, MaterialTheme.colorScheme.primaryContainer, CircleShape)
              } else Modifier
            ),
          contentAlignment = Alignment.Center,
        ) {
          if (reached) {
            Icon(
              imageVector = Icons.Filled.Check,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onPrimary,
              modifier = Modifier.size(13.dp),
            )
          } else {
            Text(
              text = "${idx + 1}",
              style = ClinicalMonoStyle.copy(fontSize = MaterialTheme.typography.labelSmall.fontSize),
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        Spacer(Modifier.height(4.dp))
        Text(
          text = label,
          style = MaterialTheme.typography.labelSmall,
          color = if (reached) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
          fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
          textAlign = TextAlign.Center,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}
