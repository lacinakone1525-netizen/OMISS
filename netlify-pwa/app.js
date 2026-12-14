const DEFAULT_PIN = "1234";

const APPS = [
  { id: "camera", label: "Caméra", dock: false, bg: "linear-gradient(135deg,#3f3f46,#18181b)", icon: "camera" },
  { id: "music", label: "Musique", dock: false, bg: "linear-gradient(135deg,#ec4899,#9d174d)", icon: "music" },
  { id: "weather", label: "Météo", dock: false, bg: "linear-gradient(135deg,#38bdf8,#0369a1)", icon: "weather" },
  { id: "notes", label: "Notes", dock: false, bg: "linear-gradient(135deg,#fbbf24,#d97706)", icon: "notes" },
  { id: "clock", label: "Horloge", dock: false, bg: "linear-gradient(135deg,#4338ca,#1e1b4b)", icon: "clock" },
  { id: "calculator", label: "Calculatrice", dock: false, bg: "#1f2937", icon: "calc" },
  { id: "files", label: "Fichiers", dock: false, bg: "linear-gradient(135deg,#14b8a6,#0f766e)", icon: "files" },
  { id: "contacts", label: "Contacts", dock: false, bg: "linear-gradient(135deg,#f97316,#c2410c)", icon: "contacts" },
  { id: "calendar", label: "Calendrier", dock: false, bg: "#ffffff", icon: "calendar" },
  { id: "tasks", label: "Tâches", dock: false, bg: "linear-gradient(135deg,#6366f1,#3730a3)", icon: "tasks" },
  { id: "settings", label: "Paramètres", dock: false, bg: "linear-gradient(135deg,#64748b,#334155)", icon: "settings" },
  { id: "memory", label: "Mémoire", dock: false, bg: "linear-gradient(135deg,#10b981,#047857)", icon: "memory" },
  { id: "about", label: "OMISSI", dock: false, bg: "linear-gradient(135deg,#1e1b2e,#f59e0b)", icon: "omissi" },
  { id: "phone", label: "Téléphone", dock: true, bg: "linear-gradient(135deg,#22c55e,#15803d)", icon: "phone" },
  { id: "messages", label: "Messages", dock: true, bg: "linear-gradient(135deg,#3b82f6,#1d4ed8)", icon: "messages" },
  { id: "gallery", label: "Galerie", dock: true, bg: "#ffffff", icon: "gallery" },
  { id: "vault", label: "Coffre-fort", dock: true, bg: "linear-gradient(135deg,#1e293b,#0f172a)", icon: "vault" }
];

const state = {
  activeApp: null,
  activeSpace: "personal",
  workPaused: false,
  privateUnlocked: false,
  privatePin: "",
  privateError: "",
  showRecents: false,
  showQuickSettings: false,
  recents: [],
  search: "",
  vaultPin: DEFAULT_PIN,
  enteredPin: "",
  vaultUnlocked: false,
  vaultError: "",
  vaultShake: false,
  threads: [
    {
      id: "t1",
      name: "Amadou Diallo",
      initials: "AD",
      color: "#2563eb",
      unread: 2,
      messages: [
        { text: "Salut Lacina ! OMISSI est prêt en PWA ?", me: false, time: "09:20" },
        { text: "Oui, plein écran + coffre-fort PIN opérationnels !", me: true, time: "09:26" }
      ]
    },
    {
      id: "t2",
      name: "Fatou Koné",
      initials: "FK",
      color: "#db2777",
      unread: 0,
      messages: [
        { text: "Super fluide sur mon téléphone Android !", me: false, time: "Hier" }
      ]
    }
  ],
  activeThreadId: null,
  photos: [
    { id: "p1", title: "Coucher de soleil Plateau", place: "Abidjan", bg: "linear-gradient(135deg,#1e1b4b,#f59e0b)" },
    { id: "p2", title: "Studio OMISSI", place: "Design Lab", bg: "linear-gradient(135deg,#0f172a,#2563eb)" },
    { id: "p3", title: "Lagune Ébrié", place: "Cocody", bg: "linear-gradient(135deg,#064e3b,#10b981)" },
    { id: "p4", title: "Nuit étoilée", place: "Grand-Bassam", bg: "linear-gradient(135deg,#311042,#7c3aed)" }
  ],
  selectedPhotoId: null,
  dialInput: "",
  notes: [
    { id: "n1", title: "Déploiement OMISSI", body: "Tester la PWA sur Netlify puis générer l'APK." },
    { id: "n2", title: "Code Coffre-fort", body: "PIN par défaut : 1234 (modifiable après ouverture)." }
  ],
  tasks: [
    { id: "tk1", title: "Tester le code PIN du coffre-fort", done: true },
    { id: "tk2", title: "Publier la PWA OMISSI sur Netlify", done: false }
  ],
  tracks: [
    { title: "Abidjan Midnight", artist: "Studio K. Lacina", duration: "3:34" },
    { title: "Horizon Lagune", artist: "Néo Afrobeat", duration: "3:12" }
  ],
  trackIndex: 0,
  isPlaying: false,
  calcExpr: "",
  calcResult: "0",
  wifi: true,
  bluetooth: true,
  flashlight: false,
  ramUsedMb: 3840,
  ramTotalMb: 8192,
  storageCacheMb: 2640,
  memoryNotice: ""
};

function syncRealPhoneMode() {
  const shell = document.getElementById("phone-shell");
  const isStandalone = window.matchMedia("(display-mode: standalone)").matches ||
    window.matchMedia("(display-mode: fullscreen)").matches ||
    window.navigator.standalone === true;
  const isMobileUa = /Android|iPhone|iPad|iPod/i.test(navigator.userAgent);
  if (isStandalone || isMobileUa || window.innerWidth <= 768) {
    shell.classList.add("frameless");
  } else {
    shell.classList.remove("frameless");
  }
}

