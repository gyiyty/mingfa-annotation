const lawId = "perf-law-2026";
const articleResult = db.articles.deleteMany({ lawId });
const lawResult = db.laws.deleteMany({ _id: lawId });
printjson({ deletedArticles: articleResult.deletedCount, deletedLaws: lawResult.deletedCount });
