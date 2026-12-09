package com.example.domain.model

import org.json.JSONArray
import org.json.JSONObject

object MatchJsonCodec {

    fun encodeMatchState(state: MatchState): String {
        val obj = JSONObject()
        obj.put("batTeam", state.batTeam)
        obj.put("bowlTeam", state.bowlTeam)
        obj.put("matchTitle", state.matchTitle)
        obj.put("location", state.location)
        obj.put("ground", state.ground)
        obj.put("runs", state.runs)
        obj.put("wkts", state.wkts)
        obj.put("balls", state.balls)
        obj.put("str", state.strikerSlot)
        obj.put("target", state.target)
        obj.put("p1n", state.p1n)
        obj.put("p1r", state.p1r)
        obj.put("p1b", state.p1b)
        obj.put("p1fours", state.p1fours)
        obj.put("p1sixes", state.p1sixes)
        obj.put("p2n", state.p2n)
        obj.put("p2r", state.p2r)
        obj.put("p2b", state.p2b)
        obj.put("p2fours", state.p2fours)
        obj.put("p2sixes", state.p2sixes)
        obj.put("bwn", state.bwn)
        obj.put("bwr", state.bwr)
        obj.put("bww", state.bww)
        obj.put("bwb", state.bwb)
        obj.put("recentBalls", JSONArray(state.recentBalls))
        obj.put("nextBatIdx", state.nextBatIdx)
        obj.put("freeHit", state.freeHit)
        obj.put("innings", state.innings)
        obj.put("maxOvers", state.maxOvers)
        obj.put("batRows", encodeBatterRows(state.batRows))
        obj.put("bowlRows", encodeBowlerRows(state.bowlRows))
        if (state.inn1Score != null) obj.put("inn1Score", state.inn1Score)
        if (state.inn1Bat != null) obj.put("inn1Bat", state.inn1Bat)
        obj.put("inn1BatRows", encodeBatterRows(state.inn1BatRows))
        obj.put("inn1BowlRows", encodeBowlerRows(state.inn1BowlRows))
        obj.put("matchStartedAt", state.matchStartedAt)
        return obj.toString()
    }

