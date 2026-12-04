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

    @Test
    fun ordenaRankingDeConstanciaPorSequenciaEDesempatePorConquistas() {
        val friendA = FriendRelation(
            pairId = "me_a",
            friendUid = "a",
            friendProfile = SocialProfile(
                uid = "a",
                username = "ana",
                displayName = "Ana",
                currentStreakDays = 10,
                unlockedAchievementIds = listOf("FIRST_WEIGHT", "STREAK_7")
            ),
            status = FriendshipStatus.ACCEPTED,
            isIncomingRequest = false,
            updatedAtEpochMillis = 1L
        )
        val friendB = FriendRelation(
            pairId = "me_b",
            friendUid = "b",
            friendProfile = SocialProfile(
                uid = "b",
                username = "bruno",
                displayName = "Bruno",
                currentStreakDays = 5,
                unlockedAchievementIds = listOf("FIRST_WEIGHT", "WEIGHT_5", "STREAK_3")
            ),
            status = FriendshipStatus.ACCEPTED,
            isIncomingRequest = false,
            updatedAtEpochMillis = 2L
        )

        val ranking = FriendshipUtils.buildConsistencyRanking(
            myUid = "me",
            myDisplayName = "Alisson",
            myUsername = "alisson",
            myAvatarColorIndex = 0,
            myStreakDays = 5,
            myUnlockedCount = 6,
            acceptedFriends = listOf(friendA, friendB)
        )

        assertEquals(listOf("a", "me", "b"), ranking.map { it.uid })
        assertEquals(listOf(1, 2, 3), ranking.map { it.rank })
        assertTrue(ranking[1].isCurrentUser)
    }
}
