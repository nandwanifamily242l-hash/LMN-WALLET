const { initializeTestEnvironment, assertFails, assertSucceeds } = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

const PROJECT_ID = "demo-no-project";
const DATABASE_ID = "ai-studio-android-homekeep-8502e84b-2339-4853-b108-eaf44e3bbe94";

let testEnv;

before(async () => {
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules: fs.readFileSync("firestore.rules", "utf8"),
      host: "127.0.0.1",
      port: 8085
    }
  });
});

beforeEach(async () => {
  await testEnv.clearFirestore();
});

after(async () => {
  await testEnv.cleanup();
});

test("Unauthenticated user cannot read or write tasks", async () => {
  const unauthedDb = testEnv.unauthenticatedContext().firestore(DATABASE_ID);
  await assertFails(unauthedDb.collection("users").doc("alice").collection("tasks").get());
  await assertFails(unauthedDb.collection("users").doc("alice").collection("tasks").doc("task1").set({
    userId: "alice",
    title: "Clean oven",
    area: "Kitchen",
    createdAt: new Date()
  }));
});

test("Alice can create and read her own tasks", async () => {
  const aliceDb = testEnv.authenticatedContext("alice").firestore(DATABASE_ID);
  const taskRef = aliceDb.collection("users").doc("alice").collection("tasks").doc("task1");
  await assertSucceeds(taskRef.set({
    userId: "alice",
    title: "Clean kitchen counters",
    area: "Kitchen",
    description: "Wipe down with spray",
    priority: "High",
    isCompleted: false,
    tags: ["cleaning"],
    createdAt: new Date(),
    updatedAt: new Date()
  }));

  const doc = await assertSucceeds(taskRef.get());
  // Verify document was read successfully
});

test("Bob cannot read or write Alice's tasks", async () => {
  const aliceDb = testEnv.authenticatedContext("alice").firestore(DATABASE_ID);
  await aliceDb.collection("users").doc("alice").collection("tasks").doc("task1").set({
    userId: "alice",
    title: "Mow lawn",
    area: "Backyard",
    createdAt: new Date()
  });

  const bobDb = testEnv.authenticatedContext("bob").firestore(DATABASE_ID);
  await assertFails(bobDb.collection("users").doc("alice").collection("tasks").doc("task1").get());
  await assertFails(bobDb.collection("users").doc("alice").collection("tasks").get());
  await assertFails(bobDb.collection("users").doc("alice").collection("tasks").doc("task2").set({
    userId: "alice",
    title: "Hacked task",
    area: "Kitchen",
    createdAt: new Date()
  }));
});

test("Alice cannot create task with invalid priority", async () => {
  const aliceDb = testEnv.authenticatedContext("alice").firestore(DATABASE_ID);
  await assertFails(aliceDb.collection("users").doc("alice").collection("tasks").doc("task1").set({
    userId: "alice",
    title: "Test task",
    area: "Kitchen",
    priority: "SuperDuperUrgent",
    createdAt: new Date()
  }));
});

test("Alice can create, mark, and delete her own checklist photos and categories", async () => {
  const aliceDb = testEnv.authenticatedContext("alice").firestore(DATABASE_ID);
  const catRef = aliceDb.collection("users").doc("alice").collection("checklist_categories").doc("cat1");
  await assertSucceeds(catRef.set({
    userId: "alice",
    name: "Groceries",
    createdAt: new Date()
  }));

  const itemRef = aliceDb.collection("users").doc("alice").collection("checklist_items").doc("item1");
  const created = new Date();
  await assertSucceeds(itemRef.set({
    userId: "alice",
    category: "Groceries",
    caption: "Milk",
    imageBase64: "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mNk+A8AAQUBAScY42YAAAAASUVORK5CYII=",
    checked: false,
    checkedAtMillis: 0,
    createdAt: created,
    updatedAt: created
  }));

  await assertSucceeds(itemRef.set({
    userId: "alice",
    category: "Groceries",
    caption: "Milk",
    imageBase64: "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mNk+A8AAQUBAScY42YAAAAASUVORK5CYII=",
    checked: true,
    checkedAtMillis: 1700000000000,
    createdAt: created,
    updatedAt: new Date()
  }));

  const bobDb = testEnv.authenticatedContext("bob").firestore(DATABASE_ID);
  await assertFails(bobDb.collection("users").doc("alice").collection("checklist_items").doc("item1").get());
  await assertFails(bobDb.collection("users").doc("alice").collection("checklist_categories").get());
});

