package com.larr.expensetracker

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import kotlinx.serialization.Serializable

@Serializable
data object ItemsKey : NavKey
@Serializable
data object RecordKey : NavKey
@Serializable
data object ReportsKey : NavKey

@Serializable
data object WalletKey : NavKey

private data class Tab(val key: NavKey, val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab(WalletKey, "Home", Icons.Default.Home),
    Tab(ItemsKey, "Items", Icons.AutoMirrored.Filled.List),
    Tab(RecordKey, "Record", Icons.Default.Add),
    Tab(ReportsKey, "Reports", Icons.Default.DateRange)
)

@Composable
fun AppNavigation() {
    val backStack = rememberNavBackStack(ItemsKey)
    val currentKey = backStack.lastOrNull()

    Scaffold(
        bottomBar = {
            NavigationBar {
                tabs.forEach { tab ->
                    NavigationBarItem(
                        selected = currentKey == tab.key,
                        onClick = {
                            if (currentKey != tab.key) {
                                backStack.remove(tab.key)
                                backStack.add(tab.key)
                            }

                        },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label) }
                    )
                }
            }
        }
    ) {
        innerPadding ->
        NavDisplay(
            backStack = backStack,
            modifier = Modifier.padding(innerPadding),
            onBack = {if(backStack.size > 1)backStack.removeLastOrNull()},
            entryDecorators =  listOf<NavEntryDecorator<Any>>(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator()
            ),
            entryProvider = entryProvider {
                entry<WalletKey> { WalletScreen() }
                entry<ItemsKey>{ItemScreenV2()}
                entry<RecordKey>{RecordScreen()}
                entry<ReportsKey>{PlaceholderScreen("Reports")}
            }
        )
    }
}

@Composable
private fun PlaceholderScreen(title: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(title, style = MaterialTheme.typography.titleLarge)
    }
}