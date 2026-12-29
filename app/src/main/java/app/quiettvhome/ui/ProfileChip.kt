package app.quiettvhome.ui

import android.content.ComponentName
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import app.quiettvhome.Inter
import app.quiettvhome.Josefin
import app.quiettvhome.Palette
import app.quiettvhome.Person
import app.quiettvhome.drawStar
import app.quiettvhome.type

private val PillShape = RoundedCornerShape(999.dp)

/** Google TV's own "Choose an account" screen. */
fun chooserIntent(): Intent =
    Intent("com.google.android.gms.account.ProfilePickerDelegation")
        .setComponent(
            ComponentName(
                "com.google.android.apps.tv.launcherx",
                "com.google.android.apps.tv.launcherx.profile.chooser.ProfileChooserActivity",
            )
        )
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

/** Monogram + first name. Selecting it opens Google's account chooser. */
@Composable
fun ProfileChip(
    person: Person?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    textSize: TextUnit = 13.sp,
) {
    val name = person?.name ?: "Choose profile"
    Surface(
        onClick = onClick,
        modifier = modifier.semantics { contentDescription = "Profile: $name. Select to switch account." },
        shape = ClickableSurfaceDefaults.shape(PillShape),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.04f),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = Color.Transparent,
            contentColor = Palette.ink,
            focusedContainerColor = Palette.ink,
            focusedContentColor = Palette.onInk,
        ),
        border = ClickableSurfaceDefaults.border(
            border = Border(BorderStroke(1.dp, Palette.ink.copy(alpha = 0.22f)), shape = PillShape),
            focusedBorder = Border(BorderStroke(1.dp, Palette.ink), shape = PillShape),
        ),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(start = 4.dp, end = 14.dp, top = 4.dp, bottom = 4.dp),
        ) {
            Box(
                Modifier.size(19.dp).background(person?.chipFill ?: Color.Transparent, CircleShape)
                    .border(1.dp, person?.chipRing ?: Color.Transparent, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                if (person != null) {
                    Text(person.name.trim().take(1).uppercase(), style = type(Josefin, 10.sp, 600, Color(0xFFF2E9DD)))
                } else {
                    Canvas(Modifier.size(10.dp)) { drawStar(Palette.orange) }
                }
            }
            Text(name, style = type(Inter, textSize, 500, Color.Unspecified))
        }
    }
}