test("Shared checklist link allows Alice to share and Bob to join, view, and mark items safely", async () => {
  const aliceDb = testEnv.authenticatedContext("alice").firestore(DATABASE_ID);
  const bobDb = testEnv.authenticatedContext("bob").firestore(DATABASE_ID);
  const charlieDb = testEnv.authenticatedContext("charlie").firestore(DATABASE_ID);

  const shareId = "HK8X2P9Q4M";
  const created = new Date();
  const boardRef = aliceDb.collection("shared_checklists").doc(shareId);
  await assertSucceeds(boardRef.set({
    ownerId: "alice",
    ownerName: "Alice",
    title: "Weekend Groceries",
    shareCode: shareId,
    scopeCategory: "Groceries",
    allowMark: true,
    allowAddEdit: false,
    isActive: true,
    categories: ["Groceries"],
    memberIds: ["alice"],
    createdAt: created,
    updatedAt: created
  }));

  const itemRef = boardRef.collection("items").doc("item1");
  await assertSucceeds(itemRef.set({
    shareCode: shareId,
    ownerId: "alice",
    createdByUid: "alice",
    createdByName: "Alice",
    updatedByUid: "alice",
    updatedByName: "Alice",
    category: "Groceries",
    caption: "Milk",
    imageBase64: "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mNk+A8AAQUBAScY42YAAAAASUVORK5CYII=",
    checked: false,
    checkedAtMillis: 0,
    allowLinkView: true,
    createdAt: created,
    updatedAt: created
  }));

  // Bob cannot list all shared_checklists globally without filtering to memberIds
  await assertFails(bobDb.collection("shared_checklists").get());

  // Bob opens link directly by shareId, joins memberIds
  const bobBoardRef = bobDb.collection("shared_checklists").doc(shareId);
  await assertSucceeds(bobBoardRef.get());
  await assertSucceeds(bobBoardRef.update({
    memberIds: ["alice", "bob"],
    updatedAt: new Date()
  }));

  // Bob can query his joined shared checklists with memberIds filter and items scoped by shareCode and allowLinkView
  await assertSucceeds(bobDb.collection("shared_checklists").where("memberIds", "array-contains", "bob").get());
  await assertSucceeds(bobBoardRef.collection("items").where("shareCode", "==", shareId).where("allowLinkView", "==", true).get());

  // Bob can mark item (allowMark = true)
  const bobItemRef = bobBoardRef.collection("items").doc("item1");
  await assertSucceeds(bobItemRef.update({
    checked: true,
    checkedAtMillis: 1700000001000,
    updatedByUid: "bob",
    updatedByName: "Bob",
    updatedAt: new Date()
  }));

  // Bob CANNOT add a new photo when allowAddEdit = false
  await assertFails(bobBoardRef.collection("items").doc("item2").set({
    shareCode: shareId,
    ownerId: "alice",
    createdByUid: "bob",
    category: "Groceries",
    caption: "Bread",
    imageBase64: "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mNk+A8AAQUBAScY42YAAAAASUVORK5CYII=",
    checked: false,
    checkedAtMillis: 0,
    allowLinkView: true,
    createdAt: new Date(),
    updatedAt: new Date()
  }));

  // Bob CANNOT delete Alice's board or change board permissions
  await assertFails(bobBoardRef.delete());
  await assertFails(bobBoardRef.update({ allowAddEdit: true, updatedAt: new Date() }));

  // Charlie (not joined yet) cannot mark items
  await assertFails(charlieDb.collection("shared_checklists").doc(shareId).collection("items").doc("item1").update({
    checked: false,
    checkedAtMillis: 0,
    updatedByUid: "charlie",
    updatedByName: "Charlie",
    updatedAt: new Date()
  }));
});

