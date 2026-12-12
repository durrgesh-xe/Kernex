package ai.antigem.data.audio

import android.os.Build
import androidx.annotation.RequiresApi
import java.text.Normalizer

/**
 * Converts voice-typed / transcribed text from native scripts (Devanagari, Japanese Kana/Kanji,
 * Korean, Arabic, Cyrillic, etc.) into natural Hinglish / Romaji / ASCII Latin script while
 * keeping English words intact.
 */
object SpeechRomanizer {

    private val NON_SPACING_MARKS = Regex("\\p{InCombiningDiacriticalMarks}+")
    private val EXTRA_SPACES = Regex("[ \\t]{2,}")

    /** High-frequency Hindi words whose natural Hinglish spelling differs from rigid orthography. */
    private val HINGLISH_LEXICON = hashMapOf(
        "मैं" to "main", "में" to "mein", "हैं" to "hain", "है" to "hai",
        "हूँ" to "hun", "हूं" to "hun", "हो" to "ho", "था" to "tha",
        "थी" to "thi", "थे" to "the", "नहीं" to "nahi", "नही" to "nahi",
        "क्या" to "kya", "क्यों" to "kyun", "क्योंकि" to "kyunki",
        "यहाँ" to "yahan", "यहां" to "yahan", "वहाँ" to "wahan", "वहां" to "wahan",
        "कहाँ" to "kahan", "कहां" to "kahan", "जहाँ" to "jahan", "जहां" to "jahan",
        "तुम" to "tum", "तुम्हें" to "tumhen", "तुम्हारे" to "tumhare", "हम" to "hum",
        "आप" to "aap", "यह" to "yah", "वह" to "wah", "ये" to "ye", "वो" to "wo",
        "और" to "aur", "या" to "ya", "पर" to "par", "से" to "se",
        "को" to "ko", "का" to "ka", "की" to "ki", "के" to "ke",
        "लिए" to "liye", "लिये" to "liye", "भी" to "bhi", "ही" to "hi",
        "तो" to "to", "अब" to "ab", "जब" to "jab", "तब" to "tab",
        "कब" to "kab", "सब" to "sab", "कुछ" to "kuch", "बहुत" to "bahut",
        "कम" to "kam", "ज्यादा" to "zyada", "ज़्यादा" to "zyada",
        "अच्छा" to "accha", "अच्छे" to "acche", "अच्छी" to "acchi",
        "ठीक" to "thik", "सही" to "sahi", "गलत" to "galat",
        "कोई" to "koi", "किसी" to "kisi", "अपना" to "apna", "अपनी" to "apni", "अपने" to "apne",
        "वाला" to "wala", "वाली" to "wali", "वाले" to "wale",
        "कर" to "kar", "करो" to "karo", "करना" to "karna", "करनी" to "karni", "करने" to "karne",
        "करूंगा" to "karunga", "करूँगा" to "karunga", "करें" to "karen", "करे" to "kare",
        "होता" to "hota", "होती" to "hoti", "होते" to "hote", "होगा" to "hoga", "होगी" to "hogi", "होंगे" to "honge",
        "रहा" to "raha", "रही" to "rahi", "रहे" to "rahe",
        "ताकि" to "taki", "अगर" to "agar", "मगर" to "magar", "लेकिन" to "lekin",
        "फिर" to "fir", "बस" to "bas", "थोड़ा" to "thoda", "थोड़ी" to "thodi",
        "छोटा" to "chhota", "छोटी" to "chhoti", "बड़ा" to "bada", "बड़ी" to "badi", "बड़े" to "bade",
        "अंदर" to "andar", "बाहर" to "bahar", "ऊपर" to "upar", "नीचे" to "niche",
        "बगल" to "bagal", "साथ" to "saath", "तरीके" to "tarike", "तरीका" to "tarika",
        "चीजें" to "chijen", "चीज़ें" to "chijen", "चिजें" to "chijen", "चीज" to "chij",
        "डाल" to "daal", "डालो" to "daalo", "दो" to "do", "दे" to "de", "दिया" to "diya",
        "मेरा" to "mera", "मेरी" to "meri", "मेरे" to "mere",
        "इस" to "is", "उस" to "us", "इन" to "in", "उन" to "un",
        "इसका" to "iska", "उसका" to "uska", "इसके" to "iske", "उसके" to "uske",
        "इसमें" to "ismein", "उसमें" to "usmein", "इसकी" to "iski", "उसकी" to "uski",
        "हटा" to "hata", "हटाओ" to "hatao", "हटाना" to "hatana", "दिखाई" to "dikhai",
        "पड़ता" to "padta", "जाता" to "jata", "जाती" to "jati", "जाते" to "jate",
        "आता" to "aata", "आती" to "aati", "आते" to "aate",
        "रखो" to "rakho", "रखें" to "rakhen", "रखना" to "rakhna",
        "लिखो" to "likho", "लिखना" to "likhna", "चाहिए" to "chahiye",
        "जैसा" to "jaisa", "जैसे" to "jaise", "वैसा" to "waisa", "वैसे" to "waise",
        "कैसा" to "kaisa", "कैसे" to "kaise", "किस" to "kis", "जिसे" to "jise",
        "हमेशा" to "hamesha", "नया" to "naya", "नई" to "nai", "नये" to "naye",
        "पूरा" to "pura", "पूरी" to "puri", "पूरे" to "pure", "सारा" to "sara", "सारे" to "sare", "सारी" to "sari",
        "चलो" to "chalo", "बताओ" to "batao", "बोलो" to "bolo", "सुनो" to "suno",
        "देता" to "deta", "देती" to "deti", "देते" to "dete",
        "गया" to "gaya", "गई" to "gai", "गयी" to "gayi", "गए" to "gaye", "गये" to "gaye"
    )

