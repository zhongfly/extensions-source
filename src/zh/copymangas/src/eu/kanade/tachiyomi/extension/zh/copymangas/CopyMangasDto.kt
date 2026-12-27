package eu.kanade.tachiyomi.extension.zh.copymangas

import com.luhuiguo.chinese.ChineseUtils
import keiyoushi.source.model.SChapter
import keiyoushi.source.model.SManga
import keiyoushi.utils.tryParseDate
import kotlinx.serialization.Serializable
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Serializable
class MangaDto(
    val name: String,
    val path_word: String,
    val author: List<KeywordDto>,
    val cover: String,
    val region: ValueDto? = null,
    val status: ValueDto? = null,
    val theme: List<KeywordDto>? = null,
    val brief: String? = null,
    private val popular: Long?,
    private val alias: String?,
) {
    fun toSManga() = SManga(
        url = URL_PREFIX + path_word,
        title = if (convertToSc) {
            ChineseUtils.toSimplified(name)
        } else {
            name
        },
        author = author.joinToString { it.name },
        thumbnailUrl = cover.removeSuffix(".328x422.jpg"),
    )

    fun toSMangaDetails() = toSManga().apply {
        description = brief?.let {
            if (convertToSc) {
                ChineseUtils.toSimplified(it)
            } else {
                it
            }
        }
        genres = buildList {
            this@MangaDto.region?.display?.let { add(ChineseUtils.toSimplified(it)) }
            this@MangaDto.theme.orEmpty().mapTo(this) { ChineseUtils.toSimplified(it.name) }
        }
        originalLanguage = when (this@MangaDto.region?.display) {
            "日本" -> "ja"
            "韓國", "韩国" -> "ko"
            "中國", "中国" -> "zh"
            else -> null
        }
        status = when (this@MangaDto.status?.value) {
            0 -> SManga.Status.ONGOING
            1 -> SManga.Status.COMPLETED
            else -> SManga.Status.UNKNOWN
        }
        altTitles = alias.orEmpty()
            .split(',')
            .map(String::trim)
            .filter { it.isNotEmpty() && it != title }
            .distinct()
        stats = SManga.Stats(views = popular)
        initialized = true
    }

    companion object {
        internal var convertToSc = false

        const val URL_PREFIX = "/comic/"
    }
}

@Serializable
class ChapterDto(
    val uuid: String,
    val name: String,
    val comic_path_word: String,
    val datetime_created: String,
) {
    fun toSChapter(group: String) = SChapter(
        url = "/comic/$comic_path_word/chapter2/$uuid",
        name = if (group.isEmpty()) {
            name
        } else {
            group + '：' + name
        },
        dateUpload = dateFormat.tryParseDate(datetime_created, CHINA),
    )

    companion object {
        private val CHINA = ZoneId.of("Asia/Shanghai")
        private val dateFormat = DateTimeFormatter.ofPattern("yyyy-MM-dd")
    }
}

@Serializable
class KeywordDto(val name: String, val path_word: String, val count: Int?) {
    fun toParam() = Param(ChineseUtils.toSimplified(name), path_word)
}

@Serializable
class ValueDto(val value: Int, val display: String)

@Serializable
class MangaWrapperDto(val comic: MangaDto, val groups: ChapterGroups? = null) {
    fun toSManga() = comic.toSManga()
    fun toSMangaDetails() = comic.toSMangaDetails()
}

typealias ChapterGroups = LinkedHashMap<String, KeywordDto>

@Serializable
class ChapterPageListDto(val contents: List<UrlDto>, val words: List<Int>?)

@Serializable
class UrlDto(val url: String)

@Serializable
class ChapterPageListWrapperDto(val chapter: ChapterPageListDto)

@Serializable
class RanksListWrapperDto(val comic: MangaDto)

@Serializable
class ListDto<T>(
    val total: Int,
    val limit: Int,
    val offset: Int,
    val list: List<T>,
)

@Serializable
class ResultDto<T>(val results: T)

@Serializable
class ResultMessageDto(val code: Int, val message: String)

@Serializable
class TokenDto(val token: String)

@Serializable
class CommentDto(
    val comment: String,
    val user_name: String,
)