test("Checklist supports text-only notes (personal & shared) and rejects empty items", async () => {
  const aliceDb = testEnv.authenticatedContext("alice").firestore(DATABASE_ID);
  const personalTextRef = aliceDb.collection("users").doc("alice").collection("checklist_items").doc("txt1");
  await assertSucceeds(personalTextRef.set({
    userId: "alice",
    category: "Groceries",
    caption: "Buy 2L milk and whole wheat bread",
    imageBase64: "",
    checked: false,
    checkedAtMillis: 0,
    createdAt: new Date(),
    updatedAt: new Date()
  }));

  // Reject empty item with neither photo nor caption
  const emptyRef = aliceDb.collection("users").doc("alice").collection("checklist_items").doc("empty1");
  await assertFails(emptyRef.set({
    userId: "alice",
    category: "Groceries",
    caption: "",
    imageBase64: "",
    checked: false,
    checkedAtMillis: 0,
    createdAt: new Date(),
    updatedAt: new Date()
  }));

  // Shared board with text note item
  const shareId = "HKTXT99123";
  const boardRef = aliceDb.collection("shared_checklists").doc(shareId);
  await assertSucceeds(boardRef.set({
    ownerId: "alice",
    ownerName: "Alice",
    title: "Mixed Notes",
    shareCode: shareId,
    scopeCategory: "All",
    allowMark: true,
    allowAddEdit: true,
    isActive: true,
    categories: ["General"],
    memberIds: ["alice"],
    createdAt: new Date(),
    updatedAt: new Date()
  }));

  await assertSucceeds(boardRef.collection("items").doc("shTxt1").set({
    shareCode: shareId,
    ownerId: "alice",
    createdByUid: "alice",
    category: "General",
    caption: "Turn off kitchen water valve before leaving",
    imageBase64: "",
    checked: false,
    checkedAtMillis: 0,
    allowLinkView: true,
    createdAt: new Date(),
    updatedAt: new Date()
  }));
});

test("User can rename/delete checklist & shared categories and save category prefs", async () => {
  const aliceDb = testEnv.authenticatedContext("alice").firestore(DATABASE_ID);
  const bobDb = testEnv.authenticatedContext("bob").firestore(DATABASE_ID);

  // Save hidden defaults & custom photo categories on users/{uid}
  await assertSucceeds(aliceDb.collection("users").doc("alice").set({
    hiddenChecklistDefaults: ["Packing"],
    hiddenPhotoDefaults: [],
    customPhotoCategories: ["Hardware"]
  }, { merge: true }));

  // Bob cannot modify Alice's user prefs or categories
  await assertFails(bobDb.collection("users").doc("alice").set({
    hiddenChecklistDefaults: ["All"]
  }, { merge: true }));

  const catRef = aliceDb.collection("users").doc("alice").collection("checklist_categories").doc("cat_hw");
  await assertSucceeds(catRef.set({
    userId: "alice",
    name: "Hardware",
    createdAt: new Date()
  }));
  await assertSucceeds(catRef.update({ name: "Home Tools" }));
  await assertSucceeds(catRef.delete());

  // Shared board category rename & item move
  const shareId = "HKCAT77123";
  const boardRef = aliceDb.collection("shared_checklists").doc(shareId);
  await assertSucceeds(boardRef.set({
    ownerId: "alice",
    ownerName: "Alice",
    title: "Home Ops",
    shareCode: shareId,
    scopeCategory: "All",
    allowMark: true,
    allowAddEdit: true,
    isActive: true,
    categories: ["General", "Hardware"],
    memberIds: ["alice", "bob"],
    createdAt: new Date(),
    updatedAt: new Date()
  }));
  await assertSucceeds(boardRef.collection("items").doc("i1").set({
    shareCode: shareId,
    ownerId: "alice",
    createdByUid: "alice",
    category: "Hardware",
    caption: "Screws",
    imageBase64: "",
    checked: false,
    checkedAtMillis: 0,
    allowLinkView: true,
    createdAt: new Date(),
    updatedAt: new Date()
  }));

  // Collaborator Bob (allowAddEdit=true) can rename/update categories & move items
  await assertSucceeds(bobDb.collection("shared_checklists").doc(shareId).update({
    categories: ["General", "Tools"],
    updatedAt: new Date()
  }));
  await assertSucceeds(bobDb.collection("shared_checklists").doc(shareId).collection("items").doc("i1").update({
    category: "Tools",
    updatedByUid: "bob",
    updatedByName: "Bob",
    updatedAt: new Date()
  }));
});

test("User can save, update with null deletedAt and long notes, soft-delete, and restore AreaPhoto notes", async () => {
  const aliceDb = testEnv.authenticatedContext("alice").firestore(DATABASE_ID);
  const sampleBase64 = "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mNk+A8AAQUBAScY42YAAAAASUVORK5CYII=";
  const photoRef = aliceDb.collection("users").doc("alice").collection("photos").doc("photo_note_1");
  const now = new Date();

  await assertSucceeds(photoRef.set({
    userId: "alice",
    area: "Kitchen",
    caption: "Dishwasher serial plate",
    category: "Appliances & Specs",
    notes: "Model DW-800",
    videoUrl: "",
    videoUrls: [],
    imageBase64: sampleBase64,
    imagesBase64: [],
    isDeleted: false,
    createdAt: now
  }));

  // Updating active photo with null deletedAt and >3000 char AI notes must succeed
  const longAiNotes = "AI findings: ".padEnd(4200, "x");
  await assertSucceeds(photoRef.set({
    userId: "alice",
    area: "Kitchen",
    caption: "Dishwasher serial plate",
    category: "Appliances & Specs",
    notes: longAiNotes,
    videoUrl: "",
    videoUrls: [],
    imageBase64: sampleBase64,
    imagesBase64: [],
    isDeleted: false,
    deletedAt: null,
    createdAt: now,
    updatedAt: new Date()
  }));

  // Soft delete and restore
  await assertSucceeds(photoRef.update({
    isDeleted: true,
    deletedAt: new Date(),
    updatedAt: new Date()
  }));
  await assertSucceeds(photoRef.update({
    isDeleted: false,
    deletedAt: null,
    updatedAt: new Date()
  }));
});

