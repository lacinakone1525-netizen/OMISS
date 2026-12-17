package com.example.web

import android.content.Context
import com.example.shop.NeoLifeShopWebExporter
import com.example.ui.phone.DistributorProfile
import com.example.ui.phone.SampleWebsiteData
import com.example.ui.phone.ShopSupplement
import com.example.ui.phone.SiteHighlight
import com.example.ui.phone.SiteTemplateType
import com.example.ui.phone.SiteThemePreset
import com.example.ui.phone.WebsiteProject
import org.json.JSONArray
import org.json.JSONObject

interface LocalSiteStore {
    fun loadSite(): WebsiteProject?
    fun saveSite(project: WebsiteProject)
}

class SharedPreferencesSiteStore(
    context: Context,
    private val scopeKey: String = "local",
) : LocalSiteStore {
    private val prefs = context.applicationContext.getSharedPreferences(
        "omissi_site_builder_prefs",
        Context.MODE_PRIVATE,
    )

    override fun loadSite(): WebsiteProject? {
        val raw = prefs.getString("${scopeKey}_project", null).orEmpty()
        if (raw.isBlank()) return null
        return runCatching {
            val obj = JSONObject(raw)
            val template = enumValues<SiteTemplateType>()
                .firstOrNull { it.code == obj.optString("templateType") }
                ?: SiteTemplateType.NEOLIFE_SHOP
            val theme = enumValues<SiteThemePreset>()
                .firstOrNull { it.code == obj.optString("themePreset") }
                ?: SiteThemePreset.EMERALD
            val highlights = WebsiteSerialization.parseHighlightsJson(obj.optString("highlightsJson", "[]"))
            WebsiteProject(
                id = obj.optString("id", "main_site").ifBlank { "main_site" },
                siteName = obj.optString("siteName", SampleWebsiteData.defaultSite.siteName)
                    .ifBlank { SampleWebsiteData.defaultSite.siteName },
                templateType = template,
                headline = obj.optString("headline", SampleWebsiteData.defaultSite.headline),
                subheadline = obj.optString("subheadline", SampleWebsiteData.defaultSite.subheadline),
                aboutText = obj.optString("aboutText", SampleWebsiteData.defaultSite.aboutText),
                ctaLabel = obj.optString("ctaLabel", SampleWebsiteData.defaultSite.ctaLabel)
                    .ifBlank { "Me contacter" },
                whatsappPhone = obj.optString("whatsappPhone", ""),
                contactEmail = obj.optString("contactEmail", ""),
                cityCountry = obj.optString("cityCountry", ""),
                themePreset = theme,
                highlights = highlights,
                includeNeoLifeCatalog = obj.optBoolean("includeNeoLifeCatalog", template == SiteTemplateType.NEOLIFE_SHOP),
            )
        }.getOrNull()
    }

    override fun saveSite(project: WebsiteProject) {
        val obj = JSONObject().apply {
            put("id", project.id)
            put("siteName", project.siteName)
            put("templateType", project.templateType.code)
            put("headline", project.headline)
            put("subheadline", project.subheadline)
            put("aboutText", project.aboutText)
            put("ctaLabel", project.ctaLabel)
            put("whatsappPhone", project.whatsappPhone)
            put("contactEmail", project.contactEmail)
            put("cityCountry", project.cityCountry)
            put("themePreset", project.themePreset.code)
            put("highlightsJson", WebsiteSerialization.serializeHighlightsJson(project.highlights))
            put("includeNeoLifeCatalog", project.includeNeoLifeCatalog)
        }
        prefs.edit().putString("${scopeKey}_project", obj.toString()).apply()
    }
}

object WebsiteSerialization {
    private const val MAX_HIGHLIGHTS_JSON_CHARS = 3900

