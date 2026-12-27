package com.example.data

import kotlin.math.min

/**
 * Multi-shop product search engine supporting product name, brand, category,
 * unit, alternative spellings (aliases), space/hyphen normalization, and fuzzy edit distance.
 */
object ProductSearchEngine {

    fun normalize(raw: String): String =
        raw.lowercase().replace(Regex("[^a-z0-9\\s]"), " ").replace(Regex("\\s+"), " ").trim()

    private fun compact(raw: String): String =
        raw.lowercase().replace(Regex("[^a-z0-9]"), "")

    fun searchAndFilter(
        inventory: List<ShopInventory>,
        shopsById: Map<String, Shop>,
        userLocation: GeoLocationState,
        query: String,
        radiusKm: Int,
        availabilityFilter: AvailabilityStatus?,
        maxPrice: Double?,
        sortOption: ProductSortOption
    ): List<InventorySearchResult> {
        val normQuery = normalize(query)
        val compactQuery = compact(query)
        val queryTokens = normQuery.split(" ").filter { it.isNotBlank() }

        return inventory.mapNotNull { item ->
            val distanceKm = GeoUtils.haversineKm(
                userLocation.latitude,
                userLocation.longitude,
                item.shopLat,
                item.shopLng
            )
            if (distanceKm > radiusKm.toDouble()) return@mapNotNull null

            if (availabilityFilter != null && item.availabilityStatus != availabilityFilter.name) {
                return@mapNotNull null
            }
            if (maxPrice != null && item.price > maxPrice) {
                return@mapNotNull null
            }

            val score = if (normQuery.isBlank()) {
                50
            } else {
                computeMatchScore(item, normQuery, compactQuery, queryTokens)
            }
            if (normQuery.isNotBlank() && score <= 0) return@mapNotNull null

            val openNow = shopsById[item.shopId]?.openNow ?: true
            InventorySearchResult(
                inventory = item,
                distanceKm = distanceKm,
                matchScore = score,
                shopOpenNow = openNow
            )
        }.let { results ->
            when (sortOption) {
                ProductSortOption.NEAREST -> results.sortedWith(
                    compareBy<InventorySearchResult> { it.distanceKm }
                        .thenByDescending { it.matchScore }
                )
                ProductSortOption.LOWEST_PRICE -> results.sortedWith(
                    compareBy<InventorySearchResult> {
                        if (it.inventory.availabilityStatus == AvailabilityStatus.OUT_OF_STOCK.name) 1 else 0
                    }.thenBy { it.inventory.price }.thenBy { it.distanceKm }
                )
                ProductSortOption.RECENTLY_UPDATED -> results.sortedWith(
                    compareByDescending<InventorySearchResult> {
                        (it.inventory.lastUpdated ?: it.inventory.updatedAt)?.toDate()?.time ?: 0L
                    }.thenBy { it.distanceKm }
                )
            }
        }
    }

    private fun computeMatchScore(
        item: ShopInventory,
        normQuery: String,
        compactQuery: String,
        queryTokens: List<String>
    ): Int {
        val candidates = buildList {
            add(item.productName)
            add(item.brand)
            add(item.productCategoryName)
            add(item.unit)
            add("${item.brand} ${item.productName} ${item.unit}")
            addAll(item.aliases)
        }.filter { it.isNotBlank() }

        var bestScore = 0
        for (candidate in candidates) {
            val normCand = normalize(candidate)
            val compactCand = compact(candidate)
            if (normCand == normQuery || compactCand == compactQuery) {
                bestScore = maxOf(bestScore, 100)
            } else if (normCand.contains(normQuery) || compactCand.contains(compactQuery)) {
                bestScore = maxOf(bestScore, 80)
            }
        }

        // Token & fuzzy match across full searchable blob
        val allText = normalize(
            "${item.productName} ${item.brand} ${item.productCategoryName} ${item.unit} ${item.aliases.joinToString(" ")}"
        )
        val candTokens = allText.split(" ").filter { it.isNotBlank() }.distinct()

        if (queryTokens.isNotEmpty()) {
            var matchedTokens = 0
            for (qt in queryTokens) {
                val exactOrSub = candTokens.any { it.contains(qt) || qt.contains(it) }
                val fuzzy = !exactOrSub && qt.length >= 4 && candTokens.any { ct ->
                    ct.length >= 3 && levenshtein(qt, ct) <= if (qt.length <= 5) 1 else 2
                }
                if (exactOrSub) matchedTokens += 2
                else if (fuzzy) matchedTokens += 1
            }
            val tokenRatio = matchedTokens.toFloat() / (queryTokens.size * 2f)
            if (tokenRatio >= 0.5f) {
                bestScore = maxOf(bestScore, (tokenRatio * 70).toInt())
            }
        }
        return bestScore
    }

    private fun levenshtein(a: String, b: String): Int {
        if (a == b) return 0
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length
        val prev = IntArray(b.length + 1) { it }
        val curr = IntArray(b.length + 1)
        for (i in a.indices) {
            curr[0] = i + 1
            for (j in b.indices) {
                val cost = if (a[i] == b[j]) 0 else 1
                curr[j + 1] = min(min(curr[j] + 1, prev[j + 1] + 1), prev[j] + cost)
            }
            System.arraycopy(curr, 0, prev, 0, prev.size)
        }
        return prev[b.length]
    }
}