    private val DEV_INDEP_VOWELS = mapOf(
        'अ' to "a", 'आ' to "aa", 'इ' to "i", 'ई' to "ee",
        'उ' to "u", 'ऊ' to "oo", 'ऋ' to "ri",
        'ए' to "e", 'ऐ' to "ai", 'ओ' to "o", 'औ' to "au",
        'ऑ' to "o", 'ऍ' to "e", 'ऄ' to "a"
    )

    private val DEV_MATRAS = mapOf(
        'ा' to "a", 'ि' to "i", 'ी' to "i", 'ु' to "u", 'ू' to "u",
        'ृ' to "ri", 'े' to "e", 'ै' to "ai", 'ो' to "o", 'ौ' to "au",
        'ॉ' to "o", 'ॅ' to "e"
    )

    private val DEV_CONSONANTS = mapOf(
        'क' to "k", 'ख' to "kh", 'ग' to "g", 'घ' to "gh", 'ङ' to "n",
        'च' to "ch", 'छ' to "chh", 'ज' to "j", 'झ' to "jh", 'ञ' to "ny",
        'ट' to "t", 'ठ' to "th", 'ड' to "d", 'ढ' to "dh", 'ण' to "n",
        'त' to "t", 'थ' to "th", 'द' to "d", 'ध' to "dh", 'न' to "n",
        'प' to "p", 'फ' to "ph", 'ब' to "b", 'भ' to "bh", 'म' to "m",
        'य' to "y", 'र' to "r", 'ल' to "l", 'ळ' to "l", 'व' to "v",
        'श' to "sh", 'ष' to "sh", 'स' to "s", 'ह' to "h",
        'ऩ' to "n", 'ऱ' to "r", 'ऴ' to "l"
    )

    private val DEV_NUKTA_CONSONANTS = mapOf(
        'क' to "q", 'ख' to "kh", 'ग' to "gh", 'ज' to "z",
        'ड' to "d", 'ढ' to "dh", 'फ' to "f", 'य' to "y"
    )

    private val DEV_DIGITS = mapOf(
        '०' to '0', '१' to '1', '२' to '2', '३' to '3', '४' to '4',
        '५' to '5', '६' to '6', '७' to '7', '८' to '8', '९' to '9'
    )

