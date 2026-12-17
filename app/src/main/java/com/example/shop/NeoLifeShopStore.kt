package com.example.shop

import android.content.Context
import com.example.ui.phone.DistributorProfile
import com.example.ui.phone.SampleNeoLifeData
import com.example.ui.phone.ShopOrder
import com.example.ui.phone.ShopSupplement
import com.example.ui.phone.formatShopPrice
import org.json.JSONArray
import org.json.JSONObject

data class PersistedShopState(
    val profile: DistributorProfile,
    val products: List<ShopSupplement>,
    val orders: List<ShopOrder>,
)

interface LocalShopStore {
    fun loadState(): PersistedShopState?
    fun saveProfile(profile: DistributorProfile)
    fun saveProducts(products: List<ShopSupplement>)
    fun saveOrders(orders: List<ShopOrder>)
}

class SharedPreferencesShopStore(
    context: Context,
    private val scopeKey: String = "local",
) : LocalShopStore {
    private val prefs = context.applicationContext.getSharedPreferences(
        "omissi_neolife_shop_prefs",
        Context.MODE_PRIVATE,
    )

    override fun loadState(): PersistedShopState? {
        val rawProfile = prefs.getString("${scopeKey}_profile", null)
        val rawProducts = prefs.getString("${scopeKey}_products", null)
        val rawOrders = prefs.getString("${scopeKey}_orders", null)
        if (rawProfile.isNullOrBlank() && rawProducts.isNullOrBlank() && rawOrders.isNullOrBlank()) {
            return null
        }

        val profile = parseProfile(rawProfile) ?: SampleNeoLifeData.defaultProfile
        val products = parseProducts(rawProducts) ?: SampleNeoLifeData.defaultProducts
        val orders = parseOrders(rawOrders).orEmpty()
        return PersistedShopState(profile = profile, products = products, orders = orders)
    }

    override fun saveProfile(profile: DistributorProfile) {
        val obj = JSONObject().apply {
            put("distributorName", profile.distributorName)
            put("distributorId", profile.distributorId)
            put("whatsappPhone", profile.whatsappPhone)
            put("currency", profile.currency)
            put("shopTagline", profile.shopTagline)
            put("officialPortalUrl", profile.officialPortalUrl)
        }
        prefs.edit().putString("${scopeKey}_profile", obj.toString()).apply()
    }

    override fun saveProducts(products: List<ShopSupplement>) {
        val arr = JSONArray()
        products.forEach { p ->
            arr.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("name", p.name)
                    put("category", p.category)
                    put("description", p.description)
                    put("priceAmount", p.priceAmount)
                    put("unitLabel", p.unitLabel)
                    put("stockCount", p.stockCount)
                    put("inStock", p.inStock)
                    put("accentArgb", p.accentArgb)
                },
            )
        }
        prefs.edit().putString("${scopeKey}_products", arr.toString()).apply()
    }

    override fun saveOrders(orders: List<ShopOrder>) {
        val arr = JSONArray()
        orders.forEach { o ->
            arr.put(
                JSONObject().apply {
                    put("id", o.id)
                    put("customerName", o.customerName)
                    put("customerPhone", o.customerPhone)
                    put("deliveryAddress", o.deliveryAddress)
                    put("itemsSummary", o.itemsSummary)
                    put("totalAmount", o.totalAmount)
                    put("currency", o.currency)
                    put("status", o.status)
                    put("dateLabel", o.dateLabel)
                },
            )
        }
        prefs.edit().putString("${scopeKey}_orders", arr.toString()).apply()
    }

    private fun parseProfile(raw: String?): DistributorProfile? {
        if (raw.isNullOrBlank()) return null
        return runCatching {
            val obj = JSONObject(raw)
            DistributorProfile(
                distributorName = obj.optString("distributorName", "KONE LACINA")
                    .ifBlank { "Distributeur Indépendant" },
                distributorId = obj.optString("distributorId", ""),
                whatsappPhone = obj.optString("whatsappPhone", ""),
                currency = obj.optString("currency", "FCFA").ifBlank { "FCFA" },
                shopTagline = obj.optString("shopTagline", SampleNeoLifeData.defaultProfile.shopTagline),
                officialPortalUrl = obj.optString("officialPortalUrl", "https://shopneolife.com"),
            )
        }.getOrNull()
    }

    private fun parseProducts(raw: String?): List<ShopSupplement>? {
        if (raw.isNullOrBlank()) return null
        return runCatching {
            val arr = JSONArray(raw)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val id = obj.optString("id")
                    val name = obj.optString("name")
                    if (id.isNotBlank() && name.isNotBlank()) {
                        add(
                            ShopSupplement(
                                id = id,
                                name = name,
                                category = obj.optString("category", "Énergie"),
                                description = obj.optString("description", ""),
                                priceAmount = obj.optLong("priceAmount", 0L).coerceAtLeast(0L),
                                unitLabel = obj.optString("unitLabel", "1 flacon"),
                                stockCount = obj.optInt("stockCount", 1).coerceAtLeast(0),
                                inStock = obj.optBoolean("inStock", true),
                                accentArgb = obj.optLong("accentArgb", 0xFF059669L),
                            ),
                        )
                    }
                }
            }
        }.getOrNull()
    }

    private fun parseOrders(raw: String?): List<ShopOrder>? {
        if (raw.isNullOrBlank()) return null
        return runCatching {
            val arr = JSONArray(raw)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val id = obj.optString("id")
                    val customerName = obj.optString("customerName")
                    if (id.isNotBlank() && customerName.isNotBlank()) {
                        add(
                            ShopOrder(
                                id = id,
                                customerName = customerName,
                                customerPhone = obj.optString("customerPhone", ""),
                                deliveryAddress = obj.optString("deliveryAddress", ""),
                                itemsSummary = obj.optString("itemsSummary", ""),
                                totalAmount = obj.optLong("totalAmount", 0L).coerceAtLeast(0L),
                                currency = obj.optString("currency", "FCFA"),
                                status = obj.optString("status", "PENDING"),
                                dateLabel = obj.optString("dateLabel", "Aujourd'hui"),
                            ),
                        )
                    }
                }
            }
        }.getOrNull()
    }
}

