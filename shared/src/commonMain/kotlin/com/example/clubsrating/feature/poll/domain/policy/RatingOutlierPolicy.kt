package com.example.clubsrating.feature.poll.domain.policy

import com.example.clubsrating.feature.poll.domain.model.PlayerRatingEntry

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

    fun entryKey(entry: PlayerRatingEntry): String = "${entry.pollId}_${entry.voterId}_${entry.createdAtMs}_${entry.rating}"

    private fun detectInvalidEntriesForPoll(pollEntries: List<PlayerRatingEntry>): List<String> {
        if (pollEntries.size == THREE_VOTE_SAMPLE_SIZE) {
            return detectExtremeLowOutlierForThreeVotes(pollEntries)
        }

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

    private fun detectExtremeLowOutlierForThreeVotes(pollEntries: List<PlayerRatingEntry>): List<String> {
        val sortedByRating = pollEntries.sortedByDescending { it.rating }
        val high1 = sortedByRating[0]
        val high2 = sortedByRating[1]
        val low = sortedByRating[2]

        val topPairGap = high1.rating - high2.rating
        val lowGapFromTopPair = high2.rating - low.rating

        return if (
            topPairGap <= MAX_TOP_PAIR_GAP_FOR_THREE_VOTES &&
            lowGapFromTopPair >= MIN_LOW_GAP_FOR_THREE_VOTES
        ) {
            listOf(entryKey(low))
        } else {
            emptyList()
        }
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

    /**
     * Schwellwerte der Low-Ausreißer-Regel (nur nach unten, nie nach oben).
     *
     * Ziel der Regel:
     * - Offensichtlich zu niedrige Einzelbewertungen aus der Durchschnittsbildung ausnehmen,
     *   ohne die Originaldaten zu löschen.
     * - Nur dann eingreifen, wenn eine stabile "obere Mehrheit" erkennbar ist.
     *
     * Ablauf der Erkennung in Kurzform:
     * 1) Pro Umfrage (pollId) prüfen wir erst, ob genügend Stimmen vorliegen.
     * 2) Wir bilden einen Top-Cluster um die höchsten Werte.
     * 3) Nur wenn dieser Cluster stabil ist, markieren wir deutlich niedrigere Werte als Ausreißer.
     *
     * Bedeutung der einzelnen Parameter:
     * - MIN_OUTLIER_SAMPLE_SIZE
     *   Mindestanzahl an Stimmen innerhalb einer Umfrage.
     *   Unterhalb dieses Werts wird nichts ausgeschlossen, damit kleine Stichproben nicht
     *   überreagieren (z. B. 2-3 Stimmen).
     *
     * Sonderfall bei exakt 3 Stimmen:
     * - Es gibt eine gezielte Extreme-Low-Regel, um Muster wie 8,8,1 zu erfassen.
     * - Wenn zwei obere Werte eng beieinander liegen und der dritte Wert deutlich darunter liegt,
     *   wird der niedrige Wert als Ausreißer markiert.
     *
     * - MIN_TOP_CLUSTER_SIZE
     *   Mindestgröße des oberen Referenz-Clusters.
     *   Damit verhindern wir, dass ein einzelner hoher Wert alleine als "Wahrheit" gilt.
     *
     * - TOP_CLUSTER_WINDOW
     *   Punkt-Fenster relativ zum Top-Wert, das noch zum Top-Cluster gehört.
     *   Beispiel bei Top=8 und Window=2: Werte >=6 sind im Cluster (8,7,6).
     *
     * - MAX_TOP_CLUSTER_SPREAD
     *   Maximale erlaubte Spannweite (max-min) innerhalb des Top-Clusters.
     *   Ist der Top-Cluster selbst zu breit, interpretieren wir die Abstimmung als heterogen
     *   und schließen nichts aus.
     *
     * - MIN_GAP_TO_CLUSTER_MEDIAN
     *   Mindestabstand eines Kandidaten zum Median des Top-Clusters.
     *   Dieser Wert schützt das Zentrum der oberen Mehrheit.
     *
     * - MIN_GAP_TO_CLUSTER_MIN
     *   Mindestabstand eines Kandidaten zur unteren Cluster-Grenze.
     *   Dieser Wert ist die "harte Kante" gegen moderate Abweichungen nach unten.
     *
     * Wechselwirkungen (wichtig fürs Tuning):
     * - Höheres TOP_CLUSTER_WINDOW -> Cluster wird größer/toleranter, weniger Ausschlüsse.
     * - Höheres MAX_TOP_CLUSTER_SPREAD -> Cluster darf breiter sein, dadurch eher Ausschlüsse.
     * - Höheres MIN_GAP_TO_CLUSTER_MEDIAN oder MIN_GAP_TO_CLUSTER_MIN -> strengere Ausreißerregel,
     *   also weniger Bewertungen werden ausgeschlossen.
     *
     * Beispiel (aktuelles Tuning):
     * - 8,5,8,5,7 -> 5er bleiben eher gültig, wenn die harte Kante nicht erreicht ist.
     * - 10,10,10,3 -> 3 wird als klarer Low-Ausreißer markiert.
     * - 8,8,1 -> 1 wird bereits bei 3 Stimmen als extremer Low-Ausreißer markiert.
     */
    private const val MIN_OUTLIER_SAMPLE_SIZE = 4
    private const val THREE_VOTE_SAMPLE_SIZE = 3
    private const val MIN_TOP_CLUSTER_SIZE = 3
    private const val TOP_CLUSTER_WINDOW = 2
    private const val MAX_TOP_CLUSTER_SPREAD = 2.0
    private const val MIN_GAP_TO_CLUSTER_MEDIAN = 3.0
    private const val MIN_GAP_TO_CLUSTER_MIN = 3.0
    private const val MAX_TOP_PAIR_GAP_FOR_THREE_VOTES = 1
    private const val MIN_LOW_GAP_FOR_THREE_VOTES = 4
}
