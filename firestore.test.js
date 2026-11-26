const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";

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

function pastDate(msOffset = 5000) {
  return new Date(Date.now() - msOffset);
}

test("Unauthenticated user: cannot read or write profiles, videos, or conversations", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").where("discoverable", "==", true).get());
  await assertFails(unauthDb.collection("videos").where("visibility", "==", "public").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "alice_creates",
      displayName: "Alice",
      followersCount: 0,
      followingCount: 0,
      likesReceivedCount: 0,
      privateAccount: false,
      allowMessages: true,
      allowComments: true,
      discoverable: true,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("User profiles & private PII isolation: owner writes succeed, cross-user PII & profile hijack fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "alice_reels",
      displayName: "Alice Creator",
      bio: "Filmmaker",
      avatarUrl: "",
      followersCount: 0,
      followingCount: 0,
      likesReceivedCount: 0,
      privateAccount: false,
      allowMessages: true,
      allowComments: true,
      discoverable: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Private PII doc
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("private").doc("account").set({
      userId: ALICE_UID,
      email: "alice@example.com",
      blockedUserIds: [],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob can read Alice's public discoverable profile, NOT her private PII
  await assertSucceeds(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("private").doc("account").get());

  // Bob cannot hijack Alice's profile displayName
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hacked",
      updatedAt: pastDate(1000),
    })
  );

  // Unfiltered users list fails
  await assertFails(bobDb.collection("users").get());
  // Discoverable query succeeds
  await assertSucceeds(bobDb.collection("users").where("discoverable", "==", true).get());

  // Owner updates PFP with compressed JPEG data URI
  const validDataUriAvatar = "data:image/jpeg;base64," + "A".repeat(12000);
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      avatarUrl: validDataUriAvatar,
      updatedAt: pastDate(600),
    })
  );

  // Reject oversized avatarUrl (> 80000 chars)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      avatarUrl: "data:image/jpeg;base64," + "A".repeat(85000),
      updatedAt: pastDate(550),
    })
  );

  // Owner updates banner + social links (YouTube, Facebook, Instagram, Twitter, Website)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      bannerUrl: "file:///data/user/0/com.aistudio.upreel.kxmvqr/files/banners/banner_1.mp4",
      bannerMediaType: "video",
      websiteUrl: "https://alice.studio",
      youtubeHandle: "@AliceCreates",
      facebookHandle: "alice.creates",
      instagramHandle: "@alice_reels",
      twitterHandle: "@alice_x",
      updatedAt: pastDate(500),
    })
  );

  // Reject invalid bannerMediaType
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      bannerMediaType: "audio",
      updatedAt: pastDate(200),
    })
  );
});