object NeoLifeShopWebExporter {

    fun buildOrderText(
        profile: DistributorProfile,
        order: ShopOrder,
    ): String = buildString {
        appendLine("Bonjour ${profile.distributorName},")
        appendLine("Nouvelle commande de compléments (Distributeur Indépendant NeoLife) :")
        appendLine("• Client : ${order.customerName}")
        appendLine("• Téléphone : ${order.customerPhone}")
        if (order.deliveryAddress.isNotBlank()) {
            appendLine("• Livraison : ${order.deliveryAddress}")
        }
        appendLine("• Produits : ${order.itemsSummary}")
        appendLine("• Total : ${formatShopPrice(order.totalAmount, order.currency)}")
        if (profile.distributorId.isNotBlank()) {
            append("• Réf. Distributeur : ${profile.distributorId}")
        }
    }.trim()

    fun buildWhatsAppUrl(
        whatsappPhone: String,
        message: String,
    ): String? {
        val digits = whatsappPhone.filter(Char::isDigit)
        if (digits.length < 6) return null
        val encoded = java.net.URLEncoder.encode(message, "UTF-8").replace("+", "%20")
        return "https://wa.me/$digits?text=$encoded"
    }

    fun buildStandaloneShopHtml(
        profile: DistributorProfile,
        products: List<ShopSupplement>,
    ): String {
        val distributorNameEsc = escapeHtml(profile.distributorName)
        val distributorIdEsc = escapeHtml(profile.distributorId)
        val taglineEsc = escapeHtml(profile.shopTagline)
        val whatsappDigits = profile.whatsappPhone.filter(Char::isDigit)
        val safePortalUrl = sanitizeHttpUrl(profile.officialPortalUrl)
        val currencyCode = profile.currency

        val productsJson = JSONArray().apply {
            products.filter { it.inStock && it.stockCount > 0 }.forEach { p ->
                put(
                    JSONObject().apply {
                        put("id", p.id)
                        put("name", p.name)
                        put("category", p.category)
                        put("description", p.description)
                        put("priceAmount", p.priceAmount)
                        put("unitLabel", p.unitLabel)
                        put("stockCount", p.stockCount)
                    },
                )
            }
        }.toString().replace("</", "<\\/")

        return """
<!DOCTYPE html>
<html lang="fr">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>Boutique Bien-être — $distributorNameEsc (Distributeur Indépendant NeoLife)</title>
  <style>
    :root { --emerald:#059669; --emerald-dark:#064e3b; --bg:#f8fafc; --card:#ffffff; --text:#0f172a; --muted:#475569; --border:#e2e8f0; }
    * { box-sizing:border-box; }
    body { margin:0; font-family:-apple-system,BlinkMacSystemFont,"Segoe UI",Roboto,sans-serif; background:var(--bg); color:var(--text); }
    header { background:linear-gradient(135deg,#064e3b,#059669); color:#fff; padding:24px 16px; }
    .wrap { max-width:960px; margin:0 auto; padding:0 16px; }
    .badge { display:inline-block; background:rgba(255,255,255,0.18); padding:4px 10px; border-radius:999px; font-size:12px; font-weight:600; margin-bottom:8px; }
    h1 { margin:0 0 6px; font-size:24px; }
    .sub { margin:0; opacity:0.92; font-size:14px; line-height:1.4; }
    .toolbar { display:flex; flex-wrap:wrap; gap:8px; margin:16px 0; align-items:center; }
    input[type="search"], input[type="text"], input[type="tel"] { width:100%; padding:10px 12px; border:1px solid var(--border); border-radius:10px; font-size:14px; }
    .chips { display:flex; flex-wrap:wrap; gap:8px; margin-bottom:16px; }
    .chip { border:1px solid var(--border); background:#fff; padding:7px 12px; border-radius:999px; cursor:pointer; font-size:13px; font-weight:600; color:var(--muted); }
    .chip.active { background:var(--emerald); color:#fff; border-color:var(--emerald); }
    .grid { display:grid; grid-template-columns:repeat(auto-fill,minmax(250px,1fr)); gap:14px; }
    .card { background:var(--card); border:1px solid var(--border); border-radius:16px; padding:16px; display:flex; flex-direction:column; justify-content:space-between; }
    .cat { font-size:11px; font-weight:700; text-transform:uppercase; color:var(--emerald); letter-spacing:.04em; }
    .title { font-size:17px; font-weight:700; margin:6px 0 4px; }
    .desc { font-size:13px; color:var(--muted); line-height:1.45; margin:0 0 12px; }
    .price-row { display:flex; justify-content:space-between; align-items:center; margin-bottom:10px; }
    .price { font-size:18px; font-weight:800; color:var(--emerald-dark); }
    .unit { font-size:12px; color:var(--muted); }
    .btn { background:var(--emerald); color:#fff; border:none; border-radius:10px; padding:10px 14px; font-weight:700; cursor:pointer; font-size:14px; }
    .btn:hover { background:#047857; }
    .cart-box { background:#fff; border:1px solid var(--border); border-radius:16px; padding:16px; margin:20px 0; }
    .disclaimer { font-size:12px; color:var(--muted); background:#f1f5f9; border-radius:12px; padding:12px; margin:18px 0 32px; line-height:1.5; }
    .row { display:flex; justify-content:space-between; align-items:center; padding:6px 0; border-bottom:1px solid #f1f5f9; gap:8px; }
  </style>
</head>
<body>
  <header>
    <div class="wrap">
      <div class="badge">Distributeur Indépendant NeoLife International${if (distributorIdEsc.isNotBlank()) " • ID : $distributorIdEsc" else ""}</div>
      <h1>Boutique Santé — $distributorNameEsc</h1>
      <p class="sub">$taglineEsc</p>
      ${if (safePortalUrl != null) """<p style="margin:10px 0 0;"><a href="${escapeHtml(safePortalUrl)}" target="_blank" rel="noopener" style="color:#fde68a;font-size:13px;font-weight:600;">Portail officiel NeoLife →</a></p>""" else ""}
    </div>
  </header>
  <main class="wrap">
    <div class="toolbar">
      <input id="searchInput" type="search" placeholder="Rechercher un complément (Pro Vitality, Zinc, Salmon Oil…)" oninput="renderCatalog()" />
    </div>
    <div id="categoryChips" class="chips"></div>
    <div id="catalogGrid" class="grid"></div>
    <section class="cart-box">
      <h2 style="margin:0 0 10px;font-size:18px;">Mon Panier (<span id="cartCount">0</span>)</h2>
      <div id="cartLines"></div>
      <p style="font-weight:800;font-size:16px;margin:12px 0;">Total estimé : <span id="cartTotal">0</span></p>
      <div style="display:grid;gap:8px;margin-bottom:10px;">
        <input id="custName" type="text" placeholder="Votre nom complet *" />
        <input id="custPhone" type="tel" placeholder="Votre téléphone / WhatsApp *" />
        <input id="custAddr" type="text" placeholder="Quartier / Adresse de livraison" />
      </div>
      <button class="btn" style="width:100%;" onclick="sendWhatsAppOrder()">Commander via WhatsApp</button>
    </section>
    <aside class="disclaimer">
      <strong>Mention légale & santé :</strong> Ce site vitrine est géré de manière autonome par un Distributeur Indépendant NeoLife International. Les compléments alimentaires ne sont pas des médicaments et ne se substituent pas à une alimentation variée ni à un avis médical.
    </aside>
  </main>
  <script>
    const CURRENCY = "${escapeHtml(currencyCode)}";
    const WA_PHONE = "$whatsappDigits";
    const PRODUCTS = $productsJson;
    const CATEGORIES = ["Tous", "Énergie", "Immunité", "Cœur & Oméga", "Os & Articulations", "Digestion"];
    let activeCategory = "Tous";
    const cart = {};

    function fmtPrice(amount) {
      const s = String(Math.max(0, amount)).replace(/\B(?=(\d{3})+(?!\d))/g, " ");
      if (CURRENCY === "EUR") return s + " €";
      if (CURRENCY === "USD") return "$" + s;
      return s + " FCFA";
    }

    function renderChips() {
      const el = document.getElementById("categoryChips");
      el.innerHTML = "";
      CATEGORIES.forEach(c => {
        const b = document.createElement("button");
        b.className = "chip" + (activeCategory === c ? " active" : "");
        b.textContent = c;
        b.onclick = () => { activeCategory = c; renderChips(); renderCatalog(); };
        el.appendChild(b);
      });
    }

    function renderCatalog() {
      const q = (document.getElementById("searchInput").value || "").toLowerCase();
      const grid = document.getElementById("catalogGrid");
      grid.innerHTML = "";
      PRODUCTS.filter(p => (activeCategory === "Tous" || p.category === activeCategory) &&
        (p.name.toLowerCase().includes(q) || p.description.toLowerCase().includes(q)))
        .forEach(p => {
          const card = document.createElement("div");
          card.className = "card";
          const top = document.createElement("div");
          const catEl = document.createElement("div");
          catEl.className = "cat";
          catEl.textContent = p.category;
          const titleEl = document.createElement("div");
          titleEl.className = "title";
          titleEl.textContent = p.name;
          const descEl = document.createElement("p");
          descEl.className = "desc";
          descEl.textContent = p.description;
          top.appendChild(catEl);
          top.appendChild(titleEl);
          top.appendChild(descEl);

          const foot = document.createElement("div");
          const priceRow = document.createElement("div");
          priceRow.className = "price-row";
          const priceEl = document.createElement("span");
          priceEl.className = "price";
          priceEl.textContent = fmtPrice(p.priceAmount);
          const unitEl = document.createElement("span");
          unitEl.className = "unit";
          unitEl.textContent = p.unitLabel;
          priceRow.appendChild(priceEl);
          priceRow.appendChild(unitEl);

          const btn = document.createElement("button");
          btn.className = "btn";
          btn.style.width = "100%";
          btn.textContent = "+ Ajouter au panier";
          btn.onclick = () => { cart[p.id] = (cart[p.id] || 0) + 1; renderCart(); };
          foot.appendChild(priceRow);
          foot.appendChild(btn);
          card.appendChild(top);
          card.appendChild(foot);
          grid.appendChild(card);
        });
    }

    function renderCart() {
      const lines = document.getElementById("cartLines");
      lines.innerHTML = "";
      let count = 0, total = 0;
      Object.entries(cart).forEach(([id, qty]) => {
        const p = PRODUCTS.find(x => x.id === id);
        if (!p || qty <= 0) return;
        count += qty;
        total += p.priceAmount * qty;
        const row = document.createElement("div");
        row.className = "row";
        const labelSpan = document.createElement("span");
        labelSpan.textContent = qty + "x " + p.name;
        const totalStrong = document.createElement("strong");
        totalStrong.textContent = fmtPrice(p.priceAmount * qty);
        const rem = document.createElement("button");
        rem.textContent = "−";
        rem.style.cssText = "border:1px solid #cbd5e1;background:#fff;border-radius:6px;padding:4px 10px;cursor:pointer;";
        rem.onclick = () => { cart[id] = qty - 1; if (cart[id] <= 0) delete cart[id]; renderCart(); };
        row.appendChild(labelSpan);
        row.appendChild(totalStrong);
        row.appendChild(rem);
        lines.appendChild(row);
      });
      if (count === 0) lines.innerHTML = '<p style="color:#64748b;font-size:13px;">Votre panier est vide.</p>';
      document.getElementById("cartCount").textContent = String(count);
      document.getElementById("cartTotal").textContent = fmtPrice(total);
    }

    function sendWhatsAppOrder() {
      const name = document.getElementById("custName").value.trim();
      const phone = document.getElementById("custPhone").value.trim();
      const addr = document.getElementById("custAddr").value.trim();
      const entries = Object.entries(cart).filter(([,q]) => q > 0);
      if (!entries.length) { alert("Ajoutez au moins un produit au panier."); return; }
      if (!name || !phone) { alert("Renseignez votre nom et votre téléphone."); return; }
      if (!WA_PHONE) { alert("Numéro WhatsApp du distributeur non configuré."); return; }
      let total = 0;
      const lines = entries.map(([id, qty]) => {
        const p = PRODUCTS.find(x => x.id === id);
        total += p.priceAmount * qty;
        return "- " + qty + "x " + p.name + " (" + fmtPrice(p.priceAmount * qty) + ")";
      });
      const text = "Bonjour ${escapeHtml(profile.distributorName)}, nouvelle commande NeoLife :\\nClient : " + name + "\\nTél : " + phone + (addr ? "\\nAdresse : " + addr : "") + "\\n" + lines.join("\\n") + "\\nTotal : " + fmtPrice(total);
      window.open("https://wa.me/" + WA_PHONE + "?text=" + encodeURIComponent(text), "_blank");
    }

    renderChips();
    renderCatalog();
    renderCart();
  </script>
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

    private fun sanitizeHttpUrl(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return null
        val lower = trimmed.lowercase()
        return if (lower.startsWith("https://") || lower.startsWith("http://")) trimmed else null
    }
}
