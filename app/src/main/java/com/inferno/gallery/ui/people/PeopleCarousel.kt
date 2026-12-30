package com.inferno.gallery.ui.people

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.inferno.gallery.R
import com.inferno.gallery.data.db.PersonEntity
import com.inferno.gallery.ui.SectionHeader
import com.inferno.gallery.ui.oneui.OneUi
import com.inferno.gallery.ui.oneui.OneUiCardGroup
import com.inferno.gallery.ui.oneui.OneUiDuration
import com.inferno.gallery.ui.oneui.OneUiEasing
import com.inferno.gallery.ui.oneui.OneUiGray
import com.inferno.gallery.ui.oneui.OneUiIcons
import com.inferno.gallery.ui.oneui.RecoilKind
import com.inferno.gallery.ui.oneui.recoilClickable

@Composable
fun PeopleCarousel(
    people: List<PersonEntity>,
    isExpanded: Boolean,
    onToggle: () -> Unit,
    onSeeAll: () -> Unit,
    onPersonClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = OneUi.colors
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SectionHeader(
            title = stringResource(R.string.people_title),
            count = if (people.isNotEmpty()) people.size else null,
            isExpanded = isExpanded,
            onToggle = onToggle,
            seeAllText = stringResource(R.string.action_show_all),
            onSeeAll = onSeeAll,
        )

        AnimatedVisibility(
            visible = isExpanded,
            enter = expandVertically(tween(OneUiDuration.Dialog, easing = OneUiEasing.Default)) +
                fadeIn(tween(OneUiDuration.Short)),
            exit = shrinkVertically(tween(OneUiDuration.Default, easing = OneUiEasing.Exit)) +
                fadeOut(tween(OneUiDuration.Short)),
        ) {
            if (people.isNotEmpty()) {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(
                        items = people,
                        key = { "person_${it.id}" },
                    ) { person ->
                        PersonAvatarCard(
                            person = person,
                            onClick = { onPersonClick(person.id) },
                        )
                    }
                }
            } else {
                OneUiCardGroup(
                    modifier = Modifier.padding(horizontal = 4.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .recoilClickable(RecoilKind.Card, RectangleShape, onClick = onSeeAll)
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(c.accent.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                painter = OneUiIcons.painter(OneUiIcons.People),
                                contentDescription = null,
                                tint = c.accent,
                                modifier = Modifier.size(20.dp),
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.people_and_faces),
                                style = OneUi.type.listPrimary,
                                color = c.onSurface,
                            )
                            Text(
                                text = stringResource(R.string.people_carousel_hint),
                                style = OneUi.type.listSecondary,
                                color = c.onSurfaceVariant,
                            )
                        }

                        Icon(
                            painter = OneUiIcons.painter(OneUiIcons.ChevronRight),
                            contentDescription = null,
                            tint = c.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PersonAvatarCard(
    person: PersonEntity,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cardShape = RoundedCornerShape(20.dp)
    val c = OneUi.colors
    Box(
        modifier = modifier
            .width(86.dp)
            .height(104.dp)
            .clip(cardShape)
            .background(c.surfaceContainer)
            .recoilClickable(RecoilKind.Card, cardShape, onClick = onClick),
    ) {
        PersonAvatarImage(
            coverCropPath = person.coverCropPath,
            personName = person.name,
            contentDescription = person.name ?: stringResource(R.string.person_fallback),
            fallbackIconSize = 30.dp,
            requestSizePx = 256,
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.72f),
                        ),
                    ),
                )
                .padding(horizontal = 6.dp, vertical = 7.dp),
        ) {
            Text(
                text = person.name?.takeIf { it.isNotBlank() } ?: stringResource(R.string.people_unnamed),
                style = OneUi.type.caption.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.5.sp,
                ),
                color = OneUiGray.G01,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
