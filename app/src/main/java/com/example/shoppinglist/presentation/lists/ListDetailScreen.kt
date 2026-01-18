package com.example.shoppinglist.presentation.list

import android.annotation.SuppressLint
import android.util.Log
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.example.shoppinglist.R
import com.example.shoppinglist.data.model.ItemDTO
import com.example.shoppinglist.ui.components.ItemCard
import com.example.shoppinglist.ui.components.ShoppingListButton
import com.example.shoppinglist.ui.components.ShoppingListTextField
import com.example.shoppinglist.presentation.auth.AuthViewModel
import com.example.shoppinglist.ui.components.ProgressIndicator
import com.example.shoppinglist.ui.components.ShoppingListDropdownMenu
import com.example.shoppinglist.ui.components.MenuItem
import com.example.shoppinglist.utils.ClipboardUtils
import com.example.shoppinglist.BuildConfig
import com.example.shoppinglist.data.model.ListDTO
import com.example.shoppinglist.utils.ImagePickerUtil
import com.google.accompanist.swiperefresh.SwipeRefresh
import com.google.accompanist.swiperefresh.SwipeRefreshIndicator
import com.google.accompanist.swiperefresh.rememberSwipeRefreshState

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape

import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Close
import androidx.compose.ui.layout.ContentScale

import coil.compose.AsyncImage

import java.io.File


enum class ItemFilter {
    ALL, ACTIVE, COMPLETED
}