function updateClock() {
  const now = new Date();
  const hhmm = now.toLocaleTimeString("fr-FR", { hour: "2-digit", minute: "2-digit" });
  const clockEl = document.getElementById("status-clock");
  const homeClock = document.getElementById("home-big-clock");
  const homeDate = document.getElementById("home-date-text");
  if (clockEl) clockEl.textContent = hhmm;
  if (homeClock) homeClock.textContent = hhmm;
  if (homeDate) {
    const raw = now.toLocaleDateString("fr-FR", { weekday: "long", day: "numeric", month: "short" });
    homeDate.textContent = raw.charAt(0).toUpperCase() + raw.slice(1);
  }
}

function iconSvg(type) {
  switch (type) {
    case "phone":
      return '<svg width="26" height="26" viewBox="0 0 24 24" fill="#fff"><path d="M6.62 10.79a15.05 15.05 0 0 0 6.59 6.59l2.2-2.2a1 1 0 0 1 1.01-.24c1.12.37 2.33.57 3.58.57a1 1 0 0 1 1 1V20a1 1 0 0 1-1 1C10.61 21 3 13.39 3 4a1 1 0 0 1 1-1h3.5a1 1 0 0 1 1 1c0 1.25.2 2.46.57 3.58a1 1 0 0 1-.25 1.01l-2.2 2.2Z"/></svg>';
    case "messages":
      return '<svg width="28" height="28" viewBox="0 0 24 24"><rect x="3" y="4" width="18" height="14" rx="4" fill="#fff"/><path d="M6 17L4 21L10 18Z" fill="#fff"/><line x1="7" y1="9" x2="17" y2="9" stroke="#1d4ed8" stroke-width="2" stroke-linecap="round"/><line x1="7" y1="13" x2="14" y2="13" stroke="#1d4ed8" stroke-width="2" stroke-linecap="round"/></svg>';
    case "gallery":
      return '<svg width="32" height="32" viewBox="0 0 24 24"><path d="M12 12A4.5 4.5 0 0 1 12 3A4.5 4.5 0 0 1 16.5 7.5H12Z" fill="#EA4335"/><path d="M12 12A4.5 4.5 0 0 1 21 12A4.5 4.5 0 0 1 16.5 16.5V12Z" fill="#FBBC04"/><path d="M12 12A4.5 4.5 0 0 1 12 21A4.5 4.5 0 0 1 7.5 16.5H12Z" fill="#34A853"/><path d="M12 12A4.5 4.5 0 0 1 3 12A4.5 4.5 0 0 1 7.5 7.5V12Z" fill="#4285F4"/></svg>';
    case "vault":
      return '<svg width="26" height="26" viewBox="0 0 24 24" fill="none"><circle cx="12" cy="12" r="9.5" stroke="#F59E0B" stroke-width="1.8"/><path d="M9 11V9a3 3 0 0 1 6 0v2h1a1 1 0 0 1 1 1v5a1 1 0 0 1-1 1H8a1 1 0 0 1-1-1v-5a1 1 0 0 1 1-1h1Zm2 0h2V9a1 1 0 1 0-2 0v2Z" fill="#FBBF24"/></svg>';
    case "camera":
      return '<svg width="28" height="28" viewBox="0 0 24 24"><circle cx="12" cy="12" r="7" fill="#38bdf8" stroke="#52525b" stroke-width="2.5"/><circle cx="12" cy="12" r="3" fill="#09090b"/><circle cx="18" cy="6" r="1.4" fill="#f59e0b"/></svg>';
    case "music":
      return '<svg width="26" height="26" viewBox="0 0 24 24" fill="#fff"><path d="M12 3v10.55A4 4 0 1 0 14 17V7h4V3h-6Z"/></svg>';
    case "weather":
      return '<svg width="28" height="28" viewBox="0 0 24 24"><circle cx="15" cy="9" r="4" fill="#fbbf24"/><rect x="5" y="11" width="13" height="6" rx="3" fill="#fff"/><circle cx="10" cy="11" r="3.5" fill="#fff"/></svg>';
    case "files":
      return '<svg width="26" height="26" viewBox="0 0 24 24" fill="#fff"><path d="M10 4H4a2 2 0 0 0-2 2v12a2 2 0 0 0 2 2h16a2 2 0 0 0 2-2V8a2 2 0 0 0-2-2h-8l-2-2Z"/></svg>';
    case "contacts":
      return '<svg width="26" height="26" viewBox="0 0 24 24" fill="#fff"><circle cx="12" cy="8" r="4"/><path d="M4 20c0-4 3.6-6 8-6s8 2 8 6"/></svg>';
    case "calendar":
      return '<div style="width:100%;height:100%;display:flex;flex-direction:column;text-align:center;font-weight:700;"><div style="background:#2563eb;color:#fff;font-size:10px;padding:3px 0;">DÉC</div><div style="flex:1;color:#1e1b2e;font-size:20px;display:flex;align-items:center;justify-content:center;">13</div></div>';
    case "tasks":
      return '<svg width="26" height="26" viewBox="0 0 24 24" fill="#fff"><path d="M12 2a10 10 0 1 0 0 20 10 10 0 0 0 0-20Zm-1.5 14.2-3.7-3.7 1.4-1.4 2.3 2.3 5.3-5.3 1.4 1.4-6.7 6.7Z"/></svg>';
    case "omissi":
      return '<img src="/icons/icon-192.png" alt="OMISSI" style="width:100%;height:100%;object-fit:cover;border-radius:16px;" />';
    case "notes":
      return '<svg width="26" height="26" viewBox="0 0 24 24"><rect x="5" y="3" width="14" height="18" rx="3" fill="#fff"/><line x1="8" y1="8" x2="16" y2="8" stroke="#d97706" stroke-width="2" stroke-linecap="round"/><line x1="8" y1="12" x2="16" y2="12" stroke="#d97706" stroke-width="2" stroke-linecap="round"/><line x1="8" y1="16" x2="13" y2="16" stroke="#d97706" stroke-width="2" stroke-linecap="round"/></svg>';
    case "clock":
      return '<svg width="28" height="28" viewBox="0 0 24 24"><circle cx="12" cy="12" r="8.5" fill="#fff"/><line x1="12" y1="12" x2="12" y2="7" stroke="#1e1b4b" stroke-width="2" stroke-linecap="round"/><line x1="12" y1="12" x2="16" y2="13.5" stroke="#F59E0B" stroke-width="2" stroke-linecap="round"/></svg>';
    case "calc":
      return '<svg width="26" height="26" viewBox="0 0 24 24"><rect x="3" y="3" width="8" height="8" rx="2" fill="#374151"/><rect x="13" y="3" width="8" height="8" rx="2" fill="#374151"/><rect x="3" y="13" width="8" height="8" rx="2" fill="#374151"/><rect x="13" y="13" width="8" height="8" rx="2" fill="#f97316"/><path d="M5 7h4M7 5v4M15 7h4M5.5 15.5l3 3M8.5 15.5l-3 3M15 16h4M15 18.5h4" stroke="#fff" stroke-width="1.6" stroke-linecap="round"/></svg>';
    case "memory":
      return '<svg width="26" height="26" viewBox="0 0 24 24" fill="#fff"><rect x="6" y="6" width="12" height="12" rx="2"/><path d="M9 2v3M15 2v3M9 19v3M15 19v3M2 9h3M2 15h3M19 9h3M19 15h3" stroke="#fff" stroke-width="2" stroke-linecap="round"/></svg>';
    default:
      return '<svg width="26" height="26" viewBox="0 0 24 24" fill="#fff"><path d="M19.14 12.94a7.9 7.9 0 0 0 .06-.94 7.9 7.9 0 0 0-.06-.94l2.03-1.58a.5.5 0 0 0 .12-.64l-1.92-3.32a.5.5 0 0 0-.6-.22l-2.39.96a7.2 7.2 0 0 0-1.63-.94l-.36-2.54a.49.49 0 0 0-.49-.42h-3.84a.49.49 0 0 0-.49.42l-.36 2.54c-.58.23-1.12.54-1.63.94l-2.39-.96a.5.5 0 0 0-.6.22L2.71 8.84a.5.5 0 0 0 .12.64l2.03 1.58a7.9 7.9 0 0 0-.06.94 7.9 7.9 0 0 0 .06.94L2.83 14.52a.5.5 0 0 0-.12.64l1.92 3.32a.5.5 0 0 0 .6.22l2.39-.96c.5.4 1.05.71 1.63.94l.36 2.54c.04.24.25.42.49.42h3.84c.24 0 .45-.18.49-.42l.36-2.54c.58-.23 1.12-.54 1.63-.94l2.39.96a.5.5 0 0 0 .6-.22l1.92-3.32a.5.5 0 0 0-.12-.64l-2.03-1.58ZM12 15.5A3.5 3.5 0 1 1 12 8.5a3.5 3.5 0 0 1 0 7Z"/></svg>';
  }
}

