package org.scanwhirl.app

import android.content.Context
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import org.scanwhirl.app.ui.AppText
import org.scanwhirl.app.ui.BottomNav
import org.scanwhirl.app.ui.BottomSheet
import org.scanwhirl.app.ui.Chip
import org.scanwhirl.app.ui.ConfirmDialog
import org.scanwhirl.app.ui.ListCard
import org.scanwhirl.app.ui.PrimaryButton
import org.scanwhirl.app.ui.SecondaryButton
import org.scanwhirl.app.ui.SheetItem
import org.scanwhirl.app.ui.Tokens
import org.scanwhirl.app.ui.TopBar
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.GregorianCalendar
import java.util.Locale

/**
 * Throw-away component gallery for the ADR-01 toolkit comparison. It is opened
 * directly by the lead's device checks, not from the product UI.
 */
class GalleryActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Tokens.COLOR_BG.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(Tokens.COLOR_BG.toArgb()),
        )
        setContent {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Tokens.COLOR_BG)
                    .safeDrawingPadding(),
            ) {
                Gallery(onBack = { finish() })
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Gallery(onBack: () -> Unit) {
    var sheetOpen by remember { mutableStateOf(false) }
    var dialogOpen by remember { mutableStateOf(false) }
    var selectedChip by remember { mutableStateOf(1) }

    val meta = stringResource(R.string.card_meta, remember { sampleDate() })
    val context = LocalContext.current
    val hindiName = remember(context) { hindiString(context, R.string.gallery_card_hindi_name) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                start = Tokens.DP_S3,
                top = Tokens.DP_S1,
                end = Tokens.DP_S3,
                bottom = Tokens.DP_S3,
            ),
        verticalArrangement = Arrangement.spacedBy(Tokens.DP_S3),
    ) {
        TopBar(
            title = stringResource(R.string.gallery_title),
            onBack = onBack,
        )

        SectionLabel(stringResource(R.string.section_buttons))
        PrimaryButton(
            label = stringResource(R.string.action_save),
            onClick = {},
        )
        SecondaryButton(
            label = stringResource(R.string.action_keep_editing),
            onClick = {},
        )
        PrimaryButton(
            label = stringResource(R.string.action_save),
            onClick = {},
            enabled = false,
            disabledReason = stringResource(R.string.reason_below_minimum),
        )

        SectionLabel(stringResource(R.string.section_chips))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Tokens.DP_S2),
            verticalArrangement = Arrangement.spacedBy(Tokens.DP_S2),
        ) {
            Chip(
                label = stringResource(R.string.chip_all),
                selected = selectedChip == 0,
                onClick = { selectedChip = 0 },
            )
            Chip(
                label = stringResource(R.string.chip_study),
                selected = selectedChip == 1,
                onClick = { selectedChip = 1 },
            )
            Chip(
                label = stringResource(R.string.chip_receipts),
                selected = selectedChip == 2,
                onClick = { selectedChip = 2 },
            )
        }

        SectionLabel(stringResource(R.string.section_list_cards))
        ListCard(
            name = stringResource(R.string.card_electricity),
            meta = meta,
            onOverflow = {},
        )
        ListCard(
            name = hindiName,
            meta = meta,
            onOverflow = {},
        )
        ListCard(
            name = stringResource(R.string.card_long),
            meta = meta,
            onOverflow = {},
        )

        SecondaryButton(
            label = stringResource(R.string.action_open_sheet),
            onClick = { sheetOpen = true },
        )
        SecondaryButton(
            label = stringResource(R.string.action_open_dialog),
            onClick = { dialogOpen = true },
        )

        BottomNav(
            onLibrary = {},
            onTools = {},
            onScan = { sheetOpen = true },
            onMe = {},
        )
    }

    if (sheetOpen) {
        BottomSheet(
            title = stringResource(R.string.sheet_title),
            items = listOf(
                SheetItem(
                    iconRes = R.drawable.scan,
                    label = stringResource(R.string.sheet_scan),
                ),
                SheetItem(
                    iconRes = R.drawable.import_page,
                    label = stringResource(R.string.sheet_import),
                ),
                SheetItem(
                    iconRes = R.drawable.id,
                    label = stringResource(R.string.sheet_id_card),
                ),
            ),
            onItemClick = { sheetOpen = false },
            onDismissRequest = { sheetOpen = false },
        )
    }

    if (dialogOpen) {
        ConfirmDialog(
            title = stringResource(R.string.dialog_title),
            body = stringResource(R.string.dialog_body),
            dismissLabel = stringResource(R.string.action_keep_editing),
            confirmLabel = stringResource(R.string.action_discard),
            onDismissRequest = { dialogOpen = false },
            onConfirm = { dialogOpen = false },
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    AppText(
        text = text,
        color = Tokens.COLOR_MUTED,
        fontSize = Tokens.SP_CAPTION,
        fontWeight = FontWeight.Medium,
    )
}

/**
 * Resolves a string through a Hindi (hi-IN) context, so sample data can come
 * from values-hi while the rest of the screen keeps the device locale. Reuse
 * this for any later Hindi string instead of writing Devanagari in code.
 */
internal fun hindiString(context: Context, resId: Int): String {
    val config = Configuration(context.resources.configuration)
    config.setLocale(Locale("hi", "IN"))
    val hindi = context.createConfigurationContext(config)
    return hindi.getString(resId)
}

/**
 * Fictional sample metadata date, written with the app-wide pattern and locale.
 */
private fun sampleDate(): String {
    val format = SimpleDateFormat("dd/MM/yyyy", Locale("en", "IN"))
    return format.format(GregorianCalendar(2026, Calendar.DECEMBER, 4).time)
}