    private val KANA_DIGRAPHS = mapOf(
        "きゃ" to "kya", "きゅ" to "kyu", "きょ" to "kyo",
        "しゃ" to "sha", "しゅ" to "shu", "しょ" to "sho",
        "ちゃ" to "cha", "ちゅ" to "chu", "ちょ" to "cho",
        "にゃ" to "nya", "にゅ" to "nyu", "にょ" to "nyo",
        "ひゃ" to "hya", "ひゅ" to "hyu", "ひょ" to "hyo",
        "みゃ" to "mya", "みゅ" to "myu", "みょ" to "myo",
        "りゃ" to "rya", "りゅ" to "ryu", "りょ" to "ryo",
        "ぎゃ" to "gya", "ぎゅ" to "gyu", "ぎょ" to "gyo",
        "じゃ" to "ja", "じゅ" to "ju", "じょ" to "jo",
        "びゃ" to "bya", "びゅ" to "byu", "びょ" to "byo",
        "ぴゃ" to "pya", "ぴゅ" to "pyu", "ぴょ" to "pyo",
        "キャ" to "kya", "キュ" to "kyu", "キョ" to "kyo",
        "シャ" to "sha", "シュ" to "shu", "ショ" to "sho",
        "チャ" to "cha", "チュ" to "chu", "チョ" to "cho",
        "ニャ" to "nya", "ニュ" to "nyu", "ニョ" to "nyo",
        "ヒャ" to "hya", "ヒュ" to "hyu", "ヒョ" to "hyo",
        "ミャ" to "mya", "ミュ" to "myu", "ミョ" to "myo",
        "リャ" to "rya", "リュ" to "ryu", "リョ" to "ryo",
        "ギャ" to "gya", "ギュ" to "gyu", "ギョ" to "gyo",
        "ジャ" to "ja", "ジュ" to "ju", "ジョ" to "jo",
        "ビャ" to "bya", "ビュ" to "byu", "ビョ" to "byo",
        "ピャ" to "pya", "ピュ" to "pyu", "ピョ" to "pyo",
        "ティ" to "ti", "ディ" to "di", "ファ" to "fa", "フィ" to "fi",
        "フェ" to "fe", "フォ" to "fo", "ウィ" to "wi", "ウェ" to "we", "ウォ" to "wo"
    )

