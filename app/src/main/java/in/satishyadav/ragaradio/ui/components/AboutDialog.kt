package `in`.satishyadav.ragaradio.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import `in`.satishyadav.ragaradio.BuildConfig

@Composable
fun AboutDialog(
    onDismiss: () -> Unit
) {
    val context = LocalContext.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Radio,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
                Column {
                    Text(
                        text = "Raga Radio",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "Version ${BuildConfig.VERSION_NAME} • 100% Serverless",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = "Serverless native Android radio player powered by dynamic Radio Browser DNS mirror discovery, Media3 ExoPlayer, Room WAL offline persistence, a 10-band hardware Equalizer, and an automatic 06:00/18:00 5-family Day/Night theme engine.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp)
                    )
                }

                Text(
                    text = "Developer Attribution",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )

                Text(
                    text = DEVELOPER_BIO,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                Text(
                    text = "Connect with Satish Yadav",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )

                ContactLinkRow(
                    icon = Icons.Rounded.Email,
                    label = "Email",
                    value = "hello@satishyadav.in",
                    onClick = {
                        launchExternalIntent(context, Intent.ACTION_SENDTO, "mailto:hello@satishyadav.in")
                    }
                )
                ContactLinkRow(
                    icon = Icons.Rounded.Language,
                    label = "Website",
                    value = "https://www.satishyadav.in",
                    onClick = {
                        launchExternalIntent(context, Intent.ACTION_VIEW, "https://www.satishyadav.in")
                    }
                )
                ContactLinkRow(
                    icon = Icons.Rounded.Phone,
                    label = "Phone",
                    value = "+91-973-833-0729",
                    onClick = {
                        launchExternalIntent(context, Intent.ACTION_DIAL, "tel:+919738330729")
                    }
                )
                ContactLinkRow(
                    icon = Icons.Rounded.Phone,
                    label = "WhatsApp",
                    value = "+91-973-833-0729",
                    onClick = {
                        launchExternalIntent(context, Intent.ACTION_VIEW, "https://wa.me/919738330729")
                    }
                )
                ContactLinkRow(
                    icon = Icons.Rounded.Person,
                    label = "LinkedIn",
                    value = "linkedin.com/in/satish-yadav-69133317a",
                    onClick = {
                        launchExternalIntent(
                            context,
                            Intent.ACTION_VIEW,
                            "https://www.linkedin.com/in/satish-yadav-69133317a/"
                        )
                    }
                )
                Spacer(modifier = Modifier.height(4.dp))
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}

@Composable
private fun ContactLinkRow(
    icon: ImageVector,
    label: String,
    value: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

private fun launchExternalIntent(context: Context, action: String, uriString: String) {
    runCatching {
        val intent = Intent(action, Uri.parse(uriString)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}

private const val DEVELOPER_BIO =
    "This Free Application is Created by Satish Yadav, A Computer Science Engineer with Engineering and Master's Degrees in Computer Science Engineering and Information Technology and various Global Tech Certifications like A+, N+, Linux+, CCNA, JS, CSS, C++, Python, SEO, AI/ML, AI Development, AI Tools, etc. Professionally, a Software Development Engineer and A Creative Freelancer with around 14+ years of experience in Tech Fields like Hardware Administration, Advanced Network Engineering, Web Development, Software Development, Cloud Infrastructure and AI/ML, and have worked with different startups and various global brand names like Taboola and MSN."
