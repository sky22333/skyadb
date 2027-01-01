package com.sky22333.skyadb.ui.theme

import androidx.compose.ui.unit.dp

/**
 * Shared spacing and shape tokens following the Miuix OS4 layout rhythm.
 *
 * Page rhythm: 12dp side margin ([ScreenPadding]), 16dp card row inset ([CardInsidePadding]),
 * 12dp between groups ([SectionGap]), 10dp between stacked fields ([FieldGap]) and 12dp
 * between dialog rows ([DialogGap]).
 */
object AppDimens {
    /** Horizontal margin of cards and page content. */
    val ScreenPadding = 12.dp

    /** Vertical gap between groups (section card or action row) inside a page. */
    val SectionGap = 12.dp

    /** Horizontal and vertical inset owned by a card row. */
    val CardInsidePadding = 16.dp

    /** Gap between stacked text fields and their helper text. */
    val FieldGap = 10.dp

    /** Gap between rows inside a glass dialog or bottom sheet. */
    val DialogGap = 12.dp

    /** Corner radius of small inline controls (chips, history pills, compact keys). */
    val ControlRadius = 12.dp

    /** Small gap between inline controls such as quick action tiles. */
    val CompactGap = 8.dp

    /** Corner radius of grouped cards and tiles. */
    val CardRadius = 16.dp

    /** Corner radius of glass sheets and dialogs. */
    val SheetRadius = 28.dp

    val MaxContentWidth = 840.dp
}
