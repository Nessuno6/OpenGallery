// Central One UI 9 icon registry for Open Gallery (references/11-icons.md).
// Authentic Samsung One UI icons (oui_*) converted from github.com/thatjoshguy67/oneui-icons (MIT).
// Only icons genuinely absent from thatjoshguy67/oneui-icons use a documented // ONEUI-FALLBACK.
package com.inferno.gallery.ui.oneui

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import com.inferno.gallery.R

object OneUiIcons {
    // ── Authentic Samsung One UI icons (github.com/thatjoshguy67/oneui-icons, MIT) ──
    @DrawableRes val Pictures: Int = R.drawable.oui_images_outline
    @DrawableRes val Albums: Int = R.drawable.oui_gallery_album_outline
    @DrawableRes val AlbumsFilled: Int = R.drawable.oui_gallery_album
    @DrawableRes val Collections: Int = R.drawable.oui_gallery_story_outline
    @DrawableRes val CollectionsFilled: Int = R.drawable.oui_gallery_story
    @DrawableRes val Star: Int = R.drawable.oui_star_outline
    @DrawableRes val StarFilled: Int = R.drawable.oui_star
    @DrawableRes val Menu: Int = R.drawable.oui_drawer
    @DrawableRes val Search: Int = R.drawable.oui_search
    @DrawableRes val Settings: Int = R.drawable.oui_settings_outline
    @DrawableRes val Back: Int = R.drawable.oui_back
    @DrawableRes val ChevronRight: Int = R.drawable.oui_arrow_right
    @DrawableRes val Add: Int = R.drawable.oui_add
    @DrawableRes val MoreVert: Int = R.drawable.oui_more
    @DrawableRes val Edit: Int = R.drawable.oui_edit_outline
    @DrawableRes val Share: Int = R.drawable.oui_share_outline
    @DrawableRes val Delete: Int = R.drawable.oui_delete_outline
    @DrawableRes val Favorite: Int = R.drawable.oui_heart_outline
    @DrawableRes val FavoriteFilled: Int = R.drawable.oui_heart
    @DrawableRes val Info: Int = R.drawable.oui_info
    @DrawableRes val Close: Int = R.drawable.oui_close
    @DrawableRes val Lock: Int = R.drawable.oui_lock_outline
    @DrawableRes val People: Int = R.drawable.oui_contact_outline
    @DrawableRes val Location: Int = R.drawable.oui_location_outline
    @DrawableRes val Video: Int = R.drawable.oui_video
    @DrawableRes val Camera: Int = R.drawable.oui_camera_outline
    @DrawableRes val Filter: Int = R.drawable.oui_list_filter
    @DrawableRes val Sort: Int = R.drawable.oui_list_sort
    @DrawableRes val SparkleAi: Int = R.drawable.oui_ai
    @DrawableRes val Clean: Int = R.drawable.oui_clear_outline
    @DrawableRes val GoToTop: Int = R.drawable.oui_arrow_up
    @DrawableRes val Check: Int = R.drawable.oui_selected
    @DrawableRes val Refresh: Int = R.drawable.oui_refresh
    @DrawableRes val Download: Int = R.drawable.oui_download
    @DrawableRes val ScreenCapture: Int = R.drawable.oui_ic_screen_capture
    @DrawableRes val SplitView: Int = R.drawable.oui_ic_split_view

    // ── Native One UI 9 multicolour Settings category discs (never tint) ──────
    @DrawableRes val CategoryDisplay: Int = R.drawable.oui_ic_category_display
    @DrawableRes val CategorySecurityPrivacy: Int = R.drawable.oui_ic_category_security_privacy
    @DrawableRes val CategoryUtilities: Int = R.drawable.oui_ic_category_utilities
    @DrawableRes val CategoryCapture: Int = R.drawable.oui_ic_category_capture
    @DrawableRes val CategoryMode: Int = R.drawable.oui_ic_category_mode
    @DrawableRes val CategoryAccessibility: Int = R.drawable.oui_ic_category_accessibility
    @DrawableRes val CategorySound: Int = R.drawable.oui_ic_category_sound
    @DrawableRes val CategoryConnections: Int = R.drawable.oui_ic_category_connections

    // ── Documented Fallback (absent from thatjoshguy67/oneui-icons) ───────────
    @DrawableRes val Map: Int = R.drawable.ic_ms_map                      // ONEUI-FALLBACK: map

    @Composable
    fun painter(@DrawableRes resId: Int): Painter = painterResource(resId)
}
