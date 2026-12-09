package com.example.domain.engine

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import com.example.domain.model.CommentaryEvent
import com.example.domain.model.MatchState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID
import kotlin.random.Random

class CommentaryGenerator {

    private var consecutiveDots = 0
    private var partnershipRuns = 0
    private var hatTrick = false
    private var hatTrickChance = false
    private val lastPicked = mutableMapOf<String, Int>()

    fun resetContext() {
        consecutiveDots = 0
        partnershipRuns = 0
        hatTrick = false
        hatTrickChance = false
        lastPicked.clear()
    }

    fun generateForBall(state: MatchState, event: String, runsScored: Int): CommentaryEvent {
        val text = when (event) {
            "wicket" -> {
                val tmpl = if (hatTrickChance) {
                    hatTrickChance = false
                    hatTrick = false
                    pick("hat_trick_chance")
                } else {
                    if (hatTrick) hatTrickChance = true
                    hatTrick = true
                    pick("wicket")
                }
                consecutiveDots = 0
                partnershipRuns = 0
                fill(tmpl, state)
            }
            "wide" -> {
                hatTrick = false; hatTrickChance = false
                fill(pick("wide"), state)
            }
            "noball" -> {
                hatTrick = false; hatTrickChance = false
                fill(pick("noball"), state)
            }
            "freehit" -> fill(pick("freehit"), state)
            "bye" -> fill(pick("bye"), state)
            "legbye" -> fill(pick("legbye"), state)
            "six" -> {
                consecutiveDots = 0; partnershipRuns += 6; hatTrick = false; hatTrickChance = false
                fill(pick("six"), state)
            }
            "four" -> {
                consecutiveDots = 0; partnershipRuns += 4; hatTrick = false; hatTrickChance = false
                fill(pick("four"), state)
            }
            "dot" -> {
                consecutiveDots++
                hatTrick = false; hatTrickChance = false
                val key = when {
                    consecutiveDots >= 5 -> "dots5plus"
                    consecutiveDots >= 3 -> "dots3plus"
                    else -> "dot"
                }
                fill(pick(key), state)
            }
            "over_end" -> fill(pick("over_end"), state)
            "win" -> fill(pick("win"), state)
            "tie" -> fill(pick("tie"), state)
            "fifty" -> fill(pick("milestone_fifty"), state)
            "century" -> fill(pick("milestone_century"), state)
            else -> {
                consecutiveDots = 0
                partnershipRuns += runsScored
                hatTrick = false; hatTrickChance = false
                val key = when (runsScored) {
                    1 -> "one"
                    2 -> "two"
                    3 -> "three"
                    else -> "one"
                }
                var line = fill(pick(key), state)
                if (state.target > 0 && Random.nextFloat() < 0.3f) {
                    val rrr = state.rrr.toFloatOrNull() ?: 0f
                    if (rrr >= 10f) line += " " + fill(pick("pressure_chase"), state)
                    else if (rrr > 0f && rrr < 7f) line += " " + fill(pick("easy_chase"), state)
                }
                line
            }
        }

        return CommentaryEvent(
            id = UUID.randomUUID().toString().take(8),
            text = text,
            event = event,
            sentAt = System.currentTimeMillis(),
            balls = state.balls
        )
    }

    private fun pick(key: String): String {
        val pool = POOLS[key] ?: return ""
        if (pool.size == 1) return pool[0]
        val prev = lastPicked[key] ?: -1
        var idx: Int
        var attempts = 0
        do {
            idx = Random.nextInt(pool.size)
            attempts++
        } while (idx == prev && attempts < 10)
        lastPicked[key] = idx
        return pool[idx]
    }

    private fun fill(tmpl: String, d: MatchState): String {
        return tmpl
            .replace("{striker}", d.strikerName.ifBlank { "the batter" })
            .replace("{nonStriker}", d.nonStrikerName.ifBlank { "the non-striker" })
            .replace("{bowler}", d.bwn.ifBlank { "the bowler" })
            .replace("{batTeam}", d.batTeam.ifBlank { "the batting side" })
            .replace("{bowlTeam}", d.bowlTeam.ifBlank { "the bowling side" })
            .replace("{strikerRuns}", d.strikerRuns.toString())
            .replace("{needed}", d.runsNeeded.toString())
            .replace("{ballsLeft}", d.ballsRemaining.toString())
            .replace("{rrr}", d.rrr)
            .replace("{crr}", d.crr)
            .replace("{overNum}", (d.balls / 6).toString())
    }