    fun decodeMatchState(json: String): MatchState? {
        if (json.isBlank()) return null
        return try {
            val obj = JSONObject(json)
            val recent = mutableListOf<String>()
            val rbArr = obj.optJSONArray("recentBalls")
            if (rbArr != null) {
                for (i in 0 until rbArr.length()) {
                    recent.add(rbArr.optString(i))
                }
            }
            MatchState(
                batTeam = obj.optString("batTeam"),
                bowlTeam = obj.optString("bowlTeam"),
                matchTitle = obj.optString("matchTitle"),
                location = obj.optString("location"),
                ground = obj.optString("ground"),
                runs = obj.optInt("runs"),
                wkts = obj.optInt("wkts"),
                balls = obj.optInt("balls"),
                strikerSlot = obj.optInt("str", 1),
                target = obj.optInt("target"),
                p1n = obj.optString("p1n"),
                p1r = obj.optInt("p1r"),
                p1b = obj.optInt("p1b"),
                p1fours = obj.optInt("p1fours"),
                p1sixes = obj.optInt("p1sixes"),
                p2n = obj.optString("p2n"),
                p2r = obj.optInt("p2r"),
                p2b = obj.optInt("p2b"),
                p2fours = obj.optInt("p2fours"),
                p2sixes = obj.optInt("p2sixes"),
                bwn = obj.optString("bwn"),
                bwr = obj.optInt("bwr"),
                bww = obj.optInt("bww"),
                bwb = obj.optInt("bwb"),
                recentBalls = recent,
                nextBatIdx = obj.optInt("nextBatIdx", 2),
                freeHit = obj.optBoolean("freeHit"),
                innings = obj.optInt("innings", 1),
                maxOvers = obj.optInt("maxOvers", 20),
                batRows = decodeBatterRows(obj.optJSONArray("batRows")),
                bowlRows = decodeBowlerRows(obj.optJSONArray("bowlRows")),
                inn1Score = obj.optString("inn1Score").ifBlank { null },
                inn1Bat = obj.optString("inn1Bat").ifBlank { null },
                inn1BatRows = decodeBatterRows(obj.optJSONArray("inn1BatRows")),
                inn1BowlRows = decodeBowlerRows(obj.optJSONArray("inn1BowlRows")),
                matchStartedAt = obj.optLong("matchStartedAt")
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun encodeBatterRows(rows: List<BatterRow>): JSONArray {
        val arr = JSONArray()
        rows.forEach { r ->
            arr.put(JSONObject().apply {
                put("name", r.name)
                put("runs", r.runs)
                put("balls", r.balls)
                put("fours", r.fours)
                put("sixes", r.sixes)
                put("out", r.out)
                put("howOut", r.howOut)
            })
        }
        return arr
    }

    private fun decodeBatterRows(arr: JSONArray?): List<BatterRow> {
        if (arr == null) return emptyList()
        val list = mutableListOf<BatterRow>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            list.add(
                BatterRow(
                    name = o.optString("name"),
                    runs = o.optInt("runs"),
                    balls = o.optInt("balls"),
                    fours = o.optInt("fours"),
                    sixes = o.optInt("sixes"),
                    out = o.optBoolean("out"),
                    howOut = o.optString("howOut")
                )
            )
        }
        return list
    }

    private fun encodeBowlerRows(rows: List<BowlerRow>): JSONArray {
        val arr = JSONArray()
        rows.forEach { r ->
            arr.put(JSONObject().apply {
                put("name", r.name)
                put("balls", r.balls)
                put("runs", r.runs)
                put("wkts", r.wkts)
                put("wides", r.wides)
                put("noballs", r.noballs)
                put("byes", r.byes)
                put("legbyes", r.legbyes)
                put("maidens", r.maidens)
            })
        }
        return arr
    }

    private fun decodeBowlerRows(arr: JSONArray?): List<BowlerRow> {
        if (arr == null) return emptyList()
        val list = mutableListOf<BowlerRow>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            list.add(
                BowlerRow(
                    name = o.optString("name"),
                    balls = o.optInt("balls"),
                    runs = o.optInt("runs"),
                    wkts = o.optInt("wkts"),
                    wides = o.optInt("wides"),
                    noballs = o.optInt("noballs"),
                    byes = o.optInt("byes"),
                    legbyes = o.optInt("legbyes"),
                    maidens = o.optInt("maidens")
                )
            )
        }
        return list
    }

    fun encodeUndoStack(stack: List<MatchState>): String {
        val arr = JSONArray()
        stack.forEach { arr.put(JSONObject(encodeMatchState(it))) }
        return arr.toString()
    }

    fun decodeUndoStack(json: String): List<MatchState> {
        if (json.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(json)
            (0 until arr.length()).mapNotNull { idx ->
                decodeMatchState(arr.optJSONObject(idx)?.toString() ?: "")
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun encodeSquadConfig(squad: SquadConfig): String {
        val obj = JSONObject()
        obj.put("teamAName", squad.teamAName)
        obj.put("teamBName", squad.teamBName)
        obj.put("playersA", JSONArray(squad.playersA))
        obj.put("playersB", JSONArray(squad.playersB))
        val ph = JSONObject()
        squad.playerPhotos.forEach { (k, v) -> ph.put(k, v) }
        obj.put("playerPhotos", ph)
        return obj.toString()
    }

    fun decodeSquadConfig(json: String): SquadConfig? {
        if (json.isBlank()) return null
        return try {
            val obj = JSONObject(json)
            val aArr = obj.optJSONArray("playersA")
            val bArr = obj.optJSONArray("playersB")
            val listA = MutableList(11) { idx -> aArr?.optString(idx) ?: "" }
            val listB = MutableList(11) { idx -> bArr?.optString(idx) ?: "" }
            val phObj = obj.optJSONObject("playerPhotos")
            val photos = mutableMapOf<String, String>()
            if (phObj != null) {
                phObj.keys().forEach { k -> photos[k] = phObj.optString(k) }
            }
            SquadConfig(
                teamAName = obj.optString("teamAName"),
                teamBName = obj.optString("teamBName"),
                playersA = listA,
                playersB = listB,
                playerPhotos = photos
            )
        } catch (_: Exception) {
            null
        }
    }

    fun exportCsv(summary: SavedMatchSummary): String {
        fun q(v: Any?) = "\"${v.toString().replace("\"", "\"\"")}\""
        val d = summary.fullState
        val lines = mutableListOf<String>()
        lines.add(listOf("Innings", "Batter", "How out", "Runs", "Balls", "4s", "6s").joinToString(",") { q(it) })
        d.inn1BatRows.forEach { r ->
            lines.add(listOf(1, r.name, if (r.out) r.howOut.ifBlank { "out" } else "not out", r.runs, r.balls, r.fours, r.sixes).joinToString(",") { q(it) })
        }
        d.batRows.forEach { r ->
            lines.add(listOf(d.innings, r.name, if (r.out) r.howOut.ifBlank { "out" } else "not out", r.runs, r.balls, r.fours, r.sixes).joinToString(",") { q(it) })
        }
        lines.add("")
        lines.add(listOf("Innings", "Bowler", "Balls", "Runs", "Wkts", "Wides", "NoBalls").joinToString(",") { q(it) })
        d.inn1BowlRows.forEach { r ->
            lines.add(listOf(1, r.name, r.balls, r.runs, r.wkts, r.wides, r.noballs).joinToString(",") { q(it) })
        }
        d.bowlRows.forEach { r ->
            lines.add(listOf(d.innings, r.name, r.balls, r.runs, r.wkts, r.wides, r.noballs).joinToString(",") { q(it) })
        }
        return lines.joinToString("\r\n")
    }

    fun exportHtml(summary: SavedMatchSummary): String {
        fun esc(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
        val d = summary.fullState
        fun batTable(rows: List<BatterRow>, team: String): String {
            if (rows.isEmpty()) return ""
            val body = rows.joinToString("") { r ->
                val status = if (r.out) esc(r.howOut.ifBlank { "out" }) else "not out"
                "<tr><td>${esc(r.name)}</td><td>$status</td><td><b>${r.runs}</b></td><td>${r.balls}</td><td>${r.fours}</td><td>${r.sixes}</td><td>${r.strikeRate}</td></tr>"
            }
            return "<h3>${esc(team)} — Batting</h3><table><thead><tr><th>Batter</th><th>How Out</th><th>R</th><th>B</th><th>4s</th><th>6s</th><th>SR</th></tr></thead><tbody>$body</tbody></table>"
        }
        fun bowlTable(rows: List<BowlerRow>, team: String): String {
            if (rows.isEmpty()) return ""
            val body = rows.joinToString("") { r ->
                "<tr><td>${esc(r.name)}</td><td>${r.oversDisplay}</td><td>${r.runs}</td><td><b>${r.wkts}</b></td><td>${r.wides}</td><td>${r.noballs}</td><td>${r.economy}</td></tr>"
            }
            return "<h3>${esc(team)} — Bowling</h3><table><thead><tr><th>Bowler</th><th>O</th><th>R</th><th>W</th><th>Wd</th><th>Nb</th><th>Eco</th></tr></thead><tbody>$body</tbody></table>"
        }
        val i1Bat = if (d.innings == 2) d.bowlTeam else d.batTeam
        val i1Bowl = if (d.innings == 2) d.batTeam else d.bowlTeam
        val inn1Html = if (d.inn1BatRows.isNotEmpty()) batTable(d.inn1BatRows, i1Bat) + bowlTable(d.inn1BowlRows, i1Bowl) else ""
        val inn2Html = batTable(d.batRows, d.batTeam) + bowlTable(d.bowlRows, d.bowlTeam)
        return """
            <!DOCTYPE html>
            <html><head><meta charset="UTF-8"><title>${esc(summary.title)}</title>
            <style>body{font-family:Arial,sans-serif;margin:20px;color:#1a2535}h1{color:#1a3a5c}table{border-collapse:collapse;width:100%;margin-bottom:18px}th,td{border:1px solid #d1d9e0;padding:6px 8px;text-align:right}th:first-child,td:first-child,th:nth-child(2),td:nth-child(2){text-align:left}th{background:#1a3a5c;color:#fff}</style>
            </head><body>
            <h1>${esc(summary.title)}</h1>
            <p>${esc(summary.dateLabel)} · ${esc(summary.venue.ifBlank { "—" })} · ${summary.maxOvers} overs</p>
            <p><b>${esc(d.batTeam)} ${esc(summary.score)} (${esc(summary.overs)} ov)</b> · ${esc(d.resultSummary)}</p>
            $inn1Html$inn2Html
            </body></html>
        """.trimIndent()
    }

    fun exportJson(summary: SavedMatchSummary): String {
        val root = JSONObject()
        root.put("id", summary.id)
        root.put("title", summary.title)
        root.put("dateLabel", summary.dateLabel)
        root.put("venue", summary.venue)
        root.put("batTeam", summary.batTeam)
        root.put("bowlTeam", summary.bowlTeam)
        root.put("score", summary.score)
        root.put("overs", summary.overs)
        root.put("result", summary.fullState.resultSummary)
        root.put("fullState", JSONObject(encodeMatchState(summary.fullState)))
        return root.toString(2)
    }
}
