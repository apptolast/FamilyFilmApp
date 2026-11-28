package com.apptolast.familyfilmapp.repositories.datasources

import com.google.firebase.Timestamp
import dev.gitlive.firebase.internal.decode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class FirestoreDtoDecodingTest {

    @Test
    fun `group lastUpdated stored as a Firestore Timestamp decodes to epoch millis`() {
        val dto = decode<GroupFirestoreDto>(
            mapOf("id" to "g1", "lastUpdated" to Timestamp(1_777_195_599L, 365_000_000)),
        )

        assertEquals(1_777_195_599_365L, dto.lastUpdated)
    }

    @Test
    fun `group lastUpdated stored as epoch millis decodes unchanged`() {
        val dto = decode<GroupFirestoreDto>(mapOf("id" to "g1", "lastUpdated" to 1_777_195_599_365L))

        assertEquals(1_777_195_599_365L, dto.lastUpdated)
    }

    @Test
    fun `group without lastUpdated decodes to null`() {
        val dto = decode<GroupFirestoreDto>(mapOf("id" to "g1"))

        assertNull(dto.lastUpdated)
    }

    @Test
    fun `user with an explicit null username decodes to null, not the string null`() {
        val dto = decode<UserFirestoreDto>(mapOf("id" to "u1", "username" to null, "usernameLower" to null))

        assertNull(dto.username)
        assertNull(dto.usernameLower)
    }
}
