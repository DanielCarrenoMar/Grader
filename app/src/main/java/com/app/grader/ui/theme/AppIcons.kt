package com.app.grader.ui.theme

import androidx.compose.ui.graphics.vector.ImageVector
import com.composables.icons.materialsymbols.MaterialSymbols
import com.composables.icons.materialsymbols.rounded.Add
import com.composables.icons.materialsymbols.rounded.Arrow_back
import com.composables.icons.materialsymbols.rounded.Bookmark
import com.composables.icons.materialsymbols.rounded.Check
import com.composables.icons.materialsymbols.rounded.Cloud_sync
import com.composables.icons.materialsymbols.rounded.Content_copy
import com.composables.icons.materialsymbols.rounded.Dark_mode
import com.composables.icons.materialsymbols.rounded.Delete
import com.composables.icons.materialsymbols.rounded.Download
import com.composables.icons.materialsymbols.rounded.Edit
import com.composables.icons.materialsymbols.rounded.Error
import com.composables.icons.materialsymbols.rounded.Favorite
import com.composables.icons.materialsymbols.rounded.Format_align_left
import com.composables.icons.materialsymbols.rounded.Help
import com.composables.icons.materialsymbols.rounded.History
import com.composables.icons.materialsymbols.rounded.Home
import com.composables.icons.materialsymbols.rounded.Info
import com.composables.icons.materialsymbols.rounded.Keyboard_arrow_down
import com.composables.icons.materialsymbols.rounded.Layers
import com.composables.icons.materialsymbols.rounded.Light_mode
import com.composables.icons.materialsymbols.rounded.List
import com.composables.icons.materialsymbols.rounded.Menu
import com.composables.icons.materialsymbols.rounded.Menu_book
import com.composables.icons.materialsymbols.rounded.More_vert
import com.composables.icons.materialsymbols.rounded.Palette
import com.composables.icons.materialsymbols.rounded.Restart_alt
import com.composables.icons.materialsymbols.rounded.School
import com.composables.icons.materialsymbols.rounded.Settings
import com.composables.icons.materialsymbols.rounded.Star
import com.composables.icons.materialsymbols.rounded.Star_half
import com.composables.icons.materialsymbols.rounded.Swap_horiz
import com.composables.icons.materialsymbols.rounded.Translate
import com.composables.icons.materialsymbols.rounded.Trending_down
import com.composables.icons.materialsymbols.rounded.Trending_up
import com.composables.icons.materialsymbols.rounded.Upload
import com.composables.icons.materialsymbols.rounded.Volume_off
import com.composables.icons.materialsymbols.rounded.Volume_up
import com.composables.icons.materialsymbols.rounded.Weight
import com.composables.icons.materialsymbols.roundedfilled.Edit as EditFilledIcon
import com.composables.icons.materialsymbols.roundedfilled.Layers as LayersFilledIcon
import com.composables.icons.materialsymbols.roundedfilled.List as ListFilledIcon
import com.composables.icons.materialsymbols.roundedfilled.Palette as PaletteFilledIcon
import com.composables.icons.materialsymbols.roundedfilled.Star as StarFilledIcon

object AppIcons {
    // Outlined (para elementos cliqueables / interactivos - color primary)
    val AlignStart: ImageVector get() = MaterialSymbols.Rounded.Format_align_left
    val ArrowLeft: ImageVector get() = MaterialSymbols.Rounded.Arrow_back
    val Menu: ImageVector get() = MaterialSymbols.Rounded.Menu
    val BookOpen: ImageVector get() = MaterialSymbols.Rounded.Menu_book
    val Bookmark: ImageVector get() = MaterialSymbols.Rounded.Bookmark
    val Check: ImageVector get() = MaterialSymbols.Rounded.Check
    val ChevronDown: ImageVector get() = MaterialSymbols.Rounded.Keyboard_arrow_down
    val Copy: ImageVector get() = MaterialSymbols.Rounded.Content_copy
    val Settings: ImageVector get() = MaterialSymbols.Rounded.Settings
    val MoreVertical: ImageVector get() = MaterialSymbols.Rounded.More_vert
    val GraduationCap: ImageVector get() = MaterialSymbols.Rounded.School
    val Exclamation: ImageVector get() = MaterialSymbols.Rounded.Error
    val Heart: ImageVector get() = MaterialSymbols.Rounded.Favorite
    val Home: ImageVector get() = MaterialSymbols.Rounded.Home
    val Info: ImageVector get() = MaterialSymbols.Rounded.Info
    val Languages: ImageVector get() = MaterialSymbols.Rounded.Translate
    val Layers: ImageVector get() = MaterialSymbols.Rounded.Layers
    val Moon: ImageVector get() = MaterialSymbols.Rounded.Dark_mode
    val Palette: ImageVector get() = MaterialSymbols.Rounded.Palette
    val Edit: ImageVector get() = MaterialSymbols.Rounded.Edit
    val Add: ImageVector get() = MaterialSymbols.Rounded.Add
    val Reset: ImageVector get() = MaterialSymbols.Rounded.Restart_alt
    val Question: ImageVector get() = MaterialSymbols.Rounded.Help
    val List: ImageVector get() = MaterialSymbols.Rounded.List
    val Round: ImageVector get() = MaterialSymbols.Rounded.Swap_horiz
    val Star: ImageVector get() = MaterialSymbols.Rounded.Star
    val StarHalf: ImageVector get() = MaterialSymbols.Rounded.Star_half
    val Sun: ImageVector get() = MaterialSymbols.Rounded.Light_mode
    val Delete: ImageVector get() = MaterialSymbols.Rounded.Delete
    val Download: ImageVector get() = MaterialSymbols.Rounded.Download
    val Upload: ImageVector get() = MaterialSymbols.Rounded.Upload
    val CloudSync: ImageVector get() = MaterialSymbols.Rounded.Cloud_sync
    val History: ImageVector get() = MaterialSymbols.Rounded.History
    val TrendingDown: ImageVector get() = MaterialSymbols.Rounded.Trending_down
    val TrendingUp: ImageVector get() = MaterialSymbols.Rounded.Trending_up
    val VolumeOn: ImageVector get() = MaterialSymbols.Rounded.Volume_up
    val VolumeOff: ImageVector get() = MaterialSymbols.Rounded.Volume_off
    val Weight: ImageVector get() = MaterialSymbols.Rounded.Weight

    // Filled / Solid (para elementos no cliqueables / informativos - color secondary)
    val PaletteFilled: ImageVector get() = MaterialSymbols.RoundedFilled.PaletteFilledIcon
    val LayersFilled: ImageVector get() = MaterialSymbols.RoundedFilled.LayersFilledIcon
    val EditFilled: ImageVector get() = MaterialSymbols.RoundedFilled.EditFilledIcon
    val ListFilled: ImageVector get() = MaterialSymbols.RoundedFilled.ListFilledIcon
    val StarFilled: ImageVector get() = MaterialSymbols.RoundedFilled.StarFilledIcon
}