@SuppressLint("StateFlowValueCalledInComposition")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListDetailScreen(
    listId: Long,
    navController: NavController,
    viewModel: DetailViewModel = hiltViewModel(),
    authViewModel: AuthViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var isAddingItem by remember { mutableStateOf(false) }
    // ДОБАВЛЕНО: Состояние для редактирования
    var editingItem by remember { mutableStateOf<ItemDTO?>(null) }
    var showLeaveConfirmation by remember { mutableStateOf(false) }
    var showDeleteConfirmation by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    var currentFilter by remember { mutableStateOf(ItemFilter.ALL) }
    var showFilterMenu by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val baseImageUrl = BuildConfig.BASE_URL.replace("/api/", "")
    val context = LocalContext.current

    Log.d("ListDetailScreen", "Current UI state: ${uiState::class.simpleName}")

    LaunchedEffect(listId) {
        Log.d("ListDetailScreen", "Loading list details for ID: $listId")
        viewModel.loadList(listId)
    }

    LaunchedEffect(listState.firstVisibleItemIndex) {
        if (uiState is ListUiState.Success) {
            val state = uiState as ListUiState.Success
            if (listState.firstVisibleItemIndex >= state.items.size - 3 && state.hasMorePages) {
                Log.d("ListDetailScreen", "Loading more items, current page: ${state.currentPage}")
                viewModel.loadMore()
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = uiState?.let { (it as? ListUiState.Success)?.list?.name } ?: stringResource(R.string.list_details),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold
                        )
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = stringResource(R.string.back)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White,
                    actionIconContentColor = Color.White
                ),
                actions = {
                    IconButton(onClick = { showFilterMenu = !showFilterMenu }) {
                        Icon(
                            imageVector = Icons.Default.FilterList,
                            contentDescription = "Фильтр",
                            tint = Color.White
                        )
                    }

                    ShoppingListDropdownMenu(
                        expanded = showFilterMenu,
                        onDismissRequest = { showFilterMenu = false },
                        menuItems = listOf(
                            MenuItem("Все элементы") {
                                currentFilter = ItemFilter.ALL
                                showFilterMenu = false
                            },
                            MenuItem("Активные") {
                                currentFilter = ItemFilter.ACTIVE
                                showFilterMenu = false
                            },
                            MenuItem("Завершенные") {
                                currentFilter = ItemFilter.COMPLETED
                                showFilterMenu = false
                            }
                        )
                    )

                    IconButton(onClick = { showMenu = !showMenu }) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "Меню",
                            tint = Color.White
                        )
                    }

                    ShoppingListDropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false },
                        menuItems = listOf(
                            MenuItem("Копировать код приглашения") {
                                val inviteCode = (uiState as? ListUiState.Success)?.list?.inviteCode
                                if (!inviteCode.isNullOrEmpty()) {
                                    ClipboardUtils.copyTextToClipboard(context, inviteCode, "invite code")
                                }
                                showMenu = false
                            },
                            MenuItem("Выйти из аккаунта") {
                                authViewModel.logout()
                                showMenu = false
                            }
                        )
                    )

                    if (uiState is ListUiState.Success) {
                        val state = uiState as ListUiState.Success
                        val currentUserEmail = authViewModel.authState.value.user?.email
                        val isOwner = state.list.owner?.email == currentUserEmail
                        if (isOwner) {
                            IconButton(onClick = { showDeleteConfirmation = true }) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = stringResource(R.string.delete_list),
                                    tint = Color.White
                                )
                            }
                        } else if (currentUserEmail != null) {
                            IconButton(onClick = { showLeaveConfirmation = true }) {
                                Icon(
                                    imageVector = Icons.Default.ExitToApp,
                                    contentDescription = stringResource(R.string.leave_list),
                                    tint = Color.White
                                )
                            }
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            // УЛУЧШЕНО: Анимированная FAB
            val scale by animateFloatAsState(
                targetValue = if (isAddingItem) 0.9f else 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow
                )
            )

            FloatingActionButton(
                onClick = { isAddingItem = true },
                containerColor = MaterialTheme.colorScheme.primary,
                elevation = FloatingActionButtonDefaults.elevation(8.dp),
                modifier = Modifier.scale(scale)
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = stringResource(R.string.add_item),
                    tint = Color.White
                )
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            SwipeRefresh(
                state = rememberSwipeRefreshState(isRefreshing = viewModel.isRefreshing.value),
                onRefresh = { viewModel.refresh() },
                indicator = { state, trigger ->
                    SwipeRefreshIndicator(
                        state = state,
                        refreshTriggerDistance = trigger,
                        backgroundColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.primary,
                    )
                }
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    when (val state = uiState) {
                        is ListUiState.Loading -> LoadingContent()
                        is ListUiState.Success -> {
                            val filteredItems = when (currentFilter) {
                                ItemFilter.ALL -> state.items
                                ItemFilter.ACTIVE -> state.items.filter { !it.isChecked }
                                ItemFilter.COMPLETED -> state.items.filter { it.isChecked }
                            }

                            ListContent(
                                items = filteredItems,
                                listState = listState,
                                hasMorePages = state.hasMorePages,
                                onItemAdded = { name, description ->
                                    viewModel.addItem(name, description)
                                    isAddingItem = false
                                },
                                onItemUpdated = { item ->
                                    viewModel.updateItem(item)
                                },
                                onItemDeleted = { itemId ->
                                    viewModel.deleteItem(itemId)
                                },
                                // ДОБАВЛЕНО: Callback для редактирования
                                onItemEdit = { item ->
                                    editingItem = item
                                },
                                onAddItemDismiss = {
                                    Log.d("ListDetailScreen", "Opening add item dialog from content")
                                    isAddingItem = true
                                },
                                isAddingItem = isAddingItem,
                                list = state.list,
                                navController = navController,
                                baseImageUrl = baseImageUrl,
                                currentFilter = currentFilter
                            )
                        }
                        is ListUiState.Error -> {
                            ErrorContent(message = state.message) {
                                Log.d("ListDetailScreen", "Retrying to load list")
                                viewModel.loadList(listId)
                            }
                        }
                        else -> {
                            EmptyContent(onAddItem = { isAddingItem = true })
                        }
                    }
                }
            }

            if (isAddingItem) {
                AddItemDialog(
                    onConfirm = { name, description, imageFile ->
                        if (imageFile != null) {
                            Log.d("ListDetailScreen", "Adding item with image")
                            viewModel.addItemWithImage(name, description, imageFile)
                        } else {
                            Log.d("ListDetailScreen", "Adding item without image")
                            viewModel.addItem(name, description)
                        }
                        isAddingItem = false
                    },
                    onDismiss = { isAddingItem = false }
                )
            }


            editingItem?.let { item ->
                EditItemDialog(
                    item = item,
                    onConfirm = { updatedItem ->
                        viewModel.updateItem(updatedItem)
                        editingItem = null
                    },
                    onDismiss = { editingItem = null }
                )
            }

            if (showLeaveConfirmation) {
                LeaveListConfirmationDialog(
                    onConfirm = {
                        showLeaveConfirmation = false
                        viewModel.leaveList {
                            navController.popBackStack()
                        }
                    },
                    onDismiss = { showLeaveConfirmation = false }
                )
            }

            if (showDeleteConfirmation) {
                DeleteListConfirmationDialog(
                    onConfirm = {
                        showDeleteConfirmation = false
                        viewModel.deleteList {
                            navController.popBackStack()
                        }
                    },
                    onDismiss = { showDeleteConfirmation = false }
                )
            }
        }
    }
}

@Composable
fun DeleteListConfirmationDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    TODO("Not yet implemented")
}

