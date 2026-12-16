package com.example

import com.example.shop.NeoLifeShopWebExporter
import com.example.ui.phone.DistributorProfile
import com.example.ui.phone.SampleNeoLifeData
import com.example.ui.phone.ShopOrder
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NeoLifeShopWebExporterTest {

    @Test
    fun `standalone html storefront escapes html and includes products and disclaimer`() {
        val profile = DistributorProfile(
            distributorName = "Kone <Lacina>",
            distributorId = "NL-88412",
            whatsappPhone = "+225 07 01 02 03 04",
            currency = "FCFA",
            shopTagline = "Bien-être naturel",
            officialPortalUrl = "https://shopneolife.com",
        )
        val html = NeoLifeShopWebExporter.buildStandaloneShopHtml(
            profile = profile,
            products = SampleNeoLifeData.defaultProducts,
        )

        assertTrue(html.contains("Kone &lt;Lacina&gt;"))
        assertFalse(html.contains("Kone <Lacina>"))
        assertTrue(html.contains("Distributeur Indépendant NeoLife International"))
        assertTrue(html.contains("Pro Vitality+"))
        assertTrue(html.contains("2250701020304"))
        assertTrue(html.contains("ne sont pas des médicaments"))
    }

    @Test
    fun `whatsapp url builder encodes order details and rejects short phone`() {
        val profile = DistributorProfile(
            distributorName = "Kone Lacina",
            whatsappPhone = "+225 07 00 11 22 33",
            currency = "FCFA",
        )
        val order = ShopOrder(
            id = "ord_1",
            customerName = "Awa",
            customerPhone = "0700",
            deliveryAddress = "Marcory",
            itemsSummary = "1x Tre-en-en",
            totalAmount = 26500L,
            currency = "FCFA",
        )
        val msg = NeoLifeShopWebExporter.buildOrderText(profile, order)
        val url = NeoLifeShopWebExporter.buildWhatsAppUrl(profile.whatsappPhone, msg)

        assertNotNull(url)
        assertTrue(url!!.startsWith("https://wa.me/2250700112233?text="))
        assertNull(NeoLifeShopWebExporter.buildWhatsAppUrl("123", msg))
    }
}
