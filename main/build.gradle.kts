import myaa.subkt.ass.*
import myaa.subkt.tasks.*
import myaa.subkt.tasks.Mux.*
import myaa.subkt.tasks.utils.getMkvInfo
import java.awt.Color
import java.time.*

plugins {
    id("myaa.subkt")
}

var engDialogue : Array<String> = arrayOf<String>(
    "Main",
    "Thoughts",
    "Flashback",
    "Secondary",
    "Narrator",
    "Note"
)

fun EventLine.styleContainsAny (strings: Array<String>) : Boolean {
    for (s in strings) {
        if (this.style.contains(s)) return true;
    }
    return false;
}

fun EventLine.isDialogue () : Boolean {
    return this.styleContainsAny(engDialogue);
}

fun escapeTitle (title: String) : String {
    if (System.getProperty("os.name").toLowerCase().contains("win")) {
        return title.replace("\"", "\\\"");
    }
    return title;
}

// replace pattern: "{*}Hatchan{*Okta}" with "Okta"
fun swapTerms(line: String): String {
    val regex = Regex("""\{\*de_dub\}([^*]+)\{\*([^*}]+)\}""")
    return regex.replace(line, "$2")
}

fun ASS.createIncreaseLayerTask(subFile: String) {
    from(get(subFile))
    ass {
        events.lines.forEach {
            if (it.isDialogue()) {
                it.layer += 50
            }
        }
    }
}

// Use the normal dub karaoke as the source. The CC notes need half a glyph
// of room at each end. Narration and its speaker labels live in the episode.
fun ASS.prepareBelieve(cc: Boolean) {
    from(get(if (cc) "OP_en_cc" else "OP_endub"))
    val sort = propertyExists(if (cc) "sortBelieveCC" else "sortBelieveDub")
    val style = getRawMaybe("believeStyle") ?: "Karaoke"
    val roundUp = getRawMaybe("believeRoundUp")?.split(" ")?.map { it.toLong() }?.toSet().orEmpty()
    inputs.file(project.buildFile)
    inputs.properties(mapOf("sort" to sort, "style" to style, "roundUp" to roundUp))
    ass {
        styles.lines.single { it.name == "Karaoke" }.name = style
        events.lines.forEach { line ->
            line.style = style
            if (line.comment) return@forEach
            if (line.start.toMillis() / 10 in roundUp) line.start += Duration.ofMillis(10)
            if (line.end.toMillis() / 10 in roundUp) line.end += Duration.ofMillis(10)
            if (cc) {
                val text = line.text
                line.text = when {
                    text.endsWith("}Peo") && "(314," in text -> text.replace("}Peo", "}♪Peo").replace("314,", "297,")
                    text.endsWith("}land!") && "(931," in text -> text.replace("931,", "948,") + "♪"
                    else -> text
                }
            }
        }
        if (sort) events.lines.sortBy { it.start }
    }
}

fun Merge.createMergeKaraokeTask(
    subFile: TaskProvider<ASS>, openingProp: String, endingProp: String,
    outputName: String, opening: TaskProvider<ASS>? = null
) {
    from(subFile)

    if (propertyExists(openingProp) && !propertyExists("noOP")) {
        from(opening ?: get(openingProp)) {
            syncSourceLine("sync", EventLineAccessor.ACTOR)
            syncTargetLine("OP", EventLineAccessor.ACTOR)
        }
    }
    if (propertyExists(endingProp) && !propertyExists("noED")) {
        from(get(endingProp)) {
            syncSourceLine("sync", EventLineAccessor.ACTOR)
            syncTargetLine("ED", EventLineAccessor.ACTOR)
        }
    }

    onStyleConflict(ErrorMode.FAIL)
    includeExtraData(false)
    includeProjectGarbage(false)
    removeComments(true)

    out(get(outputName))
}

