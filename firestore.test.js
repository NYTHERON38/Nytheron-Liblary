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

test("Verified admin can read all users, books, wishlists, lists, quotes & sessions; spoofed unverified email and writes denied", async () => {
  const ADMIN_UID = "admin_owner_01";
  const ADMIN_EMAIL = "omerfaruktopaloglu38@gmail.com";
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@example.com",
    email_verified: true,
  }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const spoofedAdminDb = testEnv.authenticatedContext("spoof_uid_99", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();

  const now = new Date(Date.now() - 3000);

  // Alice creates her profile with email + lastActiveAt, a book, a wishlist item, a reading list, and a quote
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Ayşe Okur",
      email: "alice@example.com",
      readingGoal: 24,
      lastActiveAt: now,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("books").doc("book_mahar").set({
      userId: ALICE_UID,
      bookId: "book_mahar",
      title: "Mahar",
      author: "Murat Ekşi",
      status: "want_to_read",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("wishlist").doc("wish_mahar").set({
      userId: ALICE_UID,
      title: "Mahar",
      author: "Murat Ekşi",
      priority: "high",
      purchased: false,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("readingLists").doc("list_fav").set({
      userId: ALICE_UID,
      name: "Favori Romanlar",
      colorKey: "forest",
      bookIds: ["book_mahar"],
      bookCount: 1,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("quotes").doc("quote_mahar").set({
      userId: ALICE_UID,
      bookId: "book_mahar",
      bookTitle: "Mahar",
      bookAuthor: "Murat Ekşi",
      text: "Güzel bir alıntı.",
      themeKey: "forest",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Verified admin can list all users and inspect Alice's library data
  await assertSucceeds(adminDb.collection("users").get());
  await assertSucceeds(adminDb.collection("users").doc(ALICE_UID).get());
  await assertSucceeds(adminDb.collection("users").doc(ALICE_UID).collection("books").get());
  await assertSucceeds(adminDb.collection("users").doc(ALICE_UID).collection("wishlist").get());
  await assertSucceeds(adminDb.collection("users").doc(ALICE_UID).collection("readingLists").get());
  await assertSucceeds(adminDb.collection("users").doc(ALICE_UID).collection("quotes").get());
  await assertSucceeds(adminDb.collection("users").doc(ALICE_UID).collection("readingSessions").get());

  // Admin access is strictly read-only on other users' documents (cannot modify or delete friends' books)
  await assertFails(
    adminDb.collection("users").doc(ALICE_UID).collection("books").doc("book_mahar").delete()
  );
  await assertFails(
    adminDb.collection("users").doc(ALICE_UID).update({
      displayName: "Changed By Admin",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Regular user Bob CANNOT list /users or read Alice's profile/books
  await assertFails(bobDb.collection("users").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("books").get());

  // Email spoofing (email_verified: false) MUST be rejected on every read
  await assertFails(spoofedAdminDb.collection("users").get());
  await assertFails(spoofedAdminDb.collection("users").doc(ALICE_UID).get());
  await assertFails(spoofedAdminDb.collection("users").doc(ALICE_UID).collection("books").get());
  await assertFails(spoofedAdminDb.collection("users").doc(ALICE_UID).collection("wishlist").get());
});

test("Community catalog: signed-in users can contribute and query public books; non-HTTPS cover and cross-user edits denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const adminDb = testEnv.authenticatedContext("admin_uid_1", {
    email: "omerfaruktopaloglu38@gmail.com",
    email_verified: true,
  }).firestore();

  const now = new Date(Date.now() - 2000);
  const maharRef = aliceDb.collection("communityCatalog").doc("cm_mahar_murat_eksi");

  // Unauthenticated cannot read or write
  await assertFails(unauthDb.collection("communityCatalog").where("visibility", "==", "public").get());

  // Non-HTTPS coverUrl MUST be rejected
  await assertFails(
    maharRef.set({
      bookId: "cm_mahar_murat_eksi",
      title: "Mahar",
      author: "Murat Ekşi",
      coverUrl: "javascript:alert(1)",
      addedByUserId: ALICE_UID,
      visibility: "public",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid contribution succeeds
  await assertSucceeds(
    maharRef.set({
      bookId: "cm_mahar_murat_eksi",
      title: "Mahar",
      author: "Murat Ekşi",
      coverUrl: "https://img.kitapyurdu.com/v1/getImage/fn:11484210/wh:true/wi:400",
      pageCount: 392,
      publishYear: 2021,
      isbn: "9786254140266",
      sourceHost: "kitapyurdu.com",
      addedByUserId: ALICE_UID,
      visibility: "public",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob can query public community catalog, but CANNOT overwrite or delete Alice's entry
  await assertSucceeds(bobDb.collection("communityCatalog").where("visibility", "==", "public").get());
  await assertFails(
    bobDb.collection("communityCatalog").doc("cm_mahar_murat_eksi").update({
      title: "Vandalized",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(bobDb.collection("communityCatalog").doc("cm_mahar_murat_eksi").delete());

  // Admin can moderate/delete if needed
  await assertSucceeds(adminDb.collection("communityCatalog").doc("cm_mahar_murat_eksi").delete());
});

test("Reading Club profiles, activities, book recommendations, and page-only daily check-in sessions", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 2000);

  // Pure page check-in session (durationSeconds = 0, pagesRead = 10) must succeed; 0/0 must fail
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("readingSessions").doc("sess_pages_only").set({
      userId: ALICE_UID,
      bookId: "OL123W",
      bookTitle: "Mahar",
      durationSeconds: 0,
      pagesRead: 10,
      sessionDate: "2027-01-01",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("readingSessions").doc("sess_empty").set({
      userId: ALICE_UID,
      bookId: "OL123W",
      bookTitle: "Mahar",
      durationSeconds: 0,
      pagesRead: 0,
      sessionDate: "2027-01-01",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Club Profile: owner writes; Bob reads public list; Bob cannot overwrite Alice's streak
  await assertSucceeds(
    aliceDb.collection("clubProfiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Ayşe",
      currentStreakDays: 100,
      longestStreakDays: 100,
      monthlyPages: 420,
      monthlyBooks: 3,
      yearlyBooks: 18,
      totalPagesRead: 5200,
      dailyPageGoal: 10,
      dailyMinuteGoal: 10,
      visibility: "public",
      updatedAt: now,
    })
  );
  await assertSucceeds(bobDb.collection("clubProfiles").where("visibility", "==", "public").get());
  await assertFails(unauthDb.collection("clubProfiles").where("visibility", "==", "public").get());
  await assertFails(
    bobDb.collection("clubProfiles").doc(ALICE_UID).update({
      currentStreakDays: 0,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Club Activity: Alice posts milestone; Bob reads; Bob cannot delete Alice's post
  await assertSucceeds(
    aliceDb.collection("clubActivities").doc("act_100").set({
      userId: ALICE_UID,
      userName: "Ayşe",
      activityType: "milestone_streak",
      streakDays: 100,
      note: "100 günlük okuma serisine ulaştı!",
      visibility: "public",
      createdAt: now,
    })
  );
  await assertSucceeds(bobDb.collection("clubActivities").where("visibility", "==", "public").get());
  await assertFails(bobDb.collection("clubActivities").doc("act_100").delete());

  // Book Recommendation: Alice recommends to Bob; Bob reads; Bob cannot delete Alice's recommendation
  await assertSucceeds(
    aliceDb.collection("bookRecommendations").doc("rec_1").set({
      fromUserId: ALICE_UID,
      fromUserName: "Ayşe",
      toUserId: BOB_UID,
      toUserName: "Mehmet",
      bookId: "OL123W",
      bookTitle: "Mahar",
      bookAuthor: "Murat Ekşi",
      message: "Mutlaka oku, çok akıcı!",
      visibility: "public",
      createdAt: now,
    })
  );
  await assertSucceeds(bobDb.collection("bookRecommendations").where("visibility", "==", "public").get());
  await assertFails(bobDb.collection("bookRecommendations").doc("rec_1").delete());
});

test("Streak shields (max 5/month), onboarding, moodTags, and private friends list", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Ayşe",
      readingGoal: 24,
      dailyPageGoal: 15,
      dailyMinuteGoal: 15,
      streakShieldsMonth: "2027-01",
      streakShieldsUsed: 1,
      shieldedDates: ["2027-01-01"],
      favoriteGenres: ["Türk Edebiyatı", "Bilim Kurgu"],
      onboardingCompleted: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Max 5 shields/month enforced
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      streakShieldsUsed: 6,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Mood tags on UserBook (up to 5 allowed, 6 denied)
  const bookRef = aliceDb.collection("users").doc(ALICE_UID).collection("books").doc("book_mood_1");
  await assertSucceeds(
    bookRef.set({
      userId: ALICE_UID,
      bookId: "book_mood_1",
      title: "Dune",
      author: "Frank Herbert",
      status: "read",
      moodTags: ["dark", "thoughtful", "thrilling"],
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    bookRef.update({
      moodTags: ["a", "b", "c", "d", "e", "f"],
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Private friend list via invite code
  const friendRef = aliceDb.collection("users").doc(ALICE_UID).collection("friends").doc(BOB_UID);
  await assertSucceeds(
    friendRef.set({
      userId: ALICE_UID,
      friendUid: BOB_UID,
      friendName: "Mehmet",
      friendCode: "NYT-B456",
      createdAt: now,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("friends").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("friends").get());
  // Self-friend denied
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("friends").doc(ALICE_UID).set({
      userId: ALICE_UID,
      friendUid: ALICE_UID,
      friendName: "Self",
      createdAt: now,
    })
  );

  // Extended ClubProfile with inviteCode, Reader DNA & duelWins
  await assertSucceeds(
    aliceDb.collection("clubProfiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Ayşe",
      inviteCode: "NYT-A123",
      currentStreakDays: 14,
      longestStreakDays: 20,
      monthlyPages: 310,
      monthlyBooks: 2,
      yearlyBooks: 12,
      totalPagesRead: 3400,
      readerPersona: "Gece Filozofu",
      topMoods: ["thoughtful", "dark"],
      recentFinishedTitles: ["Dune — Frank Herbert"],
      duelWins: 3,
      bingoCompletedCount: 2,
      visibility: "public",
      updatedAt: now,
    })
  );
});

test("Buddy reads (+ spoiler-protected notes) & 7-day reading duels: strictly 2 participants only", async () => {
  const CHARLIE_UID = "charlie_789";
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const now = new Date(Date.now() - 2000);

  // Buddy Read room
  const buddyRef = aliceDb.collection("buddyReads").doc("buddy_1");
  await assertSucceeds(
    buddyRef.set({
      memberUids: [ALICE_UID, BOB_UID],
      creatorUid: ALICE_UID,
      partnerUid: BOB_UID,
      creatorName: "Ayşe",
      partnerName: "Mehmet",
      bookId: "OL45804W",
      bookTitle: "Kürk Mantolu Madonna",
      bookAuthor: "Sabahattin Ali",
      pageCount: 160,
      creatorPage: 45,
      partnerPage: 30,
      status: "active",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Both participants can query & update pages; Charlie is denied
  await assertSucceeds(bobDb.collection("buddyReads").where("memberUids", "array-contains", BOB_UID).get());
  await assertSucceeds(
    bobDb.collection("buddyReads").doc("buddy_1").update({
      partnerPage: 62,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(charlieDb.collection("buddyReads").doc("buddy_1").get());
  await assertFails(charlieDb.collection("buddyReads").where("memberUids", "array-contains", ALICE_UID).get());

  // Spoiler-protected page note inside BuddyRead
  const noteRef = bobDb.collection("buddyReads").doc("buddy_1").collection("notes").doc("note_p60");
  await assertSucceeds(
    noteRef.set({
      memberUids: [ALICE_UID, BOB_UID],
      authorUid: BOB_UID,
      authorName: "Mehmet",
      pageNumber: 60,
      text: "60. sayfadaki mektup bölümü harikaydı!",
      createdAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("buddyReads").doc("buddy_1").collection("notes")
      .where("memberUids", "array-contains", ALICE_UID).get()
  );
  await assertFails(
    charlieDb.collection("buddyReads").doc("buddy_1").collection("notes").doc("note_p60").get()
  );
  await assertFails(
    charlieDb.collection("buddyReads").doc("buddy_1").collection("notes")
      .where("memberUids", "array-contains", CHARLIE_UID).get()
  );

  // 7-day Reading Duel
  const duelRef = aliceDb.collection("readingDuels").doc("duel_1");
  await assertSucceeds(
    duelRef.set({
      memberUids: [ALICE_UID, BOB_UID],
      challengerUid: ALICE_UID,
      challengerName: "Ayşe",
      opponentUid: BOB_UID,
      opponentName: "Mehmet",
      startDateIso: "2027-01-01",
      endDateIso: "2027-01-08",
      challengerPages: 0,
      opponentPages: 0,
      status: "pending",
      createdAt: now,
      updatedAt: now,
    })
  );
  // Opponent accepts & updates pages
  await assertSucceeds(
    bobDb.collection("readingDuels").doc("duel_1").update({
      status: "active",
      opponentPages: 42,
      updatedAt: new Date(Date.now() - 400),
    })
  );
  // Third-party Charlie denied
  await assertFails(charlieDb.collection("readingDuels").doc("duel_1").get());
  await assertFails(
    charlieDb.collection("readingDuels").doc("duel_1").update({
      challengerPages: 999,
      updatedAt: new Date(Date.now() - 300),
    })
  );
});

test("Club Spotlight (Book of the Month & Announcements): signed-in read, strictly verified admin write", async () => {
  const ADMIN_EMAIL = "omerfaruktopaloglu38@gmail.com";
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const adminDb = testEnv.authenticatedContext("admin_1", { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const spoofAdminDb = testEnv.authenticatedContext("spoof_1", { email: ADMIN_EMAIL, email_verified: false }).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  const validSpotlight = {
    bookId: "OL45804W",
    bookTitle: "Kürk Mantolu Madonna",
    bookAuthor: "Sabahattin Ali",
    coverUrl: "https://covers.openlibrary.org/b/id/12345-L.jpg",
    announcementTitle: "Ocak Ayı Kulüp Kitabımız",
    announcementBody: "Bu ay hep birlikte 15.000 sayfa okuyoruz!",
    clubMonthlyPageGoal: 15000,
    monthLabel: "Ocak 2027",
    updatedByUid: "admin_1",
    updatedAt: now,
  };

  // Regular user and unverified spoofed admin CANNOT write
  await assertFails(
    aliceDb.collection("clubSpotlight").doc("current").set({
      ...validSpotlight,
      updatedByUid: ALICE_UID,
    })
  );
  await assertFails(
    spoofAdminDb.collection("clubSpotlight").doc("current").set({
      ...validSpotlight,
      updatedByUid: "spoof_1",
    })
  );

  // Verified admin succeeds
  await assertSucceeds(adminDb.collection("clubSpotlight").doc("current").set(validSpotlight));

  // Signed-in members can read; unauthenticated denied
  await assertSucceeds(aliceDb.collection("clubSpotlight").doc("current").get());
  await assertFails(unauthDb.collection("clubSpotlight").doc("current").get());
});

test("Club Book Polls, Group Marathons, Blind Book Packs, Community Quote Wall & Weekly Discussions", async () => {
  const ADMIN_EMAIL = "omerfaruktopaloglu38@gmail.com";
  const CHARLIE_UID = "charlie_789";
  const adminDb = testEnv.authenticatedContext("admin_1", { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const now = new Date(Date.now() - 2000);

  // 1. Club Poll: only admin creates, members cast strictly their own vote
  const pollPayload = {
    title: "Şubat Ayı Kulüp Kitabı Oylaması",
    monthLabel: "Şubat 2027",
    optionTitles: ["Kürk Mantolu Madonna", "Satranç", "1984"],
    optionAuthors: ["Sabahattin Ali", "Stefan Zweig", "George Orwell"],
    optionBookIds: ["b1", "b2", "b3"],
    optionCoverUrls: ["", "", ""],
    votes: {},
    status: "open",
    createdByUid: "admin_1",
    createdAt: now,
    updatedAt: now,
  };
  await assertFails(aliceDb.collection("clubPolls").doc("poll_1").set({ ...pollPayload, createdByUid: ALICE_UID }));
  await assertSucceeds(adminDb.collection("clubPolls").doc("poll_1").set(pollPayload));
  await assertSucceeds(aliceDb.collection("clubPolls").doc("poll_1").update({
    [`votes.${ALICE_UID}`]: 1,
    updatedAt: new Date(Date.now() - 500),
  }));
  // Bob cannot overwrite Alice's vote
  await assertFails(bobDb.collection("clubPolls").doc("poll_1").update({
    [`votes.${ALICE_UID}`]: 0,
    updatedAt: new Date(Date.now() - 400),
  }));

  // 2. Group Marathon: each member updates strictly their own contribution
  await assertSucceeds(aliceDb.collection("clubMarathons").doc("mar_1").set({
    title: "Haftalık 2500 Sayfa Maratonu",
    description: "Hep birlikte bu hafta 2500 sayfaya ulaşalım!",
    targetPages: 2500,
    startDateIso: "2027-01-01",
    endDateIso: "2027-01-08",
    creatorUid: ALICE_UID,
    creatorName: "Ayşe",
    contributions: { [ALICE_UID]: 120 },
    participantNames: { [ALICE_UID]: "Ayşe" },
    status: "active",
    visibility: "public",
    createdAt: now,
    updatedAt: now,
  }));
  await assertSucceeds(bobDb.collection("clubMarathons").doc("mar_1").update({
    [`contributions.${BOB_UID}`]: 85,
    [`participantNames.${BOB_UID}`]: "Mehmet",
    updatedAt: new Date(Date.now() - 300),
  }));
  await assertFails(bobDb.collection("clubMarathons").doc("mar_1").update({
    [`contributions.${ALICE_UID}`]: 9999,
    updatedAt: new Date(Date.now() - 200),
  }));

  // 3. Blind Date Book Pack: strictly 2 participants, only recipient can unwrap
  await assertSucceeds(aliceDb.collection("blindBookPacks").doc("pack_1").set({
    memberUids: [ALICE_UID, BOB_UID],
    fromUserId: ALICE_UID,
    fromUserName: "Ayşe",
    toUserId: BOB_UID,
    toUserName: "Mehmet",
    clueMoods: ["Düşündürücü", "Duygusal"],
    clueHint: "Berlin'de bir sanat galerisinde başlayan unutulmaz bir hikaye...",
    bookId: "OL45804W",
    bookTitle: "Kürk Mantolu Madonna",
    bookAuthor: "Sabahattin Ali",
    opened: false,
    createdAt: now,
    updatedAt: now,
  }));
  await assertFails(charlieDb.collection("blindBookPacks").doc("pack_1").get());
  await assertFails(aliceDb.collection("blindBookPacks").doc("pack_1").update({ opened: true, updatedAt: new Date(Date.now() - 100) }));
  await assertSucceeds(bobDb.collection("blindBookPacks").doc("pack_1").update({ opened: true, updatedAt: new Date(Date.now() - 100) }));

  // 4. Community Quote Wall: signed-in create/like, non-admin cannot mark official curated
  await assertFails(aliceDb.collection("clubQuotes").doc("cq_bad").set({
    userId: ALICE_UID,
    userName: "Ayşe",
    bookId: "OL45804W",
    bookTitle: "Kürk Mantolu Madonna",
    bookAuthor: "Sabahattin Ali",
    text: "Harika bir alıntı metni.",
    themeKey: "night",
    likedByUids: [],
    isOfficialCurated: true,
    visibility: "public",
    createdAt: now,
    updatedAt: now,
  }));
  await assertSucceeds(aliceDb.collection("clubQuotes").doc("cq_1").set({
    userId: ALICE_UID,
    userName: "Ayşe",
    bookId: "OL45804W",
    bookTitle: "Kürk Mantolu Madonna",
    bookAuthor: "Sabahattin Ali",
    text: "Tesadüf seni önüme çıkarmasaydı, gene aynı şekilde yaşayıp gidecektim.",
    themeKey: "night",
    likedByUids: [],
    isOfficialCurated: false,
    visibility: "public",
    createdAt: now,
    updatedAt: now,
  }));
  await assertSucceeds(bobDb.collection("clubQuotes").doc("cq_1").update({
    likedByUids: [BOB_UID],
    updatedAt: new Date(Date.now() - 100),
  }));

  // 5. Weekly Admin Discussion + Member Replies
  await assertFails(aliceDb.collection("clubDiscussions").doc("disc_1").set({
    questionTitle: "Haftanın Sorusu",
    questionPrompt: "En sevdiğiniz son?",
    weekLabel: "1. Hafta",
    createdByUid: ALICE_UID,
    status: "open",
    visibility: "public",
    createdAt: now,
    updatedAt: now,
  }));
  await assertSucceeds(adminDb.collection("clubDiscussions").doc("disc_1").set({
    questionTitle: "Sizi en çok etkileyen kitap sonu hangisi?",
    questionPrompt: "Spoiler vermeden kitabın adını ve hissettirdiklerini paylaşın.",
    weekLabel: "Ocak 2027",
    createdByUid: "admin_1",
    status: "open",
    visibility: "public",
    createdAt: now,
    updatedAt: now,
  }));
  await assertSucceeds(aliceDb.collection("clubDiscussions").doc("disc_1").collection("replies").doc("rep_1").set({
    userId: ALICE_UID,
    userName: "Ayşe",
    text: "Kürk Mantolu Madonna'nın son sayfaları hâlâ aklımda!",
    createdAt: now,
  }));
});

test("Mutual friendships: pending request, recipient-only accept, stranger isolation, and unfriend", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext("charlie_789").firestore();
  const now = new Date(Date.now() - 2000);
  const pairId = `${ALICE_UID}_${BOB_UID}`;

  // Cannot create directly as accepted (must start pending)
  await assertFails(
    aliceDb.collection("friendships").doc(pairId).set({
      memberUids: [ALICE_UID, BOB_UID],
      requesterUid: ALICE_UID,
      requesterName: "Ayşe",
      recipientUid: BOB_UID,
      recipientName: "Mehmet",
      status: "accepted",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice sends pending request to Bob
  await assertSucceeds(
    aliceDb.collection("friendships").doc(pairId).set({
      memberUids: [ALICE_UID, BOB_UID],
      requesterUid: ALICE_UID,
      requesterName: "Ayşe",
      requesterCode: "NYT-AAAA",
      recipientUid: BOB_UID,
      recipientName: "Mehmet",
      recipientCode: "NYT-BBBB",
      status: "pending",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Both Alice & Bob can list their own friendships; Charlie cannot read or list
  await assertSucceeds(aliceDb.collection("friendships").where("memberUids", "array-contains", ALICE_UID).get());
  await assertSucceeds(bobDb.collection("friendships").where("memberUids", "array-contains", BOB_UID).get());
  await assertFails(charlieDb.collection("friendships").doc(pairId).get());
  await assertFails(charlieDb.collection("friendships").get());

  // Requester (Alice) CANNOT self-accept her own request
  await assertFails(
    aliceDb.collection("friendships").doc(pairId).update({
      status: "accepted",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Recipient (Bob) CAN accept pending request
  await assertSucceeds(
    bobDb.collection("friendships").doc(pairId).update({
      status: "accepted",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Charlie cannot delete; Alice or Bob can unfriend
  await assertFails(charlieDb.collection("friendships").doc(pairId).delete());
  await assertSucceeds(aliceDb.collection("friendships").doc(pairId).delete());
});

test("Half-star book rating (ratingHalfSteps 0..10): valid accepted, out-of-range denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("books").doc("book_half_star").set({
      userId: ALICE_UID,
      bookId: "book_half_star",
      title: "Satranç",
      author: "Stefan Zweig",
      status: "read",
      rating: 5,
      ratingHalfSteps: 9,
      createdAt: now,
      updatedAt: now,
    })
  );

  // 11 half-steps (5.5 stars) must be rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("books").doc("book_half_star").update({
      ratingHalfSteps: 11,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Admin moderation: delete any club post, review, discussion reply, or buddy-read message", async () => {
  const ADMIN_EMAIL = "omerfaruktopaloglu38@gmail.com";
  const adminDb = testEnv.authenticatedContext("admin_1", { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const now = new Date(Date.now() - 2000);

  // Alice creates a review, club activity, recommendation, club quote, discussion reply, and buddy read message
  await assertSucceeds(
    aliceDb.collection("bookReviews").doc("rev_mod_1").set({
      userId: ALICE_UID,
      bookId: "OL45804W",
      bookTitle: "Kürk Mantolu Madonna",
      bookAuthor: "Sabahattin Ali",
      authorName: "Ayşe",
      rating: 5,
      comment: "Çok etkileyici bir roman.",
      spoiler: false,
      visibility: "public",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("clubActivities").doc("act_mod_1").set({
      userId: ALICE_UID,
      userName: "Ayşe",
      activityType: "finished_book",
      bookTitle: "Kürk Mantolu Madonna",
      visibility: "public",
      createdAt: now,
    })
  );
  await assertSucceeds(
    adminDb.collection("clubDiscussions").doc("disc_mod_1").set({
      questionTitle: "Haftalık Tartışma",
      questionPrompt: "Görüşleriniz?",
      weekLabel: "Ocak 2027",
      createdByUid: "admin_1",
      status: "open",
      visibility: "public",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("clubDiscussions").doc("disc_mod_1").collection("replies").doc("rep_mod_1").set({
      userId: ALICE_UID,
      userName: "Ayşe",
      text: "Silinecek örnek mesaj",
      createdAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("buddyReads").doc("br_mod_1").set({
      memberUids: [ALICE_UID, BOB_UID],
      creatorUid: ALICE_UID,
      partnerUid: BOB_UID,
      creatorName: "Ayşe",
      partnerName: "Mehmet",
      bookId: "OL45804W",
      bookTitle: "Kürk Mantolu Madonna",
      bookAuthor: "Sabahattin Ali",
      creatorPage: 10,
      partnerPage: 10,
      status: "active",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("buddyReads").doc("br_mod_1").collection("notes").doc("note_mod_1").set({
      memberUids: [ALICE_UID, BOB_UID],
      authorUid: ALICE_UID,
      authorName: "Ayşe",
      pageNumber: 12,
      text: "Ortak okuma mesajı",
      createdAt: now,
    })
  );

  // Regular user Bob CANNOT delete Alice's review, activity, discussion reply, or buddy note
  await assertFails(bobDb.collection("bookReviews").doc("rev_mod_1").delete());
  await assertFails(bobDb.collection("clubActivities").doc("act_mod_1").delete());
  await assertFails(bobDb.collection("clubDiscussions").doc("disc_mod_1").collection("replies").doc("rep_mod_1").delete());
  await assertFails(bobDb.collection("buddyReads").doc("br_mod_1").collection("notes").doc("note_mod_1").delete());

  // Admin CAN read buddy read notes and delete all of Alice's messages/posts
  await assertSucceeds(adminDb.collection("buddyReads").doc("br_mod_1").collection("notes").get());
  await assertSucceeds(adminDb.collection("bookReviews").doc("rev_mod_1").delete());
  await assertSucceeds(adminDb.collection("clubActivities").doc("act_mod_1").delete());
  await assertSucceeds(adminDb.collection("clubDiscussions").doc("disc_mod_1").collection("replies").doc("rep_mod_1").delete());
  await assertSucceeds(adminDb.collection("buddyReads").doc("br_mod_1").collection("notes").doc("note_mod_1").delete());
  await assertSucceeds(adminDb.collection("clubDiscussions").doc("disc_mod_1").delete());
});

test("Admin ban power: /bannedUsers registry, self-ban blocked, banned user blocked from social writes, unban restores access", async () => {
  const ADMIN_EMAIL = "omerfaruktopaloglu38@gmail.com";
  const adminDb = testEnv.authenticatedContext("admin_1", { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const spoofAdminDb = testEnv.authenticatedContext("spoof_1", { email: ADMIN_EMAIL, email_verified: false }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const now = new Date(Date.now() - 2000);

  // Regular user & spoofed admin CANNOT ban anyone
  await assertFails(
    aliceDb.collection("bannedUsers").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Mehmet",
      reason: "Test",
      bannedByUid: ALICE_UID,
      createdAt: now,
    })
  );
  await assertFails(
    spoofAdminDb.collection("bannedUsers").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Mehmet",
      reason: "Test",
      bannedByUid: "spoof_1",
      createdAt: now,
    })
  );

  // Admin CANNOT self-ban
  await assertFails(
    adminDb.collection("bannedUsers").doc("admin_1").set({
      userId: "admin_1",
      displayName: "Admin",
      reason: "Self ban",
      bannedByUid: "admin_1",
      createdAt: now,
    })
  );

  // Admin bans Bob
  await assertSucceeds(
    adminDb.collection("bannedUsers").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Mehmet",
      email: "bob@example.com",
      reason: "Topluluk kuralları ihlali",
      bannedByUid: "admin_1",
      createdAt: now,
    })
  );

  // Bob can read his own ban status, Alice cannot read Bob's ban status or list bannedUsers, Admin can list
  await assertSucceeds(bobDb.collection("bannedUsers").doc(BOB_UID).get());
  await assertFails(aliceDb.collection("bannedUsers").doc(BOB_UID).get());
  await assertFails(aliceDb.collection("bannedUsers").get());
  await assertSucceeds(adminDb.collection("bannedUsers").get());

  // Banned Bob is BLOCKED server-side from creating club activities, reviews, quotes, replies, or friend requests
  await assertFails(
    bobDb.collection("clubActivities").doc("bob_banned_act").set({
      userId: BOB_UID,
      userName: "Mehmet",
      activityType: "finished_book",
      visibility: "public",
      createdAt: now,
    })
  );
  await assertFails(
    bobDb.collection("bookReviews").doc("bob_banned_rev").set({
      userId: BOB_UID,
      bookId: "OL45804W",
      bookTitle: "Kürk Mantolu Madonna",
      bookAuthor: "Sabahattin Ali",
      authorName: "Mehmet",
      rating: 4,
      comment: "Spam mesajı",
      spoiler: false,
      visibility: "public",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    bobDb.collection("clubQuotes").doc("bob_banned_q").set({
      userId: BOB_UID,
      userName: "Mehmet",
      bookId: "OL45804W",
      bookTitle: "Kürk Mantolu Madonna",
      bookAuthor: "Sabahattin Ali",
      text: "Banlı kullanıcı alıntısı.",
      themeKey: "night",
      likedByUids: [],
      isOfficialCurated: false,
      visibility: "public",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    bobDb.collection("friendships").doc(`${ALICE_UID}_${BOB_UID}`).set({
      memberUids: [ALICE_UID, BOB_UID],
      requesterUid: BOB_UID,
      requesterName: "Mehmet",
      recipientUid: ALICE_UID,
      recipientName: "Ayşe",
      status: "pending",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob CANNOT unban himself; Admin CAN unban Bob
  await assertFails(bobDb.collection("bannedUsers").doc(BOB_UID).delete());
  await assertSucceeds(adminDb.collection("bannedUsers").doc(BOB_UID).delete());

  // After unban, Bob can post again
  await assertSucceeds(
    bobDb.collection("clubActivities").doc("bob_restored_act").set({
      userId: BOB_UID,
      userName: "Mehmet",
      activityType: "finished_book",
      visibility: "public",
      createdAt: now,
    })
  );
});








