package br.com.fiocodex.app.data

fun requestCategories(categories: List<CategoryItem>): List<Pair<String, String>> {
    val active = categories.filterNot { it.archived }
    val children = active.filter { it.parent.isNotBlank() }.groupBy { it.parent }
    return active.filter { it.parent.isBlank() }.flatMap { root ->
        children[root.name].orEmpty().map { root.name to it.name }
            .ifEmpty { listOf(root.name to "") }
    }
}

fun ModelUsage.acceptsRequest(): Boolean =
    status.lowercase() !in setOf("unavailable", "offline", "quota_reached", "exhausted")
