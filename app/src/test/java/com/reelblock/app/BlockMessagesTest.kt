package com.reelblock.app

import com.google.common.truth.Truth.assertThat
import kotlin.random.Random
import org.junit.Test

class BlockMessagesTest {
    @Test fun sixLevelsOfTwelveWithAnEmojiAndText() {
        assertThat(BlockMessages.levels).hasSize(6)
        BlockMessages.levels.forEach { level ->
            assertThat(level).hasSize(12)
            level.forEach {
                assertThat(it.emoji).isNotEmpty()
                assertThat(it.text).isNotEmpty()
                assertThat(it.text).doesNotContain("  ")
            }
        }
    }

    @Test fun splitsTheEmojiFromTheSentenceAsWritten() {
        val m = BlockMessage.parse("❤️ There are people behind those profiles.")
        assertThat(m.emoji).isEqualTo("❤️")
        assertThat(m.text).isEqualTo("There are people behind those profiles.")
    }

    @Test fun eachAttemptMovesOneLevelUpAndLevelSixStays() {
        val r = MessageRotation(Random(1))
        val levels = (1..9).map { val m = r.next(); BlockMessages.levels.indexOfFirst { l -> m in l } }
        // Levels 0..5 for attempts 1..6, then 5 again.
        assertThat(levels).containsExactly(0, 1, 2, 3, 4, 5, 5, 5, 5).inOrder()
    }

    @Test fun noRepeatWithinTheLastTenBlocks() {
        val r = MessageRotation(Random(7))
        val picks = List(30) { r.next() }
        // Level six has twelve messages: any window of eleven is all different.
        picks.drop(5).windowed(11).forEach { assertThat(it.toSet()).hasSize(11) }
        picks.zipWithNext().forEach { (a, b) -> assertThat(a).isNotEqualTo(b) }
    }

    @Test fun aLongSilenceStartsOverButAShortOneDoesNot() {
        val r = MessageRotation(Random(3), sessionGapMs = 1000)
        r.noteInstagramActive(0)
        repeat(3) { r.next() }
        r.noteInstagramActive(900)
        assertThat(BlockMessages.levels[3]).contains(r.next())
        r.noteInstagramActive(5000)
        assertThat(BlockMessages.levels[0]).contains(r.next())
    }
}
