package com.example.shoppinglist.presentation.navigation

import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.shoppinglist.presentation.auth.AuthViewModel
import com.example.shoppinglist.presentation.auth.LoginScreen
import com.example.shoppinglist.presentation.auth.RegisterScreen
import com.example.shoppinglist.presentation.lists.MyListsScreen
import com.example.shoppinglist.presentation.list.ListDetailScreen

@Composable
fun AppNavHost(
    startDestination: String = "login",
    navController: NavHostController = rememberNavController()
) {
    val authViewModel: AuthViewModel = hiltViewModel()
    val authState by authViewModel.authState.collectAsState()
    Log.d("AppNavHost", "=== RENDER STATE === isAuthenticated: ${authState.isAuthenticated}, isLoading: ${authState.isLoading}")

    // Определяем начальный экран на основе состояния аутентификации
    val actualStartDestination = if (authState.isAuthenticated) {
        Log.d("AppNavHost", "User is authenticated, starting at my_lists")
        "my_lists"
    } else {
        Log.d("AppNavHost", "User is not authenticated, starting at $startDestination")
        startDestination
    }

    NavHost(
        navController = navController,
        startDestination = actualStartDestination
    ) {
        authGraph(navController)
        mainGraph(navController, authViewModel)
    }
}

private fun NavGraphBuilder.authGraph(
    navController: NavHostController
) {
    composable("login") {
        Log.d("NavGraph", "Rendering login screen")
        val authViewModel: AuthViewModel = hiltViewModel()
        LoginScreen(
            onLoginSuccess = {},
            onNavigateToRegister = {
                Log.d("NavGraph", "Navigating to register")
                navController.navigate("register") {
                    launchSingleTop = true
                }
            }
        )
    }

    composable("register") {
        Log.d("NavGraph", "Rendering register screen")
        val authViewModel: AuthViewModel = hiltViewModel()
        RegisterScreen(
            onNavigateToLogin = {
                Log.d("NavGraph", "Navigating back to login")
                navController.popBackStack()
            }
        )
    }
}

private fun NavGraphBuilder.mainGraph(
    navController: NavHostController,
    authViewModel: AuthViewModel
) {
    composable("my_lists") {
        Log.d("NavGraph", "Rendering my_lists screen")
        val authState by authViewModel.authState.collectAsState()

        // Если пользователь не аутентифицирован, перенаправляем на логин
        LaunchedEffect(authState.isAuthenticated) {
            if (!authState.isAuthenticated) {
                Log.d("NavGraph", "User not authenticated, redirecting to login")
                navController.navigate("login") {
                    popUpTo(0) { inclusive = true }
                    launchSingleTop = true
                }
            }
        }

        if (authState.isAuthenticated) {
            MyListsScreen(
                navController = navController,
                authViewModel = authViewModel
            )
        }
    }

    composable(
        route = "list_detail/{listId}",
        arguments = listOf(
            androidx.navigation.navArgument("listId") {
                type = androidx.navigation.NavType.LongType
            }
        )
    ) { backStackEntry ->
        Log.d("NavGraph", "Rendering list_detail screen")
        val listId = backStackEntry.arguments?.getLong("listId") ?: 0L
        val authState by authViewModel.authState.collectAsState()


        LaunchedEffect(authState.isAuthenticated) {
            if (!authState.isAuthenticated) {
                Log.d("NavGraph", "User not authenticated, redirecting to login")
                navController.navigate("login") {
                    popUpTo(0) { inclusive = true }
                    launchSingleTop = true
                }
            }
        }

        if (authState.isAuthenticated && listId > 0) {
            ListDetailScreen(
                listId = listId,
                navController = navController,
                authViewModel = authViewModel
            )
        } else if (listId <= 0) {
            Log.e("NavGraph", "Invalid list ID: $listId")
            navController.popBackStack()
        }
    }
}