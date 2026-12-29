package com.filmex.app.screens
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.filled.Sort
import androidx.compose.runtime.saveable.rememberSaveable


import androidx.compose.foundation.lazy.grid.items as gridItems

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import coil.compose.rememberAsyncImagePainter
import coil.request.ImageRequest
import com.filmex.app.R
import com.filmex.app.data.model.FavoriteGroup
import com.filmex.app.data.model.FavoriteItem
import com.filmex.app.navigation.AppScreens
import com.filmex.app.utils.StorageUtils
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoritesScreen(navController: NavController) {
    var favorites by remember { mutableStateOf<List<FavoriteItem>>(emptyList()) }
    var groups by remember { mutableStateOf<List<FavoriteGroup>>(emptyList()) }
    var selectedGroup by remember { mutableStateOf<FavoriteGroup?>(null) }
    val context = LocalContext.current
    var showDeleteAllDialog by remember { mutableStateOf(false) }
    var showCreateGroupDialog by remember { mutableStateOf(false) }
    var showMoveToGroupDialog by remember { mutableStateOf(false) }
    var selectedItem by remember { mutableStateOf<FavoriteItem?>(null) }
    
    // Focus requesters for handling TV remote navigation
    val focusRequester = remember { FocusRequester() }
    val groupCardFocusRequester = remember { FocusRequester() }
    val favoritesCardFocusRequester = remember { FocusRequester() }
    
    // Load favorites and groups when screen is displayed
    LaunchedEffect(Unit) {
        val initial = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            StorageUtils.loadAllFavorites(context) to StorageUtils.loadAllFavoriteGroups(context)
        }
        favorites = initial.first
        groups = initial.second
        selectedGroup = groups.firstOrNull { it.isDefault } ?: groups.firstOrNull()
    }
    
    // Confirmation dialog for deleting all favorites
    if (showDeleteAllDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteAllDialog = false },
            title = { Text(androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_delete_all_favorites)) },
            text = { Text(androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_are_you_sure_you_want_to_delete_all_favorites_this_action_cannot_be_undone)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        StorageUtils.clearAllFavorites(context)
                        favorites = emptyList()
                        showDeleteAllDialog = false
                        // Show toast
                        android.widget.Toast.makeText(context, context.getString(com.filmex.app.R.string.message_all_favorites_deleted), android.widget.Toast.LENGTH_SHORT).show()
                    }
                ) {
                    Text(androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_delete))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeleteAllDialog = false }
                ) {
                    Text(androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_cancel))
                }
            }
        )
    }
    
    // Dialog for creating a new group
    if (showCreateGroupDialog) {
        var groupName by remember { mutableStateOf("") }
        
        AlertDialog(
            onDismissRequest = { showCreateGroupDialog = false },
            title = { Text(androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_create_new_playlist)) },
            text = {
                OutlinedTextField(
                    value = groupName,
                    onValueChange = { groupName = it },
                    label = { Text(androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_playlist_name)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true, // Prevent new lines
                    keyboardOptions = KeyboardOptions(
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            if (groupName.isNotBlank()) {
                                // Check if group with same name already exists
                                val existingGroup = groups.find { 
                                    it.name.equals(groupName, ignoreCase = true) && !it.isDefault
                                }
                                
                                if (existingGroup == null) {
                                    val newGroup = FavoriteGroup(
                                        id = UUID.randomUUID().toString(),
                                        name = groupName,
                                        isDefault = false
                                    )
                                    StorageUtils.saveFavoriteGroup(context, newGroup)
                                    groups = StorageUtils.loadAllFavoriteGroups(context)
                                    showCreateGroupDialog = false
                                    groupName = ""
                                    // Show success message
                                    android.widget.Toast.makeText(
                                        context, 
                                        context.getString(com.filmex.app.R.string.message_playlist_created_successfully),
                                        android.widget.Toast.LENGTH_SHORT
                                    ).show()
                                } else {
                                    // Show error message
                                    android.widget.Toast.makeText(
                                        context, 
                                        context.getString(com.filmex.app.R.string.message_a_playlist_with_this_name_already_exists),
                                        android.widget.Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        }
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (groupName.isNotBlank()) {
                            // Check if group with same name already exists
                            val existingGroup = groups.find { 
                                it.name.equals(groupName, ignoreCase = true) && !it.isDefault
                            }
                            
                            if (existingGroup == null) {
                                val newGroup = FavoriteGroup(
                                    id = UUID.randomUUID().toString(),
                                    name = groupName,
                                    isDefault = false
                                )
                                StorageUtils.saveFavoriteGroup(context, newGroup)
                                groups = StorageUtils.loadAllFavoriteGroups(context)
                                showCreateGroupDialog = false
                                groupName = ""
                                // Show success message
                                android.widget.Toast.makeText(
                                    context, 
                                    context.getString(com.filmex.app.R.string.message_playlist_created_successfully),
                                    android.widget.Toast.LENGTH_SHORT
                                ).show()
                            } else {
                                // Show error message
                                android.widget.Toast.makeText(
                                    context, 
                                    context.getString(com.filmex.app.R.string.message_a_playlist_with_this_name_already_exists),
                                    android.widget.Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    },
                    enabled = groupName.isNotBlank()
                ) {
                    Text(androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_create))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showCreateGroupDialog = false }
                ) {
                    Text(androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_cancel))
                }
            }
        )
    }
    
    // Dialog for renaming a group
    var showRenameGroupDialog by remember { mutableStateOf(false) }
    var groupToRename by remember { mutableStateOf<FavoriteGroup?>(null) }
    var newGroupName by remember { mutableStateOf("") }
    
    if (showRenameGroupDialog && groupToRename != null) {
        AlertDialog(
            onDismissRequest = { showRenameGroupDialog = false },
            title = { Text(androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_rename_playlist)) },
            text = {
                OutlinedTextField(
                    value = newGroupName,
                    onValueChange = { newGroupName = it },
                    label = { Text(androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_new_playlist_name)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            if (newGroupName.isNotBlank() && groupToRename != null) {
                                // Check if another group with same name already exists
                                val existingGroup = groups.find { 
                                    it.id != groupToRename!!.id && 
                                    it.name.equals(newGroupName, ignoreCase = true) && 
                                    !it.isDefault
                                }
                                
                                if (existingGroup == null) {
                                    val updatedGroup = groupToRename!!.copy(name = newGroupName)
                                    StorageUtils.saveFavoriteGroup(context, updatedGroup)
                                    groups = StorageUtils.loadAllFavoriteGroups(context)
                                    showRenameGroupDialog = false
                                    groupToRename = null
                                    newGroupName = ""
                                    // Show success message
                                    android.widget.Toast.makeText(
                                        context, 
                                        context.getString(com.filmex.app.R.string.message_playlist_renamed_successfully),
                                        android.widget.Toast.LENGTH_SHORT
                                    ).show()
                                } else {
                                    // Show error message
                                    android.widget.Toast.makeText(
                                        context, 
                                        context.getString(com.filmex.app.R.string.message_a_playlist_with_this_name_already_exists),
                                        android.widget.Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        }
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (newGroupName.isNotBlank() && groupToRename != null) {
                            // Check if another group with same name already exists
                            val existingGroup = groups.find { 
                                it.id != groupToRename!!.id && 
                                it.name.equals(newGroupName, ignoreCase = true) && 
                                !it.isDefault
                            }
                            
                            if (existingGroup == null) {
                                val updatedGroup = groupToRename!!.copy(name = newGroupName)
                                StorageUtils.saveFavoriteGroup(context, updatedGroup)
                                groups = StorageUtils.loadAllFavoriteGroups(context)
                                showRenameGroupDialog = false
                                groupToRename = null
                                newGroupName = ""
                                // Show success message
                                android.widget.Toast.makeText(
                                    context, 
                                    context.getString(com.filmex.app.R.string.message_playlist_renamed_successfully),
                                    android.widget.Toast.LENGTH_SHORT
                                ).show()
                            } else {
                                // Show error message
                                android.widget.Toast.makeText(
                                    context, 
                                    context.getString(com.filmex.app.R.string.message_a_playlist_with_this_name_already_exists),
                                    android.widget.Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    },
                    enabled = newGroupName.isNotBlank()
                ) {
                    Text(androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_rename))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { 
                        showRenameGroupDialog = false
                        groupToRename = null
                        newGroupName = ""
                    }
                ) {
                    Text(androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_cancel))
                }
            }
        )
    }
    
    // Dialog for deleting a group
    var showDeleteGroupDialog by remember { mutableStateOf(false) }
    var groupToDelete by remember { mutableStateOf<FavoriteGroup?>(null) }
    
    if (showDeleteGroupDialog && groupToDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteGroupDialog = false },
            title = { Text(androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_delete_playlist)) },
            text = { 
                Text(androidx.compose.ui.res.stringResource(com.filmex.app.R.string.confirm_playlist, groupToDelete!!.name))
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (groupToDelete != null) {
                            StorageUtils.removeFavoriteGroup(context, groupToDelete!!.id)
                            groups = StorageUtils.loadAllFavoriteGroups(context)
                            
                            // If the deleted group was the selected group, switch to default
                            if (selectedGroup?.id == groupToDelete!!.id) {
                                selectedGroup = groups.firstOrNull { it.isDefault }
                                favorites = StorageUtils.loadAllFavorites(context)
                            }
                            
                            showDeleteGroupDialog = false
                            groupToDelete = null
                            // Show success message
                            android.widget.Toast.makeText(
                                context, 
                                context.getString(com.filmex.app.R.string.message_playlist_deleted_successfully),
                                android.widget.Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                ) {
                    Text(androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_delete))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { 
                        showDeleteGroupDialog = false
                        groupToDelete = null
                    }
                ) {
                    Text(androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_cancel))
                }
            }
        )
    }
    
    // Dialog for moving item to groups (multi-select)
    if (showMoveToGroupDialog && selectedItem != null) {
        val item = selectedItem!!
        var selectedGroups by remember { mutableStateOf<List<String>>(emptyList()) }
        
        // Initialize selected groups
        LaunchedEffect(item) {
            val currentGroups = StorageUtils.getGroupsForFavorite(context, item.id, item.type)
            selectedGroups = currentGroups.map { it.id }
        }
        
        AlertDialog(
            onDismissRequest = { showMoveToGroupDialog = false },
            title = { Text(androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_select_playlists)) },
            text = {
                LazyColumn {
                    items(groups.filter { !it.isDefault }) { group ->
                        val isChecked = selectedGroups.contains(group.id)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedGroups = if (isChecked) {
                                        selectedGroups.filter { it != group.id }
                                    } else {
                                        selectedGroups + group.id
                                    }
                                }
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            androidx.compose.material3.Checkbox(
                                checked = isChecked,
                                onCheckedChange = { checked ->
                                    selectedGroups = if (checked) {
                                        selectedGroups + group.id
                                    } else {
                                        selectedGroups.filter { it != group.id }
                                    }
                                }
                            )
                            Text(
                                text = group.name,
                                modifier = Modifier.padding(start = 8.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        // Update group memberships
                        groups.filter { !it.isDefault }.forEach { group ->
                            if (selectedGroups.contains(group.id)) {
                                // Add to group if not already there
                                if (!StorageUtils.isFavoriteInGroup(context, group.id, item.id, item.type)) {
                                    StorageUtils.addFavoriteToGroup(context, group.id, item.id, item.type)
                                }
                            } else {
                                // Remove from group if it was there
                                if (StorageUtils.isFavoriteInGroup(context, group.id, item.id, item.type)) {
                                    StorageUtils.removeFavoriteFromGroup(context, group.id, item.id, item.type)
                                }
                            }
                        }
                        
                        // Refresh data
                        groups = StorageUtils.loadAllFavoriteGroups(context)
                        favorites = if (selectedGroup != null && !selectedGroup!!.isDefault) {
                            StorageUtils.getFavoritesInGroup(context, selectedGroup!!.id)
                        } else {
                            StorageUtils.loadAllFavorites(context)
                        }
                        
                        showMoveToGroupDialog = false
                    }
                ) {
                    Text(androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_save))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showMoveToGroupDialog = false }
                ) {
                    Text(androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_cancel))
                }
            }
        )
    }
    
    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        var tab by rememberSaveable { mutableStateOf(0) }
        var order by rememberSaveable { mutableStateOf(0) }
        var lists by rememberSaveable { mutableStateOf(false) }
        val visibleItems = remember(favorites, tab, order) {
            val filtered = favorites.filter { tab == 0 || it.type == if (tab == 1) "movie" else "series" }
            when (order) {
                1 -> filtered.sortedByDescending { it.imdb }
                2 -> filtered.sortedByDescending { it.year }
                else -> filtered
            }
        }
        // Top App Bar
        AnimatedVisibility(
            visible = true,
            enter = fadeIn(animationSpec = tween(300)) + slideInVertically(animationSpec = tween(300)),
            exit = fadeOut(animationSpec = tween(300)) + slideOutVertically(animationSpec = tween(300))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = selectedGroup?.takeUnless { it.isDefault }?.name ?: stringResource(R.string.favorites),
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.weight(1f)
                )
                
                // Create group button
                IconButton(
                    onClick = { showCreateGroupDialog = true },
                    modifier = Modifier
                        .size(48.dp)
                        .focusable()
                        .focusRequester(remember { FocusRequester() })
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_create_playlist),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                
                // Delete all button (only show if there are favorites)
                if (favorites.isNotEmpty()) {
                    IconButton(
                        onClick = { showDeleteAllDialog = true },
                        modifier = Modifier
                            .size(48.dp)
                            .focusable()
                            .focusRequester(remember { FocusRequester() })
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_delete_all),
                            tint = MaterialTheme.colorScheme.primary
                    )
                    }
                }
            }
        }
        
        FilmTabs(listOf(stringResource(R.string.fx_all), stringResource(R.string.movies),
            stringResource(R.string.series)), tab) { tab = it }
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.fx_count, com.filmex.app.utils.LanguageUtils.digits(visibleItems.size.toString())),
                Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
            TextButton({ order = (order + 1) % 3 }) {
                Icon(Icons.Default.Sort, stringResource(R.string.fx_sort))
                Text(stringResource(listOf(R.string.fx_original,R.string.fx_rating,R.string.fx_recent)[order]))
            }
            if (groups.size > 1) TextButton({ lists = !lists }) { Text(stringResource(R.string.fx_groups)) }
        }
        AnimatedVisibility(visible = lists && groups.size > 1) {
            Box(Modifier.padding(horizontal = 12.dp)) {
                    // Display groups as selectable chips
                    androidx.compose.foundation.lazy.LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)
                    ) {
                        items(groups) { group ->
                            Box {
                                var showGroupMenu by remember { mutableStateOf(false) }
                                
                                Card(
                                    modifier = Modifier
                                        .padding(vertical = 4.dp)
                                        .clickable {
                                            selectedGroup = group
                                            // Load favorites for this group
                                            favorites = if (group.isDefault) {
                                                StorageUtils.loadAllFavorites(context)
                                            } else {
                                                StorageUtils.getFavoritesInGroup(context, group.id)
                                            }
                                        }
                                        .focusable()
                                        .onKeyEvent { keyEvent ->
                                            when (keyEvent.key) {
                                                Key.Enter, Key.Spacebar -> {
                                                    selectedGroup = group
                                                    // Load favorites for this group
                                                    favorites = if (group.isDefault) {
                                                        StorageUtils.loadAllFavorites(context)
                                                    } else {
                                                        StorageUtils.getFavoritesInGroup(context, group.id)
                                                    }
                                                    true // Handled
                                                }
                                                else -> false // Let default handling occur
                                            }
                                        },
                                    shape = RoundedCornerShape(16.dp),
                                    elevation = CardDefaults.cardElevation(defaultElevation = if (selectedGroup?.id == group.id) 4.dp else 0.dp),
                                    colors = if (selectedGroup?.id == group.id) {
                                        CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                                    } else {
                                        CardDefaults.cardColors()
                                    }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(text = group.name)
                                        
                                        // Show menu icon for non-default groups
                                        if (!group.isDefault) {
                                            IconButton(
                                                onClick = { showGroupMenu = true },
                                                modifier = Modifier.size(24.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.MoreVert,
                                                    contentDescription = androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_group_options),
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                                
                                // Group menu for rename/delete options
                                DropdownMenu(
                                    expanded = showGroupMenu,
                                    onDismissRequest = { showGroupMenu = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text(androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_rename)) },
                                        onClick = {
                                            groupToRename = group
                                            newGroupName = group.name
                                            showRenameGroupDialog = true
                                            showGroupMenu = false
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_delete)) },
                                        onClick = {
                                            groupToDelete = group
                                            showDeleteGroupDialog = true
                                            showGroupMenu = false
                                        }
                                    )
                                }
                            }
                        }
                    }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        
        // Content
        AnimatedVisibility(
            visible = true,
            enter = fadeIn(animationSpec = tween(500)) + slideInVertically(animationSpec = tween(500, delayMillis = 200)),
            exit = fadeOut(animationSpec = tween(500)) + slideOutVertically(animationSpec = tween(500))
        ) {
            if (visibleItems.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(stringResource(R.string.ui_no_favorites_yet), Modifier.padding(18.dp),
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                // State variables for the confirmation dialog
                var showRemoveFavoriteDialog by remember { mutableStateOf(false) }
                var favoriteToRemove by remember { mutableStateOf<FavoriteItem?>(null) }
                
                // Confirmation dialog for removing from favorites
                if (showRemoveFavoriteDialog && favoriteToRemove != null) {
                    com.filmex.app.components.FilmexDialog(
                        title = androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_remove_from_favorites),
                        body = androidx.compose.ui.res.stringResource(com.filmex.app.R.string.confirm_favorite, favoriteToRemove!!.title),
                        dismiss = { showRemoveFavoriteDialog = false; favoriteToRemove = null },
                        confirm = {
                            StorageUtils.removeFavorite(context, favoriteToRemove!!.id, favoriteToRemove!!.type)
                            // Refresh the favorites list
                            favorites = if (selectedGroup != null && !selectedGroup!!.isDefault) {
                                StorageUtils.getFavoritesInGroup(context, selectedGroup!!.id)
                            } else {
                                StorageUtils.loadAllFavorites(context)
                            }
                            showRemoveFavoriteDialog = false
                            favoriteToRemove = null
                            // Show toast
                            android.widget.Toast.makeText(context, context.getString(com.filmex.app.R.string.message_removed_from_favorites), android.widget.Toast.LENGTH_SHORT).show()
                        }
                    )
                }
                
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .weight(1f)
                        .focusable()
                        .focusRequester(favoritesCardFocusRequester),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent)
                ) {
                    Column(modifier = Modifier.padding(4.dp)) {
                        androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
                            columns = androidx.compose.foundation.lazy.grid.GridCells.Adaptive(108.dp),
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(0.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(16.dp)
                        ) {
                            gridItems(visibleItems, key = { "${it.type}-${it.id}" }) { favorite ->
                                Column(Modifier.animateItem()) { FavoriteItemCard(
                                    favorite = favorite,
                                    onClick = {
                                        // Save the favorite to the appropriate database before navigating
                                        StorageUtils.saveFavoriteToDatabase(context, favorite)
                                        
                                        // Navigate to the appropriate screen based on type
                                        when (favorite.type) {
                                            "movie" -> {
                                                navController.navigate("${AppScreens.SingleMovie.route.replace("{movieId}", favorite.id.toString())}")
                                            }
                                            "series" -> {
                                                navController.navigate("${AppScreens.SingleSeries.route.replace("{seriesId}", favorite.id.toString())}")
                                            }
                                        }
                                    },
                                    onDelete = {
                                        favoriteToRemove = favorite
                                        showRemoveFavoriteDialog = true
                                    },
                                    onMoveToGroup = { item ->
                                        selectedItem = item
                                        showMoveToGroupDialog = true
                                    }
                                ) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FavoriteItemCard(
    favorite: FavoriteItem,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    onMoveToGroup: (FavoriteItem) -> Unit
) {
    Box(Modifier.fillMaxWidth().aspectRatio(.68f).clip(com.filmex.app.components.Cinema.corner).cinemaTap(onClick)) {
        coil.compose.AsyncImage(favorite.image, favorite.title, Modifier.matchParentSize(),
            error = androidx.compose.ui.res.painterResource(R.drawable.cover_stub),
            contentScale = androidx.compose.ui.layout.ContentScale.Crop)
        Box(Modifier.matchParentSize().background(androidx.compose.ui.graphics.Brush.verticalGradient(
            listOf(Color.Black.copy(.35f), Color.Transparent, Color.Black.copy(.7f)))))
        IconButton(onClick = onDelete, modifier = Modifier.align(Alignment.TopStart)) {
            Icon(Icons.Default.Favorite, stringResource(R.string.ui_remove_from_favorites), tint = Color(0xFFFF3548))
        }
        IconButton(onClick = { onMoveToGroup(favorite) }, modifier = Modifier.align(Alignment.TopEnd)) {
            Icon(Icons.Default.MoreVert, stringResource(R.string.ui_move_to_playlist), tint = Color.White)
        }
        if (favorite.imdb in .1..10.0) Text("★ " + com.filmex.app.utils.LanguageUtils.digits(favorite.imdb.toString()),
            Modifier.align(Alignment.BottomEnd).padding(7.dp), color = Color(0xFFFFCD50),
            style = MaterialTheme.typography.labelLarge)
    }
    Text(remember(favorite.title, favorite.description) { com.filmex.app.utils.localizedTitle(favorite.title, favorite.description) }, Modifier.padding(top = 6.dp).clickable(onClick = onClick),
        maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, style = MaterialTheme.typography.titleSmall)
    Text(listOfNotNull(favorite.year.takeIf { it > 0 }?.let { com.filmex.app.utils.LanguageUtils.digits(it.toString()) },
        favorite.genres.firstOrNull()?.title).joinToString(" • "), maxLines = 1,
        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant)
}