function openApp(id) {
  state.activeApp = id;
  state.showRecents = false;
  state.showQuickSettings = false;
  state.recents = [id, ...state.recents.filter((x) => x !== id)].slice(0, 6);
  render();
}

function goHome() {
  state.activeApp = null;
  state.showRecents = false;
  state.showQuickSettings = false;
  state.activeThreadId = null;
  state.selectedPhotoId = null;
  render();
}

function handleBack() {
  if (state.showQuickSettings) { state.showQuickSettings = false; return render(); }
  if (state.showRecents) { state.showRecents = false; return render(); }
  if (state.activeApp === "messages" && state.activeThreadId) { state.activeThreadId = null; return render(); }
  if (state.activeApp === "gallery" && state.selectedPhotoId) { state.selectedPhotoId = null; return render(); }
  if (state.activeApp) goHome();
}

function renderAppTile(app) {
  const unread = app.id === "messages" ? state.threads.reduce((s, t) => s + t.unread, 0) : 0;
  return `
    <button class="app-tile" data-app="${app.id}" type="button">
      <span class="app-icon-box" style="background:${app.bg}">
        ${iconSvg(app.icon)}
        ${unread > 0 ? `<span class="app-badge">${unread}</span>` : ""}
      </span>
      <span class="app-label">${app.label}</span>
    </button>
  `;
}

