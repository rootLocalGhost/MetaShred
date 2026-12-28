package com.rootlocalghost.metashred.domain

/** One release section parsed from CHANGELOG.md. */
data class ChangelogRelease(
    val version: String,
    val date: String,
    val sections: List<ChangelogSection>
)

/** One grouped list of notes inside a release (for example, Added or Fixed). */
data class ChangelogSection(
    val title: String,
    val items: List<String>
)

/** Parses Keep a Changelog markdown into structured releases. */
object ChangelogParser {

    private val releaseHeaderRegex = Regex("""^##\s+\[?([^\]\s]+)\]?(?:\s*-\s*(.+))?$""")
    private val sectionHeaderRegex = Regex("""^###\s+(.+)$""")
    private val bulletRegex = Regex("""^[-*]\s+(.+)$""")

    fun parse(markdown: String): List<ChangelogRelease> {
        val releases = mutableListOf<ChangelogRelease>()
        var currentVersion: String? = null
        var currentDate = ""
        var currentSections = mutableListOf<ChangelogSection>()
        var currentSectionTitle: String? = null
        var currentItems = mutableListOf<String>()

        fun flushSection() {
            val title = currentSectionTitle ?: return
            if (currentItems.isNotEmpty()) {
                currentSections.add(ChangelogSection(title, currentItems.toList()))
            }
            currentSectionTitle = null
            currentItems = mutableListOf()
        }

        fun flushRelease() {
            flushSection()
            val version = currentVersion ?: return
            releases.add(
                ChangelogRelease(
                    version = version,
                    date = currentDate,
                    sections = currentSections.toList()
                )
            )
            currentVersion = null
            currentDate = ""
            currentSections = mutableListOf()
        }

        for (rawLine in markdown.lineSequence()) {
            val line = rawLine.trim()
            if (line.isEmpty()) continue

            val releaseMatch = releaseHeaderRegex.matchEntire(line)
            if (releaseMatch != null) {
                flushRelease()
                currentVersion = releaseMatch.groupValues[1].trim()
                currentDate = releaseMatch.groupValues[2].trim()
                continue
            }

            if (currentVersion == null) continue

            val sectionMatch = sectionHeaderRegex.matchEntire(line)
            if (sectionMatch != null) {
                flushSection()
                currentSectionTitle = sectionMatch.groupValues[1].trim()
                continue
            }

            val bulletMatch = bulletRegex.matchEntire(line)
            if (bulletMatch != null) {
                if (currentSectionTitle == null) {
                    currentSectionTitle = "Changes"
                }
                currentItems.add(bulletMatch.groupValues[1].trim())
            }
        }

        flushRelease()
        return releases
    }
}
