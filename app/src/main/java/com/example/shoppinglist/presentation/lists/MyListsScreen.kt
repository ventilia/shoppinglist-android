package com.example.shoppinglist.presentation.lists

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.example.shoppinglist.R
import com.example.shoppinglist.data.model.ListItemResponseDTO
import com.example.shoppinglist.ui.components.ListItemCard
import com.example.shoppinglist.ui.components.ShoppingListButton
import com.example.shoppinglist.ui.components.ShoppingListTextField
import com.example.shoppinglist.presentation.auth.AuthViewModel
import com.example.shoppinglist.ui.components.ShoppingListDropdownMenu
import com.example.shoppinglist.ui.components.MenuItem
import com.google.accompanist.swiperefresh.SwipeRefresh
import com.google.accompanist.swiperefresh.SwipeRefreshIndicator
import com.google.accompanist.swiperefresh.rememberSwipeRefreshState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyListsScreen(
    navController: NavController,
    viewModel: ListsViewModel = hiltViewModel(),
    authViewModel: AuthViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val isRefreshing by viewModel.isRefreshing.collectAsState()
    var isCreatingList by remember { mutableStateOf(false) }
    var isJoiningList by remember { mutableStateOf(false) }
    var showDeleteConfirmation by remember { mutableStateOf<Long?>(null) }
    var showMenu by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    Log.d("MyListsScreen", "Current UI state: ${uiState::class.simpleName}, isRefreshing: $isRefreshing")


    LaunchedEffect(viewModel) {
        viewModel.navigationEvent.collect { event ->
            when (event) {
                is ListsViewModel.NavigationEvent.NavigateToList -> {
                    Log.d("MyListsScreen", "Navigating to list: ${event.listId}")
                    navController.navigate("list_detail/${event.listId}")
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        Log.d("MyListsScreen", "Screen opened, refreshing lists")
        viewModel.refresh()
    }

    LaunchedEffect(listState.firstVisibleItemIndex) {
        if (uiState is ListsUiState.Success) {
            val state = uiState as ListsUiState.Success
            if (listState.firstVisibleItemIndex >= state.lists.size - 3 && state.hasMorePages) {
                Log.d("MyListsScreen", "Loading more lists, current page: ${state.currentPage}")
                viewModel.loadMore()
            }
        }
    }

    LaunchedEffect(authViewModel.authState.value.isAuthenticated) {
        if (!authViewModel.authState.value.isAuthenticated) {
            Log.d("MyListsScreen", "User logged out, navigating to login")
            navController.navigate("login") {
                popUpTo("my_lists") { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = stringResource(R.string.my_lists_title),
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold
                            )
                        )

                        if (uiState is ListsUiState.Success) {
                            val totalLists = (uiState as ListsUiState.Success).totalElements
                            Text(
                                text = "Всего списков: $totalLists",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                actions = {
                    IconButton(
                        onClick = { viewModel.refresh() },
                        enabled = !isRefreshing
                    ) {
                        if (isRefreshing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = stringResource(R.string.refresh)
                            )
                        }
                    }

                    IconButton(onClick = { isJoiningList = true }) {
                        Icon(
                            imageVector = Icons.Default.PersonAdd,
                            contentDescription = stringResource(R.string.join_list)
                        )
                    }

                    IconButton(onClick = { isCreatingList = true }) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = stringResource(R.string.create_list)
                        )
                    }

                    IconButton(
                        onClick = { showMenu = !showMenu },
                        modifier = Modifier.padding(start = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "Меню"
                        )
                    }

                    ShoppingListDropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false },
                        menuItems = listOf(
                            MenuItem("Выйти из аккаунта") {
                                authViewModel.logout()
                            }
                        )
                    )
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { isCreatingList = true },
                containerColor = MaterialTheme.colorScheme.primary,
                elevation = FloatingActionButtonDefaults.elevation(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = stringResource(R.string.create_list),
                    tint = Color.White
                )
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            SwipeRefresh(
                state = rememberSwipeRefreshState(isRefreshing = isRefreshing),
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
                        is ListsUiState.Loading -> {
                            if (!isRefreshing) {
                                LoadingContent()
                            }
                        }
                        is ListsUiState.Success -> {
                            if (state.lists.isEmpty()) {
                                EmptyContent(
                                    onCreateList = { isCreatingList = true },
                                    onJoinList = { isJoiningList = true }
                                )
                            } else {
                                ListsContent(
                                    lists = state.lists,
                                    listState = listState,
                                    hasMorePages = state.hasMorePages,
                                    onItemClick = { listId ->
                                        Log.d("MyListsScreen", "Item clicked: list ID $listId")
                                        navController.navigate("list_detail/$listId")
                                    },
                                    onDeleteList = { listId ->
                                        showDeleteConfirmation = listId
                                    }
                                )
                            }
                        }
                        is ListsUiState.Error -> {
                            ErrorContent(message = state.message) {
                                Log.d("MyListsScreen", "Retrying to load lists")
                                viewModel.loadLists(page = 0, clear = true)
                            }
                        }
                        else -> {
                            EmptyContent(
                                onCreateList = { isCreatingList = true },
                                onJoinList = { isJoiningList = true }
                            )
                        }
                    }
                }
            }

            if (isCreatingList) {
                CreateListDialog(
                    onConfirm = { name ->
                        viewModel.createList(name)
                        isCreatingList = false
                    },
                    onDismiss = { isCreatingList = false }
                )
            }
            if (isJoiningList) {
                JoinListDialog(
                    onConfirm = { code ->
                        viewModel.joinList(code)
                        isJoiningList = false
                    },
                    onDismiss = { isJoiningList = false }
                )
            }
            if (showDeleteConfirmation != null) {
                DeleteListConfirmationDialog(
                    listId = showDeleteConfirmation ?: 0L,
                    onConfirm = {
                        viewModel.deleteList(showDeleteConfirmation ?: 0L)
                        showDeleteConfirmation = null
                    },
                    onDismiss = { showDeleteConfirmation = null }
                )
            }
        }
    }
}

