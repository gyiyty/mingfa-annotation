const result = db.users.updateOne(
  { username: "admin" },
  { $set: { mustChangePassword: false, failedAttempts: 0, lockedUntil: null } }
);
printjson(result);