    companion object {
        private val POOLS: Map<String, List<String>> = mapOf(
            "dot" to listOf(
                "Good shape from {bowler} — {striker} defends solidly back down the wicket. Dot ball.",
                "Tight line from {bowler}. {striker} pushes safely to square leg. No run.",
                "Nipped back off the seam! {striker} barely kept it out — excellent dot ball.",
                "Short of a length, rising sharply — {striker} sways away. Dot.",
                "Well bowled by {bowler}. {striker} watches it onto the bat — dot ball.",
                "Full and swinging — {striker} can only dig it out. Excellent from {bowler}.",
                "Beautiful out-swing from {bowler}! {striker} shoulders arms wisely. No run."
            ),
            "one" to listOf(
                "Single to {striker} — tapped to mid-off and they run through quickly.",
                "One run. Pushed to extra cover, a sharp single — {striker} crosses.",
                "Worked off the hip to fine leg — easy single for {striker}.",
                "Flicked to midwicket, yes called confidently — one run, strike changes.",
                "Dab to third man. One run — {striker} keeps things moving."
            ),
            "two" to listOf(
                "Two runs! Punched through the gap at cover — excellent running from {striker}.",
                "Driven to long-on, two runs! Good timing and they scamper back for the second.",
                "Two! {striker} finds the gap at deep midwicket and they push hard for it.",
                "Flicked off the pads — two runs to fine leg. Gorgeous timing from {striker}."
            ),
            "three" to listOf(
                "Three runs! Hit hard to deep square leg — sprint brilliantly for three!",
                "Excellent running! {striker} and {nonStriker} steal three with sharp calling.",
                "Driven powerfully to long-on and they come back for three. Terrific cricket."
            ),
            "four" to listOf(
                "FOUR! {striker} drives through the covers — gorgeous shot, races to the rope!",
                "FOUR RUNS! {striker} cuts late and it speeds past point! Shot of the innings!",
                "BOUNDARY! {striker} flicks off the hip and beats fine leg all ends up!",
                "FOUR! Lovely sweep from {striker} — down on one knee, sweeps it fine!",
                "Elegant drive through mid-off — FOUR! {striker} timing the ball sublimely!",
                "FOUR! {striker} pulls powerfully from short of a length — gets right on top!"
            ),
            "six" to listOf(
                "SIX! {striker} launches it over long-on — ball disappears into the stands!",
                "MAXIMUM! {striker} gets under it and lifts it high over midwicket — stunning!",
                "SIX! Straight back over {bowler}'s head — massive hit, enormous distance!",
                "CLEARED THE ROPE! {striker} shuffles and slog-sweeps — phenomenal six!",
                "SIX! {striker} charges {bowler} and lofts it effortlessly over long-off!",
                "HUGE MAXIMUM! {striker} clears long-on by a distance — extraordinary power!"
            ),
            "wicket" to listOf(
                "OUT! {bowler} strikes — {striker} makes that long walk back to the pavilion.",
                "WICKET! {bowler} gets the breakthrough — {striker} is dismissed!",
                "GONE! Massive wicket for {bowler} — {striker} departs. Big moment!",
                "DISMISSED! Crucial wicket at this stage — {bowler} punches the air!",
                "OUT! The off-stump is pegged back! What an absolute beauty from {bowler}!"
            ),
            "hat_trick_chance" to listOf(
                "HAT-TRICK BALL! {bowler} has taken two in two — the whole ground is watching!",
                "{bowler} is on a hat-trick! Can {bowler} make history on this delivery?"
            ),
            "wide" to listOf(
                "Wide! {bowler} strays too far outside off — one extra to {batTeam}.",
                "Wide ball — {bowler} loses the line there. Penalty run added.",
                "Wide! Goes down the leg side — {striker} couldn't get near it at all."
            ),
            "noball" to listOf(
                "No ball! {bowler} overstepped — extra run AND a FREE HIT to follow!",
                "No ball! Front foot lands past the crease — FREE HIT for {striker}!",
                "NO BALL! {bowler} oversteps — FREE HIT incoming!"
            ),
            "freehit" to listOf(
                "FREE HIT! {striker} can play any shot — only run-out can dismiss here!",
                "It's a FREE HIT! {bowler} under immense pressure — {striker} has freedom!"
            ),
            "bye" to listOf(
                "Byes! Ball beats bat AND the keeper — {batTeam} pick up the runs.",
                "Byes awarded — sharp running between the wickets by {batTeam}."
            ),
            "legbye" to listOf(
                "Leg byes! Deflects off the thigh pad — they set off and get the runs.",
                "Off the pad and away — leg byes, {batTeam} keep the scoreboard ticking."
            ),
            "dots3plus" to listOf(
                "Three consecutive dot balls — {bowler} is really tying up {striker} here.",
                "Dot, dot, dot — {bowler} on a magnificent spell. Pressure building on {batTeam}."
            ),
            "dots5plus" to listOf(
                "FIVE dot balls in a row! Incredible bowling from {bowler}! Phenomenal spell!",
                "Five consecutive dots — {bowler} has {striker} completely tied down!"
            ),
            "pressure_chase" to listOf(
                "Still {needed} needed off {ballsLeft} balls — required rate at {rrr}!",
                "{batTeam} need {needed} from {ballsLeft} balls. Can {striker} deliver here?"
            ),
            "easy_chase" to listOf(
                "{batTeam} firmly in control — {needed} needed off {ballsLeft} balls.",
                "Required rate of {rrr} — very manageable chase for {batTeam}."
            ),
            "over_end" to listOf(
                "End of over {overNum}! {batTeam} are moving steadily through the innings.",
                "Over {overNum} complete! {bowler} finishes the over — on to the next."
            ),
            "milestone_fifty" to listOf(
                "FIFTY! {striker} raises the bat — a wonderful half-century! Crowd on their feet!",
                "HALF CENTURY for {striker}! What a knock this has been so far!"
            ),
            "milestone_century" to listOf(
                "CENTURY! {striker} raises the bat to the sky — ONE HUNDRED RUNS! Incredible!",
                "ONE HUNDRED for {striker}! What a knock — standing ovation!"
            ),
            "win" to listOf(
                "{batTeam} have won the match! What a wonderful performance — congratulations!",
                "{batTeam} WIN! A brilliant victory — they've done it in style!"
            ),
            "tie" to listOf(
                "IT'S A TIE! What a remarkable conclusion — both teams finish level!"
            )
        )
    }
}