    private val KANA_SINGLE = mapOf(
        'あ' to "a", 'い' to "i", 'う' to "u", 'え' to "e", 'お' to "o",
        'か' to "ka", 'き' to "ki", 'く' to "ku", 'け' to "ke", 'こ' to "ko",
        'さ' to "sa", 'し' to "shi", 'す' to "su", 'せ' to "se", 'そ' to "so",
        'た' to "ta", 'ち' to "chi", 'つ' to "tsu", 'て' to "te", 'と' to "to",
        'な' to "na", 'に' to "ni", 'ぬ' to "nu", 'ね' to "ne", 'の' to "no",
        'は' to "ha", 'ひ' to "hi", 'ふ' to "fu", 'へ' to "he", 'ほ' to "ho",
        'ま' to "ma", 'み' to "mi", 'む' to "mu", 'め' to "me", 'も' to "mo",
        'や' to "ya", 'ゆ' to "yu", 'よ' to "yo",
        'ら' to "ra", 'り' to "ri", 'る' to "ru", 'れ' to "re", 'ろ' to "ro",
        'わ' to "wa", 'を' to "o", 'ん' to "n",
        'が' to "ga", 'ぎ' to "gi", 'ぐ' to "gu", 'げ' to "ge", 'ご' to "go",
        'ざ' to "za", 'じ' to "ji", 'ず' to "zu", 'ぜ' to "ze", 'ぞ' to "zo",
        'だ' to "da", 'ぢ' to "ji", 'づ' to "zu", 'で' to "de", 'ど' to "do",
        'ば' to "ba", 'び' to "bi", 'ぶ' to "bu", 'べ' to "be", 'ぼ' to "bo",
        'ぱ' to "pa", 'ぴ' to "pi", 'ぷ' to "pu", 'ぺ' to "pe", 'ぽ' to "po",
        'ぁ' to "a", 'ぃ' to "i", 'ぅ' to "u", 'ぇ' to "e", 'ぉ' to "o",
        'ゃ' to "ya", 'ゅ' to "yu", 'ょ' to "yo",
        'ア' to "a", 'イ' to "i", 'ウ' to "u", 'エ' to "e", 'オ' to "o",
        'カ' to "ka", 'キ' to "ki", 'ク' to "ku", 'ケ' to "ke", 'コ' to "ko",
        'サ' to "sa", 'シ' to "shi", 'ス' to "su", 'セ' to "se", 'ソ' to "so",
        'タ' to "ta", 'チ' to "chi", 'ツ' to "tsu", 'テ' to "te", 'ト' to "to",
        'ナ' to "na", 'ニ' to "ni", 'ヌ' to "nu", 'ネ' to "ne", 'ノ' to "no",
        'ハ' to "ha", 'ヒ' to "hi", 'フ' to "fu", 'ヘ' to "he", 'ホ' to "ho",
        'マ' to "ma", 'ミ' to "mi", 'ム' to "mu", 'メ' to "me", 'モ' to "mo",
        'ヤ' to "ya", 'ユ' to "yu", 'ヨ' to "yo",
        'ラ' to "ra", 'リ' to "ri", 'ル' to "ru", 'レ' to "re", 'ロ' to "ro",
        'ワ' to "wa", 'ヲ' to "o", 'ン' to "n",
        'ガ' to "ga", 'ギ' to "gi", 'グ' to "gu", 'ゲ' to "ge", 'ゴ' to "go",
        'ザ' to "za", 'ジ' to "ji", 'ズ' to "zu", 'ゼ' to "ze", 'ゾ' to "zo",
        'ダ' to "da", 'ヂ' to "ji", 'ヅ' to "zu", 'デ' to "de", 'ド' to "do",
        'バ' to "ba", 'ビ' to "bi", 'ブ' to "bu", 'ベ' to "be", 'ボ' to "bo",
        'パ' to "pa", 'ピ' to "pi", 'プ' to "pu", 'ペ' to "pe", 'ポ' to "po",
        'ァ' to "a", 'ィ' to "i", 'ゥ' to "u", 'ェ' to "e", 'ォ' to "o",
        'ャ' to "ya", 'ュ' to "yu", 'ョ' to "yo", 'ヴ' to "v"
    )

    @RequiresApi(Build.VERSION_CODES.Q)
    private object Api29Transliterator {
        private val transliterator by lazy {
            runCatching { android.icu.text.Transliterator.getInstance("Any-Latin; Latin-ASCII") }.getOrNull()
        }

        fun toLatin(text: String): String? = runCatching { transliterator?.transliterate(text) }.getOrNull()
    }

    /**
     * Converts any non-Latin runs in [input] into clean Roman/Hinglish/Romaji text while keeping
     * all English/ASCII words, numbers, and punctuation intact.
     */
    fun toRomanHinglish(input: String): String {
        if (input.isEmpty()) return input
        var hasNonAscii = false
        for (ch in input) {
            if (ch.code > 127) {
                hasNonAscii = true
                break
            }
        }
        if (!hasNonAscii) return input

        val out = StringBuilder(input.length)
        var i = 0
        while (i < input.length) {
            val ch = input[i]
            when {
                isDevanagari(ch) -> {
                    val start = i
                    while (i < input.length && isDevanagari(input[i])) i++
                    out.append(devanagariWordToHinglish(input.substring(start, i)))
                }
                isKana(ch) -> {
                    val start = i
                    while (i < input.length && isKana(input[i])) i++
                    out.append(kanaToRomaji(input.substring(start, i)))
                }
                ch == '।' || ch == '॥' -> {
                    out.append('.')
                    i++
                }
                ch.code <= 127 -> {
                    out.append(ch)
                    i++
                }
                Character.isLetterOrDigit(ch) -> {
                    val start = i
                    while (i < input.length && input[i].code > 127 && !isDevanagari(input[i]) && !isKana(input[i]) && input[i] != '।' && input[i] != '॥' && !input[i].isWhitespace()) {
                        i++
                    }
                    out.append(romanizeOtherScript(input.substring(start, i)))
                }
                else -> {
                    // Replace curly/CJK punctuation or full-width marks smoothly where helpful
                    val mapped = when (ch) {
                        '。' -> "."
                        '、', '，' -> ", "
                        '？' -> "?"
                        '！' -> "!"
                        '：' -> ": "
                        else -> ch.toString()
                    }
                    out.append(mapped)
                    i++
                }
            }
        }
        return EXTRA_SPACES.replace(out.toString(), " ")
    }

