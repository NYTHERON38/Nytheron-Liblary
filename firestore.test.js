const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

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

test("Unauthenticated user cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("books").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("readingLists").get());
  await assertFails(unauthDb.collection("bookReviews").where("visibility", "==", "public").get());
});

test("User profile: owner can create/update; cross-user denied; extra fields denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Ayşe Okur",
      readingGoal: 24,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Partial update allowed
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      readingGoal: 30,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user read/write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ readingGoal: 10 }));

  // Ghost field / shadow write denied
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      readingGoal: 35,
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Future timestamp denied
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      readingGoal: 40,
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("User books: owner can add, list, update status/rating/notes; cross-user denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  const bookRef = aliceDb.collection("users").doc(ALICE_UID).collection("books").doc("OL45804W");
  await assertSucceeds(
    bookRef.set({
      userId: ALICE_UID,
      bookId: "OL45804W",
      title: "Kürk Mantolu Madonna",
      author: "Sabahattin Ali",
      coverUrl: "https://covers.openlibrary.org/b/id/12345-L.jpg",
      publishYear: 1943,
      pageCount: 160,
      status: "want_to_read",
      currentPage: 0,
      rating: 0,
      favorite: false,
      subjects: ["Turkish literature", "Classics"],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Empty or populated subcollection list succeeds for owner
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("books").get());

  // Owner updates status, rating, and notes
  await assertSucceeds(
    bookRef.update({
      status: "read",
      rating: 5,
      favorite: true,
      notes: "Unutulmaz bir klasik.",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Invalid status denied
  await assertFails(
    bookRef.update({
      status: "finished",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Invalid rating (> 5) denied
  await assertFails(
    bookRef.update({
      rating: 6,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Immutable createdAt mutation denied
  await assertFails(
    bookRef.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // @DocumentId `id` field denied on create
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("books").doc("OL999W").set({
      id: "OL999W",
      userId: ALICE_UID,
      bookId: "OL999W",
      title: "Test",
      author: "Author",
      status: "reading",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cross-user access denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("books").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("books").doc("OL45804W").get());
});

test("Reading lists: owner can create, update bookIds/bookCount, delete; mismatched bookCount denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  const listRef = aliceDb.collection("users").doc(ALICE_UID).collection("readingLists").doc("list_1");
  await assertSucceeds(
    listRef.set({
      userId: ALICE_UID,
      name: "Yaz Okumaları",
      description: "Sahilde okunacak romanlar",
      colorKey: "terracotta",
      bookIds: ["OL45804W"],
      bookCount: 1,
      createdAt: now,
      updatedAt: now,
    })
  );

  // List query succeeds for owner, fails for Bob
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("readingLists").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("readingLists").get());

  // Mismatched bookCount denied
  await assertFails(
    listRef.update({
      bookIds: ["OL45804W", "OL12345W"],
      bookCount: 1,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Matching bookCount succeeds
  await assertSucceeds(
    listRef.update({
      bookIds: ["OL45804W", "OL12345W"],
      bookCount: 2,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(listRef.delete());
});

test("Book reviews: community read with filter succeeds; unfiltered denied; only author can edit/delete", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  const reviewId = `OL45804W_${ALICE_UID}`;
  const reviewRef = aliceDb.collection("bookReviews").doc(reviewId);
  await assertSucceeds(
    reviewRef.set({
      userId: ALICE_UID,
      bookId: "OL45804W",
      bookTitle: "Kürk Mantolu Madonna",
      bookAuthor: "Sabahattin Ali",
      coverUrl: "https://covers.openlibrary.org/b/id/12345-L.jpg",
      authorName: "Ayşe Okur",
      rating: 5,
      comment: "Çok dokunaklı ve akıcı bir roman.",
      spoiler: false,
      visibility: "public",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob can read community reviews using aligned query
  await assertSucceeds(
    bobDb.collection("bookReviews")
      .where("bookId", "==", "OL45804W")
      .where("visibility", "==", "public")
      .get()
  );

  // Alice can list her own reviews
  await assertSucceeds(
    aliceDb.collection("bookReviews")
      .where("userId", "==", ALICE_UID)
      .get()
  );

  // Unfiltered list query denied
  await assertFails(bobDb.collection("bookReviews").get());

  // Bob cannot update or delete Alice's review
  await assertFails(
    bobDb.collection("bookReviews").doc(reviewId).update({
      rating: 1,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(bobDb.collection("bookReviews").doc(reviewId).delete());

  // Alice can update her own review
  await assertSucceeds(
    reviewRef.update({
      comment: "Tekrar okudum, hâlâ başyapıt.",
      rating: 5,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Rating out of bounds (0) denied
  await assertFails(
    reviewRef.update({
      rating: 0,
      updatedAt: new Date(Date.now() - 400),
    })
  );

  await assertSucceeds(reviewRef.delete());
});

test("Quotes & reading sessions: owner-only CRUD, strict validation, cross-user denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 3000);

  const quoteRef = aliceDb.collection("users").doc(ALICE_UID).collection("quotes").doc("quote_1");
  await assertSucceeds(
    quoteRef.set({
      userId: ALICE_UID,
      bookId: "OL45804W",
      bookTitle: "Kürk Mantolu Madonna",
      bookAuthor: "Sabahattin Ali",
      text: "Bir insanın diğerine verebileceği en kıymetli şey zamandır.",
      pageNumber: 74,
      themeKey: "forest",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("quotes").get());
  await assertSucceeds(quoteRef.update({ themeKey: "gold", updatedAt: new Date(Date.now() - 500) }));
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("quotes").get());
  await assertFails(quoteRef.update({ themeKey: "neon", updatedAt: new Date(Date.now() - 500) }));
  await assertSucceeds(quoteRef.delete());

  const sessionRef = aliceDb.collection("users").doc(ALICE_UID).collection("readingSessions").doc("sess_1");
  await assertSucceeds(
    sessionRef.set({
      userId: ALICE_UID,
      bookId: "OL45804W",
      bookTitle: "Kürk Mantolu Madonna",
      durationSeconds: 1500,
      pagesRead: 22,
      sessionDate: "2027-01-01",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("readingSessions").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("readingSessions").get());
  await assertFails(sessionRef.update({ pagesRead: 99 }));
  await assertSucceeds(sessionRef.delete());
});

test("Extended UserProfile daily goals & UserBook series/dates/reread/sub-ratings", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 4000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Ayşe Okur",
      readingGoal: 24,
      dailyPageGoal: 30,
      dailyMinuteGoal: 25,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      dailyPageGoal: 40,
      dailyMinuteGoal: 35,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      dailyPageGoal: 0,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  const manualRef = aliceDb.collection("users").doc(ALICE_UID).collection("books").doc("manual_1700000001");
  await assertSucceeds(
    manualRef.set({
      userId: ALICE_UID,
      bookId: "manual_1700000001",
      title: "Özel Baskı Roman",
      author: "Murat Ekşi",
      isbn: "9786051234567",
      manualEntry: true,
      publishYear: 2024,
      pageCount: 312,
      status: "reading",
      currentPage: 50,
      rating: 4,
      pacingRating: 5,
      plotRating: 4,
      styleRating: 4,
      seriesName: "Gece Serisi",
      seriesOrder: 1,
      startedDate: "2027-01-01",
      finishedDate: "",
      rereadCount: 0,
      favorite: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    manualRef.update({
      finishedDate: "2027-01-10",
      rereadCount: 2,
      pacingRating: 5,
      plotRating: 5,
      styleRating: 4,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Invalid date format denied
  await assertFails(
    manualRef.update({
      startedDate: "01/01/2027",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Sub-rating out of bounds denied
  await assertFails(
    manualRef.update({
      pacingRating: 6,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Page reading notes, vocabulary notebook & wishlist: owner-only CRUD and validation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 3000);

  // 1. Page Reading Notes
  const noteRef = aliceDb.collection("users").doc(ALICE_UID).collection("readingNotes").doc("note_1");
  await assertSucceeds(
    noteRef.set({
      userId: ALICE_UID,
      bookId: "OL45804W",
      bookTitle: "Kürk Mantolu Madonna",
      text: "Raif Efendi'nin Berlin günlüğü burada başlıyor.",
      pageNumber: 54,
      noteDate: "2027-01-01",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("readingNotes").get());
  await assertSucceeds(noteRef.update({ text: "Güncellenmiş sayfa notu.", pageNumber: 56, updatedAt: new Date(Date.now() - 500) }));
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("readingNotes").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("readingNotes").get());
  await assertSucceeds(noteRef.delete());

  // 2. Vocabulary Notebook
  const vocabRef = aliceDb.collection("users").doc(ALICE_UID).collection("vocabulary").doc("word_1");
  await assertSucceeds(
    vocabRef.set({
      userId: ALICE_UID,
      word: "müteessir",
      meaning: "Üzüntülü, kederli, etkilenmiş.",
      exampleSentence: "Bu haberden ziyadesiyle müteessir oldu.",
      bookId: "OL45804W",
      bookTitle: "Kürk Mantolu Madonna",
      pageNumber: 88,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("vocabulary").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("vocabulary").get());
  await assertFails(vocabRef.update({ word: "", updatedAt: new Date(Date.now() - 500) }));
  await assertSucceeds(vocabRef.delete());

  // 3. Wishlist (Priority & Budget)
  const wishRef = aliceDb.collection("users").doc(ALICE_UID).collection("wishlist").doc("wish_1");
  await assertSucceeds(
    wishRef.set({
      userId: ALICE_UID,
      bookId: "OL45804W",
      title: "İçimizdeki Şeytan",
      author: "Sabahattin Ali",
      priority: "high",
      priceTry: 145,
      storeNote: "Yapı Kredi ciltli baskı",
      purchased: false,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("wishlist").get());
  await assertSucceeds(wishRef.update({ purchased: true, priceTry: 130, updatedAt: new Date(Date.now() - 500) }));
  await assertFails(wishRef.update({ priority: "urgent", updatedAt: new Date(Date.now() - 500) }));
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("wishlist").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("wishlist").get());
  await assertSucceeds(wishRef.delete());
});