test("ShortVideo lifecycle: create, public feed query, like/view counter updates, comment & reply", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(10000);

  // Create ShortVideo (no @DocumentId `id` field) including thumbnailUrl, title, musicUrl
  await assertSucceeds(
    aliceDb.collection("videos").doc("vid_1").set({
      creatorId: ALICE_UID,
      creatorUsername: "alice_reels",
      creatorDisplayName: "Alice Creator",
      creatorAvatarUrl: "data:image/jpeg;base64," + "B".repeat(8000),
      videoUrl: "https://example.com/reel1.mp4",
      thumbnailUrl: "data:image/jpeg;base64," + "C".repeat(10000),
      title: "Midnight Skyline",
      caption: "Neon city nights #upreel #night",
      hashtags: ["upreel", "night"],
      musicTitle: "My Synth Anthem",
      musicArtist: "Alice",
      musicUrl: "file:///data/user/0/com.aistudio.upreel.kxmvqr/files/songs/song_1.m4a",
      filterName: "Neon",
      overlayText: "Late Night",
      overlayColorHex: "#FF2D55",
      trimStartMs: 0,
      trimEndMs: 15000,
      durationMs: 15000,
      likesCount: 0,
      commentsCount: 0,
      viewsCount: 0,
      sharesCount: 0,
      visibility: "public",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Owner can sync creatorAvatarUrl when their PFP changes; non-owner cannot
  await assertSucceeds(
    aliceDb.collection("videos").doc("vid_1").update({
      creatorAvatarUrl: "data:image/jpeg;base64," + "D".repeat(6000),
      updatedAt: pastDate(5000),
    })
  );
  await assertFails(
    bobDb.collection("videos").doc("vid_1").update({
      creatorAvatarUrl: "data:image/jpeg;base64,fake",
      updatedAt: pastDate(4000),
    })
  );

  // Public query succeeds; unfiltered query fails
  await assertSucceeds(bobDb.collection("videos").where("visibility", "==", "public").get());
  await assertFails(bobDb.collection("videos").get());

  // Bob likes vid_1 (+1) and adds to his liked_videos
  await assertSucceeds(
    bobDb.collection("videos").doc("vid_1").update({
      likesCount: 1,
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).collection("liked_videos").doc("vid_1").set({
      userId: BOB_UID,
      videoId: "vid_1",
      createdAt: pastDate(1000),
    })
  );

  // Bob reposts vid_1 (+1 sharesCount) and adds to his reposts; Alice cannot write Bob's reposts
  await assertSucceeds(
    bobDb.collection("videos").doc("vid_1").update({
      sharesCount: 1,
      updatedAt: pastDate(950),
    })
  );
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).collection("reposts").doc("vid_1").set({
      userId: BOB_UID,
      videoId: "vid_1",
      createdAt: pastDate(950),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("reposts").doc("vid_hack").set({
      userId: BOB_UID,
      videoId: "vid_hack",
      createdAt: pastDate(900),
    })
  );

  // Reject jumping likesCount by +50
  await assertFails(
    bobDb.collection("videos").doc("vid_1").update({
      likesCount: 51,
      updatedAt: pastDate(500),
    })
  );

  // Reject Bob editing Alice's caption or deleting Alice's video
  await assertFails(
    bobDb.collection("videos").doc("vid_1").update({
      caption: "Hijacked",
      updatedAt: pastDate(500),
    })
  );
  await assertFails(bobDb.collection("videos").doc("vid_1").delete());

  // Bob adds a comment
  await assertSucceeds(
    bobDb.collection("videos").doc("vid_1").collection("comments").doc("c_1").set({
      videoId: "vid_1",
      authorId: BOB_UID,
      authorUsername: "bob_cuts",
      authorAvatarUrl: "",
      text: "Awesome shot!",
      mediaUrl: "",
      mediaType: "",
      parentCommentId: "",
      likesCount: 0,
      visibility: "public",
      createdAt: pastDate(1000),
      updatedAt: pastDate(1000),
    })
  );

  // Bob posts a GIF-only comment (empty text allowed when mediaUrl present)
  await assertSucceeds(
    bobDb.collection("videos").doc("vid_1").collection("comments").doc("c_gif").set({
      videoId: "vid_1",
      authorId: BOB_UID,
      authorUsername: "bob_cuts",
      authorAvatarUrl: "",
      text: "",
      mediaUrl: "https://media.giphy.com/media/123/giphy.gif",
      mediaType: "gif",
      parentCommentId: "",
      likesCount: 0,
      visibility: "public",
      createdAt: pastDate(900),
      updatedAt: pastDate(900),
    })
  );

  // Reject empty comment with no media
  await assertFails(
    bobDb.collection("videos").doc("vid_1").collection("comments").doc("c_empty").set({
      videoId: "vid_1",
      authorId: BOB_UID,
      authorUsername: "bob_cuts",
      authorAvatarUrl: "",
      text: "",
      mediaUrl: "",
      mediaType: "",
      parentCommentId: "",
      likesCount: 0,
      visibility: "public",
      createdAt: pastDate(900),
      updatedAt: pastDate(900),
    })
  );

  // Alice likes Bob's comment (+1) and records liked_comments ref; Bob cannot write Alice's liked_comments
  await assertSucceeds(
    aliceDb.collection("videos").doc("vid_1").collection("comments").doc("c_1").update({
      likesCount: 1,
      updatedAt: pastDate(500),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("liked_comments").doc("c_1").set({
      userId: ALICE_UID,
      commentId: "c_1",
      videoId: "vid_1",
      createdAt: pastDate(500),
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("liked_comments").doc("c_gif").set({
      userId: BOB_UID,
      commentId: "c_gif",
      videoId: "vid_1",
      createdAt: pastDate(500),
    })
  );

  // Filtered comment list succeeds
  await assertSucceeds(
    aliceDb.collection("videos").doc("vid_1").collection("comments").where("visibility", "==", "public").get()
  );
});

test("Notifications, Follows, Conversations & Direct Messages security", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext("charlie_789").firestore();
  const ts = pastDate(10000);

  // Bob creates notification for Alice
  await assertSucceeds(
    bobDb.collection("users").doc(ALICE_UID).collection("notifications").doc("n_1").set({
      recipientId: ALICE_UID,
      actorId: BOB_UID,
      actorUsername: "bob_cuts",
      actorAvatarUrl: "",
      type: "follow",
      videoId: "",
      messagePreview: "started following you",
      read: false,
      createdAt: ts,
    })
  );

  // Charlie cannot read Alice's notifications
  await assertFails(charlieDb.collection("users").doc(ALICE_UID).collection("notifications").get());
  // Alice can read & mark read
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("notifications").get());
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notifications").doc("n_1").update({ read: true })
  );

  // Conversation between Alice and Bob
  const convId = `${ALICE_UID}_${BOB_UID}`;
  await assertSucceeds(
    aliceDb.collection("conversations").doc(convId).set({
      participantIds: [ALICE_UID, BOB_UID],
      participantAId: ALICE_UID,
      participantAName: "Alice",
      participantAAvatar: "",
      participantBId: BOB_UID,
      participantBName: "Bob",
      participantBAvatar: "",
      lastMessageText: "Hey!",
      lastSenderId: ALICE_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("conversations").doc(convId).collection("messages").doc("m_1").set({
      conversationId: convId,
      senderId: ALICE_UID,
      participantIds: [ALICE_UID, BOB_UID],
      text: "Hey Bob, loved your reel!",
      sharedVideoId: "",
      createdAt: ts,
    })
  );

  // Charlie cannot read conversation or Alice's messages
  await assertFails(charlieDb.collection("conversations").doc(convId).get());
  await assertFails(
    charlieDb.collection("conversations").doc(convId).collection("messages").get()
  );
  await assertFails(
    charlieDb.collection("conversations").doc(convId).collection("messages").where("participantIds", "array-contains", ALICE_UID).get()
  );
  // Bob can query conversations and messages
  await assertSucceeds(bobDb.collection("conversations").where("participantIds", "array-contains", BOB_UID).get());
  await assertSucceeds(
    bobDb.collection("conversations").doc(convId).collection("messages").where("participantIds", "array-contains", BOB_UID).get()
  );
});
