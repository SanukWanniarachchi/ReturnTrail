// ReturnTrail demo helper (Node 18+, no dependencies).
//
//   node scripts/demo-data.mjs seed      create demo students and reports (fictional data)
//   node scripts/demo-data.mjs journey   run the full lost -> match -> contact -> handover
//                                        flow on throwaway items and check every step
//
// Needs the three services running: Reports 8081, Matching 8082, Recovery 8083.
// Override with REPORTS_URL, MATCHING_URL, RECOVERY_URL if needed.
import { deflateSync } from 'node:zlib';

const REPORTS = process.env.REPORTS_URL ?? 'http://localhost:8081';
const MATCHING = process.env.MATCHING_URL ?? 'http://localhost:8082';
const RECOVERY = process.env.RECOVERY_URL ?? 'http://localhost:8083';
const PASSWORD = 'Demo@1234';

const STUDENTS = [
  { studentId: '10001', displayName: 'Nimal Perera', who: 'finder' },
  { studentId: '10002', displayName: 'Sara Fernando', who: 'owner' },
  { studentId: '10003', displayName: 'Kasun Silva', who: 'other' },
];

// ---------- tiny helpers ----------
let failures = 0;
const ok = (cond, label, extra = '') => {
  if (!cond) failures++;
  console.log(`${cond ? 'PASS' : 'FAIL'}  ${label}${extra ? '  -> ' + extra : ''}`);
  return cond;
};

async function call(method, url, { token, json, form } = {}) {
  const headers = {};
  if (token) headers.Authorization = `Bearer ${token}`;
  let body;
  if (json !== undefined) { headers['Content-Type'] = 'application/json'; body = JSON.stringify(json); }
  if (form) body = form;
  const res = await fetch(url, { method, headers, body });
  const text = await res.text();
  let data = null;
  try { data = text ? JSON.parse(text) : null; } catch { data = text; }
  return { status: res.status, data };
}

// A plain coloured PNG, so the feed has something to show without real photos.
function png(width, height, [r, g, b]) {
  const crcTable = [...Array(256)].map((_, n) => { let c = n; for (let k = 0; k < 8; k++) c = c & 1 ? 0xedb88320 ^ (c >>> 1) : c >>> 1; return c >>> 0; });
  const crc = (buf) => { let c = 0xffffffff; for (const x of buf) c = crcTable[(c ^ x) & 255] ^ (c >>> 8); return (c ^ 0xffffffff) >>> 0; };
  const chunk = (type, data) => {
    const t = Buffer.from(type); const len = Buffer.alloc(4); len.writeUInt32BE(data.length);
    const c = Buffer.alloc(4); c.writeUInt32BE(crc(Buffer.concat([t, data])));
    return Buffer.concat([len, t, data, c]);
  };
  const ihdr = Buffer.alloc(13); ihdr.writeUInt32BE(width, 0); ihdr.writeUInt32BE(height, 4); ihdr[8] = 8; ihdr[9] = 2;
  const row = Buffer.alloc(1 + width * 3);
  for (let x = 0; x < width; x++) { row[1 + x * 3] = r; row[2 + x * 3] = g; row[3 + x * 3] = b; }
  const raw = Buffer.concat(Array.from({ length: height }, (_, y) => {
    const line = Buffer.from(row);
    for (let x = 0; x < width; x++) { const k = 1 + x * 3; const f = 0.75 + 0.25 * (y / height); line[k] = r * f; line[k + 1] = g * f; line[k + 2] = b * f; }
    return line;
  }));
  return Buffer.concat([Buffer.from([137, 80, 78, 71, 13, 10, 26, 10]), chunk('IHDR', ihdr), chunk('IDAT', deflateSync(raw)), chunk('IEND', Buffer.alloc(0))]);
}

