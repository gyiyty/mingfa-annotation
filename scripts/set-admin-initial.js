const result = db.users.updateOne(
  { username: "admin" },
  { $set: { mustChangePassword: true, failedAttempts: 0, lockedUntil: null } }
);
printjson(result);