    fun serializeHighlightsJson(highlights: List<SiteHighlight>): String {
        val list = highlights.take(12)
        for (limit in list.size downTo 0) {
            val candidate = buildString {
                append('[')
                list.take(limit).forEachIndexed { index, h ->
                    if (index > 0) append(',')
                    append('{')
                    append("\"id\":\"${escapeJson(h.id.take(40))}\",")
                    append("\"title\":\"${escapeJson(h.title.take(100))}\",")
                    append("\"description\":\"${escapeJson(h.description.take(260))}\",")
                    append("\"priceTag\":\"${escapeJson(h.priceTag.take(40))}\"")
                    append('}')
                }
                append(']')
            }
            if (candidate.length <= MAX_HIGHLIGHTS_JSON_CHARS) {
                return candidate
            }
        }
        return "[]"
    }

    internal fun escapeJson(value: String): String = buildString(value.length) {
        value.forEach { ch ->
            when (ch) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> if (ch.code < 0x20) {
                    append("\\u%04x".format(ch.code))
                } else {
                    append(ch)
                }
            }
        }
    }

    fun parseHighlightsJson(raw: String): List<SiteHighlight> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val title = obj.optString("title").trim()
                    if (title.isNotEmpty()) {
                        add(
                            SiteHighlight(
                                id = obj.optString("id").ifBlank { "hl_${i + 1}" },
                                title = title,
                                description = obj.optString("description", "").trim(),
                                priceTag = obj.optString("priceTag", "").trim(),
                            ),
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }
}

object WebsiteHtmlGenerator {

