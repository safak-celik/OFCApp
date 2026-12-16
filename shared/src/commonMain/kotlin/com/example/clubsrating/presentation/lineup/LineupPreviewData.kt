package com.example.clubsrating.presentation.lineup

internal fun previewLineupState(formation: LineupFormation = LineupFormation.F_4_2_3_1_WIDE): LineupViewState {
    val players =
        formation.fieldPositions.mapIndexed { index, position ->
            LineupPlayer(
                id = "preview-player-$index",
                name = listOf("Alex", "Sam", "Jordan", "Taylor", "Casey", "Morgan", "Jamie", "Robin", "Charlie", "Drew", "Riley")[index],
                position = position.positionId.label,
            )
        }
    return LineupViewState.empty().copy(
        availablePlayers = players,
        selectedFormation = formation,
        strikerFilter = LineupStrikerFilter.entries.first { it.count == formation.strikerCount },
        fieldPositions = formation.fieldPositions.mapIndexed { index, position -> position.positionId to players[index] }.toMap(),
        currentPlayerName = "Alex",
        isLoading = false,
        isHost = true,
        isEditable = true,
    )
}
