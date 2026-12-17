package com.example

import androidx.test.core.app.ApplicationProvider
import com.example.ui.phone.DistributorProfile
import com.example.ui.phone.SampleNeoLifeData
import com.example.ui.phone.SiteHighlight
import com.example.ui.phone.SiteTemplateType
import com.example.ui.phone.SiteThemePreset
import com.example.ui.phone.WebsiteProject
import com.example.web.SharedPreferencesSiteStore
import com.example.web.WebsiteHtmlGenerator
import com.example.web.WebsiteSerialization
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WebsiteBuilderEngineTest {

    @Test
    fun `html generator builds escaped neolife storefront website and business website cleanly`() {
        val project = WebsiteProject(
            siteName = "Studio <Kone> & Bien-être",
            templateType = SiteTemplateType.NEOLIFE_SHOP,
            headline = "Vitalité & <Énergie>",
            subheadline = "Conseils personnalisés à Abidjan",
            aboutText = "Distributeur Indépendant NeoLife.",
            ctaLabel = "Commander",
            whatsappPhone = "+225 07 01 02 03 04",
            contactEmail = "kone@example.com",
            cityCountry = "Abidjan, CI",
            themePreset = SiteThemePreset.ROYAL_BLUE,
            highlights = listOf(
                SiteHighlight("h1", "Livraison Express", "Sous 24 heures", "2 000 FCFA"),
            ),
            includeNeoLifeCatalog = true,
        )
        val profile = DistributorProfile(
            distributorName = "KONE LACINA",
            whatsappPhone = "+225 07 01 02 03 04",
            currency = "FCFA",
        )

        val shopHtml = WebsiteHtmlGenerator.buildWebsiteHtml(
            project = project,
            shopProfile = profile,
            shopProducts = SampleNeoLifeData.defaultProducts,
        )
        assertTrue(shopHtml.contains("Studio &lt;Kone&gt; &amp; Bien-être"))
        assertFalse(shopHtml.contains("Studio <Kone>"))
        assertTrue(shopHtml.contains("--primary: #2563EB;"))
        assertTrue(shopHtml.contains("Pro Vitality+"))
        assertTrue(shopHtml.contains("Livraison Express"))
        assertTrue(shopHtml.contains("https://wa.me/2250701020304"))
        assertTrue(shopHtml.contains("ne sont pas des médicaments"))

        val businessHtml = WebsiteHtmlGenerator.buildWebsiteHtml(
            project = project.copy(
                templateType = SiteTemplateType.BUSINESS,
                includeNeoLifeCatalog = false,
            ),
            shopProfile = profile,
            shopProducts = SampleNeoLifeData.defaultProducts,
        )
        assertFalse(businessHtml.contains("shopGrid"))
        assertTrue(businessHtml.contains("Nos Offres & Services"))
    }

    @Test
    fun `highlights json serialization stays bounded and round-trips through SharedPreferencesSiteStore`() {
        val hugeHighlights = (1..20).map { i ->
            SiteHighlight(
                id = "h_$i",
                title = "Service $i",
                description = "Description détaillée ".repeat(10),
                priceTag = "$i 000 FCFA",
            )
        }
        val json = WebsiteSerialization.serializeHighlightsJson(hugeHighlights)
        assertTrue(json.length <= 3900)
        val parsed = WebsiteSerialization.parseHighlightsJson(json)
        assertTrue(parsed.isNotEmpty())
        assertEquals("Service 1", parsed.first().title)

        val store = SharedPreferencesSiteStore(ApplicationProvider.getApplicationContext(), scopeKey = "test_site")
        val saved = WebsiteProject(
            siteName = "Mon Portofolio Pro",
            templateType = SiteTemplateType.PORTFOLIO,
            headline = "Consultant Digital",
            highlights = listOf(SiteHighlight("p1", "App Mobile", "Android & Cloud", "Sur devis")),
            includeNeoLifeCatalog = false,
        )
        store.saveSite(saved)
        val loaded = store.loadSite()
        assertNotNull(loaded)
        assertEquals("Mon Portofolio Pro", loaded!!.siteName)
        assertEquals(SiteTemplateType.PORTFOLIO, loaded.templateType)
        assertEquals(1, loaded.highlights.size)
        assertFalse(loaded.includeNeoLifeCatalog)
    }
}
