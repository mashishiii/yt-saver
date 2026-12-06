package io.github.mashishiii.ytsaver.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/** org.json は Android の実装を使うので Robolectric で動かす。 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class HistoryStoreTest {
    @get:Rule val tmp = TemporaryFolder()

    private fun entry(id: String, at: Long = 1L, q: Quality = Quality.BEST) = HistoryEntry(
        id = id, videoId = "dQw4w9WgXcQ", title = "タイトル $id", quality = q,
        uri = "content://media/external/downloads/$id", displayName = "タイトル $id [最高画質].mp4",
        mimeType = q.mimeType, sizeBytes = 1234L, savedAt = at,
    )

    @Test fun roundTrip() {
        val list = listOf(entry("a", q = Quality.AUDIO), entry("b", 2))
        assertEquals(list, HistoryStore.decode(HistoryStore.encode(list)))
    }

    @Test fun newestFirstAndPersists() {
        val f = File(tmp.root, "history.json")
        val s = HistoryStore(f)
        s.add(entry("a")); s.add(entry("b"))
        assertEquals(listOf("b", "a"), s.entries.value.map { it.id })
        assertEquals(listOf("b", "a"), HistoryStore(f).entries.value.map { it.id })
    }

    @Test fun remove() {
        val f = File(tmp.root, "history.json")
        val s = HistoryStore(f)
        s.add(entry("a")); s.add(entry("b")); s.remove("a")
        assertEquals(listOf("b"), HistoryStore(f).entries.value.map { it.id })
    }

    @Test fun brokenFileStartsEmpty() {
        val f = File(tmp.root, "history.json").apply { writeText("{broken") }
        assertTrue(HistoryStore(f).entries.value.isEmpty())
    }

    @Test fun skipsEntriesWithoutUri() {
        val json = """[{"id":"x","title":"t"},{"id":"y","uri":"content://m/1","quality":"P720"}]"""
        val list = HistoryStore.decode(json)
        assertEquals(1, list.size)
        assertEquals(Quality.P720, list[0].quality)
    }
}
