package app.aksharathota.kids

import app.aksharathota.kids.audio.composeSong
import app.aksharathota.kids.audio.renderSong
import app.aksharathota.kids.data.LETTERS
import app.aksharathota.kids.data.STROKES
import app.aksharathota.kids.gl.Node
import app.aksharathota.kids.scene.makeAkash
import app.aksharathota.kids.scene.makeCloud
import app.aksharathota.kids.scene.makeIsland
import app.aksharathota.kids.scene.makeLetter
import app.aksharathota.kids.scene.makeObject
import app.aksharathota.kids.scene.makePikku
import app.aksharathota.kids.scene.makeSitara
import app.aksharathota.kids.scene.makeStar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Builds every model and song on the JVM to catch crashes and bad geometry without a device. */
class ContentSmokeTest {
    private fun check(n: Node, label: String): Int {
        var tris = 0
        n.walk { node ->
            val g = node.geo ?: return@walk
            assertTrue("$label: empty geometry", g.idx.isNotEmpty())
            assertEquals("$label: pos/nrm size", g.pos.size, g.nrm.size)
            val verts = g.pos.size / 3
            assertTrue("$label: index out of range", g.idx.all { it in 0 until verts })
            assertTrue("$label: NaN position", g.pos.none { it.isNaN() })
            assertTrue("$label: NaN normal", g.nrm.none { it.isNaN() })
            tris += g.idx.size / 3
        }
        return tris
    }

    @Test fun content_is_complete() {
        assertEquals(26, LETTERS.size)
        LETTERS.forEachIndexed { i, d ->
            assertEquals('A' + i, d.L)
            assertEquals("${d.L} rhyme lines", 4, d.rhyme.size)
            assertTrue("${d.L} strokes", STROKES.getValue(d.L).isNotEmpty())
        }
    }

    @Test fun all_models_build() {
        var total = 0
        for (d in LETTERS) { total += check(makeObject(d.L), "object ${d.L}"); total += check(makeLetter(d.L, d.color), "letter ${d.L}") }
        listOf(makeSitara().root, makeAkash().root, makePikku().root, makeIsland(), makeCloud(), makeStar()).forEachIndexed { i, n -> total += check(n, "scene $i") }
        println("Total triangles across all models: $total")
        assertTrue(total > 10_000)
    }

    @Test fun characters_animate() {
        val rigs = listOf(makeSitara(), makeAkash(), makePikku())
        for (r in rigs) { r.jump(); r.wave(); repeat(200) { k -> r.update(1 / 60f, if (k % 2 == 0) k / 30f else null) } }
        assertTrue(rigs.all { it.body.pos[1].isFinite() })
    }

    @Test fun every_letter_has_its_own_song() {
        val melodies = HashSet<String>()
        for (i in 0 until 26) {
            val s = composeSong(i)
            assertEquals("deterministic", s.melody, composeSong(i).melody)
            assertTrue(s.melody.isNotEmpty() && s.total > 30)
            melodies.add(s.melody.joinToString { "${it.midi}/${it.dur}" })
        }
        assertEquals("26 distinct melodies", 26, melodies.size)
        val styles = (0 until 26).map { composeSong(it).style }.toSet()
        assertEquals("all film styles used", app.aksharathota.kids.audio.Style.entries.size, styles.size)
        for (style in app.aksharathota.kids.audio.Style.entries) { // render one song of every style
            val i = (0 until 26).first { composeSong(it).style == style }
            val s = composeSong(i); val pcm = renderSong(s, 16000)
            assertTrue("$style is not silent", pcm.any { kotlin.math.abs(it.toInt()) > 2000 })
            assertTrue("$style has no NaN/clipping run", pcm.count { kotlin.math.abs(it.toInt()) > 32000 } < pcm.size / 50)
            println("${'A' + i} $style ${s.raga.en} ${s.bpm}bpm ${"%.1f".format(pcm.size / 16000.0)}s")
        }
    }
}
