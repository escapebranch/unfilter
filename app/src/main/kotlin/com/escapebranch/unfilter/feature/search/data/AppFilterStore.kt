package com.escapebranch.unfilter.feature.search.data

import com.escapebranch.unfilter.engine.AppCategory
import com.escapebranch.unfilter.engine.DeviceApp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

object TechStacks {
    const val ALL = "All"
    const val ANDROID = "Android"
    const val FLUTTER = "Flutter"
    const val REACT_NATIVE = "React Native"
    const val KOTLIN = "Kotlin"
    const val JAVA = "Java"
    const val IONIC = "Ionic"
    const val XAMARIN = "Xamarin"
    const val JETPACK = "Jetpack"
    const val UNITY = "Unity"
    const val CORDOVA = "Cordova"
    const val CAPACITOR = "Capacitor"
    const val GODOT = "Godot"
    const val NATIVE_SCRIPT = "NativeScript"
}

@Singleton
class AppFilterStore @Inject constructor() {
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow<AppCategory?>(null)
    val selectedCategory: StateFlow<AppCategory?> = _selectedCategory.asStateFlow()

    private val _selectedTechStack = MutableStateFlow<String?>(null)
    val selectedTechStack: StateFlow<String?> = _selectedTechStack.asStateFlow()

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun clearSearchQuery() {
        _searchQuery.value = ""
    }

    fun setCategory(category: AppCategory?) {
        _selectedCategory.value = category
    }

    fun setTechStack(stack: String?) {
        _selectedTechStack.value = stack
    }

    fun filterApps(
        apps: List<DeviceApp>,
        query: String = "",
        category: AppCategory? = _selectedCategory.value,
        techStack: String? = _selectedTechStack.value,
    ): List<DeviceApp> {
        val q = query.trim().lowercase()
        return apps.filter { app ->
            val matchesQuery = q.isEmpty() ||
                app.appName.lowercase().contains(q) ||
                app.packageName.lowercase().contains(q) ||
                app.stack.lowercase().contains(q)

            val matchesCategory = category == null || app.category == category

            val matchesStack = when {
                techStack == null || techStack == TechStacks.ALL -> true
                techStack == TechStacks.ANDROID -> app.stack in listOf("Java", "Kotlin", "Android")
                else -> app.stack.equals(techStack, ignoreCase = true)
            }

            matchesQuery && matchesCategory && matchesStack
        }
    }
}