    fun buildWebsiteHtml(
        project: WebsiteProject,
        shopProfile: DistributorProfile,
        shopProducts: List<ShopSupplement>,
    ): String {
        val theme = project.themePreset
        val siteNameEsc = escapeHtml(project.siteName.ifBlank { "Mon Site Web" })
        val headlineEsc = escapeHtml(project.headline.ifBlank { project.siteName })
        val subheadlineEsc = escapeHtml(project.subheadline)
        val aboutEsc = escapeHtml(project.aboutText)
        val ctaEsc = escapeHtml(project.ctaLabel.ifBlank { "Me contacter" })
        val cityEsc = escapeHtml(project.cityCountry)
        val emailEsc = escapeHtml(project.contactEmail.trim())
        val phoneRaw = project.whatsappPhone.ifBlank { shopProfile.whatsappPhone }.trim()
        val waDigits = phoneRaw.filter(Char::isDigit)
        val waHref = if (waDigits.length >= 6) {
            NeoLifeShopWebExporter.buildWhatsAppUrl(
                waDigits,
                "Bonjour ${project.siteName}, je vous contacte depuis votre site web.",
            )
        } else null
        val mailHref = project.contactEmail.trim().takeIf { it.contains('@') }?.let { "mailto:${escapeHtml(it)}" }
        val primaryActionHref = waHref ?: mailHref ?: "#contact"

        val highlightsSectionHtml = buildString {
            if (project.highlights.isNotEmpty()) {
                append("""<section id="services" class="section">""")
                val sectionTitle = when (project.templateType) {
                    SiteTemplateType.NEOLIFE_SHOP -> "Nos Engagements & Services"
                    SiteTemplateType.BUSINESS -> "Nos Offres & Services"
                    SiteTemplateType.PORTFOLIO -> "Compétences & Réalisations"
                    SiteTemplateType.LINK_BIO -> "Liens Rapides"
                }
                append("""<h2 class="sec-title">$sectionTitle</h2>""")
                append("""<div class="grid">""")
                project.highlights.forEach { item ->
                    append("""<article class="card">""")
                    if (item.priceTag.isNotBlank()) {
                        append("""<span class="pill">${escapeHtml(item.priceTag)}</span>""")
                    }
                    append("""<h3>${escapeHtml(item.title)}</h3>""")
                    if (item.description.isNotBlank()) {
                        append("""<p>${escapeHtml(item.description)}</p>""")
                    }
                    if (project.templateType == SiteTemplateType.LINK_BIO && primaryActionHref.startsWith("http")) {
                        append("""<a class="link-btn" href="${escapeHtml(primaryActionHref)}" target="_blank" rel="noopener">Ouvrir →</a>""")
                    }
                    append("""</article>""")
                }
                append("""</div></section>""")
            }
        }

        val catalogProductsJson = if (project.includeNeoLifeCatalog) {
            buildString {
                append('[')
                shopProducts.filter { it.inStock && it.stockCount > 0 }.forEachIndexed { index, p ->
                    if (index > 0) append(',')
                    append('{')
                    append("\"id\":\"${WebsiteSerialization.escapeJson(p.id)}\",")
                    append("\"name\":\"${WebsiteSerialization.escapeJson(p.name)}\",")
                    append("\"category\":\"${WebsiteSerialization.escapeJson(p.category)}\",")
                    append("\"description\":\"${WebsiteSerialization.escapeJson(p.description)}\",")
                    append("\"priceAmount\":${p.priceAmount},")
                    append("\"unitLabel\":\"${WebsiteSerialization.escapeJson(p.unitLabel)}\"")
                    append('}')
                }
                append(']')
            }.replace("</", "<\\/")
        } else {
            "[]"
        }

        val catalogHtml = if (project.includeNeoLifeCatalog) {
            """
            <section id="boutique" class="section">
              <div class="section-head">
                <div>
                  <span class="pill">Distributeur Indépendant NeoLife</span>
                  <h2 class="sec-title" style="margin-top:8px;">Boutique Compléments Nutritionnels</h2>
                </div>
              </div>
              <input id="shopSearch" class="input" type="search" placeholder="Rechercher (Pro Vitality, Tre-en-en, Zinc…)" oninput="renderShopCatalog()" />
              <div id="shopChips" class="chips"></div>
              <div id="shopGrid" class="grid"></div>
              <div class="cart-box">
                <h3>Mon Panier (<span id="cartCount">0</span>)</h3>
                <div id="cartLines"></div>
                <p class="cart-total">Total estimé : <span id="cartTotal">0</span></p>
                <div class="form-grid">
                  <input id="custName" class="input" type="text" placeholder="Votre nom complet *" />
                  <input id="custPhone" class="input" type="tel" placeholder="Votre téléphone / WhatsApp *" />
                  <input id="custAddr" class="input" type="text" placeholder="Adresse / Quartier de livraison" />
                </div>
                <button class="btn-primary" style="width:100%;margin-top:10px;" onclick="sendShopWhatsApp()">Commander via WhatsApp</button>
              </div>
              <p class="disclaimer"><strong>Mention santé :</strong> Site géré de manière autonome par un Distributeur Indépendant NeoLife International. Les compléments alimentaires ne sont pas des médicaments et ne remplacent pas un avis médical.</p>
            </section>
            """.trimIndent()
        } else {
            ""
        }

        val catalogScript = if (project.includeNeoLifeCatalog) {
            """
            <script>
              const CURRENCY = "${escapeHtml(shopProfile.currency.ifBlank { "FCFA" })}";
              const WA_PHONE = "$waDigits";
              const SHOP_OWNER = "${escapeHtml(shopProfile.distributorName)}";
              const PRODUCTS = $catalogProductsJson;
              const CATEGORIES = ["Tous", "Énergie", "Immunité", "Cœur & Oméga", "Os & Articulations", "Digestion"];
              let activeCategory = "Tous";
              const cart = {};

              function fmtPrice(amount) {
                const s = String(Math.max(0, amount)).replace(/\B(?=(\d{3})+(?!\d))/g, " ");
                if (CURRENCY === "EUR") return s + " €";
                if (CURRENCY === "USD") return "$" + s;
                return s + " FCFA";
              }

              function renderShopChips() {
                const el = document.getElementById("shopChips");
                if (!el) return;
                el.innerHTML = "";
                CATEGORIES.forEach(c => {
                  const b = document.createElement("button");
                  b.className = "chip" + (activeCategory === c ? " active" : "");
                  b.textContent = c;
                  b.onclick = () => { activeCategory = c; renderShopChips(); renderShopCatalog(); };
                  el.appendChild(b);
                });
              }

              function renderShopCatalog() {
                const grid = document.getElementById("shopGrid");
                const searchEl = document.getElementById("shopSearch");
                if (!grid) return;
                const q = ((searchEl && searchEl.value) || "").toLowerCase();
                grid.innerHTML = "";
                PRODUCTS.filter(p => (activeCategory === "Tous" || p.category === activeCategory) &&
                  (p.name.toLowerCase().includes(q) || p.description.toLowerCase().includes(q)))
                  .forEach(p => {
                    const card = document.createElement("article");
                    card.className = "card";
                    const cat = document.createElement("span");
                    cat.className = "pill";
                    cat.textContent = p.category;
                    const h3 = document.createElement("h3");
                    h3.textContent = p.name;
                    const desc = document.createElement("p");
                    desc.textContent = p.description;
                    const priceRow = document.createElement("div");
                    priceRow.className = "price-row";
                    const price = document.createElement("strong");
                    price.textContent = fmtPrice(p.priceAmount);
                    const unit = document.createElement("span");
                    unit.className = "muted";
                    unit.textContent = p.unitLabel;
                    priceRow.appendChild(price);
                    priceRow.appendChild(unit);
                    const btn = document.createElement("button");
                    btn.className = "btn-primary";
                    btn.style.width = "100%";
                    btn.textContent = "+ Ajouter au panier";
                    btn.onclick = () => { cart[p.id] = (cart[p.id] || 0) + 1; renderShopCart(); };
                    card.appendChild(cat);
                    card.appendChild(h3);
                    card.appendChild(desc);
                    card.appendChild(priceRow);
                    card.appendChild(btn);
                    grid.appendChild(card);
                  });
              }

              function renderShopCart() {
                const lines = document.getElementById("cartLines");
                if (!lines) return;
                lines.innerHTML = "";
                let count = 0, total = 0;
                Object.entries(cart).forEach(([id, qty]) => {
                  const p = PRODUCTS.find(x => x.id === id);
                  if (!p || qty <= 0) return;
                  count += qty;
                  total += p.priceAmount * qty;
                  const row = document.createElement("div");
                  row.className = "cart-row";
                  const label = document.createElement("span");
                  label.textContent = qty + "x " + p.name;
                  const val = document.createElement("strong");
                  val.textContent = fmtPrice(p.priceAmount * qty);
                  const rem = document.createElement("button");
                  rem.className = "chip";
                  rem.textContent = "−";
                  rem.onclick = () => { cart[id] = qty - 1; if (cart[id] <= 0) delete cart[id]; renderShopCart(); };
                  row.appendChild(label);
                  row.appendChild(val);
                  row.appendChild(rem);
                  lines.appendChild(row);
                });
                if (count === 0) {
                  const empty = document.createElement("p");
                  empty.className = "muted";
                  empty.textContent = "Votre panier est vide.";
                  lines.appendChild(empty);
                }
                document.getElementById("cartCount").textContent = String(count);
                document.getElementById("cartTotal").textContent = fmtPrice(total);
              }

              function sendShopWhatsApp() {
                const name = document.getElementById("custName").value.trim();
                const phone = document.getElementById("custPhone").value.trim();
                const addr = document.getElementById("custAddr").value.trim();
                const entries = Object.entries(cart).filter(([,q]) => q > 0);
                if (!entries.length) { alert("Ajoutez au moins un produit au panier."); return; }
                if (!name || !phone) { alert("Renseignez votre nom et votre téléphone."); return; }
                if (!WA_PHONE) { alert("Numéro WhatsApp non configuré dans le Créateur Web."); return; }
                let total = 0;
                const summary = entries.map(([id, qty]) => {
                  const p = PRODUCTS.find(x => x.id === id);
                  total += p.priceAmount * qty;
                  return "- " + qty + "x " + p.name + " (" + fmtPrice(p.priceAmount * qty) + ")";
                });
                const msg = "Bonjour " + SHOP_OWNER + ", commande via votre site web :\\nClient : " + name + "\\nTél : " + phone + (addr ? "\\nAdresse : " + addr : "") + "\\n" + summary.join("\\n") + "\\nTotal : " + fmtPrice(total);
                window.open("https://wa.me/" + WA_PHONE + "?text=" + encodeURIComponent(msg), "_blank");
              }

              renderShopChips();
              renderShopCatalog();
              renderShopCart();
            </script>
            """.trimIndent()
        } else {
            ""
        }

        return """
<!DOCTYPE html>
<html lang="fr">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>$siteNameEsc</title>
  <style>
    :root {
      --primary: ${theme.primaryHex};
      --dark: ${theme.darkHex};
      --accent: ${theme.accentHex};
      --bg: #f8fafc;
      --surface: #ffffff;
      --text: #0f172a;
      --muted: #475569;
      --border: #e2e8f0;
    }
    * { box-sizing: border-box; }
    html { scroll-behavior: smooth; }
    body { margin: 0; font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif; background: var(--bg); color: var(--text); line-height: 1.55; }
    a { color: inherit; text-decoration: none; }
    .wrap { max-width: 1020px; margin: 0 auto; padding: 0 18px; }
    nav { background: var(--dark); color: #fff; border-bottom: 1px solid rgba(255,255,255,0.12); position: sticky; top: 0; z-index: 20; }
    .nav-inner { display: flex; justify-content: space-between; align-items: center; padding: 14px 18px; max-width: 1020px; margin: 0 auto; gap: 12px; flex-wrap: wrap; }
    .brand { font-weight: 800; font-size: 17px; letter-spacing: -0.02em; }
    .nav-links { display: flex; gap: 14px; font-size: 13px; opacity: 0.92; flex-wrap: wrap; }
    .hero { background: linear-gradient(135deg, var(--dark) 0%, var(--primary) 100%); color: #fff; padding: 56px 0 48px; }
    .hero-badge { display: inline-block; background: rgba(255,255,255,0.16); color: var(--accent); border: 1px solid rgba(255,255,255,0.22); padding: 5px 12px; border-radius: 999px; font-size: 12px; font-weight: 700; margin-bottom: 14px; }
    .hero h1 { margin: 0 0 12px; font-size: clamp(26px, 4.5vw, 42px); line-height: 1.15; letter-spacing: -0.02em; }
    .hero p { margin: 0 0 22px; font-size: 16px; max-width: 660px; opacity: 0.92; }
    .hero-actions { display: flex; gap: 12px; flex-wrap: wrap; }
    .btn-cta { display: inline-block; background: var(--accent); color: #0f172a; font-weight: 800; padding: 12px 20px; border-radius: 12px; font-size: 14px; }
    .btn-outline { display: inline-block; border: 1.5px solid rgba(255,255,255,0.45); color: #fff; font-weight: 700; padding: 11px 18px; border-radius: 12px; font-size: 14px; }
    .btn-primary { background: var(--primary); color: #fff; border: none; border-radius: 10px; padding: 11px 16px; font-weight: 700; cursor: pointer; font-size: 14px; }
    .section { padding: 36px 0 8px; }
    .sec-title { margin: 0 0 16px; font-size: 22px; font-weight: 800; }
    .grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(250px, 1fr)); gap: 14px; }
    .card { background: var(--surface); border: 1px solid var(--border); border-radius: 16px; padding: 18px; display: flex; flex-direction: column; gap: 8px; box-shadow: 0 2px 10px rgba(15,23,42,0.03); }
    .card h3 { margin: 0; font-size: 17px; }
    .card p { margin: 0; color: var(--muted); font-size: 14px; flex: 1; }
    .pill { display: inline-block; align-self: flex-start; background: rgba(5,150,105,0.1); color: var(--primary); font-size: 11px; font-weight: 700; padding: 4px 10px; border-radius: 999px; }
    .link-btn { color: var(--primary); font-weight: 700; font-size: 13px; margin-top: 6px; }
    .about-box { background: var(--surface); border: 1px solid var(--border); border-radius: 18px; padding: 22px; }
    .chips { display: flex; flex-wrap: wrap; gap: 8px; margin: 12px 0 16px; }
    .chip { border: 1px solid var(--border); background: #fff; padding: 7px 12px; border-radius: 999px; cursor: pointer; font-size: 13px; font-weight: 600; color: var(--muted); }
    .chip.active { background: var(--primary); color: #fff; border-color: var(--primary); }
    .input { width: 100%; padding: 11px 12px; border: 1px solid var(--border); border-radius: 10px; font-size: 14px; background: #fff; }
    .price-row { display: flex; justify-content: space-between; align-items: center; margin: 6px 0; }
    .muted { color: var(--muted); font-size: 12px; }
    .cart-box { background: var(--surface); border: 1px solid var(--border); border-radius: 18px; padding: 18px; margin-top: 20px; }
    .cart-row { display: flex; justify-content: space-between; align-items: center; gap: 8px; padding: 8px 0; border-bottom: 1px solid #f1f5f9; }
    .cart-total { font-size: 17px; font-weight: 800; margin: 12px 0; }
    .form-grid { display: grid; gap: 8px; }
    .disclaimer { font-size: 12px; color: var(--muted); background: #f1f5f9; border-radius: 12px; padding: 12px; margin-top: 16px; }
    footer { margin-top: 40px; background: var(--dark); color: #cbd5e1; padding: 28px 0; font-size: 13px; }
    .contact-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(210px, 1fr)); gap: 12px; margin-bottom: 16px; }
    .contact-card { background: rgba(255,255,255,0.08); border-radius: 12px; padding: 14px; color: #fff; }
  </style>
</head>
<body>
  <nav>
    <div class="nav-inner">
      <div class="brand">$siteNameEsc</div>
      <div class="nav-links">
        ${if (project.highlights.isNotEmpty()) """<a href="#services">Services</a>""" else ""}
        ${if (project.includeNeoLifeCatalog) """<a href="#boutique">Boutique</a>""" else ""}
        <a href="#apropos">À propos</a>
        <a href="#contact">Contact</a>
      </div>
    </div>
  </nav>

  <header class="hero">
    <div class="wrap">
      <div class="hero-badge">${escapeHtml(project.templateType.label)}${if (cityEsc.isNotBlank()) " • $cityEsc" else ""}</div>
      <h1>$headlineEsc</h1>
      ${if (subheadlineEsc.isNotBlank()) "<p>$subheadlineEsc</p>" else ""}
      <div class="hero-actions">
        <a class="btn-cta" href="${escapeHtml(primaryActionHref)}" ${if (primaryActionHref.startsWith("http")) """target="_blank" rel="noopener"""" else ""}>$ctaEsc</a>
        ${if (project.includeNeoLifeCatalog) """<a class="btn-outline" href="#boutique">Voir les produits</a>""" else ""}
      </div>
    </div>
  </header>

  <main class="wrap">
    $highlightsSectionHtml
    $catalogHtml
    <section id="apropos" class="section">
      <div class="about-box">
        <h2 class="sec-title" style="margin-bottom:8px;">À propos de $siteNameEsc</h2>
        <p style="margin:0;color:var(--muted);">${if (aboutEsc.isNotBlank()) aboutEsc else "Bienvenue sur notre site officiel."}</p>
      </div>
    </section>
  </main>

  <footer id="contact">
    <div class="wrap">
      <div class="contact-grid">
        ${if (phoneRaw.isNotBlank()) """<div class="contact-card"><strong>WhatsApp / Téléphone</strong><br/>${escapeHtml(phoneRaw)}</div>""" else ""}
        ${if (emailEsc.isNotBlank()) """<div class="contact-card"><strong>Email</strong><br/><a href="mailto:$emailEsc">$emailEsc</a></div>""" else ""}
        ${if (cityEsc.isNotBlank()) """<div class="contact-card"><strong>Localisation</strong><br/>$cityEsc</div>""" else ""}
      </div>
      <div>© $siteNameEsc • Site créé avec OMISSI Studio (Conçu par KONE LACINA).</div>
    </div>
  </footer>
  $catalogScript
</body>
</html>
        """.trimIndent()
    }

    private fun escapeHtml(input: String): String =
        input
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&#39;")
}