test("Wallet: owner can manage expenses and wallet config; rejects invalid amounts, ghost fields, and cross-user access", async () => {
  const aliceDb = testEnv.authenticatedContext("alice").firestore(DATABASE_ID);
  const bobDb = testEnv.authenticatedContext("bob").firestore(DATABASE_ID);

  const created = new Date(Date.now() - 5000);
  const configRef = aliceDb.collection("users").doc("alice").collection("wallet_config").doc("main");
  await assertSucceeds(configRef.set({
    userId: "alice",
    totalBalance: 5000,
    currencySymbol: "₹",
    customCategories: ["Coffee"],
    hiddenDefaultCategories: [],
    createdAt: created,
    updatedAt: created
  }));

  await assertSucceeds(configRef.update({
    totalBalance: 6500,
    currencySymbol: "$",
    updatedAt: new Date(Date.now() - 1000)
  }));

  // Negative balance rejected
  await assertFails(configRef.update({
    totalBalance: -10,
    updatedAt: new Date(Date.now() - 1000)
  }));

  const expRef = aliceDb.collection("users").doc("alice").collection("expenses").doc("exp_1");
  await assertSucceeds(expRef.set({
    userId: "alice",
    title: "Weekly vegetables",
    amount: 450.5,
    category: "Groceries",
    note: "Bought from market",
    expenseDate: "2026-11-29",
    expenseTimeMillis: 1732870000000,
    createdAt: created,
    updatedAt: created
  }));

  await assertSucceeds(expRef.update({
    amount: 500,
    category: "Food & Dining",
    updatedAt: new Date(Date.now() - 1000)
  }));

  // Zero or negative expense amount rejected
  await assertFails(aliceDb.collection("users").doc("alice").collection("expenses").doc("exp_bad").set({
    userId: "alice",
    title: "Free item",
    amount: 0,
    category: "Other",
    note: "",
    expenseDate: "2026-11-29",
    expenseTimeMillis: 1732870000000,
    createdAt: created,
    updatedAt: created
  }));

  // Ghost field / @DocumentId id field rejected
  await assertFails(aliceDb.collection("users").doc("alice").collection("expenses").doc("exp_ghost").set({
    id: "exp_ghost",
    userId: "alice",
    title: "Lunch",
    amount: 200,
    category: "Food & Dining",
    expenseDate: "2026-11-29",
    createdAt: created,
    updatedAt: created
  }));

  // Cross-user access denied
  await assertFails(bobDb.collection("users").doc("alice").collection("expenses").get());
  await assertFails(bobDb.collection("users").doc("alice").collection("wallet_config").doc("main").get());
  await assertFails(bobDb.collection("users").doc("alice").collection("expenses").doc("exp_1").delete());

  await assertSucceeds(expRef.delete());
});

