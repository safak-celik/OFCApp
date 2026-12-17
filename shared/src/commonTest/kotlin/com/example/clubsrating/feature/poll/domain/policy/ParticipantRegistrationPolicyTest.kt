package com.example.clubsrating.feature.poll.domain.policy

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ParticipantRegistrationPolicyTest {
    @Test
    fun namesMatchIgnoringCaseAndWhitespace() {
        assertTrue(ParticipantRegistrationPolicy.isRegistered("Alex M", listOf(" alex  m ")))
        assertTrue(ParticipantRegistrationPolicy.isRegistered("SAM", listOf("sam")))
        assertFalse(ParticipantRegistrationPolicy.isRegistered("Kim", listOf("Alex", "Sam")))
    }

    @Test
    fun registeredPlayersComeFirstAndBothGroupsAreAlphabetical() {
        assertEquals(
            listOf("alex", "Sam", "Jordan", "Kim"),
            ParticipantRegistrationPolicy.sorted(listOf("Kim", "Sam", "Jordan", "alex"), listOf("Sam", "Alex")),
        )
    }

    @Test
    fun withoutRegisteredPlayersTheListIsSimplyAlphabetical() {
        assertEquals(listOf("Alex", "Kim", "Sam"), ParticipantRegistrationPolicy.sorted(listOf("Sam", "Alex", "Kim"), emptyList()))
    }
}
