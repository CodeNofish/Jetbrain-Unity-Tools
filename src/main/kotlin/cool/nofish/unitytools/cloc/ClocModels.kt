package cool.nofish.unitytools.cloc

data class LanguageDefinition(
    val name: String,
    val lineComments: List<String> = emptyList(),
    val multiLines: List<Pair<String, String>> = listOf("" to ""),
    val regexLineComments: List<Regex> = emptyList()
)

data class FileCloc(
    val path: String,
    val language: String,
    var code: Int = 0,
    var comments: Int = 0,
    var blanks: Int = 0
) {
    val total: Int get() = code + comments + blanks
}

data class LanguageStat(
    val name: String,
    val files: Int,
    val code: Int,
    val comments: Int,
    val blanks: Int
) {
    val total: Int get() = code + comments + blanks
}

data class ClocResult(
    val files: List<FileCloc>,
    val languages: List<LanguageStat>
) {
    val totalFiles: Int get() = files.size
    val totalCode: Int get() = languages.sumOf { it.code }
    val totalComments: Int get() = languages.sumOf { it.comments }
    val totalBlanks: Int get() = languages.sumOf { it.blanks }
    val totalLines: Int get() = totalCode + totalComments + totalBlanks
}
