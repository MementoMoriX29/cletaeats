package com.cletaeats.app.presentation.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.cletaeats.app.ui.icons.Lucide
import com.cletaeats.app.ui.theme.Brand50
import com.cletaeats.app.ui.theme.Brand700
import com.cletaeats.app.ui.theme.Ink2
import com.cletaeats.app.ui.theme.Line
import com.cletaeats.app.ui.theme.White

/** Pestañas del cliente abajo, como en las apps de delivery (en la web están en el menú de la cuenta). */
enum class MainTab(val route: String, val label: String, val icon: ImageVector) {
    HOME("home", "Inicio", Lucide.House),
    ORDERS("orders", "Pedidos", Lucide.Receipt),
    ACCOUNT("account", "Cuenta", Lucide.UserRound)
}

@Composable
fun MainBottomBar(current: MainTab, onSelect: (MainTab) -> Unit) {
    Column {
        HorizontalDivider(color = Line)
        NavigationBar(containerColor = White, tonalElevation = 0.dp) {
            MainTab.entries.forEach { tab ->
                NavigationBarItem(
                    selected = tab == current,
                    onClick = { if (tab != current) onSelect(tab) },
                    icon = { Icon(tab.icon, contentDescription = null, modifier = Modifier.size(22.dp)) },
                    label = { Text(tab.label, style = MaterialTheme.typography.labelMedium) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Brand700,
                        selectedTextColor = Brand700,
                        indicatorColor = Brand50,
                        unselectedIconColor = Ink2,
                        unselectedTextColor = Ink2
                    )
                )
            }
        }
    }
}