async function ensureStudent(s) {
  const reg = await call('POST', `${REPORTS}/api/auth/register`, { json: {
    studentId: s.studentId, displayName: s.displayName,
    studentEmail: `${s.displayName.split(' ')[0].toLowerCase()}${s.studentId}@students.nsbm.ac.lk`,
    password: PASSWORD, confirmPassword: PASSWORD, termsAccepted: true } });
  if (![201, 409].includes(reg.status)) throw new Error(`register ${s.studentId}: ${reg.status} ${JSON.stringify(reg.data)}`);
  const login = await call('POST', `${REPORTS}/api/auth/login`, { json: { studentId: s.studentId, password: PASSWORD } });
  if (login.status !== 200) throw new Error(`login ${s.studentId}: ${login.status} ${JSON.stringify(login.data)}`);
  return { ...s, token: login.data.accessToken, id: login.data.user.id, registerStatus: reg.status };
}

async function uploadPhotos(token, count, rgb) {
  const ids = [];
  for (let i = 0; i < count; i++) {
    const form = new FormData();
    const shade = rgb.map((c) => Math.min(255, c + i * 25));
    form.append('file', new Blob([png(480, 360, shade)], { type: 'image/png' }), `photo-${i + 1}.png`);
    const res = await call('POST', `${REPORTS}/api/reports/photos`, { token, form });
    if (res.status !== 201) throw new Error(`photo upload: ${res.status} ${JSON.stringify(res.data)}`);
    ids.push(res.data.photoId);
  }
  return ids;
}

async function createReport(student, r, photoCount = 0, rgb = [60, 110, 150]) {
  const photoIds = photoCount ? await uploadPhotos(student.token, photoCount, rgb) : [];
  return call('POST', `${REPORTS}/api/reports`, { token: student.token, json: {
    itemName: r.itemName, reportType: r.reportType, category: r.category, campusLocation: r.campusLocation,
    occurredAt: r.occurredAt, description: r.description, photoIds } });
}

const hoursAgo = (h) => new Date(Date.now() - h * 3600e3).toISOString();

// ---------- seed ----------
async function seed() {
  const [finder, owner, other] = await Promise.all(STUDENTS.map(ensureStudent));
  console.log('Students ready (password for all: see PASSWORD in this script):');
  for (const s of [finder, owner, other]) console.log(`  ${s.studentId}  ${s.displayName}  (${s.who})`);

  const feed = [
    [other, { itemName: 'Blue water bottle', reportType: 'FOUND', category: 'PERSONAL_ITEMS', campusLocation: 'Library', occurredAt: hoursAgo(30), description: 'Blue steel bottle with a dent on the lid.' }, 2, [40, 90, 170]],
    [other, { itemName: 'Student ID card', reportType: 'FOUND', category: 'STUDENT_ID', campusLocation: 'Canteen', occurredAt: hoursAgo(20), description: 'Student ID card in a clear sleeve.' }, 2, [220, 220, 225]],
    [other, { itemName: 'Grey hoodie', reportType: 'LOST', category: 'CLOTHING', campusLocation: 'Lecture Hall 3', occurredAt: hoursAgo(26), description: 'Grey zip hoodie, size M.' }, 0],
    [other, { itemName: 'Scientific calculator', reportType: 'FOUND', category: 'ELECTRONICS', campusLocation: 'Computing Lab', occurredAt: hoursAgo(8), description: 'Black scientific calculator with a scratched cover.' }, 3, [30, 30, 36]],
    // The demo pair: Sara lost, Nimal found. Left unmatched so the match can be shown live.
    [finder, { itemName: 'Black earbuds', reportType: 'FOUND', category: 'ELECTRONICS', campusLocation: 'Student Centre', occurredAt: hoursAgo(3), description: 'Black wireless earbuds with a small charging case. Found near the entrance.' }, 2, [24, 24, 28]],
    [owner, { itemName: 'Black earbuds', reportType: 'LOST', category: 'ELECTRONICS', campusLocation: 'Student Centre', occurredAt: hoursAgo(4), description: 'Lost my black wireless earbuds with the charging case.' }, 0],
    // Different words for the same kind of item: only the AI matching sees that "earphones" are "earbuds".
    [other, { itemName: 'Wireless earphones', reportType: 'FOUND', category: 'ELECTRONICS', campusLocation: 'Student Centre', occurredAt: hoursAgo(2), description: 'Dark wireless earphones left on a bench near the entrance.' }, 2, [50, 50, 60]],
  ];
  for (const [student, report, n, rgb] of feed) {
    const res = await createReport(student, report, n, rgb);
    console.log(`  ${res.status === 201 ? 'created' : 'FAILED ' + res.status}  ${report.reportType.padEnd(5)} ${report.itemName}`, res.status === 201 ? '' : JSON.stringify(res.data));
    if (res.status !== 201) failures++;
  }
  console.log(failures ? '\nSeed finished with errors.' : '\nSeed done. Sign in as 10001 (finder) and 10002 (owner).');
}

