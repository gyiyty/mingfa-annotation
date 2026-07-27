const result = db.users.updateOne(
  { username: "annotator" },
  { $set: { mustChangePassword: false, failedAttempts: 0, lockedUntil: null } }
);
printjson(result);
