package app.onday.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalGroceryStore
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Work
import kotlin.math.abs

private val palette = listOf(
    Color(0xFF2F9E7A),
    Color(0xFFE0A106),
    Color(0xFFE07A8A),
    Color(0xFF3D8BFF),
    Color(0xFF7A6FF0),
    Color(0xFFD9782D),
    Color(0xFF4C9A6A),
    Color(0xFFC45C78),
)

fun categoryColor(key: String): Color = palette[abs(key.hashCode()) % palette.size]

fun categoryIcon(key: String): ImageVector = when (key) {
    "food" -> Icons.Filled.Restaurant
    "groceries" -> Icons.Filled.LocalGroceryStore
    "transport" -> Icons.Filled.DirectionsBus
    "rent" -> Icons.Filled.Home
    "phone" -> Icons.Filled.Phone
    "school" -> Icons.Filled.School
    "daily" -> Icons.Filled.ShoppingBag
    "social" -> Icons.Filled.ShoppingBag
    "medical" -> Icons.Filled.MedicalServices
    "allowance" -> Icons.Filled.Payments
    "wage" -> Icons.Filled.Work
    else -> Icons.Filled.Category
}
