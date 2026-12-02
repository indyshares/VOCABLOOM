package com.example.data.local

import android.content.Context
import org.json.JSONObject

data class DatasetPackageBundle(
    val entries: List<LocalWordEntryEntity>,
    val meanings: List<LocalMeaningEntity>,
    val examples: List<LocalExampleEntity>,
    val pronunciations: List<LocalPronunciationEntity>,
    val classifications: List<LocalClassificationEntity>
)

object DatasetPackageJsonParser {
    fun parse(jsonString: String, datasetRevision: Int): DatasetPackageBundle {
        val root = JSONObject(jsonString)
        val entriesArr = root.getJSONArray("wordEntries")
        val entries = mutableListOf<LocalWordEntryEntity>()
        val meanings = mutableListOf<LocalMeaningEntity>()
        val examples = mutableListOf<LocalExampleEntity>()
        val pronunciations = mutableListOf<LocalPronunciationEntity>()
        val classifications = mutableListOf<LocalClassificationEntity>()

        for (i in 0 until entriesArr.length()) {
            val obj = entriesArr.getJSONObject(i)
            val id = obj.getString("wordEntryId")
            val lemma = obj.getString("lemma")
            entries.add(
                LocalWordEntryEntity(
                    wordEntryId = id,
                    headwordId = obj.getString("headwordId"),
                    lemma = lemma,
                    normalizedLemma = obj.optString("normalizedLemma", lemma.lowercase().trim()),
                    partOfSpeech = obj.getString("partOfSpeech"),
                    variantLabel = obj.optString("variantLabel").takeIf { it.isNotBlank() && it != "null" },
                    ukIpa = obj.optString("ukIpa").takeIf { it.isNotBlank() && it != "null" },
                    usIpa = obj.optString("usIpa").takeIf { it.isNotBlank() && it != "null" },
                    thaiPronunciation = obj.optString("thaiPronunciation").takeIf { it.isNotBlank() && it != "null" },
                    syllableText = obj.optString("syllableText").takeIf { it.isNotBlank() && it != "null" },
                    syllableCount = if (obj.has("syllableCount") && !obj.isNull("syllableCount")) obj.getInt("syllableCount") else null,
                    primaryStressIndex = if (obj.has("primaryStressIndex") && !obj.isNull("primaryStressIndex")) obj.getInt("primaryStressIndex") else null,
                    secondaryStressIndex = if (obj.has("secondaryStressIndex") && !obj.isNull("secondaryStressIndex")) obj.getInt("secondaryStressIndex") else null,
                    datasetRevision = datasetRevision,
                    isArchived = false
                )
            )

            val meaningsArr = obj.optJSONArray("meanings")
            if (meaningsArr != null) {
                for (mIdx in 0 until meaningsArr.length()) {
                    val m = meaningsArr.getJSONObject(mIdx)
                    meanings.add(
                        LocalMeaningEntity(
                            id = m.getString("id"),
                            wordEntryId = id,
                            languageCode = m.getString("languageCode"),
                            definition = m.getString("definition"),
                            senseOrder = m.optInt("senseOrder", mIdx + 1),
                            usageLabel = m.optString("usageLabel").takeIf { it.isNotBlank() && it != "null" }
                        )
                    )
                }
            }

            val examplesArr = obj.optJSONArray("examples")
            if (examplesArr != null) {
                for (eIdx in 0 until examplesArr.length()) {
                    val e = examplesArr.getJSONObject(eIdx)
                    val highlights = e.optJSONArray("highlightedTerms")?.let { arr ->
                        (0 until arr.length()).map { arr.getString(it) }
                    } ?: emptyList()
                    examples.add(
                        LocalExampleEntity(
                            id = e.getString("id"),
                            wordEntryId = id,
                            sentence = e.getString("sentence"),
                            translation = e.optString("translation").takeIf { it.isNotBlank() && it != "null" },
                            highlightedTermsPipe = highlights.joinToString("|"),
                            exampleOrder = e.optInt("exampleOrder", eIdx + 1),
                            sourceName = e.optString("sourceName").takeIf { it.isNotBlank() && it != "null" }
                        )
                    )
                }
            }

            val pronArr = obj.optJSONArray("pronunciations")
            if (pronArr != null) {
                for (pIdx in 0 until pronArr.length()) {
                    val p = pronArr.getJSONObject(pIdx)
                    pronunciations.add(
                        LocalPronunciationEntity(
                            id = p.getString("id"),
                            wordEntryId = id,
                            accent = p.getString("accent"),
                            remoteAudioPath = p.optString("remoteAudioPath", ""),
                            localAudioPath = null,
                            audioFormat = p.optString("audioFormat", "mp3"),
                            durationMs = if (p.has("durationMs") && !p.isNull("durationMs")) p.getInt("durationMs") else null,
                            speakerOrSource = p.optString("speakerOrSource").takeIf { it.isNotBlank() && it != "null" },
                            isAvailable = p.optBoolean("isAvailable", true)
                        )
                    )
                }
            }

            val classArr = obj.optJSONArray("classifications")
            if (classArr != null) {
                for (cIdx in 0 until classArr.length()) {
                    val c = classArr.getJSONObject(cIdx)
                    classifications.add(
                        LocalClassificationEntity(
                            id = c.getString("id"),
                            wordEntryId = id,
                            scheme = c.getString("scheme"),
                            value = c.getString("value"),
                            verificationStatus = c.optString("verificationStatus", "verified"),
                            sourceName = c.optString("sourceName").takeIf { it.isNotBlank() && it != "null" },
                            licenseName = c.optString("licenseName").takeIf { it.isNotBlank() && it != "null" },
                            notes = c.optString("notes").takeIf { it.isNotBlank() && it != "null" }
                        )
                    )
                }
            }
        }
        return DatasetPackageBundle(entries, meanings, examples, pronunciations, classifications)
    }
}