// ---------- journey (self-test on throwaway items) ----------
async function journey() {
  const [finder, owner, other] = await Promise.all(STUDENTS.map(ensureStudent));
  ok(!!finder.token && !!owner.token, 'register and sign in two students');

  const bad = await call('POST', `${REPORTS}/api/auth/login`, { json: { studentId: '10001', password: 'wrong-password' } });
  ok(bad.status === 401, 'wrong password -> 401', String(bad.status));
  const noToken = await call('GET', `${REPORTS}/api/reports/mine`);
  ok(noToken.status === 401, 'protected call with no token -> 401', String(noToken.status));

  const stamp = Date.now().toString().slice(-5);
  const item = `Test umbrella ${stamp}`;
  const base = { category: 'PERSONAL_ITEMS', campusLocation: 'Test Gate', occurredAt: hoursAgo(2), description: 'Journey test item.' };

  const f1 = await createReport(finder, { ...base, itemName: item, reportType: 'FOUND' }, 1);
  ok(f1.status === 400, 'found report with 1 photo rejected', String(f1.status));
  const f4 = await createReport(finder, { ...base, itemName: item, reportType: 'FOUND' }, 4);
  ok(f4.status === 400, 'found report with 4 photos rejected', String(f4.status));
  const found = await createReport(finder, { ...base, itemName: item, reportType: 'FOUND' }, 2, [90, 60, 140]);
  ok(found.status === 201, 'found report with 2 photos created', String(found.status));
  const lost = await createReport(owner, { ...base, itemName: item, reportType: 'LOST' }, 0);
  ok(lost.status === 201, 'lost report with no photos created', String(lost.status));
  if (found.status !== 201 || lost.status !== 201) return;

  const feed = await call('GET', `${REPORTS}/api/reports?q=${encodeURIComponent(item)}&reportType=FOUND`);
  ok(feed.status === 200 && feed.data.some((r) => r.id === found.data.id), 'public feed (no token) finds the found report', String(feed.status));
  const detail = await call('GET', `${REPORTS}/api/reports/${found.data.id}`);
  ok(detail.status === 200 && detail.data.photos?.length === 2, 'report detail shows 2 photos', String(detail.status));
  if (detail.data?.photos?.[0]?.url) {
    const photoUrl = detail.data.photos[0].url.startsWith('http') ? detail.data.photos[0].url : REPORTS + detail.data.photos[0].url;
    const img = await fetch(photoUrl);
    ok(img.status === 200, 'photo is viewable without a token', String(img.status));
  }
  const mine = await call('GET', `${REPORTS}/api/reports/mine`, { token: finder.token });
  ok(mine.status === 200 && !mine.data.some((r) => r.id === lost.data.id), 'My reports excludes other students', String(mine.status));

  const matches = await call('GET', `${MATCHING}/api/matches?reportId=${lost.data.id}`, { token: owner.token });
  const match = Array.isArray(matches.data) ? matches.data.find((m) => m.foundReportId === found.data.id) : null;
  ok(matches.status === 200 && !!match, 'owner gets the match', `${matches.status} score=${match?.finalScore ?? match?.score}`);
  const stranger = await call('GET', `${MATCHING}/api/matches?reportId=${lost.data.id}`, { token: other.token });
  ok(stranger.status === 403, 'someone else cannot read the match -> 403', String(stranger.status));
  if (!match) return;

  const req = await call('POST', `${RECOVERY}/api/recoveries`, { token: owner.token, json: { matchId: match.id, ownershipDetail: 'Has a green handle and my initials SF on the strap.' } });
  const recoveryId = req.data?.id ?? req.data?.recoveryId;
  ok(req.status === 201 && !!recoveryId, 'owner requests contact', `${req.status}`);
  if (!recoveryId) { console.log(JSON.stringify(req.data)); return; }
  const dup = await call('POST', `${RECOVERY}/api/recoveries`, { token: owner.token, json: { matchId: match.id, ownershipDetail: 'again' } });
  ok(dup.status === 409, 'duplicate request -> 409', String(dup.status));

  const early = await call('POST', `${RECOVERY}/api/recoveries/${recoveryId}/handover`, { token: finder.token });
  ok(early.status === 409, 'handover before verification -> 409', String(early.status));
  const outsider = await call('GET', `${RECOVERY}/api/recoveries/${recoveryId}`, { token: other.token });
  ok(outsider.status === 403, 'outsider cannot read the request -> 403', String(outsider.status));
  const finderView = await call('GET', `${RECOVERY}/api/recoveries/${recoveryId}`, { token: finder.token });
  ok(finderView.status === 200 && !!finderView.data.ownershipDetail, 'finder sees the private ownership detail', String(finderView.status));
  const hidden = await call('GET', `${RECOVERY}/api/recoveries/${recoveryId}`, { token: owner.token });
  ok(hidden.status === 200 && !hidden.data.contactNumber, 'owner sees no contact number before consent');

  const review = await call('PATCH', `${RECOVERY}/api/recoveries/${recoveryId}/review`, { token: finder.token, json: { ownershipVerified: true, shareContact: true, contactNumber: '0771234567' } });
  ok(review.status === 200 && review.data.status === 'VERIFIED', 'finder verifies and shares contact', `${review.status} ${review.data?.status ?? JSON.stringify(review.data)}`);
  const shared = await call('GET', `${RECOVERY}/api/recoveries/${recoveryId}`, { token: owner.token });
  ok(shared.data?.contactNumber === '0771234567', 'owner now sees the contact number');

  const wrong = await call('POST', `${RECOVERY}/api/recoveries/${recoveryId}/handover`, { token: owner.token });
  ok([401, 403].includes(wrong.status), 'owner cannot confirm handover', String(wrong.status));
  const done = await call('POST', `${RECOVERY}/api/recoveries/${recoveryId}/handover`, { token: finder.token });
  ok(done.status === 200 && done.data.status === 'RETURNED', 'finder confirms handover', `${done.status} ${done.data?.status ?? JSON.stringify(done.data)}`);
  const again = await call('POST', `${RECOVERY}/api/recoveries/${recoveryId}/handover`, { token: finder.token });
  ok(again.status === 200 && again.data.status === 'RETURNED', 'repeating handover gives the same result', String(again.status));

  const a = await call('GET', `${REPORTS}/api/reports/${found.data.id}`);
  const b = await call('GET', `${REPORTS}/api/reports/${lost.data.id}`);
  ok(a.data?.status === 'RETURNED' && b.data?.status === 'RETURNED', 'both reports are RETURNED', `${a.data?.status} / ${b.data?.status}`);
}