@Composable
private fun ListsContent(
    lists: List<ListItemResponseDTO>,
    listState: LazyListState,
    hasMorePages: Boolean,
    onItemClick: (Long) -> Unit,
    onDeleteList: (Long) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        state = listState,
        contentPadding = PaddingValues(bottom = 80.dp)
    ) {
        items(lists, key = { it.id }) { list ->
            ListItemCard(
                name = list.name,
                checkedCount = list.checkedCount,
                totalCount = list.totalCount,
                memberCount = list.memberCount ?: 1,
                inviteCode = list.inviteCode,
                createdAt = list.createdAt ?: "",
                isOwner = list.isOwner,
                onClick = { onItemClick(list.id) },
                onLongClick = { onDeleteList(list.id) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            )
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
                text = stringResource(R.string.loading_lists),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun EmptyContent(
    onCreateList: () -> Unit,
    onJoinList: () -> Unit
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
                modifier = Modifier.size(100.dp),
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
                        modifier = Modifier.size(56.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(32.dp))
            Text(
                text = stringResource(R.string.no_lists_yet),
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.create_first_list),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(40.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxWidth(0.9f)
            ) {
                ShoppingListButton(
                    onClick = onCreateList,
                    text = stringResource(R.string.create_list),
                    leadingIcon = Icons.Default.Add,
                    modifier = Modifier.weight(1f)
                )
                ShoppingListButton(
                    onClick = onJoinList,
                    text = stringResource(R.string.join_list),
                    leadingIcon = Icons.Default.PersonAdd,
                    buttonType = com.example.shoppinglist.ui.components.ButtonType.OUTLINE,
                    modifier = Modifier.weight(1f)
                )
            }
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
private fun CreateListDialog(
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var listName by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    val pleaseEnterListName = stringResource(R.string.please_enter_list_name)
    val listNameMinLength = stringResource(R.string.list_name_min_length)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.create_new_list),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                ShoppingListTextField(
                    label = stringResource(R.string.list_name),
                    value = listName,
                    onValueChange = {
                        listName = it
                        error = ""
                    },
                    placeholder = stringResource(R.string.weekly_groceries),
                    isError = error.isNotEmpty(),
                    errorMessage = error
                )
                Text(
                    text = stringResource(R.string.list_name_description),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        listName.trim().isEmpty() -> error = pleaseEnterListName
                        listName.trim().length < 3 -> error = listNameMinLength
                        else -> onConfirm(listName.trim())
                    }
                },
                enabled = listName.trim().length >= 3
            ) {
                Text(stringResource(R.string.create))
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
private fun JoinListDialog(
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var inviteCode by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    val inviteCodeLengthError = stringResource(R.string.invite_code_length_error)
    val invalidInviteCodeChars = stringResource(R.string.invalid_invite_code_chars)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.join_list),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                ShoppingListTextField(
                    label = stringResource(R.string.invite_code),
                    value = inviteCode,
                    onValueChange = {
                        inviteCode = it
                        error = ""
                    },
                    placeholder = "A1B2C3D4",
                    isError = error.isNotEmpty(),
                    errorMessage = error,
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                        keyboardType = androidx.compose.ui.text.input.KeyboardType.Text
                    )
                )
                Text(
                    text = stringResource(R.string.invite_code_description),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmedCode = inviteCode.trim()
                    when {
                        trimmedCode.length != 8 -> error = inviteCodeLengthError
                        !trimmedCode.matches(Regex("[A-Z0-9]{8}")) -> error = invalidInviteCodeChars
                        else -> onConfirm(trimmedCode)
                    }
                },
                enabled = inviteCode.trim().length == 8
            ) {
                Text(stringResource(R.string.join))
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
private fun DeleteListConfirmationDialog(
    listId: Long,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.delete_list)) },
        text = { Text(stringResource(R.string.delete_list_confirmation)) },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm()
                },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
            ) {
                Text(stringResource(R.string.delete))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}