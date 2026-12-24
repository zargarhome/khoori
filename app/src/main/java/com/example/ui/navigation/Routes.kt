package com.example.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Style
import androidx.compose.ui.graphics.vector.ImageVector

enum class MainTab(
    val route: String,
    val labelFa: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
) {
    HOME("home", "خانه", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    LEXICON("lexicon", "واژه‌نامه", Icons.AutoMirrored.Filled.MenuBook, Icons.AutoMirrored.Outlined.MenuBook, "nav_lexicon"),
    PRACTICE("practice", "تمرین", Icons.Filled.Style, Icons.Outlined.Style, "nav_practice"),
    STORIES("stories", "داستان‌ها", Icons.Filled.AutoStories, Icons.Outlined.AutoStories, "nav_stories"),
    GRAMMAR("grammar", "دستور", Icons.Filled.School, Icons.Outlined.School, "nav_grammar"),
}