@Composable
fun LeaveListConfirmationDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    TODO("Not yet implemented")
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ListContent(
    items: List<ItemDTO>,
    listState: LazyListState,
    hasMorePages: Boolean,
    onItemAdded: (String, String?) -> Unit,
    onItemUpdated: (ItemDTO) -> Unit,
    onItemDeleted: (Long) -> Unit,
    onItemEdit: (ItemDTO) -> Unit,
    onAddItemDismiss: () -> Unit,
    isAddingItem: Boolean,
    list: ListDTO,
    navController: NavController,
    baseImageUrl: String,
    currentFilter: ItemFilter
) {
    Box(modifier = Modifier.fillMaxSize()) {
        if (items.isEmpty()) {
            val message = when (currentFilter) {
                ItemFilter.ALL -> "Список пуст. Добавьте первый элемент!"
                ItemFilter.ACTIVE -> "Нет активных элементов"
                ItemFilter.COMPLETED -> "Нет завершенных элементов"
            }

            EmptyContent(onAddItem = { onAddItemDismiss() }, message = message)
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                state = listState
            ) {
                item {
                    ListHeader(
                        list = list,
                        items = items,
                        baseImageUrl = baseImageUrl,
                        currentFilter = currentFilter
                    )
                }

                items(items, key = { it.id }) { item ->

                    AnimatedVisibility(
                        visible = true,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        ItemCard(
                            item = item,
                            onCheckedChange = { checked ->
                                val updatedItem = item.copy(isChecked = checked)
                                onItemUpdated(updatedItem)
                            },

                            onEditClick = { onItemEdit(item) },
                            onDeleteClick = { onItemDeleted(item.id) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp)
                                .animateItemPlacement(),
                            baseImageUrl = baseImageUrl
                        )
                    }
                }

                if (hasMorePages) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}


@Composable
private fun EditItemDialog(
    item: ItemDTO,
    onConfirm: (ItemDTO) -> Unit,
    onDismiss: () -> Unit
) {
    var itemName by remember { mutableStateOf(item.name) }
    var itemDescription by remember { mutableStateOf(item.description ?: "") }
    var error by remember { mutableStateOf("") }
    val enterItemNameError = stringResource(R.string.enter_item_name)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Редактировать элемент",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                ShoppingListTextField(
                    label = stringResource(R.string.item_name),
                    value = itemName,
                    onValueChange = {
                        itemName = it
                        error = ""
                    },
                    placeholder = stringResource(R.string.milk),
                    isError = error.isNotEmpty(),
                    errorMessage = error
                )
                ShoppingListTextField(
                    label = stringResource(R.string.description),
                    value = itemDescription,
                    onValueChange = {
                        itemDescription = it
                    },
                    placeholder = stringResource(R.string.two_liters),
                    multiline = true,
                    maxLines = 3
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (itemName.trim().isEmpty()) {
                        error = enterItemNameError
                    } else {
                        val updatedItem = item.copy(
                            name = itemName.trim(),
                            description = if (itemDescription.isBlank()) null else itemDescription.trim()
                        )
                        onConfirm(updatedItem)
                    }
                },
                enabled = itemName.trim().isNotEmpty()
            ) {
                Text("Сохранить")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}


@Composable
private fun ListHeader(
    list: ListDTO,
    items: List<ItemDTO>,
    baseImageUrl: String,
    currentFilter: ItemFilter
) {
    val checkedCount = items.count { it.isChecked }
    val totalCount = items.size
    val context = LocalContext.current

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = list.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )

                if (currentFilter != ItemFilter.ALL) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = MaterialTheme.shapes.small
                    ) {
                        Text(
                            text = when (currentFilter) {
                                ItemFilter.ACTIVE -> "Активные"
                                ItemFilter.COMPLETED -> "Завершенные"
                                else -> ""
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = MaterialTheme.shapes.small
                ) {
                    Text(
                        text = "Элементов: $totalCount",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            if (totalCount > 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Прогресс выполнения",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${(checkedCount * 100 / totalCount)}%",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                ProgressIndicator(
                    checkedCount = checkedCount,
                    totalCount = totalCount
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Выполнено: $checkedCount",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Осталось: ${totalCount - checkedCount}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Text(
                    text = "Список пуст. Добавьте первый элемент!",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.Medium
                    ),
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Divider(modifier = Modifier.padding(vertical = 4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Участники: ${list.members?.size ?: 1}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Владелец: ${list.owner.firstName ?: ""} ${list.owner.lastName ?: ""}".trim(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = "Создан: ${list.createdAt.substringBefore("T")}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (!list.inviteCode.isNullOrEmpty()) {
                Divider(modifier = Modifier.padding(vertical = 4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Код приглашения",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = list.inviteCode,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    IconButton(
                        onClick = {
                            ClipboardUtils.copyTextToClipboard(context, list.inviteCode, "invite code")
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = "Копировать код",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LoadingContent() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            CircularProgressIndicator(
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(48.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.loading_list),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun EmptyContent(
    onAddItem: () -> Unit = {},
    message: String = "Список пуст. Добавьте первый элемент!"
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.1f),
                        MaterialTheme.colorScheme.surface
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(32.dp)
        ) {
            Card(
                modifier = Modifier.size(80.dp),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(48.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.add_first_item),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(32.dp))
            ShoppingListButton(
                onClick = {
                    Log.d("EmptyContent", "Add item button clicked")
                    onAddItem()
                },
                text = stringResource(R.string.add_item),
                modifier = Modifier.fillMaxWidth(0.8f)
            )
        }
    }
}

@Composable
private fun ErrorContent(message: String, onRetry: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(32.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Error,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(64.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.loading_error),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(24.dp))
            ShoppingListButton(
                onClick = onRetry,
                text = stringResource(R.string.retry),
                buttonType = com.example.shoppinglist.ui.components.ButtonType.DANGER
            )
        }
    }
}

@Composable
private fun AddItemDialog(
    onConfirm: (String, String?, File?) -> Unit,
    onDismiss: () -> Unit
) {
    var itemName by remember { mutableStateOf("") }
    var itemDescription by remember { mutableStateOf("") }
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
    var error by remember { mutableStateOf("") }
    val context = LocalContext.current
    val enterItemNameError = stringResource(R.string.enter_item_name)

    // Launcher для выбора изображения
    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            selectedImageUri = uri
            Log.d("AddItemDialog", "Image selected: $uri")
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.add_item),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                // Название элемента
                ShoppingListTextField(
                    label = stringResource(R.string.item_name),
                    value = itemName,
                    onValueChange = {
                        itemName = it
                        error = ""
                    },
                    placeholder = stringResource(R.string.milk),
                    isError = error.isNotEmpty(),
                    errorMessage = error
                )
                // Описание
                ShoppingListTextField(
                    label = stringResource(R.string.description),
                    value = itemDescription,
                    onValueChange = {
                        itemDescription = it
                    },
                    placeholder = stringResource(R.string.two_liters),
                    multiline = true,
                    maxLines = 3
                )
                // Блок: Загрузка изображения
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Изображение (опционально)",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.Medium
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (selectedImageUri != null) {
                        // Предпросмотр выбранного изображения
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Box {
                                AsyncImage(
                                    model = selectedImageUri,
                                    contentDescription = "Выбранное изображение",
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(200.dp)
                                        .clickable { imagePickerLauncher.launch("image/*") },
                                    contentScale = ContentScale.Crop
                                )
                                // Кнопка удаления
                                Surface(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(8.dp),
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.9f)
                                ) {
                                    IconButton(
                                        onClick = {
                                            selectedImageUri = null
                                            Log.d("AddItemDialog", "Image removed")
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Удалить изображение",
                                            tint = Color.White
                                        )
                                    }
                                }
                            }
                        }
                        Text(
                            text = "Нажмите на изображение, чтобы заменить его",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {

                        OutlinedButton(
                            onClick = {

                                imagePickerLauncher.launch("image/*")
                                Log.d("AddItemDialog", "Opening image picker")
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp),
                            shape = MaterialTheme.shapes.medium,
                            border = BorderStroke(
                                width = 2.dp,
                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                            )
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AddPhotoAlternate,
                                    contentDescription = null,
                                    modifier = Modifier.size(48.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Выбрать изображение",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = FontWeight.Medium
                                    )
                                )
                            }
                        }
                        Text(
                            text = "Добавьте фото товара для удобного поиска (JPG, PNG, GIF)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.description_help_text),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (itemName.trim().isEmpty()) {
                        error = enterItemNameError
                    } else {
                        val descriptionOrNull = if (itemDescription.isBlank()) null else itemDescription.trim()
                        var imageFile: File? = null

                        if (selectedImageUri != null) {

                            imageFile = ImagePickerUtil.getFileFromUri(context, selectedImageUri!!)
                            if (imageFile == null) {
                                error = "Ошибка загрузки изображения. Попробуйте выбрать другое изображение."
                                return@Button
                            }

                            if (imageFile.length() > 5 * 1024 * 1024) { // 5MB limit
                                error = "Файл слишком большой. Максимальный размер - 5 МБ"
                                imageFile.delete()
                                return@Button
                            }
                        }

                        Log.d("AddItemDialog", "Confirming item: name=$itemName, hasImage=${imageFile != null}")
                        onConfirm(itemName.trim(), descriptionOrNull, imageFile)
                    }
                },
                enabled = itemName.trim().isNotEmpty()
            ) {
                Text(stringResource(R.string.add))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

