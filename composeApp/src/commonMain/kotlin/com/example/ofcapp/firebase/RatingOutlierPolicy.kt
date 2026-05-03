package com.example.ofcapp.firebase

/**
 * Gemeinsame Low-Ausreisser-Regel fuer Spielerbewertungen.
 *
 * Die Logik markiert nur deutlich niedrigere Bewertungen als ungueltig,
 * wenn ein stabiler oberer Bewertungs-Cluster vorhanden ist.
 */
object RatingOutlierPolicy {

    fun detectInvalidEntryKeys(entries: List<PlayerRatingEntry>): Set<String> {
        if (entries.isEmpty()) return emptySet()

        return entries
            .groupBy { it.pollId }
            .flatMap { (_, pollEntries) -> detectInvalidEntriesForPoll(pollEntries) }
            .toSet()
    }

    fun entryKey(entry: PlayerRatingEntry): String {
        return "${entry.pollId}_${entry.voterId}_${entry.createdAtMs}_${entry.rating}"
    }

    private fun detectInvalidEntriesForPoll(pollEntries: List<PlayerRatingEntry>): List<String> {
        if (pollEntries.size < MIN_OUTLIER_SAMPLE_SIZE) return emptyList()

        val topCluster = buildTopCluster(pollEntries)
        if (topCluster.size < MIN_TOP_CLUSTER_SIZE) return emptyList()

        val clusterRatings = topCluster.map { it.rating.toDouble() }
        val clusterMin = topCluster.minOf { it.rating }.toDouble()
        val clusterMedian = median(clusterRatings.sorted())
        val maxCluster = clusterRatings.maxOrNull() ?: return emptyList()
        val minCluster = clusterRatings.minOrNull() ?: return emptyList()
        val clusterSpread = maxCluster - minCluster

        if (clusterSpread > MAX_TOP_CLUSTER_SPREAD) return emptyList()

        return pollEntries
            .sortedBy { it.rating }
            .takeWhile { entry ->
                val gapToMedian = clusterMedian - entry.rating
                val gapToClusterMin = clusterMin - entry.rating
                gapToMedian >= MIN_GAP_TO_CLUSTER_MEDIAN && gapToClusterMin >= MIN_GAP_TO_CLUSTER_MIN
            }
            .map { entryKey(it) }
    }

    private fun buildTopCluster(entries: List<PlayerRatingEntry>): List<PlayerRatingEntry> {
        val sortedDesc = entries.sortedByDescending { it.rating }
        if (sortedDesc.isEmpty()) return emptyList()

        val topScore = sortedDesc.first().rating
        return sortedDesc.takeWhile { (topScore - it.rating) <= TOP_CLUSTER_WINDOW }
    }

    private fun median(values: List<Double>): Double {
        if (values.isEmpty()) return 0.0
        val middle = values.size / 2
        return if (values.size % 2 == 0) {
            (values[middle - 1] + values[middle]) / 2.0
        } else {
            values[middle]
        }
    }

    private const val MIN_OUTLIER_SAMPLE_SIZE = 4
    private const val MIN_TOP_CLUSTER_SIZE = 3
    private const val TOP_CLUSTER_WINDOW = 2
    private const val MAX_TOP_CLUSTER_SPREAD = 2.0
    private const val MIN_GAP_TO_CLUSTER_MEDIAN = 3.0
    private const val MIN_GAP_TO_CLUSTER_MIN = 2.0
}