function renderLauncher() {
  const workIds = ["files", "contacts", "calendar", "tasks", "notes", "calculator", "about", "settings"];
  const privateIds = ["vault", "gallery", "notes", "messages", "files", "settings"];
  const baseApps = state.activeSpace === "work"
    ? APPS.filter((a) => workIds.includes(a.id))
    : state.activeSpace === "private"
      ? APPS.filter((a) => privateIds.includes(a.id))
      : APPS.filter((a) => !a.dock);

  const gridApps = state.search
    ? APPS.filter((a) => a.label.toLowerCase().includes(state.search.toLowerCase()))
    : baseApps;
  const dockApps = APPS.filter((a) => a.dock);

  let spaceBody = `<div class="app-grid">${gridApps.map(renderAppTile).join("")}</div>`;
  if (state.activeSpace === "work") {
    spaceBody = `
      <div class="space-banner work">
        <div><strong>Espace Travail • Pro</strong><br/><small style="color:#bae6fd">${state.workPaused ? "En pause" : "Profil professionnel actif"}</small></div>
        <button id="toggle-work-pause" class="btn btn-secondary">${state.workPaused ? "Réactiver" : "Pause"}</button>
      </div>
      ${state.workPaused
        ? `<div class="card" style="text-align:center;padding:24px;"><strong>Applications pro en pause</strong><br/><small style="color:var(--text-muted)">Appuyez sur Réactiver pour reprendre.</small></div>`
        : `<div class="app-grid">${gridApps.map(renderAppTile).join("")}</div>`}`;
  } else if (state.activeSpace === "private") {
    if (!state.privateUnlocked) {
      const dots = [0, 1, 2, 3].map((i) => `<span class="pin-dot ${state.privateError ? "error" : i < state.privatePin.length ? "filled" : ""}"></span>`).join("");
      spaceBody = `
        <div class="card" style="text-align:center;padding:18px;border-color:rgba(16,185,129,0.45);">
          <div style="font-size:24px;">🛡️</div>
          <strong>Espace Privé verrouillé</strong><br/>
          <small style="color:#a7f3d0">Code PIN (défaut : 1234)</small>
          <div class="pin-dots" style="justify-content:center;">${dots}</div>
          ${state.privateError ? `<div class="pin-error" style="margin-bottom:10px;">${state.privateError}</div>` : ""}
          <div class="keypad" style="justify-content:center;grid-template-columns:repeat(3,56px);gap:10px 14px;">
            ${["1","2","3","4","5","6","7","8","9","clear","0","back"].map((k) => `<button class="pin-key ${k === "clear" || k === "back" ? "ghost" : ""}" style="width:56px;height:56px;font-size:${k === "clear" ? "11px" : "20px"};" data-priv-pin="${k}">${k === "clear" ? "Effacer" : k === "back" ? "⌫" : k}</button>`).join("")}
          </div>
        </div>`;
    } else {
      spaceBody = `
        <div class="space-banner private">
          <div><strong>Espace Privé déverrouillé</strong><br/><small style="color:#a7f3d0">Profil isolé & chiffré</small></div>
          <button id="lock-private-space" class="btn btn-secondary">Verrouiller</button>
        </div>
        <div class="app-grid">${gridApps.map(renderAppTile).join("")}</div>`;
    }
  }

  return `
    <section class="launcher-home">
      <div>
        <div class="glance-row">
          <div>
            <div id="home-big-clock" class="big-clock">09:41</div>
            <div id="home-date-text" class="date-text">Dimanche 13 Déc.</div>
          </div>
          <div class="weather-chip" data-app="weather" style="cursor:pointer;"><strong>29°C</strong><br/>Abidjan</div>
        </div>
        <div class="search-pill">
          <span>🔍</span>
          <input id="launcher-search" type="search" placeholder="Rechercher sur OMISSI…" value="${state.search}" />
        </div>
        <div class="spaces-bar">
          <button class="space-tab ${state.activeSpace === "personal" ? "active personal" : ""}" data-space="personal" type="button">Personnel</button>
          <button class="space-tab ${state.activeSpace === "work" ? "active work" : ""}" data-space="work" type="button">Travail</button>
          <button class="space-tab ${state.activeSpace === "private" ? "active private" : ""}" data-space="private" type="button">${state.privateUnlocked ? "🛡️ Privé" : "🔒 Privé"}</button>
        </div>
        ${spaceBody}
      </div>

      <div style="display:flex;flex-direction:column;">
        <div class="signature-pill">✓ Conçu par KONE LACINA</div>
        <div class="dock">
          ${dockApps.map(renderAppTile).join("")}
        </div>
      </div>
    </section>
  `;
}

function renderVault() {
  if (!state.vaultUnlocked) {
    const dots = [0, 1, 2, 3]
      .map((i) => {
        const cls = state.vaultError ? "pin-dot error" : i < state.enteredPin.length ? "pin-dot filled" : "pin-dot";
        return `<span class="${cls}"></span>`;
      })
      .join("");

    return `
      <section class="app-screen">
        <div class="vault-lock">
          <div style="text-align:center;">
            <div style="font-size:34px;margin-bottom:8px;">🔐</div>
            <h2 style="margin:0 0 6px;">Coffre-fort OMISSI</h2>
            <p style="margin:0;color:var(--text-muted);font-size:13px;">Entrez votre code PIN à 4 chiffres (défaut : 1234)</p>
            <div class="pin-dots ${state.vaultShake ? "shake" : ""}" style="justify-content:center;">${dots}</div>
            ${state.vaultError ? `<div class="pin-error">${state.vaultError}</div>` : ""}
          </div>
          <div class="keypad">
            ${["1","2","3","4","5","6","7","8","9"].map((d) => `<button class="pin-key" data-pin="${d}">${d}</button>`).join("")}
            <button class="pin-key ghost" data-pin="clear">Effacer</button>
            <button class="pin-key" data-pin="0">0</button>
            <button class="pin-key ghost" data-pin="back">⌫</button>
          </div>
        </div>
      </section>
    `;
  }

  return `
    <section class="app-screen">
      <div class="app-header">
        <h2>🔓 Coffre-fort déverrouillé</h2>
        <button id="lock-vault-btn" class="btn btn-secondary">Verrouiller</button>
      </div>
      <div class="app-body">
        <div class="card"><strong>Compte Netlify</strong><br/><span style="color:var(--text-muted);font-size:13px;">OMISSI Production • Clé active</span></div>
        <div class="card"><strong>Note confidentielle</strong><br/><span style="color:var(--text-muted);font-size:13px;">Conçu par KONE LACINA — Code AES-256</span></div>
        <div class="card"><strong>Code de secours</strong><br/><span style="color:var(--text-muted);font-size:13px;">K9X4-M2PL-77QT-B8VN</span></div>
      </div>
    </section>
  `;
}

function renderMessages() {
  const thread = state.threads.find((t) => t.id === state.activeThreadId);
  if (!thread) {
    return `
      <section class="app-screen">
        <div class="app-header"><h2>Messages</h2><span>${state.threads.length} fils</span></div>
        <div class="app-body">
          ${state.threads.map((t) => `
            <div class="card thread-item" data-thread="${t.id}">
              <div class="avatar" style="background:${t.color}">${t.initials}</div>
              <div style="flex:1;">
                <div style="display:flex;justify-content:space-between;"><strong>${t.name}</strong><small style="color:var(--text-muted)">${t.messages[t.messages.length - 1].time}</small></div>
                <div style="color:var(--text-muted);font-size:13px;">${t.messages[t.messages.length - 1].text}</div>
              </div>
            </div>`).join("")}
        </div>
      </section>
    `;
  }
  return `
    <section class="app-screen">
      <div class="app-header">
        <button id="close-thread-btn" class="btn btn-secondary">←</button>
        <h2>${thread.name}</h2>
        <span style="color:var(--success);font-size:12px;">En ligne</span>
      </div>
      <div class="app-body chat-bubbles">
        ${thread.messages.map((m) => `<div class="bubble ${m.me ? "me" : "them"}">${m.text}</div>`).join("")}
      </div>
      <form id="chat-form" class="chat-composer">
        <input id="chat-input" type="text" placeholder="Écrire un message…" autocomplete="off" />
        <button class="btn" type="submit">Envoyer</button>
      </form>
    </section>
  `;
}

