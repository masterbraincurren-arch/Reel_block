package com.reelblock.app

import kotlin.random.Random

/** One card of text: the leading emoji, and the sentence that follows it. */
data class BlockMessage(val emoji: String, val text: String) {
    companion object {
        /** "😊 Here for your people?" -> emoji "😊", text "Here for your people?". */
        fun parse(line: String) = BlockMessage(line.substringBefore(' '), line.substringAfter(' '))
    }
}

/** The messages, six levels of twelve. Shown as written. */
object BlockMessages {
    private val AWARENESS = listOf(
        "😊 Here for your people? Make this visit count.",
        "👋 A little connection can go a long way.",
        "💬 Your friends' updates are worth catching up on.",
        "🙂 Stay connected to what matters to you.",
        "❤️ There are people behind those profiles.",
        "🌱 Use your time for things you genuinely enjoy.",
        "😊 A meaningful scroll starts with an intention.",
        "🫶 Check in with your people, not just your feed.",
        "✨ Make Instagram work for you.",
        "😌 Enjoy the moments you came here for.",
        "💚 Your attention is worth spending thoughtfully.",
        "🌻 Find something meaningful in your visit.",
    )
    private val MINDFULNESS = listOf(
        "🧠 What did you actually come here to see?",
        "🤔 Are you choosing what to watch, or just following along?",
        "😊 A little intention can change your whole visit.",
        "👀 Not everything that catches your attention deserves it.",
        "💭 Is this what you wanted to spend your time on?",
        "🌿 You can enjoy Instagram without watching everything.",
        "🧘 Take a moment. What are you looking for?",
        "🙂 Your feed doesn't have to decide where your attention goes.",
        "💡 Follow your interests, not every recommendation.",
        "🤍 You don't have to keep scrolling to stay connected.",
        "🧐 Is this content adding anything to your day?",
        "🌼 Choose what deserves a little more of your time.",
    )
    private val CURATION = listOf(
        "🧹 Is everything in your following list worth keeping?",
        "🌱 Your feed reflects what you choose to follow.",
        "👀 Consider unfollowing accounts that no longer interest you.",
        "🧠 Follow more of what inspires you. Less of what drains your time.",
        "✨ A better feed begins with better choices.",
        "🧹 Maybe it's time for a little feed clean-up.",
        "📵 Try reducing suggested content and prioritising followed accounts.",
        "🤔 Are these accounts giving you something worthwhile?",
        "🌿 Make room for content that genuinely interests you.",
        "🙂 You can always unfollow what no longer serves you.",
        "💡 Your feed should reflect your interests, not just your habits.",
        "🌻 Keep the people and content you actually care about.",
    )
    private val REFLECTION = listOf(
        "🌤️ What else could you do with these next few minutes?",
        "🤔 Is there something you've been meaning to do?",
        "🌱 A short break from scrolling can be refreshing.",
        "💭 How are you feeling after spending time here?",
        "🕊️ Sometimes, a little pause is all you need.",
        "😊 There's more to your day than what's on your screen.",
        "🌿 Maybe your attention belongs somewhere else right now.",
        "💡 What would make these next few minutes worthwhile?",
        "🌻 Give yourself a moment away from the feed.",
        "🧘 You can always come back when you have something in mind.",
        "🌍 There's a whole world beyond this screen.",
        "💚 Your time is yours. Spend it intentionally.",
    )
    private val RECONNECTION = listOf(
        "💚 Maybe it's a good time to reconnect with the world around you.",
        "🌿 Someone might appreciate a conversation with you today.",
        "😊 How about checking in with someone you care about?",
        "🌤️ A little fresh air might feel good right now.",
        "🫶 Your real-life moments deserve your attention too.",
        "🌱 Maybe take a few minutes for yourself.",
        "💭 Is there something outside your screen you'd rather be doing?",
        "☀️ Step away for a moment. The feed will still be here.",
        "❤️ Make some room for the people around you.",
        "🌻 You deserve moments that aren't spent looking at a screen.",
        "🙂 Perhaps now is a good time for something different.",
        "🕊️ Give yourself a chance to enjoy the present moment.",
    )
    private val DISENGAGEMENT = listOf(
        "🌱 You've checked in. Maybe it's time to put the phone down.",
        "💚 You've spent enough time here for now. Take a little break.",
        "🌤️ How about giving the rest of your day some attention?",
        "🫶 Your time matters. Save some for yourself.",
        "😊 It's okay to close Instagram and move on with your day.",
        "🌿 Maybe this is a good moment to step away.",
        "☀️ Put the phone aside for a while. Enjoy what's around you.",
        "💭 You don't need another Reel. Take a moment for yourself.",
        "❤️ There are meaningful things waiting beyond this screen.",
        "🕊️ Let this be a good place to pause.",
        "🌻 Give your attention back to yourself.",
        "💚 You've had your moment here. Go enjoy the rest of your day.",
    )

    /** Level 1 (awareness) to level 6 (disengagement). */
    val levels: List<List<BlockMessage>> = listOf(
        AWARENESS, MINDFULNESS, CURATION, REFLECTION, RECONNECTION, DISENGAGEMENT,
    ).map { level -> level.map(BlockMessage::parse) }
}

/**
 * Picks the message for each block. Each attempt in a visit moves one
 * level up, level 6 repeats until the visit ends, and a message is not
 * reused within the last [HISTORY] blocks where there is a choice. A visit
 * ends when Instagram has been quiet for [sessionGapMs]; a quick trip to
 * another app does not end it. Nothing is stored.
 */
class MessageRotation(
    private val random: Random = Random.Default,
    private val levels: List<List<BlockMessage>> = BlockMessages.levels,
    private val sessionGapMs: Long = SESSION_GAP_MS,
) {
    private var attempts = 0
    private var lastActiveAt = 0L
    private val recent = ArrayDeque<BlockMessage>()

    /** Call for each Instagram event; a long silence starts a new visit. */
    fun noteInstagramActive(now: Long) {
        if (attempts > 0 && now - lastActiveAt > sessionGapMs) reset()
        lastActiveAt = now
    }

    fun reset() {
        attempts = 0
        recent.clear()
    }

    fun next(): BlockMessage {
        val level = levels[minOf(attempts, levels.size - 1)]
        val last = recent.lastOrNull()
        val pick = level.filter { it !in recent }.randomOrNull(random)
            ?: level.filter { it != last }.randomOrNull(random)
            ?: level.random(random)
        attempts++
        recent.addLast(pick)
        while (recent.size > HISTORY) recent.removeFirst()
        return pick
    }

    companion object {
        const val HISTORY = 10
        const val SESSION_GAP_MS = 5 * 60_000L
    }
}
