package com.larr.expensetracker

import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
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

private data class Tab(
    val key: NavKey,
    val labelRes: Int,
    val icon: ImageVector
)

private val tabs = listOf(
    Tab(WalletKey, R.string.tab_home, Icons.Default.Home),
    Tab(ItemsKey, R.string.tab_items, Icons.AutoMirrored.Filled.List),
    Tab(RecordKey, R.string.tab_record, Icons.Default.Add),
    Tab(ReportsKey, R.string.tab_reports, Icons.Default.DateRange)
)

@Composable
fun AppNavigation() {
    val backStack = rememberNavBackStack(WalletKey)
    val currentKey = backStack.lastOrNull()

    Scaffold(
        bottomBar = {
            NavigationBar {
                tabs.forEach { tab ->
                    val label = stringResource(tab.labelRes)
                    NavigationBarItem(
                        selected = currentKey == tab.key,
                        onClick = {
                            if (currentKey != tab.key) {
                                backStack.remove(tab.key)
                                backStack.add(tab.key)
                            }
                        },
                        icon = { Icon(tab.icon, contentDescription = label) },
                        label = { Text(label) }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavDisplay(
            backStack = backStack,
            modifier = Modifier
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding),
            onBack = { if (backStack.size > 1) backStack.removeLastOrNull() },
            entryDecorators = listOf<NavEntryDecorator<Any>>(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator()
            ),
            entryProvider = entryProvider {
                entry<WalletKey> { WalletScreen() }
                entry<ItemsKey> { ItemScreen() }
                entry<RecordKey> { RecordScreen() }
                entry<ReportsKey> { ReportScreen() }
            }
        )
    }
}
