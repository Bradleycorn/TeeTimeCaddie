// Cloud Storage security rules tests for player avatars, which live at
// players/{playerId}/avatar.jpg.
//
// Run from firebase/:
//   firebase emulators:exec --only firestore,storage "npm --prefix rules-tests test"

import { readFileSync } from 'node:fs';
import { after, before, beforeEach, describe, test } from 'node:test';
import {
  assertFails,
  assertSucceeds,
  initializeTestEnvironment,
} from '@firebase/rules-unit-testing';
import { deleteObject, getBytes, ref, uploadBytes } from 'firebase/storage';

const BRAD = 'brad-uid';
const DANA = 'dana-uid';

const JPEG = { contentType: 'image/jpeg' };
const PHOTO = new Uint8Array([0xff, 0xd8, 0xff, 0xe0]);

let env;

before(async () => {
  env = await initializeTestEnvironment({
    projectId: 'demo-ttc-rules',
    storage: { rules: readFileSync(new URL('../storage.rules', import.meta.url), 'utf8') },
  });
});

after(async () => {
  await env.cleanup();
});

// Brad starts with no avatar and Dana with one. (clearStorage() only lists the bucket's root, so
// it can't clear files under players/.)
beforeEach(async () => {
  await env.withSecurityRulesDisabled(async (context) => {
    const storage = context.storage();
    await deleteObject(ref(storage, `players/${BRAD}/avatar.jpg`)).catch(() => {});
    await uploadBytes(ref(storage, `players/${DANA}/avatar.jpg`), PHOTO, JPEG);
  });
});

const signedIn = (uid) => env.authenticatedContext(uid).storage();
const signedOut = () => env.unauthenticatedContext().storage();

const avatar = (storage, playerId) => ref(storage, `players/${playerId}/avatar.jpg`);

describe("writing a player's own avatar", () => {
  test('allows uploading it', async () => {
    await assertSucceeds(uploadBytes(avatar(signedIn(BRAD), BRAD), PHOTO, JPEG));
  });

  test('allows overwriting it', async () => {
    await assertSucceeds(uploadBytes(avatar(signedIn(DANA), DANA), PHOTO, JPEG));
  });

  test('allows deleting it', async () => {
    await assertSucceeds(deleteObject(avatar(signedIn(DANA), DANA)));
  });

  test('denies a content type other than image/jpeg', async () => {
    await assertFails(uploadBytes(avatar(signedIn(BRAD), BRAD), PHOTO, { contentType: 'image/png' }));
  });

  test('denies a file of 5 MB or more', async () => {
    const tooBig = new Uint8Array(5 * 1024 * 1024);
    await assertFails(uploadBytes(avatar(signedIn(BRAD), BRAD), tooBig, JPEG));
  });
});

describe("other files in a player's folder", () => {
  test('denies uploading any other file name', async () => {
    const other = ref(signedIn(BRAD), `players/${BRAD}/other.jpg`);
    await assertFails(uploadBytes(other, PHOTO, JPEG));
  });

  test('denies uploading into a subfolder', async () => {
    const nested = ref(signedIn(BRAD), `players/${BRAD}/old/avatar.jpg`);
    await assertFails(uploadBytes(nested, PHOTO, JPEG));
  });
});

describe("another player's avatar", () => {
  test('denies overwriting it', async () => {
    await assertFails(uploadBytes(avatar(signedIn(BRAD), DANA), PHOTO, JPEG));
  });

  test('denies deleting it', async () => {
    await assertFails(deleteObject(avatar(signedIn(BRAD), DANA)));
  });

  test('denies uploading it when signed out', async () => {
    await assertFails(uploadBytes(avatar(signedOut(), BRAD), PHOTO, JPEG));
  });
});

describe('reading an avatar', () => {
  test("allows a signed-in player to read another player's avatar", async () => {
    await assertSucceeds(getBytes(avatar(signedIn(BRAD), DANA)));
  });

  test('allows reading an avatar when signed out', async () => {
    await assertSucceeds(getBytes(avatar(signedOut(), DANA)));
  });
});
