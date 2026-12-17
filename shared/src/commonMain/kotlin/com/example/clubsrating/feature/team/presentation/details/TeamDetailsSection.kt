package com.example.clubsrating.feature.team.presentation.details

/** Which part of the team management a screen shows. The team overview shows everything, the settings one part each. */
internal enum class TeamDetailsSection {
    ALL,
    MEMBERS,
    LEAVE,
    DELETE,
    ;

    val showsMembers: Boolean get() = this == ALL || this == MEMBERS
    val showsLeave: Boolean get() = this == ALL || this == LEAVE
    val showsDelete: Boolean get() = this == ALL || this == DELETE
}
