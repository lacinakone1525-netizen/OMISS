const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice123";
const BOB_UID = "bob456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfilePayload(uid, created) {
  return {
    userId: uid,
    displayName: "KONE LACINA",
    vaultPin: "1234",
    activeSpace: "PERSONAL",
    workProfilePaused: false,
    darkTheme: true,
    wifiEnabled: true,
    bluetoothEnabled: true,
    brightness: 0.88,
    ramUsedMb: 3840,
    storageCacheMb: 2640,
    storageDocsGb: 7.0,
    createdAt: created,
    updatedAt: created,
  };
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user: denied access to workspace profile and subcollections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, now))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("notes").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("tasks").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("secrets").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("files").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("cloudProviders").get()
  );
});

test("Authenticated owner: valid workspace profile create and partial update succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const profileRef = aliceDb.collection("users").doc(ALICE_UID);

  await assertSucceeds(profileRef.set(validProfilePayload(ALICE_UID, created)));

  await assertSucceeds(
    profileRef.update({
      activeSpace: "WORK",
      vaultPin: "4829",
      pinConfigured: true,
      ramUsedMb: 2100,
      storageCacheMb: 48,
      lastCleanupLabel: "Mémoire optimisée",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Also test creating a profile without optional displayName (matching Kotlin when displayName is null)
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const bobProfile = validProfilePayload(BOB_UID, created);
  bobProfile.pinConfigured = false;
  delete bobProfile.displayName;
  await assertSucceeds(bobDb.collection("users").doc(BOB_UID).set(bobProfile));

  // Reject immutable createdAt or userId change
  await assertFails(
    profileRef.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    profileRef.update({
      userId: BOB_UID,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject invalid PIN, invalid pinConfigured type, invalid space, ghost field, future timestamp
  await assertFails(
    profileRef.update({
      vaultPin: "abc",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    profileRef.update({
      pinConfigured: "yes",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    profileRef.update({
      activeSpace: "UNKNOWN",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    profileRef.update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    profileRef.update({
      ramUsedMb: 2000,
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Authenticated owner: notes, tasks, secrets, files, and cloudProviders CRUD and list queries succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const userDoc = aliceDb.collection("users").doc(ALICE_UID);

  // Notes (no @DocumentId `id` field)
  const noteRef = userDoc.collection("notes").doc("note_1");
  await assertSucceeds(
    noteRef.set({
      userId: ALICE_UID,
      title: "Feuille de route",
      content: "Sync cloud OMISSI",
      updatedLabel: "Aujourd'hui, 09:30",
      tagColorArgb: 0xfff59e0b,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(userDoc.collection("notes").get());
  await assertSucceeds(noteRef.delete());

  // Reject note payload containing forbidden @DocumentId `id` field
  await assertFails(
    userDoc.collection("notes").doc("note_bad").set({
      id: "note_bad",
      userId: ALICE_UID,
      title: "Bad note",
      content: "Should fail",
      updatedLabel: "Maintenant",
      tagColorArgb: 0xfff59e0b,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Tasks
  const taskRef = userDoc.collection("tasks").doc("tk_1");
  await assertSucceeds(
    taskRef.set({
      userId: ALICE_UID,
      title: "Tester sync Firestore",
      dueLabel: "Aujourd'hui",
      done: false,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    taskRef.update({
      done: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(userDoc.collection("tasks").get());

  // Secrets
  const secretRef = userDoc.collection("secrets").doc("vs_1");
  await assertSucceeds(
    secretRef.set({
      userId: ALICE_UID,
      title: "Clé Cloud",
      category: "Sécurité",
      secretValue: "K9X4-M2PL",
      updatedLabel: "Aujourd'hui",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(userDoc.collection("secrets").get());

  // Files
  const fileRef = userDoc.collection("files").doc("f_1");
  await assertSucceeds(
    fileRef.set({
      userId: ALICE_UID,
      name: "omissi-backup.json",
      category: "Documents",
      sizeLabel: "42 Ko",
      dateLabel: "Aujourd'hui",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(userDoc.collection("files").get());
  await assertSucceeds(fileRef.delete());

  // Cloud Providers (verified allowlist)
  const megaRef = userDoc.collection("cloudProviders").doc("mega");
  await assertSucceeds(
    megaRef.set({
      userId: ALICE_UID,
      providerId: "mega",
      enabled: true,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    megaRef.update({
      enabled: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(userDoc.collection("cloudProviders").get());

  // Reject unapproved providerId, mismatched providerId, or immutable createdAt mutation
  await assertFails(
    userDoc.collection("cloudProviders").doc("terabox").set({
      userId: ALICE_UID,
      providerId: "terabox",
      enabled: true,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    userDoc.collection("cloudProviders").doc("google_drive").set({
      userId: ALICE_UID,
      providerId: "mega",
      enabled: true,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    megaRef.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Cross-user isolation: Bob cannot read, list, or mutate Alice's workspace or subcollections", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    const created = new Date(Date.now() - 10000);
    const aliceDoc = db.collection("users").doc(ALICE_UID);
    await aliceDoc.set(validProfilePayload(ALICE_UID, created));
    await aliceDoc.collection("notes").doc("n_alice").set({
      userId: ALICE_UID,
      title: "Note privée",
      content: "Confidentiel",
      updatedLabel: "Hier",
      tagColorArgb: 0xfff59e0b,
      createdAt: created,
      updatedAt: created,
    });
    await aliceDoc.collection("secrets").doc("s_alice").set({
      userId: ALICE_UID,
      title: "PIN",
      category: "Personnel",
      secretValue: "Secret",
      updatedLabel: "Hier",
      createdAt: created,
      updatedAt: created,
    });
    await aliceDoc.collection("cloudProviders").doc("mega").set({
      userId: ALICE_UID,
      providerId: "mega",
      enabled: true,
      createdAt: created,
      updatedAt: created,
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const aliceFromBob = bobDb.collection("users").doc(ALICE_UID);

  await assertFails(aliceFromBob.get());
  await assertFails(aliceFromBob.update({ vaultPin: "9999", updatedAt: new Date(Date.now() - 1000) }));
  await assertFails(aliceFromBob.collection("notes").get());
  await assertFails(aliceFromBob.collection("notes").doc("n_alice").get());
  await assertFails(aliceFromBob.collection("secrets").get());
  await assertFails(aliceFromBob.collection("secrets").doc("s_alice").delete());
  await assertFails(aliceFromBob.collection("cloudProviders").get());
  await assertFails(aliceFromBob.collection("cloudProviders").doc("mega").update({ enabled: false, updatedAt: new Date(Date.now() - 1000) }));
});

test("SharedDrops: signed-in users can create and get by exact code, cannot list, update, spoof sender, or exceed size limits", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  const validDrop = {
    shareCode: "OM4K92",
    senderUid: ALICE_UID,
    senderName: "KONE LACINA",
    fileName: "rapport.pdf",
    mimeType: "application/pdf",
    category: "Documents",
    sizeBytes: 1024,
    payloadBase64: "JVBERi0xLjQ=",
    createdAt: now,
  };

  // Unauthenticated access denied
  await assertFails(unauthDb.collection("sharedDrops").doc("OM4K92").set(validDrop));
  await assertFails(unauthDb.collection("sharedDrops").doc("OM4K92").get());

  // Alice creates a valid drop
  await assertSucceeds(aliceDb.collection("sharedDrops").doc("OM4K92").set(validDrop));

  // Bob can fetch by exact share code, but CANNOT list/scrape /sharedDrops
  await assertSucceeds(bobDb.collection("sharedDrops").doc("OM4K92").get());
  await assertFails(bobDb.collection("sharedDrops").get());

  // Drops are immutable and only sender can delete
  await assertFails(bobDb.collection("sharedDrops").doc("OM4K92").update({ fileName: "hack.pdf" }));
  await assertFails(bobDb.collection("sharedDrops").doc("OM4K92").delete());
  await assertSucceeds(aliceDb.collection("sharedDrops").doc("OM4K92").delete());

  // Reject spoofed senderUid, invalid code format, oversized sizeBytes, and ghost fields
  await assertFails(
    bobDb.collection("sharedDrops").doc("OM9999").set({
      ...validDrop,
      shareCode: "OM9999",
      senderUid: ALICE_UID,
    })
  );
  await assertFails(
    aliceDb.collection("sharedDrops").doc("bad").set({
      ...validDrop,
      shareCode: "bad",
    })
  );
  await assertFails(
    aliceDb.collection("sharedDrops").doc("OM8888").set({
      ...validDrop,
      shareCode: "OM8888",
      sizeBytes: 999999,
    })
  );
  await assertFails(
    aliceDb.collection("sharedDrops").doc("OM7777").set({
      ...validDrop,
      shareCode: "OM7777",
      isPublic: true,
    })
  );
});

test("PersonalCloud: owner can create metadata + chunks with parent gate, list, read, and delete; unauthenticated & cross-user denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  const cloudRef = aliceDb.collection("users").doc(ALICE_UID).collection("personalCloud").doc("pc_1");
  const validCloudMeta = {
    userId: ALICE_UID,
    name: "passeport_omissi.pdf",
    mimeType: "application/pdf",
    category: "Documents",
    sizeBytes: 2048,
    sizeLabel: "2 Ko",
    chunkCount: 1,
    createdAt: now,
    updatedAt: now,
  };
  const validChunk = {
    userId: ALICE_UID,
    chunkIndex: 0,
    data: "JVBERi0xLjQ=",
    createdAt: now,
  };

  // Unauthenticated denied
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("personalCloud").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("personalCloud").doc("pc_1").set(validCloudMeta));

  // Chunk creation fails without existing parent document (Parent Gate)
  await assertFails(cloudRef.collection("chunks").doc("chunk_0").set(validChunk));

  // Owner creates parent metadata, then chunk succeeds
  await assertSucceeds(cloudRef.set(validCloudMeta));
  await assertSucceeds(cloudRef.collection("chunks").doc("chunk_0").set(validChunk));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("personalCloud").get());
  await assertSucceeds(cloudRef.collection("chunks").get());

  // Bob cannot list, read, add chunks, or delete Alice's personalCloud files
  const bobViewAlice = bobDb.collection("users").doc(ALICE_UID).collection("personalCloud");
  await assertFails(bobViewAlice.get());
  await assertFails(bobViewAlice.doc("pc_1").get());
  await assertFails(bobViewAlice.doc("pc_1").collection("chunks").get());
  await assertFails(bobViewAlice.doc("pc_1").delete());

  // Reject invalid sizeBytes (> 5 MiB) or ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("personalCloud").doc("pc_big").set({
      ...validCloudMeta,
      sizeBytes: 9999999,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("personalCloud").doc("pc_ghost").set({
      ...validCloudMeta,
      id: "pc_ghost",
    })
  );

  // Owner can delete chunk and parent
  await assertSucceeds(cloudRef.collection("chunks").doc("chunk_0").delete());
  await assertSucceeds(cloudRef.delete());
});

test("NeoLife Shop: owner can manage shopSettings, shopProducts, and shopOrders; invalid inputs & cross-user/unauth denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);
  const aliceDoc = aliceDb.collection("users").doc(ALICE_UID);

  const validSettings = {
    userId: ALICE_UID,
    distributorName: "KONE LACINA",
    distributorId: "NL-CI-88412",
    whatsappPhone: "+2250700000001",
    currency: "FCFA",
    shopTagline: "Bien-être cellulaire & nutrition NeoLife International",
    officialPortalUrl: "https://shopneolife.com",
    createdAt: now,
    updatedAt: now,
  };
  const validProduct = {
    userId: ALICE_UID,
    name: "Pro Vitality+",
    category: "Énergie",
    description: "Complexe quotidien complet pour vitalité cellulaire.",
    priceAmount: 32500,
    unitLabel: "30 sachets",
    stockCount: 14,
    inStock: true,
    accentArgb: 0xff059669,
    createdAt: now,
    updatedAt: now,
  };
  const validOrder = {
    userId: ALICE_UID,
    customerName: "Amadou Diallo",
    customerPhone: "+225 07 48 12 90 11",
    deliveryAddress: "Cocody Angré, Abidjan",
    itemsSummary: "2x Pro Vitality+ (65 000 FCFA)",
    totalAmount: 65000,
    currency: "FCFA",
    status: "PENDING",
    dateLabel: "Aujourd'hui • 10:15",
    createdAt: now,
    updatedAt: now,
  };

  // Unauthenticated denied
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("shopSettings").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("shopProducts").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("shopOrders").get());

  // Owner CRUD succeeds
  await assertSucceeds(aliceDoc.collection("shopSettings").doc("profile").set(validSettings));
  await assertSucceeds(
    aliceDoc.collection("shopSettings").doc("profile").update({
      currency: "EUR",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(aliceDoc.collection("shopProducts").doc("nl_pro_vitality").set(validProduct));
  await assertSucceeds(
    aliceDoc.collection("shopProducts").doc("nl_pro_vitality").update({
      priceAmount: 34000,
      stockCount: 12,
      inStock: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(aliceDoc.collection("shopProducts").get());

  await assertSucceeds(aliceDoc.collection("shopOrders").doc("ord_1").set(validOrder));
  await assertSucceeds(
    aliceDoc.collection("shopOrders").doc("ord_1").update({
      status: "CONFIRMED",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(aliceDoc.collection("shopOrders").get());

  // Reject invalid currency, invalid category, negative price, invalid status, or ghost field
  await assertFails(
    aliceDoc.collection("shopSettings").doc("bad").set({
      ...validSettings,
      currency: "BTC",
    })
  );
  await assertFails(
    aliceDoc.collection("shopProducts").doc("bad_cat").set({
      ...validProduct,
      category: "Médicaments",
    })
  );
  await assertFails(
    aliceDoc.collection("shopProducts").doc("bad_price").set({
      ...validProduct,
      priceAmount: -500,
    })
  );
  await assertFails(
    aliceDoc.collection("shopOrders").doc("bad_status").set({
      ...validOrder,
      status: "CANCELLED_FREE",
    })
  );
  await assertFails(
    aliceDoc.collection("shopOrders").doc("bad_ghost").set({
      ...validOrder,
      id: "bad_ghost",
    })
  );

  // Cross-user isolation
  const bobViewAlice = bobDb.collection("users").doc(ALICE_UID);
  await assertFails(bobViewAlice.collection("shopSettings").get());
  await assertFails(bobViewAlice.collection("shopProducts").get());
  await assertFails(bobViewAlice.collection("shopOrders").get());
  await assertFails(bobViewAlice.collection("shopProducts").doc("nl_pro_vitality").delete());
  await assertFails(bobViewAlice.collection("shopOrders").doc("ord_1").update({ status: "DELIVERED", updatedAt: now }));

  // Owner delete
  await assertSucceeds(aliceDoc.collection("shopProducts").doc("nl_pro_vitality").delete());
  await assertSucceeds(aliceDoc.collection("shopOrders").doc("ord_1").delete());
});

test("SiteProjects: owner can create/update/list/delete website projects; invalid enums and cross-user denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);
  const siteRef = aliceDb.collection("users").doc(ALICE_UID).collection("siteProjects").doc("main_site");

  const validSite = {
    userId: ALICE_UID,
    siteName: "Vitalité & Bien-être CI",
    templateType: "BUSINESS",
    headline: "Votre partenaire santé et énergie au quotidien",
    subheadline: "Conseils personnalisés, compléments naturels et livraison rapide.",
    aboutText: "Nous accompagnons nos clients vers un meilleur équilibre nutritionnel.",
    ctaLabel: "Contacter sur WhatsApp",
    whatsappPhone: "+2250700000001",
    contactEmail: "contact@omissi.example",
    cityCountry: "Abidjan, Côte d'Ivoire",
    themePreset: "EMERALD",
    highlightsJson: "[]",
    includeNeoLifeCatalog: true,
    createdAt: now,
    updatedAt: now,
  };

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("siteProjects").get());

  await assertSucceeds(siteRef.set(validSite));
  await assertSucceeds(
    siteRef.update({
      themePreset: "MIDNIGHT_GOLD",
      headline: "Nouveau titre de vitrine",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("siteProjects").get());

  // Invalid themePreset, invalid templateType, ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("siteProjects").doc("bad_theme").set({
      ...validSite,
      themePreset: "NEON_PINK",
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("siteProjects").doc("bad_tpl").set({
      ...validSite,
      templateType: "CUSTOM_HACK",
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("siteProjects").doc("bad_ghost").set({
      ...validSite,
      id: "bad_ghost",
    })
  );

  // Cross-user isolation
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("siteProjects").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("siteProjects").doc("main_site").delete());

  await assertSucceeds(siteRef.delete());
});

test("ProtectedDevices & Pings: owner can register, update GPS/lostMode/ringAlarm, record pings with parent gate; invalid bounds & cross-user/unauth denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);
  const deviceRef = aliceDb.collection("users").doc(ALICE_UID).collection("protectedDevices").doc("dev_honor_1");

  const validDevice = {
    userId: ALICE_UID,
    deviceLabel: "Honor de Lacina",
    deviceModel: "HONOR CMA-AN00",
    androidVersion: "Android 11",
    protectionEnabled: true,
    lostMode: false,
    ringAlarm: false,
    lostMessage: "Téléphone perdu — Merci de contacter ce numéro.",
    emergencyPhone: "+2250700000001",
    latitude: 5.3484,
    longitude: -4.0079,
    accuracyMeters: 14.5,
    providerLabel: "GPS Haute Précision",
    batteryLevel: 84,
    charging: false,
    networkLabel: "Réseau mobile 4G",
    lastSeenLabel: "À l'instant",
    createdAt: now,
    updatedAt: now,
  };

  const validPing = {
    userId: ALICE_UID,
    latitude: 5.3484,
    longitude: -4.0079,
    accuracyMeters: 14.5,
    providerLabel: "GPS Haute Précision",
    batteryLevel: 84,
    networkLabel: "Réseau mobile 4G",
    recordedLabel: "11:30",
    createdAt: now,
  };

  // Unauthenticated denied
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("protectedDevices").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("protectedDevices").doc("dev_honor_1").set(validDevice));

  // Parent gate: ping fails before device exists
  await assertFails(deviceRef.collection("pings").doc("ping_1").set(validPing));

  // Owner registers device and records GPS ping
  await assertSucceeds(deviceRef.set(validDevice));
  await assertSucceeds(deviceRef.collection("pings").doc("ping_1").set(validPing));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("protectedDevices").get());
  await assertSucceeds(deviceRef.collection("pings").get());

  // Owner triggers Lost Mode and Alarm from another device
  await assertSucceeds(
    deviceRef.update({
      lostMode: true,
      ringAlarm: true,
      lostMessage: "Merci d'appeler immédiatement le +2250700000001",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject out-of-range coordinates, invalid battery, immutable createdAt change, and ghost `id` field
  await assertFails(
    deviceRef.update({
      latitude: 120.0,
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertFails(
    deviceRef.update({
      batteryLevel: 150,
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertFails(
    deviceRef.update({
      createdAt: new Date(Date.now() - 200),
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("protectedDevices").doc("dev_ghost").set({
      ...validDevice,
      id: "dev_ghost",
    })
  );

  // Cross-user isolation: Bob cannot read, locate, ring, or delete Alice's phone
  const bobViewAlice = bobDb.collection("users").doc(ALICE_UID).collection("protectedDevices");
  await assertFails(bobViewAlice.get());
  await assertFails(bobViewAlice.doc("dev_honor_1").get());
  await assertFails(bobViewAlice.doc("dev_honor_1").collection("pings").get());
  await assertFails(bobViewAlice.doc("dev_honor_1").update({ ringAlarm: true, updatedAt: now }));
  await assertFails(bobViewAlice.doc("dev_honor_1").delete());

  // Owner cleans up ping and device
  await assertSucceeds(deviceRef.collection("pings").doc("ping_1").delete());
  await assertSucceeds(deviceRef.delete());
});