test("LMN Wallet: owner creates, partner joins via link and can add/edit/delete entries; stranger blocked", async () => {
  const aliceDb = testEnv.authenticatedContext("alice").firestore(DATABASE_ID);
  const bobDb = testEnv.authenticatedContext("bob").firestore(DATABASE_ID);
  const charlieDb = testEnv.authenticatedContext("charlie").firestore(DATABASE_ID);

  const walletId = "LMN8K3P9Q2";
  const created = new Date(Date.now() - 5000);
  const walletRef = aliceDb.collection("lmn_wallets").doc(walletId);

  await assertSucceeds(walletRef.set({
    ownerId: "alice",
    ownerName: "Alice",
    partnerId: "",
    partnerName: "Bob",
    title: "LMN Wallet",
    shareCode: walletId,
    currencySymbol: "₹",
    linkEnabled: true,
    memberIds: ["alice"],
    createdAt: created,
    updatedAt: created
  }));

  // Bob opens shared link, reads wallet, and joins
  const bobWalletRef = bobDb.collection("lmn_wallets").doc(walletId);
  await assertSucceeds(bobWalletRef.get());
  await assertSucceeds(bobWalletRef.update({
    memberIds: ["alice", "bob"],
    partnerId: "bob",
    partnerName: "Bob",
    updatedAt: new Date(Date.now() - 2000)
  }));

  // Alice queries her joined LMN wallets
  await assertSucceeds(aliceDb.collection("lmn_wallets").where("memberIds", "array-contains", "alice").get());

  // Alice logs giving 2000 to Bob
  const entry1Ref = walletRef.collection("entries").doc("e_1");
  await assertSucceeds(entry1Ref.set({
    walletId: walletId,
    ownerId: "alice",
    createdByUid: "alice",
    createdByName: "Alice",
    payerRole: "OWNER",
    amount: 2000,
    note: "Groceries & home cash",
    entryTimeMillis: 1732870000000,
    allowLinkView: true,
    createdAt: created,
    updatedAt: created
  }));

  // Bob logs giving 500 to Alice
  const entry2Ref = bobWalletRef.collection("entries").doc("e_2");
  await assertSucceeds(entry2Ref.set({
    walletId: walletId,
    ownerId: "alice",
    createdByUid: "bob",
    createdByName: "Bob",
    payerRole: "PARTNER",
    amount: 500,
    note: "Paid electricity bill",
    entryTimeMillis: 1732870005000,
    allowLinkView: true,
    createdAt: new Date(Date.now() - 1000),
    updatedAt: new Date(Date.now() - 1000)
  }));

  // Bob lists entries using matching Kotlin query filter
  await assertSucceeds(
    bobWalletRef.collection("entries")
      .where("walletId", "==", walletId)
      .where("allowLinkView", "==", true)
      .get()
  );

  // Bob can edit and delete entries in the shared LMN Wallet
  await assertSucceeds(bobWalletRef.collection("entries").doc("e_1").update({
    amount: 2100,
    note: "Updated groceries cash",
    updatedAt: new Date(Date.now() - 500)
  }));
  await assertSucceeds(bobWalletRef.collection("entries").doc("e_1").delete());

  // Public unauthenticated link visitor (e.g. partner in browser without sign-in) can read, add, edit, and delete when linkEnabled == true
  const publicDb = testEnv.unauthenticatedContext().firestore(DATABASE_ID);
  await assertSucceeds(publicDb.collection("lmn_wallets").doc(walletId).get());
  await assertSucceeds(publicDb.collection("lmn_wallets").doc(walletId).collection("entries").get());
  const pubEntryRef = publicDb.collection("lmn_wallets").doc(walletId).collection("entries").doc("e_pub");
  await assertSucceeds(pubEntryRef.set({
    walletId: walletId,
    ownerId: "alice",
    createdByUid: "public_link",
    createdByName: "Partner",
    payerRole: "PARTNER",
    amount: 250,
    note: "Public web entry",
    entryTimeMillis: 1732870008000,
    allowLinkView: true,
    createdAt: new Date(Date.now() - 400),
    updatedAt: new Date(Date.now() - 400)
  }));
  await assertSucceeds(pubEntryRef.update({ amount: 300, updatedAt: new Date(Date.now() - 300) }));
  await assertSucceeds(pubEntryRef.delete());

  // Cannot enumerate/list all wallets publicly
  await assertFails(publicDb.collection("lmn_wallets").get());
  // Cannot delete Alice's wallet document itself
  await assertFails(bobWalletRef.delete());
  await assertFails(publicDb.collection("lmn_wallets").doc(walletId).delete());

  // When Alice disables linkEnabled, public and non-member Charlie are strictly blocked
  await assertSucceeds(walletRef.update({ linkEnabled: false, updatedAt: new Date(Date.now() - 200) }));
  await assertFails(publicDb.collection("lmn_wallets").doc(walletId).get());
  await assertFails(publicDb.collection("lmn_wallets").doc(walletId).collection("entries").get());
  await assertFails(
    charlieDb.collection("lmn_wallets").doc(walletId).collection("entries").doc("e_3").set({
      walletId: walletId,
      ownerId: "alice",
      createdByUid: "charlie",
      createdByName: "Charlie",
      payerRole: "PARTNER",
      amount: 100,
      note: "Intruder",
      entryTimeMillis: 1732870009000,
      allowLinkView: true,
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100)
    })
  );
  await assertFails(charlieDb.collection("lmn_wallets").doc(walletId).collection("entries").doc("e_2").delete());
});