    private fun isDevanagari(ch: Char): Boolean = ch.code in 0x0900..0x097F && ch != '।' && ch != '॥'

    private fun isKana(ch: Char): Boolean =
        ch.code in 0x3040..0x309F || ch.code in 0x30A0..0x30FF || ch == 'ー'

    private fun devanagariWordToHinglish(word: String): String {
        HINGLISH_LEXICON[word]?.let { return it }

        val sb = StringBuilder(word.length * 2)
        val n = word.length
        var i = 0
        var prevHadVowel = false

        while (i < n) {
            val ch = word[i]
            DEV_DIGITS[ch]?.let {
                sb.append(it)
                prevHadVowel = false
                i++
                continue
            }
            DEV_INDEP_VOWELS[ch]?.let { v ->
                // Mid-word 'आ' or final 'आ' reads more naturally as "aa"/"a"
                sb.append(if (ch == 'आ' && i == 0 && n <= 3) "aa" else if (ch == 'आ') "a" else v)
                prevHadVowel = true
                i++
                continue
            }
            if (ch == 'ं' || ch == 'ँ') {
                val nextCons = word.getOrNull(i + 1)
                val nasal = if (nextCons in listOf('प', 'फ', 'ब', 'भ', 'म')) "m" else "n"
                if (sb.lastOrNull() != nasal.first()) sb.append(nasal)
                prevHadVowel = true
                i++
                continue
            }
            if (ch == 'ः') {
                sb.append('h')
                prevHadVowel = true
                i++
                continue
            }

            // Special conjuncts: क्ष, त्र, ज्ञ, श्र
            if (i + 2 < n && word[i + 1] == '्') {
                val conjunct = when {
                    ch == 'क' && word[i + 2] == 'ष' -> "ksh"
                    ch == 'त' && word[i + 2] == 'र' -> "tr"
                    ch == 'ज' && word[i + 2] == 'ञ' -> "gy"
                    ch == 'श' && word[i + 2] == 'र' -> "shr"
                    else -> null
                }
                if (conjunct != null) {
                    i += 2
                    // Fall through to treat conjunct as the consonant onset starting at index i (word[i] is second char)
                    sb.append(conjunct)
                    i++
                    var afterIdx = i
                    val hasNukta = afterIdx < n && word[afterIdx] == '़'
                    if (hasNukta) afterIdx++
                    if (afterIdx < n && word[afterIdx] == '्') {
                        prevHadVowel = false
                        i = afterIdx + 1
                    } else if (afterIdx < n && DEV_MATRAS.containsKey(word[afterIdx])) {
                        sb.append(DEV_MATRAS[word[afterIdx]])
                        prevHadVowel = true
                        i = afterIdx + 1
                    } else {
                        val isEnd = afterIdx >= n || (afterIdx == n - 1 && word[afterIdx] in charArrayOf('ं', 'ँ', 'ः'))
                        if (!isEnd || sb.length <= 3) {
                            sb.append('a')
                            prevHadVowel = true
                        }
                        i = afterIdx
                    }
                    continue
                }
            }

            if (DEV_CONSONANTS.containsKey(ch)) {
                var idx = i + 1
                val hasNukta = idx < n && word[idx] == '़'
                if (hasNukta) idx++
                val base = (if (hasNukta) DEV_NUKTA_CONSONANTS[ch] else null) ?: DEV_CONSONANTS[ch]!!
                sb.append(base)

                if (idx < n && word[idx] == '्') {
                    // Explicit virama: half consonant, no schwa
                    prevHadVowel = false
                    i = idx + 1
                } else if (idx < n && DEV_MATRAS.containsKey(word[idx])) {
                    sb.append(DEV_MATRAS[word[idx]])
                    prevHadVowel = true
                    i = idx + 1
                } else {
                    // Bare consonant with inherent schwa decision
                    val atWordEnd = idx >= n || (idx == n - 1 && word[idx] in charArrayOf('ं', 'ँ', 'ः'))
                    val addSchwa = when {
                        atWordEnd -> i == 0 // Single-syllable word like "न" -> "na"
                        i == 0 -> true // First consonant always keeps inherent 'a' (e.g. "करना" -> "ka...")
                        !prevHadVowel -> true // After a consonant cluster / half consonant, add 'a' (e.g. "प्रथम" -> "pratham")
                        else -> {
                            // Schwa deletion: if preceded by vowel and followed by consonant + vowel matra, drop 'a'
                            // e.g. "करना" (ka + r + na), "चलते" (cha + l + te), "बदलना" (ba + da + l + na)
                            val nextConsIdx = idx
                            var nextVIdx = nextConsIdx + 1
                            if (nextVIdx < n && word[nextVIdx] == '़') nextVIdx++
                            val nextHasMatra = nextVIdx < n && DEV_MATRAS.containsKey(word[nextVIdx])
                            val nextIsWordEnd = nextVIdx >= n
                            !nextHasMatra && nextIsWordEnd // e.g. "बटन" -> ba+t+a+n = batan, "करना" -> ka+r+na = karna
                        }
                    }
                    if (addSchwa) {
                        sb.append('a')
                        prevHadVowel = true
                    } else {
                        prevHadVowel = false
                    }
                    i = idx
                }
                continue
            }

            DEV_MATRAS[ch]?.let {
                sb.append(it)
                prevHadVowel = true
                i++
                continue
            }

            if (ch == '्' || ch == '़') {
                prevHadVowel = false
                i++
                continue
            }

            sb.append(ch)
            i++
        }
        return sb.toString()
    }

