package com.mashle.app.domain.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FriendshipUtilsTest {

    @Test
    fun geraPairIdDeterministicoIndependenteDaOrdem() {
        assertEquals("aaa_zzz", FriendshipUtils.pairId("aaa", "zzz"))
        assertEquals("aaa_zzz", FriendshipUtils.pairId("zzz", "aaa"))
        assertEquals(listOf("aaa", "zzz"), FriendshipUtils.sortedParticipants("zzz", "aaa"))
    }

    @Test
    fun geraCheerIdEMantemEmojisPermitidos() {
        assertEquals("uid123_GOAL_50", FriendshipUtils.cheerId("uid123", "GOAL_50"))
        assertTrue("👏" in FriendshipUtils.ALLOWED_CHEER_EMOJIS)
        assertTrue("🔥" in FriendshipUtils.ALLOWED_CHEER_EMOJIS)
        assertTrue("💪" in FriendshipUtils.ALLOWED_CHEER_EMOJIS)
    }
}
