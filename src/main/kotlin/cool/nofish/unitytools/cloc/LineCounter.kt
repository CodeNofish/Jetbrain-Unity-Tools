package cool.nofish.unitytools.cloc

import java.io.BufferedReader

object LineCounter {
    fun count(
        reader: BufferedReader,
        language: LanguageDefinition,
        target: FileCloc = FileCloc("", language.name)
    ): FileCloc {
        var isFirstLine = true
        val inComments = ArrayDeque<Pair<String, String>>()

        reader.lineSequence().forEach { raw ->
            var line = raw.trim()

            if (line.isEmpty()) {
                target.blanks++
                return@forEach
            }

            if (isFirstLine && line.startsWith("#!")) {
                target.code++
                isFirstLine = false
                return@forEach
            }

            if (inComments.isEmpty()) {
                if (isFirstLine) line = trimBom(line)

                if (language.regexLineComments.isNotEmpty()) {
                    for (regex in language.regexLineComments) {
                        if (!regex.containsMatchIn(line)) continue
                        if (startsWithMultiLine(line, language.multiLines)) break
                        target.comments++
                        return@forEach
                    }
                } else {
                    for (single in language.lineComments) {
                        if (!line.startsWith(single)) continue
                        if (startsWithMultiLine(line, language.multiLines)) break
                        target.comments++
                        return@forEach
                    }
                }

                if (language.multiLines.isEmpty()) {
                    target.code++
                    return@forEach
                }
            }

            if (inComments.isEmpty() && !containsComment(line, language.multiLines)) {
                target.code++
                return@forEach
            }

            if (language.multiLines.size == 1 && language.multiLines[0].first.isEmpty()) {
                target.code++
                return@forEach
            }

            val codeFlags = BooleanArray(language.multiLines.size)
            var pos = 0
            while (pos < line.length) {
                for ((idx, multi) in language.multiLines.withIndex()) {
                    val (begin, end) = multi
                    if (pos + begin.length <= line.length &&
                        line.startsWith(begin, pos) &&
                        (begin != end || inComments.isEmpty())
                    ) {
                        pos += begin.length
                        inComments.addLast(begin to end)
                        continue
                    }

                    if (inComments.isNotEmpty()) {
                        val last = inComments.last()
                        if (pos + last.second.length <= line.length && line.startsWith(last.second, pos)) {
                            inComments.removeLast()
                            pos += last.second.length
                        }
                    } else if (pos < line.length && !line[pos].isWhitespace()) {
                        codeFlags[idx] = true
                    }
                }
                pos++
            }

            if (codeFlags.all { it }) target.code++ else target.comments++
        }

        return target
    }

    private fun trimBom(line: String): String =
        if (line.startsWith('\uFEFF')) line.substring(1) else line

    private fun startsWithMultiLine(line: String, multiLines: List<Pair<String, String>>): Boolean =
        multiLines.any { (begin, _) -> begin.isNotEmpty() && line.startsWith(begin) }

    private fun containsComment(line: String, multiLines: List<Pair<String, String>>): Boolean =
        multiLines.any { (begin, end) -> line.contains(begin) || line.contains(end) }
}