subs {
    readProperties("sub.properties", "chapter.properties", "title.properties", "publicrepo.properties", "publish.properties")
    episodes(getList("episodes").get() + getList("extraepisodes").get())

    fun getPrefix(): String {
        return when {
            arg("ex") != null -> "extended_"
            arg("alt") != null -> "alternate_"
            else -> ""
        }
    }

    fun resolveAudioVariant(language: String): String {
        return if (arg("ex") != null) "extended_${language}audio" else if (arg("alt") != null) "alternate_${language}audio" else "${language}audio"
    }

    val ensubs = getPrefix() + "ensubs"
    val endubsubs = getPrefix() + "endubsubs"
    val en_cc_subs = getPrefix() + "en_cc_subs"
    val frsubs = getPrefix() + "frsubs"
    val essubs = getPrefix() + "essubs"
    val esdubsubs = getPrefix() + "esdubsubs"
    val arsubs = getPrefix() + "arsubs"
    val desubs = getPrefix() + "desubs"
    val itsubs = getPrefix() + "itsubs"
    val jasubs = getPrefix() + "jasubs"
    val ptsubs = getPrefix() + "ptsubs"
    val plsubs = getPrefix() + "plsubs"
    val trsubs = getPrefix() + "trsubs"
    val cssubs = getPrefix() + "cssubs"
    val rusubs = getPrefix() + "rusubs"
    val fisubs = getPrefix() + "fisubs"
    val hesubs = getPrefix() + "hesubs"
    val zhhanssubs = getPrefix() + "zhhanssubs"
    val zhhantsubs = getPrefix() + "zhhantsubs"
    val video = getPrefix() + "video"
    val muxfile = getPrefix() + "muxfile"
    val torrentfile = getPrefix() + "torrentfile"
    val chapter = getPrefix() + "chapters"

    val mergefile = getPrefix() + "mergefile"
    val mergefile_ar = getPrefix() + "mergefile_ar"
    val mergefile_endub = getPrefix() + "mergefile_endub"
    val mergefile_en_cc = getPrefix() + "mergefile_en_cc"
    val mergefile_de = getPrefix() + "mergefile_de"
    val mergefile_de_dub = getPrefix() + "mergefile_de_dub"
    val mergefile_pt = getPrefix() + "mergefile_pt"
    val mergefile_pl = getPrefix() + "mergefile_pl"
    val mergefile_it = getPrefix() + "mergefile_it"
    val mergefile_ja = getPrefix() + "mergefile_ja"
    val mergefile_tr = getPrefix() + "mergefile_tr"
    val mergefile_cs = getPrefix() + "mergefile_cs"
    val mergefile_ru = getPrefix() + "mergefile_ru"
    val mergefile_fi = getPrefix() + "mergefile_fi"
    val mergefile_he = getPrefix() + "mergefile_he"
    val mergefile_zh_hans = getPrefix() + "mergefile_zh_hans"
    val mergefile_zh_hant = getPrefix() + "mergefile_zh_hant"

    val increaseLayer by task<ASS> {createIncreaseLayerTask(ensubs)}

    merge {
        from(increaseLayer.item())

        fromIfPresent(
            if (arg("ex") != null) getList("extended_typesetting") else getList("typesetting")
            , ignoreMissingFiles = true
        )

        // noOP and noED are properties set in the public subtitles repository to
        // not merge new songs with old subtitle files or vice-versa.
        // They should never be set in the actual internal subtitles repository.

        if (propertyExists("OP") && !propertyExists("noOP")) {
            from(get("OP")) {
                syncSourceLine("sync", EventLineAccessor.ACTOR)
                syncTargetLine("OP", EventLineAccessor.ACTOR)
            }
        }

        if (propertyExists("ED") && !propertyExists("noED")) {
            from(get("ED")) {
                syncSourceLine("sync", EventLineAccessor.ACTOR)
                syncTargetLine("ED", EventLineAccessor.ACTOR)
            }
        }

        onStyleConflict(ErrorMode.FAIL)
        includeExtraData(false)
        includeProjectGarbage(false)
        removeComments(true)

        out(get(mergefile))
    }

    // Removes all the dialoge lines from English subs
    val dubWithKaraoke by task<ASS> {
        from(merge.item())
        ass {
            events.lines.removeIf {
                it.isDialogue ()
            }
        }
    }

    // Removes all the dialoge and karaoke lines from English subs
    val dubWithoutKaraoke by task<ASS> {
        from(get(ensubs))
        ass {
            events.lines.removeIf {
                it.isDialogue ()
            }
        }
        includeExtraData(false)
        includeProjectGarbage(false)
        removeComments(true)
    }

    chapters{
        from(get(chapter))
    }

    val believeDub = task<ASS>("believeDub")
    val believeCC = task<ASS>("believeCC")
    val dubOverrides = episodes.get().filter {
        propertyExists("sortBelieveDub", it) || propertyExists("believeStyle", it) || propertyExists("believeRoundUp", it)
    }
    tasks(dubOverrides) { believeDub { prepareBelieve(false) } }
    val ccOverrides = episodes.get().filter {
        propertyExists(en_cc_subs, it) && getRawMaybe("OP_endub", it) == "Other/Opening/Believe/Believe in Wonderland en dub.ass"
    }
    tasks(ccOverrides) { believeCC { prepareBelieve(true) } }

    // Register standalone CC merges only for cuts with a configured CC source.
    tasks(episodes.get().filter { propertyExists(en_cc_subs, it) }) {
        val increaseLayer_en_cc by task<ASS> { createIncreaseLayerTask(en_cc_subs) }
        val merge_en_cc by task<Merge> {
            val opening = if (entry in ccOverrides) believeCC.item() else null
            createMergeKaraokeTask(increaseLayer_en_cc.item(), "OP_en_cc", "ED_en_cc", mergefile_en_cc, opening)
        }
    }

    val increaseLayer_endub by task<ASS> {createIncreaseLayerTask(endubsubs)} // English Dubtitles
    val increaseLayer_de by task<ASS> {createIncreaseLayerTask(desubs)} // German Subs
    val increaseLayer_pt by task<ASS> {createIncreaseLayerTask(ptsubs)} // Portuguese Subs
    val increaseLayer_it by task<ASS> {createIncreaseLayerTask(itsubs)} // Italian Subs
    val increaseLayer_ja by task<ASS> {createIncreaseLayerTask(jasubs)} // Japanese Subs
    val increaseLayer_ar by task<ASS> {createIncreaseLayerTask(arsubs)} // Arabic Subs
    val increaseLayer_pl by task<ASS> {createIncreaseLayerTask(plsubs)} // Polish Subs
    val increaseLayer_tr by task<ASS> {createIncreaseLayerTask(trsubs)} // Turkish Subs
    val increaseLayer_cs by task<ASS> {createIncreaseLayerTask(cssubs)} // Czech Subs
    val increaseLayer_ru by task<ASS> {createIncreaseLayerTask(rusubs)} // Russian Subs
    val increaseLayer_fi by task<ASS> {createIncreaseLayerTask(fisubs)} // Finnish Subs
    val increaseLayer_he by task<ASS> {createIncreaseLayerTask(hesubs)} // Hebrew Subs
    val increaseLayer_zh_hans by task<ASS> {createIncreaseLayerTask(zhhanssubs)} // Chinese (Simplified) Subs
    val increaseLayer_zh_hant by task<ASS> {createIncreaseLayerTask(zhhantsubs)} // Chinese (Traditional) Subs

    // Merge subs with karaoke
    val merge_endub by task<Merge> {
        val opening = if (entry in dubOverrides) believeDub.item() else null
        createMergeKaraokeTask(increaseLayer_endub.item(), "OP_endub", "ED_endub", mergefile_endub, opening)
    }
    val merge_de by task<Merge> {createMergeKaraokeTask(increaseLayer_de.item(), "OP_de", "ED_de", mergefile_de)} // German Subs
    val merge_de_no_op by task<Merge> {createMergeKaraokeTask(increaseLayer_de.item(), "noOp", "ED_de", mergefile_de_dub)} // German Subs without OP
    val merge_pt by task<Merge> {createMergeKaraokeTask(increaseLayer_pt.item(), "OP_pt", "ED_pt", mergefile_pt)} // Portuguese Subs
    val merge_it by task<Merge> {createMergeKaraokeTask(increaseLayer_it.item(), "OP_it", "ED_it", mergefile_it)} // Italian Subs
    val merge_ja by task<Merge> {createMergeKaraokeTask(increaseLayer_ja.item(), "OP_ja", "ED_ja", mergefile_ja)} // Japanese Subs
    val merge_ar by task<Merge> {createMergeKaraokeTask(increaseLayer_ar.item(), "OP_ar", "ED_ar", mergefile_ar)} // Arabic Subs
    val merge_pl by task<Merge> {createMergeKaraokeTask(increaseLayer_pl.item(), "OP_pl", "ED_pl", mergefile_pl)} // Polish Subs
    val merge_tr by task<Merge> {createMergeKaraokeTask(increaseLayer_tr.item(), "OP_tr", "ED_tr", mergefile_tr)} // Turkish Subs
    val merge_cs by task<Merge> {createMergeKaraokeTask(increaseLayer_cs.item(), "OP_cs", "ED_cs", mergefile_cs)} // Czech Subs
    val merge_ru by task<Merge> {createMergeKaraokeTask(increaseLayer_ru.item(), "OP_ru", "ED_ru", mergefile_ru)} // Russian Subs
    val merge_fi by task<Merge> {createMergeKaraokeTask(increaseLayer_fi.item(), "OP_fi", "ED_fi", mergefile_fi)} // Finnish Subs
    val merge_he by task<Merge> {createMergeKaraokeTask(increaseLayer_he.item(), "OP_he", "ED_he", mergefile_he)} // Hebrew Subs
    val merge_zh_hans by task<Merge> {createMergeKaraokeTask(increaseLayer_zh_hans.item(), "OP_zh_hans", "ED_zh_hans", mergefile_zh_hans)} // Chinese (Simplified) Subs
    val merge_zh_hant by task<Merge> {createMergeKaraokeTask(increaseLayer_zh_hant.item(), "OP_zh_hant", "ED_zh_hant", mergefile_zh_hant)} // Chinese (Traditional) Subs

    // Removes all the dialoge lines and opening karaoke lines (if "removekaraokede" is set) from German subs 
    val signsSongsTaskDe by task<ASS> {
        val source = if (propertyExists("removekaraokede")) {
            merge_de_no_op.item()
        } else {
            merge_de.item()
        }
        from(source)

        ass {
            events.lines.removeIf { line ->
                // Keeps Dialogue line if "de_dub_keep" set in Effect
                line.isDialogue() && !line.effect.trim().equals("de_dub_keep")
            }

            events.lines.removeIf { line ->
                // Removes specific lines for karaoke, OP2 has spoken dialogue in addition to karaoke
                line.effect.trim().equals("de_dub_remove")
            }

            events.lines.forEach { line ->
                line.text = swapTerms(line.text)
            }
        }

        out(get(mergefile_de_dub))
    }

    // Helper task to merge all language subs needing merging and output to Final Subs folder
    val mergeAll by task<DefaultSubTask> {
        dependsOn(merge.item())
        if (file(get(endubsubs)).exists()) {
            dependsOn(merge_endub.item())
        }
        if (file(get(desubs)).exists()) {
            dependsOn(merge_de.item())
        }
        if (file(get(ptsubs)).exists()) {
            dependsOn(merge_pt.item())
        }
        if (file(get(itsubs)).exists()) {
            dependsOn(merge_it.item())
        }
        if (file(get(jasubs)).exists()) {
            dependsOn(merge_ja.item())
        }
        if (file(get(arsubs)).exists()) {
            dependsOn(merge_ar.item())
        }
        if (file(get(plsubs)).exists()) {
            dependsOn(merge_pl.item())
        }
        if (file(get(trsubs)).exists()) {
            dependsOn(merge_tr.item())
        }
        if (file(get(cssubs)).exists()) {
            dependsOn(merge_cs.item())
        }
        if (file(get(rusubs)).exists()) {
            dependsOn(merge_ru.item())
        }
        if (file(get(fisubs)).exists()) {
            dependsOn(merge_fi.item())
        }
        if (file(get(hesubs)).exists()) {
            dependsOn(merge_he.item())
        }
        if (file(get(zhhanssubs)).exists()) {
            dependsOn(merge_zh_hans.item())
        }
        if (file(get(zhhantsubs)).exists()) {
            dependsOn(merge_zh_hant.item())
        }
    }

    mux {
        // A subtitle file is only muxed if it exists under its exact name. On case-sensitive
        // filesystems a file differing only in case (" He.ass" for " he.ass") is skipped silently.
        doFirst {
            val subsKeys = listOf(ensubs, endubsubs, frsubs, essubs, esdubsubs, arsubs, desubs, itsubs, jasubs, ptsubs,
                plsubs, trsubs, cssubs, rusubs, fisubs, hesubs, zhhanssubs, zhhantsubs)
            for (key in subsKeys) {
                val expected = file(get(key))
                if (expected.exists()) continue
                val misnamed = expected.parentFile.listFiles()?.find { it.name.equals(expected.name, ignoreCase = true) }
                if (misnamed != null) {
                    logger.warn("WARNING: \"${misnamed.name}\" is not muxed: the expected name is \"${expected.name}\"")
                }
            }
        }

        skipUnusedFonts(true)
        // Agent's choice: synthesized bold/italic and weight mismatches are not reported. They are
        // long-standing in the shared typesetting fonts and repeat for every language track, burying
        // missing glyphs and unknown styles. WARN would keep them visible at that cost.
        onFaux(ErrorMode.IGNORE)
        onStyleMismatch(ErrorMode.IGNORE)
        onMissingGlyphs(ErrorMode.WARN)

        title(escapeTitle(get("title").get()))

        from(get(video)) {
            video {
                lang("jpn")
                default(true)
                trackOrder(0)
            }
            audio {
                if (audio().size == 1 && track.lang != "jpn") {
                    throw GradleException("Japanese audio not found!")
                }
                if (track.lang == "jpn") {
                    name("Japanese")
                    trackOrder(1)
                    default(true)
                } else if (track.lang == "eng") {
                    name("English")
                    trackOrder(2)
                    default(false)
                } else if (track.lang == "spa") {
                    name("Spanish Dub")
                    val track_order = if (audio().size > 2) 3 else 2
                    trackOrder(track_order)
                    default(false)
                } else if (track.lang == "ger") {
                    name("German Dub")
                    val track_order = if (audio().size > 3) 4 else if (audio().size > 2) 3 else 2
                    trackOrder(track_order)
                    default(false)
                }
                includeChapters(false)
                attachments { include(false) }
                subtitles { include(false) }
            }
        }

        // Add spanish audio if it exists
        if (file(get("esaudio")).exists()) {
            from(get("esaudio")) {
                tracks {
                    name("Spanish Dub")
                    lang("es")
                    default(false)
                }
            }
        }
        
        val mkvInfo = getMkvInfo(file(get(video)))
        val hasGermanAudioInVideo = mkvInfo.audio_tracks.any { it.properties?.language == "ger" }
        val deAudio = resolveAudioVariant("de")
        if (file(get(deAudio)).exists() && !hasGermanAudioInVideo) {
            from(get(deAudio)) {
                tracks {
                    name("German Dub")
                    lang("de")
                    default(false)
                }
            }
        }

        // English Subtitle
        from(merge.item()) {
            // The English credits record whether the script received a full
            // editing pass ("Subtitle Editing") or light edits ("Subtitle Checks":
            // polished for consistency, readability and timing, with a
            // line-by-line review still pending). Carry that on the English track
            // so it can be read off a release without the source repository.
            // Credit layouts vary (heading alone, heading plus names, several
            // roles in one event, sometimes kept as Comment events), so only the
            // heading text on Credits-styled events is matched, not the layout.
            val ensubsCreditText = Regex("""^(?:Dialogue|Comment):(?:[^,]*,){3}Credits[^,]*,(?:[^,]*,){5}(.*)$""", RegexOption.MULTILINE)
                .findAll(file(get(ensubs)).readText())
                .joinToString("\n") { it.groupValues[1].replace(Regex("""\{[^}]*\}"""), "") }
            val editScopeByHeading = mapOf("Subtitle Editing" to "full", "Subtitle Checks" to "light")
            val ensubsEditScopes = editScopeByHeading.filterKeys { it in ensubsCreditText }.values
            val ensubsEditScope = ensubsEditScopes.singleOrNull() ?: throw GradleException(
                "Cannot determine subtitle edit scope for ${get(ensubs).get()}: " +
                        "expected exactly one of ${editScopeByHeading.keys.joinToString(" / ") { "\"$it\"" }} in the credits, " +
                        "found ${ensubsEditScopes.ifEmpty { "none" }}"
            )

            // mkvmerge only reads tags from an XML file, so write one per task.
            val tagsFile = temporaryDir.resolve("subtitle-edit-scope-en.xml")
            tagsFile.writeText("""
                <?xml version="1.0" encoding="UTF-8"?>
                <!DOCTYPE Tags SYSTEM "matroskatags.dtd">
                <Tags>
                  <Tag>
                    <Targets><TargetTypeValue>50</TargetTypeValue></Targets>
                    <Simple>
                      <Name>_SUBTITLE_EDIT_SCOPE</Name>
                      <String>$ensubsEditScope</String>
                    </Simple>
                  </Tag>
                </Tags>
            """.trimIndent() + "\n")
            fileOptions.addAll("--tags", "0:" + tagsFile.absolutePath)

            tracks {
                name(if (ensubsEditScope == "light") "English (light edits)" else "English")
                lang("eng")
                default(true)
            }
        }

        // Signs and Songs subtitle for English Dub if English dub exists
        if (mkvInfo.audio_tracks.size > 1) {
            val signsSongsTask =
            if (propertyExists("removekaraoke"))
            dubWithoutKaraoke
            else
            dubWithKaraoke

            from(signsSongsTask.item()) {
                tracks {
                    name("Signs and Songs")
                    lang("eng")
                    default(false)
                    forced(true)
                }
            }

            // CC Subtitles
            // if (file(get(en_cc_subs)).exists()) {
            //     from(merge_en_cc.item()) {
            //         tracks {
            //             name("CC")
            //             lang("eng")
            //             default(false)
            //         }
            //     }
            // }

        }

	// English Dubtitles
        if (file(get(endubsubs)).exists()) {
            from(merge_endub.item()) {
                tracks {
                    name("English Dubtitles")
                    lang("eng")
                    default(false)
                }
            }
        }

        // French Subtitles
        if (file(get(frsubs)).exists()) {
            from(get(frsubs)) {
                tracks {
                    name("French")
                    lang("fr")
                    default(false)
                }
            }
        }

        // Arabic Subtitles
        if (file(get(arsubs)).exists()) {
            from(merge_ar.item()) {
                tracks {
                    name("Arabic")
                    lang("ar")
                    default(false)
                }
            }

            attach(get("arfonts")) {
                includeExtensions("ttf", "otf")
            }
        }

        // Polish Subtitles
        if (file(get(plsubs)).exists()) {
            from(merge_pl.item()) {
                tracks {
                    name("Polish")
                    lang("pl")
                    default(false)
                }
            }

            attach(get("plfonts")) {
                includeExtensions("ttf", "otf")
            }
        }

        // German Subtitles
        if (file(get(desubs)).exists()) {
            from(merge_de.item()) {
                tracks {
                    name("German")
                    lang("de")
                    default(false)
                }
            }

            attach(get("defonts")) {
                includeExtensions("ttf", "otf")
            }
        }

        // German Dub Subtitles
        if (file(get(deAudio)).exists() || hasGermanAudioInVideo) {
            from(signsSongsTaskDe.item()) {
                tracks {
                    name("German Dub")
                    lang("de")
                    default(false)
                    forced(true)
                }
            }

            attach(get("defonts")) {
                includeExtensions("ttf", "otf")
            }
        }

        // Italian Subtitles
        if (file(get(itsubs)).exists()) {
            from(merge_it.item()) {
                tracks {
                    name("Italian")
                    lang("it")
                    default(false)
                }
            }
        }

        // Japanese Subtitles
        if (file(get(jasubs)).exists()) {
            from(merge_ja.item()) {
                tracks {
                    name("Japanese")
                    lang("ja")
                    default(false)
                }
            }

            attach(get("jafonts")) {
                includeExtensions("ttf", "otf")
            }
        }

        // Portuguese Subtitles
        if (file(get(ptsubs)).exists()) {
            from(merge_pt.item()) {
                tracks {
                    name("Portuguese (Brazil)")
                    lang("pt-BR")
                    default(false)
                }
            }
        }

        // Spanish Subtitles
        if (file(get(essubs)).exists()) {
            from(get(essubs)) {
                tracks {
                    name("Spanish (Latin America)")
                    lang("es-419")
                    default(false)
                }
            }

            attach(get("esfonts")) {
                includeExtensions("ttf", "otf")
            }
        }

        // Spanish Dub Subtitles
        if (file(get(esdubsubs)).exists()) {
            from(get(esdubsubs)) {
                tracks {
                    name("Spanish (Latin America) Signs and Songs")
                    lang("es-419")
                    default(false)
                    forced(true)
                }
            }

            attach(get("esfonts")) {
                includeExtensions("ttf", "otf")
            }
        }

        // Turkish Subtitles
        if (file(get(trsubs)).exists()) {
            from(merge_tr.item()) {
                tracks {
                    name("Turkish")
                    lang("tr")
                    default(false)
                }
            }
        }

        // Czech Subtitles
        if (file(get(cssubs)).exists()) {
            from(merge_cs.item()) {
                tracks {
                    name("Czech")
                    lang("cs")
                    default(false)
                }
            }
        }

        // Russian Subtitles
        if (file(get(rusubs)).exists()) {
            from(merge_ru.item()) {
                tracks {
                    name("Russian")
                    lang("ru")
                    default(false)
                }
            }

            attach(get("rufonts")) {
                includeExtensions("ttf", "otf")
            }
        }

        // Finnish Subtitles
        if (file(get(fisubs)).exists()) {
            from(merge_fi.item()) {
                tracks {
                    name("Finnish")
                    lang("fi")
                    default(false)
                }
            }
        }

        // Hebrew Subtitles
        if (file(get(hesubs)).exists()) {
            from(merge_he.item()) {
                tracks {
                    name("Hebrew")
                    lang("he")
                    default(false)
                }
            }

            attach(get("hefonts")) {
                includeExtensions("ttf", "otf")
            }
        }

        // Chinese (Simplified) Subtitles
        if (file(get(zhhanssubs)).exists()) {
            from(merge_zh_hans.item()) {
                tracks {
                    name("Chinese (Simplified)")
                    lang("zh-Hans")
                    default(false)
                }
            }

            attach(get("zhhansfonts")) {
                includeExtensions("ttf", "otf")
            }
        }

        // Chinese (Traditional) Subtitles
        if (file(get(zhhantsubs)).exists()) {
            from(merge_zh_hant.item()) {
                tracks {
                    name("Chinese (Traditional)")
                    lang("zh-Hant")
                    default(false)
                }
            }
        }

        chapters(chapters.item()) {
            lang("eng")
        }

        attach(get("commonfonts")) {
            includeExtensions("ttf", "otf")
        }

        attach(get("epfonts")) {
            includeExtensions("ttf", "otf")
        }

        if (propertyExists("OP")) {
            attach(get("opfonts")) {
                includeExtensions("ttf", "otf")
            }
        }

        if (propertyExists("ED")) {
            attach(get("edfonts")) {
                includeExtensions("ttf", "otf")
            }
        }

        out(get(muxfile))
    }

    // Mux whole arc using this task. Example: `./gradlew muxBatch.wano` where 'wano' is arckey for the arc 'Wano'
    batches(getMap("batches", "episodes"))
    batchtasks {
        val mergeBatch by task<DefaultSubTask> {
            dependsOn(mergeAll.batchItems())
        }

        val muxBatch by task<DefaultSubTask> {
            dependsOn(mux.batchItems())
        }
    }

    torrent {
        trackers(getList("trackers"))
        from(mux.item())
        out(get(torrentfile))
    }
}