    private fun kanaToRomaji(text: String): String {
        val sb = StringBuilder(text.length * 2)
        var i = 0
        var geminateNext = false
        while (i < text.length) {
            val ch = text[i]
            if (ch == 'っ' || ch == 'ッ') {
                geminateNext = true
                i++
                continue
            }
            if (ch == 'ー') {
                val lastVowel = sb.lastOrNull()
                if (lastVowel in listOf('a', 'i', 'u', 'e', 'o')) {
                    sb.append(if (lastVowel == 'o' || lastVowel == 'e') 'u' else lastVowel)
                }
                i++
                continue
            }
            val syl = if (i + 1 < text.length) KANA_DIGRAPHS[text.substring(i, i + 2)] else null
            val out = if (syl != null) {
                i += 2
                syl
            } else {
                i++
                KANA_SINGLE[ch] ?: ch.toString()
            }
            if (geminateNext && out.isNotEmpty() && out[0] in 'a'..'z' && out[0] !in listOf('a', 'i', 'u', 'e', 'o', 'n')) {
                sb.append(if (out.startsWith("ch")) 't' else out[0])
            }
            geminateNext = false
            sb.append(out)
        }
        return sb.toString()
    }

    private fun romanizeOtherScript(segment: String): String {
        val transliterated = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            Api29Transliterator.toLatin(segment)
        } else null
        val base = transliterated ?: segment
        val normalized = Normalizer.normalize(base, Normalizer.Form.NFD)
        return NON_SPACING_MARKS.replace(normalized, "")
    }
}
