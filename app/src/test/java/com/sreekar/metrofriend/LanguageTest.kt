package com.sreekar.metrofriend

import com.sreekar.metrofriend.data.AppLanguage
import org.junit.Assert.assertEquals
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

class LanguageTest {
    private val placeholder = Regex("""%(\d+\$)?[sd]""")

    private fun texts(folder: String): Map<String, String> {
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(File("src/main/res/$folder/strings.xml"))
        val root = doc.documentElement
        val result = mutableMapOf<String, String>()
        val strings = root.getElementsByTagName("string")
        for (i in 0 until strings.length) {
            val e = strings.item(i) as Element
            if (e.getAttribute("translatable") != "false") result[e.getAttribute("name")] = e.textContent
        }
        val plurals = root.getElementsByTagName("plurals")
        for (i in 0 until plurals.length) {
            val e = plurals.item(i) as Element
            val items = e.getElementsByTagName("item")
            for (j in 0 until items.length) {
                val item = items.item(j) as Element
                result["${e.getAttribute("name")}/${item.getAttribute("quantity")}"] = item.textContent
            }
        }
        return result
    }

    private fun placeholders(text: String) = placeholder.findAll(text).map { it.value }.sorted().toList()

    @Test
    fun everyLanguageHasEveryStringWithTheSamePlaceholders() {
        val english = texts("values")
        for (language in AppLanguage.entries.filter { it != AppLanguage.SYSTEM && it != AppLanguage.ENGLISH }) {
            val translated = texts("values-${language.tag}")
            assertEquals("Missing or extra strings in ${language.tag}", english.keys, translated.keys)
            english.forEach { (key, text) ->
                assertEquals("Placeholders of $key in ${language.tag}", placeholders(text), placeholders(translated.getValue(key)))
            }
        }
    }

    @Test
    fun tagsMapBackToLanguages() {
        AppLanguage.entries.forEach { assertEquals(it, AppLanguage.fromTag(it.tag)) }
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromTag(null))
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromTag("fr"))
    }
}