// ---------- profile (self-test on a throwaway student) ----------
async function profile() {
  const nimal = await ensureStudent(STUDENTS[0]);
  const id = '10099';
  const email1 = 'profile.test99@students.nsbm.ac.lk';
  await call('POST', `${REPORTS}/api/auth/register`, { json: { studentId: id, displayName: 'Profile Tester', studentEmail: email1,
    password: PASSWORD, confirmPassword: PASSWORD, termsAccepted: true } });
  const login = (pw) => call('POST', `${REPORTS}/api/auth/login`, { json: { studentId: id, password: pw } });
  let first = await login(PASSWORD);
  if (first.status !== 200) { // a previous run may have stopped on the changed password
    const alt = await login('NewPass@123');
    if (alt.status === 200) {
      await call('PATCH', `${REPORTS}/api/auth/me/password`, { token: alt.data.accessToken, json: { currentPassword: 'NewPass@123', newPassword: PASSWORD, confirmPassword: PASSWORD } });
      first = await login(PASSWORD);
    }
  }
  ok(first.status === 200, 'throwaway student can sign in', String(first.status));
  const token = first.data?.accessToken;
  const me = (t) => call('GET', `${REPORTS}/api/auth/me`, { token: t });
  const patch = (json, t = token) => call('PATCH', `${REPORTS}/api/auth/me`, { token: t, json });
  const pwd = (json, t = token) => call('PATCH', `${REPORTS}/api/auth/me/password`, { token: t, json });

  ok((await me()).status === 401, 'profile with no token -> 401');
  const mine = await me(token);
  ok(mine.status === 200 && mine.data.studentId === id && !JSON.stringify(mine.data).toLowerCase().includes('password'), 'GET /me returns own details, no password');

  const renamed = await patch({ displayName: '  Renamed Tester  ' });
  ok(renamed.status === 200 && renamed.data.displayName === 'Renamed Tester', 'name updated (and trimmed)', `${renamed.status} ${renamed.data?.displayName}`);
  ok((await login(PASSWORD)).data?.user?.displayName === 'Renamed Tester', 'new name shows at next sign-in');
  ok((await patch({ displayName: '   ' })).status === 400, 'empty name -> 400');
  ok((await patch({})).status === 400, 'nothing to update -> 400');
  ok((await patch({ studentEmail: 'someone@gmail.com' })).status === 400, 'non-NSBM email -> 400');
  ok((await patch({ studentEmail: 'nimal10001@students.nsbm.ac.lk' })).status === 409, 'email used by another student -> 409');
  const email2 = 'profile.new99@students.nsbm.ac.lk';
  const mailed = await patch({ studentEmail: email2 });
  ok(mailed.status === 200 && mailed.data.studentEmail === email2, 'email updated', String(mailed.status));
  ok((await patch({ studentEmail: email2 })).status === 200, 'saving your own email again is fine');

  const p = (cur, next, conf) => pwd({ currentPassword: cur, newPassword: next, confirmPassword: conf });
  ok((await p('wrong-current', 'NewPass@123', 'NewPass@123')).status === 400, 'wrong current password -> 400 (not 401)');
  ok((await p(PASSWORD, 'short', 'short')).status === 400, 'new password under 8 characters -> 400');
  ok((await p(PASSWORD, 'NewPass@123', 'Different@123')).status === 400, 'mismatched confirmation -> 400');
  ok((await p(PASSWORD, PASSWORD, PASSWORD)).status === 400, 'same password again -> 400');
  const changed = await p(PASSWORD, 'NewPass@123', 'NewPass@123');
  ok(changed.status === 200 && !!changed.data?.message, 'password changed', String(changed.status));
  ok((await login(PASSWORD)).status === 401, 'old password no longer works');
  ok((await login('NewPass@123')).status === 200, 'new password works');
  ok((await pwd({ currentPassword: 'NewPass@123', newPassword: PASSWORD, confirmPassword: PASSWORD }, null)).status === 401, 'password change with no token -> 401');

  // put the throwaway student back on the normal password so the check can be run again
  const back = await login('NewPass@123');
  await call('PATCH', `${REPORTS}/api/auth/me/password`, { token: back.data?.accessToken, json: { currentPassword: 'NewPass@123', newPassword: PASSWORD, confirmPassword: PASSWORD } });

  const nimalAfter = await call('POST', `${REPORTS}/api/auth/login`, { json: { studentId: nimal.studentId, password: PASSWORD } });
  ok(nimalAfter.status === 200 && nimalAfter.data.user.displayName === 'Nimal Perera', 'other students are untouched');
}

const mode = process.argv[2];
try {
  if (mode === 'seed') await seed();
  else if (mode === 'journey') await journey();
  else if (mode === 'profile') await profile();
  else { console.log('Usage: node scripts/demo-data.mjs seed | journey | profile'); process.exit(2); }
} catch (e) { console.error('ERROR', e.message); failures++; }
if (mode === 'journey' || mode === 'profile') console.log(failures ? `\n${failures} check(s) FAILED` : '\nAll checks passed');
process.exit(failures ? 1 : 0);
