// Firestore security rules tests for reading the `players` collection: getting a profile by id,
// and sign-up's phone-uniqueness query.
//
// Run from firebase/:
//   firebase emulators:exec --only firestore,storage "npm --prefix rules-tests test"

import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { after, before, beforeEach, describe, test } from 'node:test';
import {
  assertFails,
  assertSucceeds,
  initializeTestEnvironment,
} from '@firebase/rules-unit-testing';
import { collection, doc, getDoc, getDocs, limit, query, setDoc, where } from 'firebase/firestore';

const BRAD = 'brad-uid';
const DANA = 'dana-uid';
const DANA_PHONE = '5025552345';

let env;

before(async () => {
  env = await initializeTestEnvironment({
    projectId: 'demo-ttc-rules',
    firestore: { rules: readFileSync(new URL('../firestore.rules', import.meta.url), 'utf8') },
  });
});

after(async () => {
  await env.cleanup();
});

beforeEach(async () => {
  await env.clearFirestore();
  await env.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await setDoc(doc(db, 'players', BRAD), {
      name: 'Brad Ball', email: 'brad@golf.app', phone: '5025551234',
    });
    await setDoc(doc(db, 'players', DANA), {
      name: 'Dana Park', email: 'dana@golf.app', phone: DANA_PHONE,
    });
  });
});

const signedIn = (uid) => env.authenticatedContext(uid).firestore();
const signedOut = () => env.unauthenticatedContext().firestore();

const byPhone = (db, phone, max) =>
  query(collection(db, 'players'), where('phone', '==', phone), limit(max));

describe('getting a player profile', () => {
  test('allows a player to get their own profile', async () => {
    await assertSucceeds(getDoc(doc(signedIn(BRAD), 'players', BRAD)));
  });

  test("denies getting another player's profile", async () => {
    await assertFails(getDoc(doc(signedIn(BRAD), 'players', DANA)));
  });

  test('denies getting a profile when signed out', async () => {
    await assertFails(getDoc(doc(signedOut(), 'players', BRAD)));
  });
});

describe('finding a player by phone', () => {
  test('allows the one-result phone query', async () => {
    const result = await assertSucceeds(getDocs(byPhone(signedIn(BRAD), DANA_PHONE, 1)));
    assert.deepEqual(result.docs.map((d) => d.id), [DANA]);
  });

  test('denies a phone query for more than one result', async () => {
    await assertFails(getDocs(byPhone(signedIn(BRAD), DANA_PHONE, 2)));
  });

  test('denies a phone query with no limit', async () => {
    const db = signedIn(BRAD);
    await assertFails(getDocs(query(collection(db, 'players'), where('phone', '==', DANA_PHONE))));
  });
});
