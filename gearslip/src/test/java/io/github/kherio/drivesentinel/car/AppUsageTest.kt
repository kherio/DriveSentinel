package io.github.kherio.drivesentinel.car

import org.junit.Assert.assertEquals
import org.junit.Test

class AppUsageTest {
    private val day = 24L * 60 * 60 * 1000

    private fun uses(vararg opened: Pair<String, Long>) =
        opened.fold(emptyMap<String, Use>()) { map, (id, at) -> UsageRanking.record(map, id, at) }

    @Test fun `the app opened more often comes first`() {
        val map = uses("a" to 0L, "b" to 0L, "b" to day)
        assertEquals(listOf("b", "a"), UsageRanking.ranked(map, day))
    }

    @Test fun `recent use outweighs old use`() {
        val map = uses("old" to 0L, "old" to 0L, "old" to 0L, "new" to 90 * day, "new" to 90 * day)
        assertEquals(listOf("new", "old"), UsageRanking.ranked(map, 90 * day))
    }

    @Test fun `pins come first, then use, then the fallback, without repeats`() {
        val slots = UsageRanking.slots(
            pinned = listOf("pin"), ranked = listOf("gone", "pin", "used"), fallback = listOf("used", "spare", "extra"),
            count = 3,
        ) { it != "gone" }
        assertEquals(listOf("pin", "used", "spare"), slots)
    }

    @Test fun `history survives saving, and broken lines are dropped`() {
        val map = uses("com.example/.Player" to day, "messages:com.example" to 2 * day)
        assertEquals(map, UsageRanking.decode(UsageRanking.encode(map) + "\njunk"))
        assertEquals(emptyMap<String, Use>(), UsageRanking.decode(""))
    }
}
