/**
 * cleanupDeletedUser: removes the data a user leaves behind when their Firebase Auth
 * account is deleted, whether from the app (Profile → Delete Account) or by hand in the
 * console after an email request.
 *
 * The app only deletes the Auth user and its `FFA/{buildType}/users/{uid}` document.
 * For every build type under `FFA/` (release, debug), this also:
 *   - deletes the user document (again, in case the app could not) and its username claim;
 *   - removes the user from every group they belong to and deletes their entries in each
 *     group's `movieStatuses`;
 *   - hands groups they owned to another member, or deletes the group, its statuses and
 *     its Storage image when nobody else is left;
 * and deletes the AI assistant usage counter at `users/{uid}` (root).
 *
 * The privacy policy promises this cleanup within 30 days; running it on the Auth delete
 * event makes it immediate. Every step is idempotent, so a retry is harmless.
 */
import * as functions from "firebase-functions/v1";
import * as admin from "firebase-admin";

if (admin.apps.length === 0) admin.initializeApp();

const ROOT_COLLECTION = "FFA";

export const cleanupDeletedUser = functions
  .region("europe-west2")
  .auth.user()
  .onDelete(async (user) => {
    const uid = user.uid;
    const summary = await deleteUserData(admin.firestore(), uid);
    console.info("Cleaned up data of deleted user", {uid, ...summary});
  });

export interface CleanupSummary {
  buildTypes: string[];
  groupsLeft: number;
  groupsTransferred: number;
  groupsDeleted: number;
  statusesDeleted: number;
  usernamesReleased: number;
}

/** Exported separately so it can be run against the emulator or by hand. */
export async function deleteUserData(
  db: admin.firestore.Firestore,
  uid: string,
): Promise<CleanupSummary> {
  const summary: CleanupSummary = {
    buildTypes: [],
    groupsLeft: 0,
    groupsTransferred: 0,
    groupsDeleted: 0,
    statusesDeleted: 0,
    usernamesReleased: 0,
  };

  // listDocuments also returns build types that only exist as a path to subcollections.
  const buildTypes = await db.collection(ROOT_COLLECTION).listDocuments();
  for (const buildTypeRef of buildTypes) {
    summary.buildTypes.push(buildTypeRef.id);
    await cleanBuildType(db, buildTypeRef, uid, summary);
  }

  // AI assistant usage counter (users/{uid}/chat_usage/{yyyy-mm}, see chatComplete.ts).
  await db.recursiveDelete(db.collection("users").doc(uid));

  return summary;
}

async function cleanBuildType(
  db: admin.firestore.Firestore,
  root: admin.firestore.DocumentReference,
  uid: string,
  summary: CleanupSummary,
): Promise<void> {
  await db.recursiveDelete(root.collection("users").doc(uid));

  const usernames = await root.collection("usernames").where("userId", "==", uid).get();
  for (const claim of usernames.docs) {
    await claim.ref.delete();
    summary.usernamesReleased++;
  }

  const groups = await root.collection("groups").where("users", "array-contains", uid).get();
  for (const group of groups.docs) {
    const members: string[] = (group.get("users") as string[] | undefined) ?? [];
    const remaining = members.filter((member) => member !== uid);

    if (remaining.length === 0) {
      await db.recursiveDelete(group.ref);
      await deleteGroupImage(root.id, group.id);
      summary.groupsDeleted++;
      continue;
    }

    const statuses = await group.ref.collection("movieStatuses").where("userId", "==", uid).get();
    for (const status of statuses.docs) {
      await status.ref.delete();
      summary.statusesDeleted++;
    }

    const update: Record<string, unknown> = {
      users: remaining,
      lastUpdated: Date.now(),
    };
    if (group.get("ownerId") === uid) {
      update.ownerId = remaining[0];
      summary.groupsTransferred++;
    }
    await group.ref.update(update);
    summary.groupsLeft++;
  }
}

async function deleteGroupImage(buildType: string, groupId: string): Promise<void> {
  // Same path as FirebaseStorageDatasource.uploadGroupImage in the app.
  const path = `${ROOT_COLLECTION}/${buildType}/groupImages/${groupId}.jpg`;
  try {
    await admin.storage().bucket().file(path).delete({ignoreNotFound: true});
  } catch (err) {
    // A missing bucket or permission problem must not block the Firestore cleanup.
    console.warn("Could not delete group image", {path, err});
  }
}