function renderGallery() {
  const selected = state.photos.find((p) => p.id === state.selectedPhotoId);
  if (selected) {
    return `
      <section class="app-screen">
        <div class="app-header"><button id="close-photo-btn" class="btn btn-secondary">←</button><h2>${selected.title}</h2><small>${selected.place}</small></div>
        <div class="app-body" style="display:flex;"><div style="flex:1;border-radius:20px;background:${selected.bg};padding:20px;display:flex;align-items:flex-end;"><div><strong>${selected.title}</strong><br/><small>${selected.place} • HDR</small></div></div></div>
      </section>`;
  }
  return `
    <section class="app-screen">
      <div class="app-header"><h2>Galerie</h2><span>${state.photos.length} photos</span></div>
      <div class="app-body gallery-grid">
        ${state.photos.map((p) => `<div class="photo-tile" data-photo="${p.id}" style="background:${p.bg}"><strong style="font-size:13px;">${p.title}</strong><small style="opacity:0.85;">${p.place}</small></div>`).join("")}
      </div>
    </section>`;
}

function renderCamera() {
  return `
    <section class="app-screen" style="background:#000;">
      <div class="app-header"><h2>Appareil photo</h2><span style="color:var(--amber);">HDR Auto</span></div>
      <div class="app-body" style="display:flex;flex-direction:column;justify-content:space-between;align-items:center;">
        <div style="width:100%;flex:1;border-radius:22px;background:linear-gradient(135deg,#1e1b4b,#7c2d12);display:flex;align-items:center;justify-content:center;margin-bottom:14px;">Viseur 50 MP</div>
        <button id="camera-shutter-btn" class="btn" style="width:68px;height:68px;border-radius:50%;background:#fff;border:4px solid #f59e0b;"></button>
      </div>
    </section>`;
}

function renderMusic() {
  const t = state.tracks[state.trackIndex];
  return `
    <section class="app-screen">
      <div class="app-header"><h2>Musique OMISSI</h2></div>
      <div class="app-body" style="text-align:center;display:flex;flex-direction:column;justify-content:space-evenly;align-items:center;">
        <div style="width:150px;height:150px;border-radius:26px;background:linear-gradient(135deg,#ec4899,#9d174d);display:flex;align-items:center;justify-content:center;font-size:52px;">🎵</div>
        <div><h3 style="margin:0;">${t.title}</h3><p style="margin:4px 0;color:var(--text-muted);">${t.artist} • ${t.duration}</p></div>
        <div style="display:flex;gap:16px;">
          <button id="music-prev-btn" class="btn btn-secondary">⏮</button>
          <button id="music-play-btn" class="btn">${state.isPlaying ? "Pause" : "Lecture"}</button>
          <button id="music-next-btn" class="btn btn-secondary">⏭</button>
        </div>
      </div>
    </section>`;
}

function renderWeather() {
  return `
    <section class="app-screen" style="background:linear-gradient(180deg,#0369a1,#0f172a);">
      <div class="app-header" style="background:transparent;"><h2>Météo</h2><span>Abidjan</span></div>
      <div class="app-body" style="text-align:center;">
        <div style="font-size:52px;font-weight:700;">29°C</div>
        <p>Ensoleillé • Humidité 68% • Vent 14 km/h</p>
        <div class="card">Aujourd'hui — 32° / 24°</div>
        <div class="card">Lundi — 31° / 24°</div>
        <div class="card">Mardi — 28° / 23°</div>
      </div>
    </section>`;
}

function renderQuickSettings() {
  return `
    <section class="app-screen" style="background:rgba(12,10,22,0.94);">
      <div class="app-header"><h2>Panneau rapide OMISSI</h2><button id="close-qs-btn" class="btn btn-secondary">Fermer</button></div>
      <div class="app-body">
        <div class="card" style="display:flex;justify-content:space-between;"><span>Wi-Fi</span><button id="qs-wifi" class="btn">${state.wifi ? "Activé" : "Désactivé"}</button></div>
        <div class="card" style="display:flex;justify-content:space-between;"><span>Bluetooth</span><button id="qs-bt" class="btn">${state.bluetooth ? "Activé" : "Désactivé"}</button></div>
        <div class="card" style="display:flex;justify-content:space-between;"><span>Lampe torche</span><button id="qs-flash" class="btn">${state.flashlight ? "Allumée" : "Éteinte"}</button></div>
        <div class="card"><strong>OMISSI OS</strong><br/><span style="color:var(--amber-soft)">Conçu par KONE LACINA</span></div>
      </div>
    </section>`;
}

function renderPhone() {
  return `
    <section class="app-screen">
      <div class="app-header"><h2>Téléphone</h2><span>5G VoLTE</span></div>
      <div class="app-body" style="display:flex;flex-direction:column;justify-content:space-between;align-items:center;">
        <div style="font-size:28px;font-weight:700;padding:18px 0;">${state.dialInput || "Composer…"}</div>
        <div class="keypad">
          ${["1","2","3","4","5","6","7","8","9","*","0","#"].map((d) => `<button class="pin-key" data-dial="${d}">${d}</button>`).join("")}
        </div>
        <div style="display:flex;gap:14px;padding:10px 0;">
          <button id="dial-call-btn" class="btn" style="background:#16a34a;color:#fff;padding:12px 26px;border-radius:999px;">Appeler</button>
          <button id="dial-back-btn" class="btn btn-secondary">⌫</button>
        </div>
      </div>
    </section>`;
}

