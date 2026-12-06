package io.github.mashishiii.ytsaver.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class YoutubeUrlTest {
    private val id = "dQw4w9WgXcQ"

    @Test fun watchUrl() = assertEquals(id, YoutubeUrl.videoId("https://www.youtube.com/watch?v=$id"))
    @Test fun watchUrlWithExtraParams() = assertEquals(id, YoutubeUrl.videoId("https://www.youtube.com/watch?feature=share&v=$id&t=42s"))
    @Test fun mobile() = assertEquals(id, YoutubeUrl.videoId("https://m.youtube.com/watch?v=$id"))
    @Test fun music() = assertEquals(id, YoutubeUrl.videoId("https://music.youtube.com/watch?v=$id&si=abc"))
    @Test fun shortLink() = assertEquals(id, YoutubeUrl.videoId("https://youtu.be/$id"))
    @Test fun shortLinkWithSiAndTime() = assertEquals(id, YoutubeUrl.videoId("https://youtu.be/$id?si=Xyz_123&t=10"))
    @Test fun shorts() = assertEquals(id, YoutubeUrl.videoId("https://youtube.com/shorts/$id?si=abcdef"))
    @Test fun shortsWww() = assertEquals(id, YoutubeUrl.videoId("https://www.youtube.com/shorts/$id"))
    @Test fun live() = assertEquals(id, YoutubeUrl.videoId("https://www.youtube.com/live/$id?feature=shared"))
    @Test fun embed() = assertEquals(id, YoutubeUrl.videoId("https://www.youtube.com/embed/$id"))
    @Test fun noCookieEmbed() = assertEquals(id, YoutubeUrl.videoId("https://www.youtube-nocookie.com/embed/$id"))
    @Test fun withoutScheme() = assertEquals(id, YoutubeUrl.videoId("youtu.be/$id"))
    @Test fun httpScheme() = assertEquals(id, YoutubeUrl.videoId("http://youtube.com/watch?v=$id"))
    @Test fun upperCaseHost() = assertEquals(id, YoutubeUrl.videoId("https://WWW.YouTube.com/watch?v=$id"))
    @Test fun bareId() = assertEquals(id, YoutubeUrl.videoId("  $id "))
    @Test fun playlistWithVideo() = assertEquals(id, YoutubeUrl.videoId("https://www.youtube.com/watch?v=$id&list=PL1234567890"))

    @Test fun playlistOnlyIsRejected() = assertNull(YoutubeUrl.videoId("https://www.youtube.com/playlist?list=PL1234567890"))
    @Test fun channelIsRejected() = assertNull(YoutubeUrl.videoId("https://www.youtube.com/@someone"))
    @Test fun otherSiteIsRejected() = assertNull(YoutubeUrl.videoId("https://vimeo.com/123456789"))
    @Test fun lookalikeHostIsRejected() = assertNull(YoutubeUrl.videoId("https://youtube.com.evil.example/watch?v=$id"))
    @Test fun badIdIsRejected() = assertNull(YoutubeUrl.videoId("https://youtu.be/short"))
    @Test fun emptyIsRejected() = assertNull(YoutubeUrl.videoId(""))

    @Test fun fromShareTextOfYoutubeApp() {
        val text = "すごい動画見つけた！\nhttps://youtu.be/$id?si=AbCdEf123"
        assertEquals(id, YoutubeUrl.videoId(text))
    }

    @Test fun fromShareTextWithJapaneseBrackets() {
        assertEquals(id, YoutubeUrl.videoId("これ「https://www.youtube.com/watch?v=$id」見て"))
    }

    @Test fun fromShareTextSkipsNonYoutubeUrls() {
        val text = "https://example.com/a https://www.youtube.com/shorts/$id"
        assertEquals(id, YoutubeUrl.videoId(text))
    }

    @Test fun fromShareTextWithTrailingPunctuation() {
        assertEquals(id, YoutubeUrl.videoId("見て→ https://youtu.be/$id。"))
    }

    @Test fun extractNormalizes() {
        assertEquals("https://www.youtube.com/watch?v=$id", YoutubeUrl.extract("https://youtube.com/shorts/$id?si=x"))
    }

    @Test fun extractReturnsNullWithoutUrl() = assertNull(YoutubeUrl.extract("URL なしのテキスト"))
}
