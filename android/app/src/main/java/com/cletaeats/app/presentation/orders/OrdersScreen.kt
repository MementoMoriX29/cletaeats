package com.cletaeats.app.presentation.orders

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.cletaeats.app.core.utils.UiState
import com.cletaeats.app.data.remote.dto.OrderSummaryDto
import com.cletaeats.app.presentation.components.CletaButton
import com.cletaeats.app.presentation.components.Cover
import com.cletaeats.app.presentation.components.EmptyState
import com.cletaeats.app.presentation.components.ErrorState
import com.cletaeats.app.presentation.components.MainBottomBar
import com.cletaeats.app.presentation.components.MainTab
import com.cletaeats.app.presentation.components.PageSpinner
import com.cletaeats.app.presentation.components.PageTitle
import com.cletaeats.app.presentation.components.SectionTitle
import com.cletaeats.app.presentation.components.StatusBadge
import com.cletaeats.app.presentation.components.dateTime
import com.cletaeats.app.presentation.components.isActiveStatus
import com.cletaeats.app.presentation.components.money
import com.cletaeats.app.ui.icons.Lucide
import com.cletaeats.app.ui.theme.Accent100
import com.cletaeats.app.ui.theme.Accent700
import com.cletaeats.app.ui.theme.Ink
import com.cletaeats.app.ui.theme.Ink2
import com.cletaeats.app.ui.theme.Ink3
import com.cletaeats.app.ui.theme.Line
import com.cletaeats.app.ui.theme.White

// Mis pedidos, igual que la web: los que están en curso arriba y los anteriores abajo.

@Composable
fun OrdersScreen(
    onOrderClick: (Int) -> Unit,
    onTab: (MainTab) -> Unit,
    viewModel: OrdersViewModel = viewModel()
) {
    val state by viewModel.orders.collectAsStateWithLifecycle()

    // Se actualiza cada vez que se vuelve a esta pestaña
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_RESUME) viewModel.load() }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }

    Scaffold(bottomBar = { MainBottomBar(MainTab.ORDERS, onTab) }, containerColor = White) { padding ->
        val orders = (state as? UiState.Success)?.data
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 32.dp, bottom = 80.dp)
        ) {
            item { PageTitle("Mis pedidos") }
            when {
                state is UiState.Error -> item { ErrorState(viewModel::retry, message = (state as UiState.Error).message) }
                orders == null -> item { PageSpinner() }
                orders.isEmpty() -> item {
                    EmptyState(
                        title = "Todavía no has pedido nada",
                        icon = Lucide.Receipt,
                        body = "Cuando hagas un pedido lo vas a poder seguir desde acá.",
                        action = { CletaButton("Ver restaurantes", { onTab(MainTab.HOME) }) },
                        modifier = Modifier.padding(top = 32.dp)
                    )
                }
                else -> {
                    val current = orders.filter { isActiveStatus(it.status) }
                    val past = orders.filter { !isActiveStatus(it.status) }
                    if (current.isNotEmpty()) {
                        item { SectionTitle("En curso", Modifier.padding(top = 24.dp)) }
                        itemsIndexed(current, key = { _, order -> order.id }) { index, order -> OrderRow(order, index > 0) { onOrderClick(order.id) } }
                    }
                    if (past.isNotEmpty()) {
                        item { SectionTitle("Anteriores", Modifier.padding(top = 32.dp)) }
                        itemsIndexed(past, key = { _, order -> order.id }) { index, order -> OrderRow(order, index > 0) { onOrderClick(order.id) } }
                    }
                }
            }
        }
    }
}

@Composable
private fun OrderRow(order: OrderSummaryDto, divider: Boolean, onClick: () -> Unit) {
    Column {
        if (divider) HorizontalDivider(color = Line)
        Row(
            Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Cover(
                order.restaurant.name,
                order.restaurant.category,
                order.restaurant.imageUrl,
                Modifier.size(56.dp).clip(RoundedCornerShape(12.dp)),
                showMonogram = false
            )
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        order.restaurant.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = Ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (order.status != "delivered") StatusBadge(order.status)
                }
                order.itemsSummary?.let {
                    Text(it, style = MaterialTheme.typography.bodyMedium, color = Ink2, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text("${dateTime(order.createdAt)}, ${money(order.total)}", style = MaterialTheme.typography.bodyMedium, color = Ink3)
            }
            if (order.status == "delivered" && !order.rated) {
                Row(
                    Modifier.clip(CircleShape).background(Accent100).padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Lucide.Star, contentDescription = null, tint = Accent700, modifier = Modifier.size(16.dp))
                    Text("Calificar", style = MaterialTheme.typography.labelLarge, color = Accent700)
                }
            } else {
                Icon(Lucide.ChevronRight, contentDescription = null, tint = Ink3, modifier = Modifier.size(20.dp))
            }
        }
    }
}