function renderMemory() {
  const ramPct = Math.round((state.ramUsedMb / state.ramTotalMb) * 100);
  const ramGb = (state.ramUsedMb / 1024).toFixed(1).replace(".", ",");
  const storageGb = (65.4 + state.storageCacheMb / 1024).toFixed(1).replace(".", ",");
  return `
    <section class="app-screen">
      <div class="app-header"><h2>Mémoire & Stockage</h2><span style="color:var(--success);font-size:12px;">${ramGb} / 8 Go RAM</span></div>
      <div class="app-body">
        ${state.memoryNotice ? `<div class="card" style="border-color:rgba(16,185,129,0.5);background:rgba(16,185,129,0.14);color:#a7f3d0;">✓ ${state.memoryNotice}</div>` : ""}
        <div class="card" style="background:linear-gradient(135deg,#141b2d,#0e221d);border-color:rgba(16,185,129,0.4);">
          <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:10px;">
            <div><strong>Mémoire vive (RAM)</strong><br/><small style="color:#a7f3d0">${state.ramUsedMb} Mo utilisés (${ramPct}%)</small></div>
            <strong style="font-size:22px;color:#34d399;">${ramPct}%</strong>
          </div>
          <div style="height:10px;border-radius:5px;background:rgba(255,255,255,0.14);overflow:hidden;margin-bottom:12px;">
            <div style="height:100%;width:${ramPct}%;background:#10b981;"></div>
          </div>
          <button id="optimize-ram-btn" class="btn" style="width:100%;background:#10b981;color:#091310;">Optimiser la mémoire</button>
        </div>
        <div class="card">
          <div style="display:flex;justify-content:space-between;margin-bottom:8px;"><strong>Stockage interne</strong><span>${storageGb} / 128 Go</span></div>
          <small style="color:var(--text-muted)">Système : 18,4 Go • Apps : 24,2 Go • Médias : 15,8 Go • Cache : ${state.storageCacheMb} Mo</small>
          <div style="margin-top:12px;"><button id="clean-cache-btn" class="btn btn-secondary" style="width:100%;">Nettoyer le cache (${state.storageCacheMb} Mo)</button></div>
        </div>
      </div>
    </section>`;
}

function renderSettings() {
  const ramGb = (state.ramUsedMb / 1024).toFixed(1).replace(".", ",");
  return `
    <section class="app-screen">
      <div class="app-header"><h2>Paramètres</h2></div>
      <div class="app-body">
        <div class="card" style="display:flex;justify-content:space-between;align-items:center;">
          <div><strong>Wi-Fi</strong><br/><small style="color:var(--text-muted)">${state.wifi ? "Connecté à OMISSI-5G" : "Désactivé"}</small></div>
          <button id="toggle-wifi-btn" class="btn btn-secondary">${state.wifi ? "Activé" : "Désactivé"}</button>
        </div>
        <div class="card" style="display:flex;justify-content:space-between;align-items:center;">
          <div><strong>Bluetooth</strong><br/><small style="color:var(--text-muted)">${state.bluetooth ? "Activé" : "Désactivé"}</small></div>
          <button id="toggle-bt-btn" class="btn btn-secondary">${state.bluetooth ? "Activé" : "Désactivé"}</button>
        </div>
        <div class="card" style="display:flex;justify-content:space-between;align-items:center;" data-app="memory">
          <div><strong>Mémoire & Stockage</strong><br/><small style="color:var(--success)">${ramGb} / 8 Go RAM • Cache ${state.storageCacheMb} Mo</small></div>
          <button class="btn btn-secondary" data-app="memory">Gérer</button>
        </div>
        <div class="card">
          <strong>À propos d'OMISSI</strong><br/>
          <span style="color:var(--amber-soft);font-weight:700;">Conçu par KONE LACINA</span><br/>
          <small style="color:var(--text-muted)">PWA Plein Écran • Prête pour APK</small>
        </div>
      </div>
    </section>`;
}

function renderCalculator() {
  const keys = ["C","⌫","/","*","7","8","9","-","4","5","6","+","1","2","3","=","0","."];
  return `
    <section class="app-screen">
      <div class="app-header"><h2>Calculatrice</h2></div>
      <div class="app-body" style="display:flex;flex-direction:column;justify-content:space-between;">
        <div style="text-align:right;padding:16px 6px;">
          <div style="color:var(--text-muted);font-size:20px;">${state.calcExpr || "0"}</div>
          <div style="font-size:40px;font-weight:700;">${state.calcResult}</div>
        </div>
        <div class="calc-grid">
          ${keys.map((k) => `<button class="${k === "=" ? "calc-btn eq" : ["/","*","-","+","C","⌫"].includes(k) ? "calc-btn op" : "calc-btn"}" data-calc="${k}">${k}</button>`).join("")}
        </div>
      </div>
    </section>`;
}

function renderSimpleList(title, itemsHtml) {
  return `<section class="app-screen"><div class="app-header"><h2>${title}</h2></div><div class="app-body">${itemsHtml}</div></section>`;
}

function renderNotes() {
  return `
    <section class="app-screen">
      <div class="app-header"><h2>Notes</h2><span>${state.notes.length} notes</span></div>
      <div class="app-body">
        ${state.notes.map((n) => `<div class="card"><strong>${n.title}</strong><br/><small style="color:var(--text-muted)">${n.body}</small></div>`).join("")}
        <form id="note-form" class="card" style="display:flex;flex-direction:column;gap:8px;">
          <input id="note-title" placeholder="Titre de la note" style="padding:8px;border-radius:10px;border:none;background:var(--bg-dark);color:#fff;" />
          <input id="note-body" placeholder="Contenu…" style="padding:8px;border-radius:10px;border:none;background:var(--bg-dark);color:#fff;" />
          <button class="btn" type="submit">Ajouter une note</button>
        </form>
      </div>
    </section>`;
}

function renderClock() {
  const now = new Date().toLocaleTimeString("fr-FR");
  return renderSimpleList("Horloge", `
    <div class="card" style="padding:26px;text-align:center;"><div style="font-size:38px;font-weight:700;">${now}</div><small style="color:var(--text-muted)">Abidjan • GMT</small></div>
    <div class="card"><strong>06:30</strong> — Réveil matin (Lun - Ven)</div>
    <div class="card"><strong>08:00</strong> — Projet OMISSI (Mar, Jeu)</div>
  `);
}

