package com.example.clubsrating.domain.model.teamcalendar

data class TeamCalendarReactions(val likes: List<String>, val dislikes: List<String>)

fun toggleTeamCalendarReaction(
    likes: List<String>,
    dislikes: List<String>,
    userId: String,
    reaction: TeamReactionType,
): TeamCalendarReactions = when (reaction) {
    TeamReactionType.LIKE -> {
        val updatedLikes = if (userId in likes) likes.filterNot { it == userId } else likes + userId
        TeamCalendarReactions(updatedLikes, dislikes.filterNot { it == userId })
    }
    TeamReactionType.DISLIKE -> {
        val updatedDislikes = if (userId in dislikes) dislikes.filterNot { it == userId } else dislikes + userId
        TeamCalendarReactions(likes.filterNot { it == userId }, updatedDislikes)
    }
}