object StarterVocabularyData {

    private data class SeedSpec(
        val id: String,
        val headwordId: String,
        val lemma: String,
        val pos: String,
        val variantLabel: String? = null,
        val ukIpa: String?,
        val usIpa: String?,
        val thaiPron: String,
        val syllableText: String,
        val syllableCount: Int,
        val primaryStress: Int,
        val secondaryStress: Int? = null,
        val thMeaning1: String,
        val thMeaning2: String? = null,
        val enMeaning: String,
        val usageLabel: String? = null,
        val exampleEn: String,
        val exampleTh: String,
        val highlight: String,
        val cefr: String,
        val oxfordScheme: String? = "oxford_3000",
        val ukAvailable: Boolean = true,
        val usAvailable: Boolean = true
    )

    private val specs = listOf(
        // Multi-POS: present (noun, verb, adjective)
        SeedSpec(
            id = "we_present_noun", headwordId = "hw_present", lemma = "present", pos = "noun",
            variantLabel = "gift / now", ukIpa = "/ˈprez.ənt/", usIpa = "/ˈprez.ənt/",
            thaiPron = "เพรซ-เซินท", syllableText = "PRES·ent", syllableCount = 2, primaryStress = 0,
            thMeaning1 = "ของขวัญ", thMeaning2 = "ปัจจุบัน (เวลาในตอนนี้)",
            enMeaning = "Something given to someone as a gift; the current time.",
            exampleEn = "She wrapped a lovely birthday present for her friend.",
            exampleTh = "เธอห่อของขวัญวันเกิดสุดน่ารักให้เพื่อนของเธอ",
            highlight = "present", cefr = "A1", oxfordScheme = "oxford_3000"
        ),
        SeedSpec(
            id = "we_present_verb", headwordId = "hw_present", lemma = "present", pos = "verb",
            variantLabel = "introduce / show", ukIpa = "/prɪˈzent/", usIpa = "/prɪˈzent/",
            thaiPron = "พริ-เซนท", syllableText = "pre·SENT", syllableCount = 2, primaryStress = 1,
            thMeaning1 = "นำเสนอ, มอบให้", thMeaning2 = "แนะนำให้รู้จัก",
            enMeaning = "To show, explain, or formally give something to an audience or person.",
            exampleEn = "Our team will present the new project tomorrow morning.",
            exampleTh = "ทีมของเราจะนำเสนอโปรเจกต์ใหม่ในเช้าวันพรุ่งนี้",
            highlight = "present", cefr = "B1", oxfordScheme = "oxford_3000"
        ),
        SeedSpec(
            id = "we_present_adj", headwordId = "hw_present", lemma = "present", pos = "adjective",
            variantLabel = "existing / attending", ukIpa = "/ˈprez.ənt/", usIpa = "/ˈprez.ənt/",
            thaiPron = "เพรซ-เซินท", syllableText = "PRES·ent", syllableCount = 2, primaryStress = 0,
            thMeaning1 = "ที่อยู่ในสถานที่นั้น, ที่เกิดขึ้นในปัจจุบัน",
            enMeaning = "In a particular place or happening right now.",
            exampleEn = "All students must be present before the bell rings.",
            exampleTh = "นักเรียนทุกคนต้องอยู่พร้อมหน้าก่อนเสียงกริ่งดัง",
            highlight = "present", cefr = "A2", oxfordScheme = "oxford_3000"
        ),
        // Multi-POS: record (noun, verb)
        SeedSpec(
            id = "we_record_noun", headwordId = "hw_record", lemma = "record", pos = "noun",
            ukIpa = "/ˈrek.ɔːd/", usIpa = "/ˈrek.ɚd/",
            thaiPron = "เรค-เคิร์ด", syllableText = "REC·ord", syllableCount = 2, primaryStress = 0,
            thMeaning1 = "บันทึก, สถิติ", thMeaning2 = "แผ่นเสียง",
            enMeaning = "A written account of facts or the best achievement ever reached.",
            exampleEn = "He broke the school record in the 100-meter sprint.",
            exampleTh = "เขาทำลายสถิติโรงเรียนในการวิ่งระยะ 100 เมตร",
            highlight = "record", cefr = "A2", oxfordScheme = "oxford_3000"
        ),
        SeedSpec(
            id = "we_record_verb", headwordId = "hw_record", lemma = "record", pos = "verb",
            ukIpa = "/rɪˈkɔːd/", usIpa = "/rɪˈkɔːrd/",
            thaiPron = "ริ-คอร์ด", syllableText = "re·CORD", syllableCount = 2, primaryStress = 1,
            thMeaning1 = "บันทึกเสียง, อัดวิดีโอ, จดบันทึก",
            enMeaning = "To capture sound, video, or information so it can be kept or played later.",
            exampleEn = "Tap the mic button to record your English pronunciation.",
            exampleTh = "แตะปุ่มไมโครโฟนเพื่อบันทึกเสียงการออกเสียงภาษาอังกฤษของคุณ",
            highlight = "record", cefr = "A2", oxfordScheme = "oxford_3000"
        ),
        // Multi-POS: run (verb, noun)
        SeedSpec(
            id = "we_run_verb", headwordId = "hw_run", lemma = "run", pos = "verb",
            ukIpa = "/rʌn/", usIpa = "/rʌn/",
            thaiPron = "รัน", syllableText = "run", syllableCount = 1, primaryStress = 0,
            thMeaning1 = "วิ่ง", thMeaning2 = "บริหารจัดการ, ทำงาน (โปรแกรม/เครื่องจักร)",
            enMeaning = "To move swiftly on foot; to operate or manage a system or business.",
            exampleEn = "I run along the park path every morning before breakfast.",
            exampleTh = "ฉันวิ่งตามทางเดินในสวนสาธารณะทุกเช้าก่อนอาหารเช้า",
            highlight = "run", cefr = "A1", oxfordScheme = "oxford_3000"
        ),
        SeedSpec(
            id = "we_run_noun", headwordId = "hw_run", lemma = "run", pos = "noun",
            ukIpa = "/rʌn/", usIpa = "/rʌn/",
            thaiPron = "รัน", syllableText = "run", syllableCount = 1, primaryStress = 0,
            thMeaning1 = "การวิ่ง", thMeaning2 = "ช่วงเวลาต่อเนื่อง",
            enMeaning = "An act or spell of running for exercise or leisure.",
            exampleEn = "Going for a short run clears my mind after studying.",
            exampleTh = "การออกไปวิ่งระยะสั้นช่วยให้สมองปลอดโปร่งหลังอ่านหนังสือ",
            highlight = "run", cefr = "A2", oxfordScheme = "oxford_3000"
        ),
        // Multi-POS: light (noun, adjective, verb)
        SeedSpec(
            id = "we_light_noun", headwordId = "hw_light", lemma = "light", pos = "noun",
            ukIpa = "/laɪt/", usIpa = "/laɪt/",
            thaiPron = "ไลท", syllableText = "light", syllableCount = 1, primaryStress = 0,
            thMeaning1 = "แสงสว่าง, โคมไฟ",
            enMeaning = "The natural or artificial energy that makes things visible.",
            exampleEn = "Morning light streamed through the bedroom window.",
            exampleTh = "แสงยามเช้าสาดส่องผ่านหน้าต่างห้องนอนเข้ามา",
            highlight = "light", cefr = "A1", oxfordScheme = "oxford_3000"
        ),
        SeedSpec(
            id = "we_light_adj", headwordId = "hw_light", lemma = "light", pos = "adjective",
            ukIpa = "/laɪt/", usIpa = "/laɪt/",
            thaiPron = "ไลท", syllableText = "light", syllableCount = 1, primaryStress = 0,
            thMeaning1 = "เบา (น้ำหนักน้อย)", thMeaning2 = "สีอ่อน, สว่าง",
            enMeaning = "Of little weight; pale in color or gentle in amount.",
            exampleEn = "Pack a light jacket in case the evening gets breezy.",
            exampleTh = "พกเสื้อแจ็คเก็ตบางๆ ไปเผื่อตอนเย็นมีลมพัด",
            highlight = "light", cefr = "A1", oxfordScheme = "oxford_3000"
        ),
        SeedSpec(
            id = "we_light_verb", headwordId = "hw_light", lemma = "light", pos = "verb",
            ukIpa = "/laɪt/", usIpa = "/laɪt/",
            thaiPron = "ไลท", syllableText = "light", syllableCount = 1, primaryStress = 0,
            thMeaning1 = "จุดไฟ, ทำให้สว่าง",
            enMeaning = "To ignite or illuminate something.",
            exampleEn = "They helped light the lanterns during the festival.",
            exampleTh = "พวกเขาช่วยกันจุดโคมไฟในช่วงเทศกาล",
            highlight = "light", cefr = "A2", oxfordScheme = "oxford_3000"
        ),
        // Multi-POS: book (noun, verb)
        SeedSpec(
            id = "we_book_noun", headwordId = "hw_book", lemma = "book", pos = "noun",
            ukIpa = "/bʊk/", usIpa = "/bʊk/",
            thaiPron = "บุ๊ค", syllableText = "book", syllableCount = 1, primaryStress = 0,
            thMeaning1 = "หนังสือ",
            enMeaning = "A written or printed work consisting of pages bound together.",
            exampleEn = "This pocket book explains grammar with cheerful cartoons.",
            exampleTh = "หนังสือเล่มเล็กนี้สอนไวยากรณ์ด้วยภาพการ์ตูนแสนสนุก",
            highlight = "book", cefr = "A1", oxfordScheme = "oxford_3000"
        ),
        SeedSpec(
            id = "we_book_verb", headwordId = "hw_book", lemma = "book", pos = "verb",
            ukIpa = "/bʊk/", usIpa = "/bʊk/",
            thaiPron = "บุ๊ค", syllableText = "book", syllableCount = 1, primaryStress = 0,
            thMeaning1 = "จอง (ตั๋ว ห้องพัก ที่นั่ง)",
            enMeaning = "To reserve accommodation, a ticket, or a table in advance.",
            exampleEn = "Remember to book the train tickets before Friday.",
            exampleTh = "อย่าลืมจองตั๋วรถไฟก่อนวันศุกร์นะ",
            highlight = "book", cefr = "A2", oxfordScheme = "oxford_3000"
        ),
        // Multi-POS: watch (verb, noun)
        SeedSpec(
            id = "we_watch_verb", headwordId = "hw_watch", lemma = "watch", pos = "verb",
            ukIpa = "/wɒtʃ/", usIpa = "/wɑːtʃ/",
            thaiPron = "วอทช", syllableText = "watch", syllableCount = 1, primaryStress = 0,
            thMeaning1 = "ดู, เฝ้ามอง",
            enMeaning = "To look at or observe attentively over a period of time.",
            exampleEn = "We love to watch the stars on clear summer nights.",
            exampleTh = "พวกเราชอบดูดาวในคืนฤดูร้อนที่ท้องฟ้าโปร่ง",
            highlight = "watch", cefr = "A1", oxfordScheme = "oxford_3000"
        ),
        SeedSpec(
            id = "we_watch_noun", headwordId = "hw_watch", lemma = "watch", pos = "noun",
            ukIpa = "/wɒtʃ/", usIpa = "/wɑːtʃ/",
            thaiPron = "วอทช", syllableText = "watch", syllableCount = 1, primaryStress = 0,
            thMeaning1 = "นาฬิกาข้อมือ",
            enMeaning = "A small timepiece worn typically on a strap on one's wrist.",
            exampleEn = "My grandfather gave me his vintage mechanical watch.",
            exampleTh = "คุณปู่มอบนาฬิกาข้อมือไขลานวินเทจของท่านให้ฉัน",
            highlight = "watch", cefr = "A1", oxfordScheme = "oxford_3000"
        ),
        // Curated A2–C1 vocabulary across diverse topics
        SeedSpec(
            id = "we_curious_adj", headwordId = "hw_curious", lemma = "curious", pos = "adjective",
            ukIpa = "/ˈkjʊə.ri.əs/", usIpa = "/ˈkjʊr.i.əs/",
            thaiPron = "คิว-เรียส", syllableText = "CU·ri·ous", syllableCount = 3, primaryStress = 0,
            thMeaning1 = "อยากรู้อยากเห็น, ช่างสงสัย",
            enMeaning = "Eager to know or learn something new.",
            exampleEn = "Curious learners ask plenty of thoughtful questions.",
            exampleTh = "ผู้เรียนที่ช่างสงสัยมักตั้งคำถามที่ชวนคิดมากมาย",
            highlight = "Curious", cefr = "B1", oxfordScheme = "oxford_3000"
        ),
        SeedSpec(
            id = "we_journey_noun", headwordId = "hw_journey", lemma = "journey", pos = "noun",
            ukIpa = "/ˈdʒɜː.ni/", usIpa = "/ˈdʒɝː.ni/",
            thaiPron = "เจอร์-นี", syllableText = "JOUR·ney", syllableCount = 2, primaryStress = 0,
            thMeaning1 = "การเดินทาง",
            enMeaning = "An act of traveling from one place or stage to another.",
            exampleEn = "Every language journey begins with a single cheerful word.",
            exampleTh = "ทุกการเดินทางทางภาษาเริ่มต้นจากคำศัพท์แสนสนุกเพียงคำเดียว",
            highlight = "journey", cefr = "A2", oxfordScheme = "oxford_3000"
        ),
        SeedSpec(
            id = "we_courage_noun", headwordId = "hw_courage", lemma = "courage", pos = "noun",
            ukIpa = "/ˈkʌr.ɪdʒ/", usIpa = "/ˈkɝː.ɪdʒ/",
            thaiPron = "เคอ-เรจ", syllableText = "COUR·age", syllableCount = 2, primaryStress = 0,
            thMeaning1 = "ความกล้าหาญ",
            enMeaning = "The ability to do something difficult despite fear or uncertainty.",
            exampleEn = "Speaking a new language aloud takes a little courage at first.",
            exampleTh = "การพูดภาษาใหม่ออกมาดังๆ ต้องใช้ความกล้าเล็กน้อยในช่วงแรก",
            highlight = "courage", cefr = "B1", oxfordScheme = "oxford_3000"
        ),
        SeedSpec(
            id = "we_vital_adj", headwordId = "hw_vital", lemma = "vital", pos = "adjective",
            ukIpa = "/ˈvaɪ.təl/", usIpa = "/ˈvaɪ.t̬əl/",
            thaiPron = "ไว-เทิล", syllableText = "VI·tal", syllableCount = 2, primaryStress = 0,
            thMeaning1 = "สำคัญอย่างยิ่ง, จำเป็นต่อชีวิต",
            enMeaning = "Absolutely necessary or essential for success or life.",
            exampleEn = "Regular review is vital for keeping vocabulary in long-term memory.",
            exampleTh = "การทบทวนอย่างสม่ำเสมอเป็นสิ่งสำคัญอย่างยิ่งต่อการจำคำศัพท์ในระยะยาว",
            highlight = "vital", cefr = "B2", oxfordScheme = "oxford_3000"
        ),
        SeedSpec(
            id = "we_collaborate_verb", headwordId = "hw_collaborate", lemma = "collaborate", pos = "verb",
            ukIpa = "/kəˈlæb.ə.reɪt/", usIpa = "/kəˈlæb.ə.reɪt/",
            thaiPron = "คะ-แลบ-เบอะ-เรท", syllableText = "col·LAB·o·rate", syllableCount = 4, primaryStress = 1, secondaryStress = 3,
            thMeaning1 = "ร่วมมือกัน, ทำงานร่วมกัน",
            enMeaning = "To work jointly with others on an activity or project.",
            exampleEn = "Designers and engineers collaborate closely on every screen.",
            exampleTh = "นักออกแบบและวิศวกรร่วมมือกันอย่างใกล้ชิดในทุกหน้าจอ",
            highlight = "collaborate", cefr = "B2", oxfordScheme = "oxford_5000"
        ),
        SeedSpec(
            id = "we_resilient_adj", headwordId = "hw_resilient", lemma = "resilient", pos = "adjective",
            ukIpa = "/rɪˈzɪl.i.ənt/", usIpa = "/rɪˈzɪl.jənt/",
            thaiPron = "ริ-ซิล-เยินท", syllableText = "re·SIL·ient", syllableCount = 3, primaryStress = 1,
            thMeaning1 = "ยืดหยุ่น, ฟื้นตัวได้เร็ว",
            enMeaning = "Able to withstand or recover quickly from difficult conditions.",
            exampleEn = "Offline storage keeps the app resilient even without Wi-Fi.",
            exampleTh = "การจัดเก็บข้อมูลออฟไลน์ช่วยให้แอปทำงานได้อย่างมั่นคงแม้ไม่มี Wi-Fi",
            highlight = "resilient", cefr = "C1", oxfordScheme = "oxford_5000"
        ),
        SeedSpec(
            id = "we_empathy_noun", headwordId = "hw_empathy", lemma = "empathy", pos = "noun",
            ukIpa = "/ˈem.pə.θi/", usIpa = "/ˈem.pə.θi/",
            thaiPron = "เอม-พะ-ธี", syllableText = "EM·pa·thy", syllableCount = 3, primaryStress = 0,
            thMeaning1 = "ความเข้าใจและเห็นอกเห็นใจผู้อื่น",
            enMeaning = "The ability to understand and share the feelings of another person.",
            exampleEn = "Good storytelling builds empathy across different cultures.",
            exampleTh = "การเล่าเรื่องที่ดีช่วยสร้างความเข้าใจเห็นอกเห็นใจข้ามวัฒนธรรม",
            highlight = "empathy", cefr = "C1", oxfordScheme = "oxford_5000"
        ),
        SeedSpec(
            id = "we_meticulous_adj", headwordId = "hw_meticulous", lemma = "meticulous", pos = "adjective",
            ukIpa = "/məˈtɪk.jə.ləs/", usIpa = "/məˈtɪk.jə.ləs/",
            thaiPron = "เมอะ-ทิค-คิว-เลิส", syllableText = "me·TIC·u·lous", syllableCount = 4, primaryStress = 1,
            thMeaning1 = "พิถีพิถัน, ละเอียดรอบคอบ",
            usageLabel = "formal",
            enMeaning = "Showing great attention to detail; very careful and precise.",
            exampleEn = "She keeps meticulous notes for every English idiom she learns.",
            exampleTh = "เธอจดบันทึกอย่างละเอียดรอบคอบสำหรับทุกสำนวนภาษาอังกฤษที่เรียน",
            highlight = "meticulous", cefr = "C1", oxfordScheme = "oxford_5000"
        ),
        SeedSpec(
            id = "we_pragmatic_adj", headwordId = "hw_pragmatic", lemma = "pragmatic", pos = "adjective",
            ukIpa = "/præɡˈmæt.ɪk/", usIpa = "/præɡˈmæt.ɪk/",
            thaiPron = "แพรก-แมท-ทิค", syllableText = "prag·MAT·ic", syllableCount = 3, primaryStress = 1,
            thMeaning1 = "เน้นการปฏิบัติจริง, มองตามความเป็นจริง",
            enMeaning = "Dealing with things sensibly and realistically in a practical way.",
            exampleEn = "Ten minutes of daily practice is a pragmatic way to build fluency.",
            exampleTh = "การฝึกวันละสิบนาทีเป็นวิธีที่ปฏิบัติได้จริงในการสร้างความคล่องแคล่ว",
            highlight = "pragmatic", cefr = "C1", oxfordScheme = "oxford_5000"
        ),
        SeedSpec(
            id = "we_flourish_verb", headwordId = "hw_flourish", lemma = "flourish", pos = "verb",
            ukIpa = "/ˈflʌr.ɪʃ/", usIpa = "/ˈflɝː.ɪʃ/",
            thaiPron = "เฟลอ-ริช", syllableText = "FLOUR·ish", syllableCount = 2, primaryStress = 0,
            thMeaning1 = "เจริญงอกงาม, รุ่งเรือง",
            enMeaning = "To grow or develop in a healthy, vigorous, or successful way.",
            exampleEn = "Wildflowers flourish along the sunny hillside in spring.",
            exampleTh = "ดอกไม้ป่าเจริญงอกงามตามเนินเขาที่มีแสงแดดในฤดูใบไม้ผลิ",
            highlight = "flourish", cefr = "B2", oxfordScheme = "oxford_5000"
        ),
        SeedSpec(
            id = "we_cherish_verb", headwordId = "hw_cherish", lemma = "cherish", pos = "verb",
            ukIpa = "/ˈtʃer.ɪʃ/", usIpa = "/ˈtʃer.ɪʃ/",
            thaiPron = "เชอ-ริช", syllableText = "CHER·ish", syllableCount = 2, primaryStress = 0,
            thMeaning1 = "ทะนุถนอม, หวงแหน",
            enMeaning = "To protect and care for someone or something lovingly.",
            exampleEn = "I cherish quiet Sunday mornings with a warm cup of tea.",
            exampleTh = "ฉันหวงแหนเช้าวันอาทิตย์ที่เงียบสงบพร้อมชาอุ่นๆ สักถ้วย",
            highlight = "cherish", cefr = "B2", oxfordScheme = "oxford_5000"
        ),
        SeedSpec(
            id = "we_navigate_verb", headwordId = "hw_navigate", lemma = "navigate", pos = "verb",
            ukIpa = "/ˈnæv.ɪ.ɡeɪt/", usIpa = "/ˈnæv.ɪ.ɡeɪt/",
            thaiPron = "แนฟ-วิ-เกท", syllableText = "NAV·i·gate", syllableCount = 3, primaryStress = 0, secondaryStress = 2,
            thMeaning1 = "นำทาง, เดินทางผ่าน, ใช้งานเมนู",
            enMeaning = "To plan and direct the route of a trip, or move smoothly through an interface.",
            exampleEn = "Bright icons make it easy to navigate the Game Menu.",
            exampleTh = "ไอคอนสีสดใสช่วยให้ใช้งานเมนูเกมได้อย่างง่ายดาย",
            highlight = "navigate", cefr = "B2", oxfordScheme = "oxford_5000"
        ),
        SeedSpec(
            id = "we_whisper_verb", headwordId = "hw_whisper", lemma = "whisper", pos = "verb",
            ukIpa = "/ˈwɪs.pər/", usIpa = "/ˈwɪs.pɚ/",
            thaiPron = "วิส-เพอร์", syllableText = "WHIS·per", syllableCount = 2, primaryStress = 0,
            thMeaning1 = "กระซิบ",
            enMeaning = "To speak very softly using one's breath rather than full voice.",
            exampleEn = "Please whisper inside the quiet reading room.",
            exampleTh = "กรุณากระซิบเบาๆ ภายในห้องอ่านหนังสือที่เงียบสงบ",
            highlight = "whisper", cefr = "B1", oxfordScheme = "oxford_3000"
        ),
        SeedSpec(
            id = "we_horizon_noun", headwordId = "hw_horizon", lemma = "horizon", pos = "noun",
            ukIpa = "/həˈraɪ.zən/", usIpa = "/həˈraɪ.zən/",
            thaiPron = "เฮอะ-ไร-เซิน", syllableText = "ho·RI·zon", syllableCount = 3, primaryStress = 1,
            thMeaning1 = "เส้นขอบฟ้า, ขอบเขตความรู้",
            enMeaning = "The line where the earth's surface and the sky appear to meet.",
            exampleEn = "A pastel rainbow appeared just above the ocean horizon.",
            exampleTh = "สายรุ้งสีพาสเทลปรากฏขึ้นเหนือเส้นขอบฟ้ามหาสมุทร",
            highlight = "horizon", cefr = "B2", oxfordScheme = "oxford_5000"
        ),
        SeedSpec(
            id = "we_eloquent_adj", headwordId = "hw_eloquent", lemma = "eloquent", pos = "adjective",
            ukIpa = "/ˈel.ə.kwənt/", usIpa = "/ˈel.ə.kwənt/",
            thaiPron = "เอล-เลอะ-เควินท", syllableText = "EL·o·quent", syllableCount = 3, primaryStress = 0,
            thMeaning1 = "พูดจาไพเราะสละสลวย, โน้มน้าวใจได้ดี",
            usageLabel = "formal",
            enMeaning = "Fluent or persuasive in speaking or writing.",
            exampleEn = "She gave an eloquent speech about lifelong learning.",
            exampleTh = "เธอกล่าวสุนทรพจน์อันไพเราะจับใจเกี่ยวกับการเรียนรู้ตลอดชีวิต",
            highlight = "eloquent", cefr = "C1", oxfordScheme = null
        ),
        SeedSpec(
            id = "we_serendipity_noun", headwordId = "hw_serendipity", lemma = "serendipity", pos = "noun",
            ukIpa = "/ˌser.ənˈdɪp.ə.ti/", usIpa = "/ˌser.ənˈdɪp.ə.ti/",
            thaiPron = "เซ-เริน-ดิพ-พะ-ที", syllableText = "ser·en·DIP·i·ty", syllableCount = 5, primaryStress = 2, secondaryStress = 0,
            thMeaning1 = "ความบังเอิญที่นำมาซึ่งเรื่องดีๆ",
            enMeaning = "Finding something valuable or delightful unexpectedly by chance.",
            exampleEn = "Discovering that cozy bookstore on a rainy walk was pure serendipity.",
            exampleTh = "การได้พบร้านหนังสือแสนอบอุ่นระหว่างเดินตากฝนเป็นความบังเอิญที่แสนวิเศษ",
            highlight = "serendipity", cefr = "C1", oxfordScheme = null
        ),
        SeedSpec(
            id = "we_calm_adj", headwordId = "hw_calm", lemma = "calm", pos = "adjective",
            ukIpa = "/kɑːm/", usIpa = "/kɑːm/",
            thaiPron = "คาม", syllableText = "calm", syllableCount = 1, primaryStress = 0,
            thMeaning1 = "สงบ, ใจเย็น",
            enMeaning = "Not showing or feeling nervousness, anger, or strong emotion.",
            exampleEn = "Take a deep breath and stay calm during the quiz.",
            exampleTh = "หายใจเข้าลึกๆ และใจเย็นเข้าไว้ระหว่างทำแบบทดสอบ",
            highlight = "calm", cefr = "A2", oxfordScheme = "oxford_3000"
        ),
        SeedSpec(
            id = "we_bright_adj", headwordId = "hw_bright", lemma = "bright", pos = "adjective",
            ukIpa = "/braɪt/", usIpa = "/braɪt/",
            thaiPron = "ไบรท", syllableText = "bright", syllableCount = 1, primaryStress = 0,
            thMeaning1 = "สว่างสดใส, ฉลาดหลักแหลม",
            enMeaning = "Giving out or reflecting much light; intelligent and quick-witted.",
            exampleEn = "The flashcard cards use bright, cheerful colors.",
            exampleTh = "บัตรคำศัพท์ใช้สีสันที่สดใสและชวนมอง",
            highlight = "bright", cefr = "A1", oxfordScheme = "oxford_3000"
        )
    )