function renderRecents() {
  return `
    <section class="app-screen" style="background:rgba(12,10,22,0.94);">
      <div class="app-header"><h2>Applications récentes</h2><button id="clear-recents-btn" class="btn btn-secondary">Tout fermer</button></div>
      <div class="app-body">
        ${state.recents.length === 0
          ? `<p style="text-align:center;color:var(--text-muted);margin-top:40px;">Aucune application récente</p>`
          : state.recents.map((id) => {
              const app = APPS.find((a) => a.id === id);
              return `<div class="card" style="display:flex;justify-content:space-between;align-items:center;" data-app="${app.id}"><strong>${app.label}</strong><button class="btn" data-app="${app.id}">Ouvrir</button></div>`;
            }).join("")}
      </div>
    </section>`;
}

function render() {
  const viewport = document.getElementById("screen-viewport");
  if (state.showQuickSettings) {
    viewport.innerHTML = renderQuickSettings();
  } else if (state.showRecents) {
    viewport.innerHTML = renderRecents();
  } else {
    switch (state.activeApp) {
      case "vault": viewport.innerHTML = renderVault(); break;
      case "messages": viewport.innerHTML = renderMessages(); break;
      case "gallery": viewport.innerHTML = renderGallery(); break;
      case "camera": viewport.innerHTML = renderCamera(); break;
      case "music": viewport.innerHTML = renderMusic(); break;
      case "weather": viewport.innerHTML = renderWeather(); break;
      case "files": viewport.innerHTML = renderSimpleList("Fichiers", `<div class="card">omissi-release-v2.apk • 14,8 Mo</div><div class="card">manifest-pwa.json • 1,2 Ko</div><div class="card">abidjan-midnight.mp3 • 6,2 Mo</div>`); break;
      case "contacts": viewport.innerHTML = renderSimpleList("Contacts", `<div class="card"><strong>KONE LACINA</strong><br/><small>Créateur OMISSI</small></div><div class="card"><strong>Amadou Diallo</strong><br/><small>+225 07 48 12 90 11</small></div><div class="card"><strong>Fatou Koné</strong><br/><small>+225 05 22 94 10 34</small></div>`); break;
      case "calendar": viewport.innerHTML = renderSimpleList("Calendrier", `<div class="card"><strong>13 Décembre 2026</strong><br/><small>Mise à jour OMISSI OS</small></div><div class="card"><strong>24 Décembre 2026</strong><br/><small>Livraison APK finale</small></div>`); break;
      case "tasks": viewport.innerHTML = renderSimpleList("Tâches", state.tasks.map((t) => `<div class="card">${t.done ? "✅" : "⬜"} ${t.title}</div>`).join("")); break;
      case "phone": viewport.innerHTML = renderPhone(); break;
      case "memory": viewport.innerHTML = renderMemory(); break;
      case "settings":
      case "about": viewport.innerHTML = renderSettings(); break;
      case "calculator": viewport.innerHTML = renderCalculator(); break;
      case "notes": viewport.innerHTML = renderNotes(); break;
      case "clock": viewport.innerHTML = renderClock(); break;
      default: viewport.innerHTML = renderLauncher(); break;
    }
  }
  updateClock();
  bindEvents();
}

