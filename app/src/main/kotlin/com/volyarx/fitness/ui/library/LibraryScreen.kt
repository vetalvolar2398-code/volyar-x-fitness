package com.volyarx.fitness.ui.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.volyarx.fitness.AppContainer
import com.volyarx.fitness.R
import com.volyarx.fitness.core.model.AnimationStatus
import com.volyarx.fitness.core.model.Difficulty
import com.volyarx.fitness.core.model.Exercise
import com.volyarx.fitness.core.model.Muscle
import com.volyarx.fitness.ui.components.Pill
import com.volyarx.fitness.ui.components.VxCard
import com.volyarx.fitness.ui.label
import com.volyarx.fitness.ui.theme.LocalAppLanguage
import com.volyarx.fitness.ui.theme.VX
import com.volyarx.fitness.ui.trainer.Motions
import com.volyarx.fitness.ui.trainer.TrainerView
import kotlinx.coroutines.launch

data class LibraryFilter(
    val query: String = "",
    val muscle: Muscle? = null,
    val difficulty: Difficulty? = null,
    val bells: Int? = null,
    val favoritesOnly: Boolean = false,
    val readyOnly: Boolean = false,
)

fun filterExercises(all: List<Exercise>, f: LibraryFilter, favorites: Set<String>, lang: com.volyarx.fitness.core.model.AppLanguage): List<Exercise> {
    val q = f.query.trim().lowercase()
    return all.filter { e ->
        (q.isEmpty() || e.name(lang).lowercase().contains(q) || e.nameEn.lowercase().contains(q) || e.nameRu.lowercase().contains(q)) &&
            (f.muscle == null || f.muscle in e.allMuscles) &&
            (f.difficulty == null || e.difficulty == f.difficulty) &&
            (f.bells == null || e.equipmentCount == f.bells) &&
            (!f.favoritesOnly || e.id in favorites) &&
            (!f.readyOnly || e.animationStatus == AnimationStatus.READY)
    }.sortedWith(compareBy<Exercise> { if (it.animationStatus == AnimationStatus.READY) 0 else 1 }.thenBy { it.difficulty.level }.thenBy { it.name(lang) })
}

@Composable
fun LibraryScreen(c: AppContainer, onOpen: (String) -> Unit) {
    val lang = LocalAppLanguage.current
    val favorites by c.favorites.ids.collectAsStateWithLifecycle(emptySet())
    var query by rememberSaveable { mutableStateOf("") }
    var filter by remember { mutableStateOf(LibraryFilter()) }
    val f = filter.copy(query = query)
    val list = remember(f, favorites, lang) { filterExercises(c.library.all, f, favorites, lang) }
    val scope = rememberCoroutineScope()
    val chipColors = FilterChipDefaults.filterChipColors(selectedContainerColor = VX.Lime, selectedLabelColor = VX.Black)

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Text(stringResource(R.string.tab_library), style = MaterialTheme.typography.headlineMedium)
            Text(stringResource(R.string.library_counts, c.library.all.size, c.library.workoutReady.size), color = VX.TextSecondary, style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), placeholder = { Text(stringResource(R.string.search)) },
                leadingIcon = { Icon(Icons.Filled.Search, null) }, singleLine = true, shape = RoundedCornerShape(16.dp))
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item { FilterChip(filter.readyOnly, { filter = filter.copy(readyOnly = !filter.readyOnly) }, { Text(stringResource(R.string.filter_animated)) }, colors = chipColors) }
                item { FilterChip(filter.favoritesOnly, { filter = filter.copy(favoritesOnly = !filter.favoritesOnly) }, { Text(stringResource(R.string.filter_favorites)) }, colors = chipColors) }
                items(Difficulty.entries) { d -> FilterChip(filter.difficulty == d, { filter = filter.copy(difficulty = if (filter.difficulty == d) null else d) }, { Text(d.label(lang)) }, colors = chipColors) }
                items(listOf(0, 1, 2)) { b ->
                    FilterChip(filter.bells == b, { filter = filter.copy(bells = if (filter.bells == b) null else b) },
                        { Text(stringResource(when (b) { 0 -> R.string.bells_0; 1 -> R.string.bells_1; else -> R.string.bells_2 })) }, colors = chipColors)
                }
            }
            Spacer(Modifier.height(4.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(Muscle.entries) { m -> FilterChip(filter.muscle == m, { filter = filter.copy(muscle = if (filter.muscle == m) null else m) }, { Text(m.label(lang)) }, colors = chipColors) }
            }
        }
        if (list.isEmpty()) item { Text(stringResource(R.string.nothing_found), color = VX.TextSecondary, modifier = Modifier.padding(24.dp)) }
        items(list, key = { it.id }) { e ->
            ExerciseRow(e, e.id in favorites, onClick = { onOpen(e.id) }, onFavorite = { scope.launch { c.favorites.toggle(e.id, e.id in favorites) } })
        }
    }
}

@Composable
fun ExerciseRow(e: Exercise, favorite: Boolean, onClick: () -> Unit, onFavorite: (() -> Unit)? = null, trailing: (@Composable () -> Unit)? = null) {
    val lang = LocalAppLanguage.current
    VxCard(Modifier.fillMaxWidth(), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(72.dp).clip(RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
                val m = Motions.forAsset(e.animationAsset)
                if (m != null && e.animationStatus == AnimationStatus.READY) TrainerView(m, Modifier.size(72.dp), playing = false, fixedPhase = 0.4f, highlighted = e.primaryMuscles.toSet())
                else {
                    Box(Modifier.size(72.dp).clip(RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.HourglassEmpty, null, tint = VX.TextSecondary)
                    }
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(e.name(lang), fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(e.primaryMuscles.take(3).joinToString { it.label(lang) }, color = VX.TextSecondary, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Pill(e.difficulty.label(lang), color = when (e.difficulty) { Difficulty.BEGINNER -> VX.Lime; Difficulty.INTERMEDIATE -> VX.Warning; Difficulty.ADVANCED -> VX.Error }, filled = true)
                    if (e.animationStatus != AnimationStatus.READY) Pill(stringResource(R.string.animation_pending))
                }
            }
            if (trailing != null) trailing()
            else if (onFavorite != null) IconButton(onClick = onFavorite) {
                Icon(if (favorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder, stringResource(R.string.favorite), tint = if (favorite) VX.Lime else VX.TextSecondary)
            }
        }
    }
}
