package com.rootlocalghost.metashred.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class ChangelogParserTest {

    @Test
    fun parse_extractsVersionsDatesSectionsAndItems() {
        val markdown = """
            # Changelog

            ## [2.1.0] - 2026-12-28
            ### Added
            - Signature lime theme with Light, Dark, and Black modes.
            - In-app changelog viewer.

            ### Fixed
            - Guarded MediaMuxer buffer allocation size.

            ## [2.0.0] - 2026-12-03
            ### Changed
            - Redesigned media shredding flow.
        """.trimIndent()

        val releases = ChangelogParser.parse(markdown)

        assertEquals(2, releases.size)
        assertEquals("2.1.0", releases[0].version)
        assertEquals("2026-12-28", releases[0].date)
        assertEquals(2, releases[0].sections.size)
        assertEquals("Added", releases[0].sections[0].title)
        assertEquals(2, releases[0].sections[0].items.size)
        assertEquals("Fixed", releases[0].sections[1].title)
        assertEquals(1, releases[0].sections[1].items.size)
        assertEquals("2.0.0", releases[1].version)
    }
}
