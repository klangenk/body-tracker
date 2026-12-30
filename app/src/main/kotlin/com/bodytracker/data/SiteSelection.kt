package com.bodytracker.data

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.Serializable

/** What the user wants to measure. Both sets hold [BodySite.parts], never single sides. */
data class SiteSelection(
    val chosen: Set<BodySite> = BodySite.parts.toSet(),
    /** Measured left and right; remembered while the part itself isn't chosen. */
    val split: Set<BodySite> = emptySet()
) : Serializable {

    /** The sites to measure, from top to bottom. */
    val sites: List<BodySite>
        get() = BodySite.entries.filter { site ->
            val part = site.part ?: site
            part in chosen && (part in split) == (site.part != null)
        }
}

class SiteSelectionStore(context: Context) {

    private val prefs = context.getSharedPreferences("body_sites", Context.MODE_PRIVATE)

    private val _selection = MutableStateFlow(
        SiteSelection().let { default ->
            SiteSelection(
                // Without any there would be nothing to measure
                chosen = read(KEY_CHOSEN)?.ifEmpty { null } ?: default.chosen,
                split = read(KEY_SPLIT) ?: default.split
            )
        }
    )
    val selection: StateFlow<SiteSelection> = _selection.asStateFlow()

    fun set(selection: SiteSelection) {
        prefs.edit {
            putStringSet(KEY_CHOSEN, selection.chosen.map { it.key }.toSet())
            putStringSet(KEY_SPLIT, selection.split.map { it.key }.toSet())
        }
        _selection.value = selection
    }

    private fun read(key: String): Set<BodySite>? =
        prefs.getStringSet(key, null)?.mapNotNull(BodySite::fromKey)?.toSet()

    private companion object {
        const val KEY_CHOSEN = "chosen"
        const val KEY_SPLIT = "split"
    }
}