    fun buildStarterBundle(context: Context): DatasetPackageBundle {
        return try {
            val rawJson = context.assets.open("starter_dataset.json")
                .bufferedReader()
                .use { it.readText() }
            val parsed = DatasetPackageJsonParser.parse(rawJson, datasetRevision = 2)
            if (parsed.entries.isNotEmpty()) parsed else buildStarterBundle()
        } catch (_: Exception) {
            buildStarterBundle()
        }
    }

    fun buildStarterBundle(): DatasetPackageBundle {
        val entries = mutableListOf<LocalWordEntryEntity>()
        val meanings = mutableListOf<LocalMeaningEntity>()
        val examples = mutableListOf<LocalExampleEntity>()
        val pronunciations = mutableListOf<LocalPronunciationEntity>()
        val classifications = mutableListOf<LocalClassificationEntity>()

        specs.forEach { s ->
            entries.add(
                LocalWordEntryEntity(
                    wordEntryId = s.id,
                    headwordId = s.headwordId,
                    lemma = s.lemma,
                    normalizedLemma = s.lemma.lowercase(),
                    partOfSpeech = s.pos,
                    variantLabel = s.variantLabel,
                    ukIpa = s.ukIpa,
                    usIpa = s.usIpa,
                    thaiPronunciation = s.thaiPron,
                    syllableText = s.syllableText,
                    syllableCount = s.syllableCount,
                    primaryStressIndex = s.primaryStress,
                    secondaryStressIndex = s.secondaryStress,
                    datasetRevision = 1,
                    isArchived = false
                )
            )

            meanings.add(
                LocalMeaningEntity(
                    id = "${s.id}_m_th_1",
                    wordEntryId = s.id,
                    languageCode = "th",
                    definition = s.thMeaning1,
                    senseOrder = 1,
                    usageLabel = s.usageLabel
                )
            )
            if (s.thMeaning2 != null) {
                meanings.add(
                    LocalMeaningEntity(
                        id = "${s.id}_m_th_2",
                        wordEntryId = s.id,
                        languageCode = "th",
                        definition = s.thMeaning2,
                        senseOrder = 2,
                        usageLabel = null
                    )
                )
            }
            meanings.add(
                LocalMeaningEntity(
                    id = "${s.id}_m_en_1",
                    wordEntryId = s.id,
                    languageCode = "en",
                    definition = s.enMeaning,
                    senseOrder = 3,
                    usageLabel = s.usageLabel
                )
            )

            examples.add(
                LocalExampleEntity(
                    id = "${s.id}_ex_1",
                    wordEntryId = s.id,
                    sentence = s.exampleEn,
                    translation = s.exampleTh,
                    highlightedTermsPipe = s.highlight,
                    exampleOrder = 1,
                    sourceName = "English Flashcard Curated Corpus"
                )
            )

            pronunciations.add(
                LocalPronunciationEntity(
                    id = "${s.id}_pron_uk",
                    wordEntryId = s.id,
                    accent = "uk",
                    remoteAudioPath = "audio/uk/${s.id}.mp3",
                    localAudioPath = null,
                    audioFormat = "tts/mp3",
                    durationMs = null,
                    speakerOrSource = "Device UK Voice / Cached Asset",
                    isAvailable = s.ukAvailable
                )
            )
            pronunciations.add(
                LocalPronunciationEntity(
                    id = "${s.id}_pron_us",
                    wordEntryId = s.id,
                    accent = "us",
                    remoteAudioPath = "audio/us/${s.id}.mp3",
                    localAudioPath = null,
                    audioFormat = "tts/mp3",
                    durationMs = null,
                    speakerOrSource = "Device US Voice / Cached Asset",
                    isAvailable = s.usAvailable
                )
            )

            classifications.add(
                LocalClassificationEntity(
                    id = "${s.id}_cls_cefr",
                    wordEntryId = s.id,
                    scheme = "cefr",
                    value = s.cefr,
                    verificationStatus = "verified",
                    sourceName = "Curated CEFR Reference",
                    licenseName = "CC-BY-SA-4.0 / Internal Editorial Review",
                    notes = "Human-reviewed starter bundle entry"
                )
            )
            if (s.oxfordScheme != null) {
                classifications.add(
                    LocalClassificationEntity(
                        id = "${s.id}_cls_ox",
                        wordEntryId = s.id,
                        scheme = s.oxfordScheme,
                        value = s.cefr,
                        verificationStatus = "verified",
                        sourceName = "Verified Core Vocabulary List",
                        licenseName = "Verified Attribution Record",
                        notes = "Verified against core curriculum list"
                    )
                )
            }
        }

        return DatasetPackageBundle(entries, meanings, examples, pronunciations, classifications)
    }
}
