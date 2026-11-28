const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_pirate";
const BOB_UID = "bob_marine";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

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

test("Unauthenticated user cannot read or write characters or campaigns", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("characters").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("characters").doc("char_1").set({
      userId: ALICE_UID,
      firstName: "Kuro",
      race: "Humano",
      organization: "Pirata",
      status: "Ativo",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Owner can create and partially update character sheet; ghost fields and cross-user access fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("characters").doc("char_1").set({
      userId: ALICE_UID,
      firstName: "Roronoa",
      lastName: "Kaito",
      age: "19",
      gender: "Masculino",
      appearance: "Cicatriz no ombro e casaco verde",
      personality: "Determinado e leal",
      backstory: "Nascido em Vila Shimotsuki",
      birthIsland: "Ilha Shimotsuki (East Blue)",
      homeIsland: "Ilha Shimotsuki (East Blue)",
      currentLocation: "Ilha Dawn (East Blue)",
      race: "Humano",
      organization: "Pirata",
      crewName: "Piratas da Maré Rubra",
      devilFruit: "Nenhuma",
      hakiTypes: "Nenhum",
      fightingStyle: "Santoryu",
      weaponsAndGear: "Três espadas simples",
      bounty: 0,
      bountyReason: "Ainda desconhecido pela Marinha",
      wantedTitle: "",
      powerTier: "Novato do East Blue",
      skillsSummary: "Corte rápido",
      strength: 22,
      speed: 20,
      endurance: 21,
      intelligence: 16,
      battleExperience: 15,
      healthPercent: 100,
      status: "Ativo",
      dreamsAndGoals: "Navegar pela Grand Line",
      relationshipsSummary: "",
      inventory: ["Bússola simples"],
      achievements: [],
      bountyHistory: [],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Partial update of bounty & achievements succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("characters").doc("char_1").update({
      bounty: 15000000,
      bountyReason: "Derrotou o Capitão Morgan da base 153",
      achievements: ["Derrotou Capitão Morgan"],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Ghost field rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("characters").doc("char_2").set({
      id: "char_2",
      userId: ALICE_UID,
      firstName: "Ghost",
      race: "Humano",
      organization: "Pirata",
      status: "Ativo",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Immutable createdAt change rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("characters").doc("char_1").update({
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("characters").doc("char_1").update({
      bounty: 20000000,
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Cross-user read & write rejected
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("characters").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("characters").doc("char_1").update({
      bounty: 999999999,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Owner can manage campaign and subcollections (messages, relationships, history, news)", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);
  const campRef = aliceDb.collection("users").doc(ALICE_UID).collection("campaigns").doc("camp_1");

  await assertSucceeds(
    campRef.set({
      userId: ALICE_UID,
      title: "Crônicas do East Blue",
      era: "Era de Ouro dos Piratas (Início / East Blue)",
      canonicalTiming: "Antes",
      referenceEvent: "Partida de Luffy de Foosha",
      extraScenarioInfo: "Clima tenso nos mares do East Blue",
      participantIds: ["char_1"],
      started: false,
      turnCount: 0,
      worldDay: 1,
      memoryLedger: "",
      lastSummary: "",
      combatActive: false,
      combatEnemyName: "",
      combatEnemyTitle: "",
      combatEnemyAffiliation: "",
      combatEnemyPowerTier: "",
      combatEnemyHealthPercent: 100,
      combatEnemyAbilities: "",
      combatEnvironment: "",
      combatTacticalSummary: "",
      combatOptions: [],
      activeChoices: [],
      activeCharacterId: "char_1",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Start campaign + update combat state
  await assertSucceeds(
    campRef.update({
      started: true,
      turnCount: 1,
      worldDay: 2,
      activeChoices: ["Explorar o porto", "Procurar suprimentos"],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Subcollections: messages, relationships, history, news
  await assertSucceeds(
    campRef.collection("messages").doc("msg_1").set({
      userId: ALICE_UID,
      campaignId: "camp_1",
      role: "narrator",
      speakerName: "Mestre da Grand Line",
      content: "O mar agitado do East Blue recebe seu navio no porto de Shells Town.",
      choices: ["Ir à taverna", "Observar a base da Marinha"],
      consequenceBadge: "Início da Jornada",
      turnNumber: 1,
      createdAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    campRef.collection("relationships").doc("rel_1").set({
      userId: ALICE_UID,
      campaignId: "camp_1",
      sourceName: "Roronoa Kaito",
      targetName: "Tenente Brand",
      relationType: "Inimizade",
      affinity: -60,
      summary: "Conflito direto no porto de Shells Town",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    campRef.collection("history").doc("hist_1").set({
      userId: ALICE_UID,
      campaignId: "camp_1",
      turnNumber: 1,
      worldDay: 2,
      category: "Combate",
      title: "Confronto no Porto de Shells Town",
      details: "Enfrentou patrulha da Marinha sem recuar.",
      involvedCharacters: ["Roronoa Kaito"],
      canonicalEvent: false,
      createdAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    campRef.collection("news").doc("news_1").set({
      userId: ALICE_UID,
      campaignId: "camp_1",
      editionNumber: 1,
      worldDay: 2,
      headline: "NOVATO DESAFIA BASE DA MARINHA NO EAST BLUE!",
      subheadline: "Relatos apontam confronto próximo à 153ª Filial",
      articleBody: "O Jornal Econômico Mundial apurou que um espadachim desconhecido entrou em choque com patrulheiros...",
      category: "Pirataria",
      region: "East Blue",
      bountyUpdatesSummary: "Roronoa Kaito: ฿ 15.000.000",
      playerTriggered: true,
      createdAt: new Date(Date.now() - 1000),
    })
  );

  // List queries succeed for owner, fail for Bob
  await assertSucceeds(campRef.collection("messages").get());
  await assertSucceeds(campRef.collection("relationships").get());
  await assertSucceeds(campRef.collection("history").get());
  await assertSucceeds(campRef.collection("news").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("campaigns").doc("camp_1").collection("news").get());
});