function bindEvents() {
  document.querySelectorAll("[data-app]").forEach((el) => {
    el.addEventListener("click", () => openApp(el.dataset.app));
  });

  document.querySelectorAll("[data-space]").forEach((el) => {
    el.addEventListener("click", () => {
      state.activeSpace = el.dataset.space;
      state.search = "";
      state.privateError = "";
      render();
    });
  });

  const workPauseBtn = document.getElementById("toggle-work-pause");
  if (workPauseBtn) {
    workPauseBtn.addEventListener("click", () => { state.workPaused = !state.workPaused; render(); });
  }

  const lockPrivBtn = document.getElementById("lock-private-space");
  if (lockPrivBtn) {
    lockPrivBtn.addEventListener("click", () => { state.privateUnlocked = false; state.privatePin = ""; render(); });
  }

  document.querySelectorAll("[data-priv-pin]").forEach((el) => {
    el.addEventListener("click", () => {
      const val = el.dataset.privPin;
      if (val === "clear") { state.privatePin = ""; state.privateError = ""; }
      else if (val === "back") { state.privatePin = state.privatePin.slice(0, -1); state.privateError = ""; }
      else if (state.privatePin.length < 4) {
        state.privatePin += val;
        state.privateError = "";
        if (state.privatePin.length === 4) {
          if (state.privatePin === state.vaultPin) { state.privateUnlocked = true; state.privatePin = ""; }
          else { state.privatePin = ""; state.privateError = "Code PIN incorrect."; }
        }
      }
      render();
    });
  });

  const search = document.getElementById("launcher-search");
  if (search) {
    search.addEventListener("input", (e) => {
      state.search = e.target.value;
      render();
      const refocused = document.getElementById("launcher-search");
      if (refocused) {
        refocused.focus();
        refocused.setSelectionRange(state.search.length, state.search.length);
      }
    });
  }

  document.querySelectorAll("[data-pin]").forEach((el) => {
    el.addEventListener("click", () => {
      const val = el.dataset.pin;
      state.vaultShake = false;
      if (val === "clear") { state.enteredPin = ""; state.vaultError = ""; }
      else if (val === "back") { state.enteredPin = state.enteredPin.slice(0, -1); state.vaultError = ""; }
      else if (state.enteredPin.length < 4) {
        state.enteredPin += val;
        state.vaultError = "";
        if (state.enteredPin.length === 4) {
          if (state.enteredPin === state.vaultPin) { state.vaultUnlocked = true; state.enteredPin = ""; }
          else { state.enteredPin = ""; state.vaultError = "Code PIN incorrect. Veuillez réessayer."; state.vaultShake = true; }
        }
      }
      render();
    });
  });

  const lockBtn = document.getElementById("lock-vault-btn");
  if (lockBtn) lockBtn.addEventListener("click", () => { state.vaultUnlocked = false; render(); });

  document.querySelectorAll("[data-thread]").forEach((el) => {
    el.addEventListener("click", () => {
      state.activeThreadId = el.dataset.thread;
      const t = state.threads.find((x) => x.id === state.activeThreadId);
      if (t) t.unread = 0;
      render();
    });
  });

  const closeThread = document.getElementById("close-thread-btn");
  if (closeThread) closeThread.addEventListener("click", () => { state.activeThreadId = null; render(); });

  const chatForm = document.getElementById("chat-form");
  if (chatForm) {
    chatForm.addEventListener("submit", (e) => {
      e.preventDefault();
      const input = document.getElementById("chat-input");
      const text = input.value.trim();
      const t = state.threads.find((x) => x.id === state.activeThreadId);
      if (text && t) {
        t.messages.push({ text, me: true, time: document.getElementById("status-clock").textContent });
        render();
      }
    });
  }

  document.querySelectorAll("[data-photo]").forEach((el) => {
    el.addEventListener("click", () => { state.selectedPhotoId = el.dataset.photo; render(); });
  });
  const closePhoto = document.getElementById("close-photo-btn");
  if (closePhoto) closePhoto.addEventListener("click", () => { state.selectedPhotoId = null; render(); });

  const shutter = document.getElementById("camera-shutter-btn");
  if (shutter) shutter.addEventListener("click", () => {
    state.photos.unshift({ id: String(Date.now()), title: "Photo Caméra", place: "OMISSI", bg: "linear-gradient(135deg,#0c4a6e,#f59e0b)" });
    openApp("gallery");
  });

  const musicPlay = document.getElementById("music-play-btn");
  if (musicPlay) musicPlay.addEventListener("click", () => { state.isPlaying = !state.isPlaying; render(); });
  const musicNext = document.getElementById("music-next-btn");
  if (musicNext) musicNext.addEventListener("click", () => { state.trackIndex = (state.trackIndex + 1) % state.tracks.length; render(); });
  const musicPrev = document.getElementById("music-prev-btn");
  if (musicPrev) musicPrev.addEventListener("click", () => { state.trackIndex = (state.trackIndex - 1 + state.tracks.length) % state.tracks.length; render(); });

  document.querySelectorAll("[data-dial]").forEach((el) => { el.addEventListener("click", () => { state.dialInput += el.dataset.dial; render(); }); });
  const dialBack = document.getElementById("dial-back-btn");
  if (dialBack) dialBack.addEventListener("click", () => { state.dialInput = state.dialInput.slice(0, -1); render(); });
  const dialCall = document.getElementById("dial-call-btn");
  if (dialCall) dialCall.addEventListener("click", () => { if (state.dialInput) alert("Appel vers " + state.dialInput + "…"); });

  const toggleWifi = document.getElementById("toggle-wifi-btn");
  if (toggleWifi) toggleWifi.addEventListener("click", () => { state.wifi = !state.wifi; render(); });
  const toggleBt = document.getElementById("toggle-bt-btn");
  if (toggleBt) toggleBt.addEventListener("click", () => { state.bluetooth = !state.bluetooth; render(); });

  const optRam = document.getElementById("optimize-ram-btn");
  if (optRam) optRam.addEventListener("click", () => {
    const freedRam = Math.max(0, state.ramUsedMb - 2048);
    const freedCache = Math.max(0, state.storageCacheMb - 48);
    state.ramUsedMb = 2048;
    state.storageCacheMb = 48;
    state.memoryNotice = `${freedRam} Mo RAM et ${freedCache} Mo de cache libérés`;
    render();
  });
  const cleanCache = document.getElementById("clean-cache-btn");
  if (cleanCache) cleanCache.addEventListener("click", () => {
    const freedCache = Math.max(0, state.storageCacheMb - 48);
    state.storageCacheMb = 48;
    state.memoryNotice = freedCache > 0 ? `${freedCache} Mo de cache nettoyés` : "Le cache est déjà propre";
    render();
  });

  const qsClose = document.getElementById("close-qs-btn");
  if (qsClose) qsClose.addEventListener("click", () => { state.showQuickSettings = false; render(); });
  const qsWifi = document.getElementById("qs-wifi");
  if (qsWifi) qsWifi.addEventListener("click", () => { state.wifi = !state.wifi; render(); });
  const qsBt = document.getElementById("qs-bt");
  if (qsBt) qsBt.addEventListener("click", () => { state.bluetooth = !state.bluetooth; render(); });
  const qsFlash = document.getElementById("qs-flash");
  if (qsFlash) qsFlash.addEventListener("click", () => { state.flashlight = !state.flashlight; render(); });

  document.querySelectorAll("[data-calc]").forEach((el) => {
    el.addEventListener("click", () => {
      const k = el.dataset.calc;
      if (k === "C") { state.calcExpr = ""; state.calcResult = "0"; }
      else if (k === "⌫") { state.calcExpr = state.calcExpr.slice(0, -1); }
      else if (k === "=") {
        try {
          if (/^[0-9+\-*/.]+$/.test(state.calcExpr)) {
            state.calcResult = String(Function('"use strict";return (' + state.calcExpr + ")")());
            state.calcExpr = state.calcResult;
          }
        } catch { state.calcResult = "Erreur"; }
      } else { state.calcExpr += k; }
      render();
    });
  });

  const noteForm = document.getElementById("note-form");
  if (noteForm) {
    noteForm.addEventListener("submit", (e) => {
      e.preventDefault();
      const title = document.getElementById("note-title").value.trim();
      const body = document.getElementById("note-body").value.trim();
      if (title || body) { state.notes.unshift({ id: String(Date.now()), title: title || "Nouvelle note", body }); render(); }
    });
  }

  const clearRecents = document.getElementById("clear-recents-btn");
  if (clearRecents) clearRecents.addEventListener("click", () => { state.recents = []; state.activeApp = null; state.showRecents = false; render(); });
}

document.querySelector(".status-bar").addEventListener("click", () => { state.showQuickSettings = !state.showQuickSettings; render(); });
document.getElementById("nav-back").addEventListener("click", handleBack);
document.getElementById("nav-home").addEventListener("click", goHome);
document.getElementById("nav-recents").addEventListener("click", () => { state.showRecents = !state.showRecents; state.showQuickSettings = false; render(); });

window.addEventListener("resize", syncRealPhoneMode);
syncRealPhoneMode();
render();
setInterval(updateClock, 1000);
