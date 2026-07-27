const appPassword = process.env.MONGO_APP_PASSWORD || "mingfa-app-dev";
const appDb = db.getSiblingDB("mingfa");

if (!appDb.getUser("mingfa_app")) {
  appDb.createUser({
    user: "mingfa_app",
    pwd: appPassword,
    roles: [{ role: "readWrite", db: "mingfa" }],
  });
}