class CommentarySpeaker(context: Context) : TextToSpeech.OnInitListener {
    private val appContext = context.applicationContext
    @Volatile
    private var tts: TextToSpeech? = null
    @Volatile
    private var initializedRequested = false
    @Volatile
    private var ready = false

    private val _availableVoices = MutableStateFlow<List<String>>(emptyList())
    val availableVoices: StateFlow<List<String>> = _availableVoices.asStateFlow()

    @Synchronized
    fun ensureInitialized() {
        if (initializedRequested) return
        initializedRequested = true
        runCatching {
            tts = TextToSpeech(appContext, this)
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            ready = true
            runCatching { tts?.language = Locale.UK }
            refreshVoices()
        }
    }

    fun refreshVoices() {
        ensureInitialized()
        if (!ready) return
        val voices: Set<Voice> = runCatching { tts?.voices }.getOrNull() ?: emptySet()
        _availableVoices.value = voices
            .filter { it.locale.language == "en" }
            .sortedBy { it.name }
            .map { it.name }
            .distinct()
    }

    fun speak(text: String, voiceName: String) {
        ensureInitialized()
        if (!ready || text.isBlank()) return
        runCatching {
            if (voiceName.isNotBlank()) {
                val match = tts?.voices?.firstOrNull { it.name == voiceName }
                if (match != null) tts?.voice = match
            }
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, UUID.randomUUID().toString())
        }
    }

    fun preview(voiceName: String) {
        speak("And that is a magnificent shot! The ball races away to the boundary — FOUR runs!", voiceName)
    }

    fun shutdown() {
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
        ready = false
        initializedRequested = false
    }
}
