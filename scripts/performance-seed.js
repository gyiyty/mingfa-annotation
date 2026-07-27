const PERF_LAW_ID = "perf-law-2026";
const TOTAL = 10000;
const now = new Date();

db.laws.deleteMany({ _id: PERF_LAW_ID });
db.articles.deleteMany({ lawId: PERF_LAW_ID });

db.laws.insertOne({
  _id: PERF_LAW_ID,
  title: "中华人民共和国数据安全测试法",
  issuingAuthority: "性能测试机关",
  documentNumber: "性能测试〔2026〕1号",
  effectiveDate: new Date("2026-01-01T00:00:00Z"),
  status: "EFFECTIVE",
  summary: "仅用于可重复的性能基准，测试完成后删除。",
  keywords: ["数据安全", "性能测试"],
  createdBy: "performance-suite",
  createdAt: now,
  updatedAt: now,
  version: NumberLong("0"),
  deleted: false,
  _class: "com.mingfa.annotation.domain.LawDocument"
});

for (let offset = 0; offset < TOTAL; offset += 1000) {
  const rows = [];
  for (let index = offset; index < Math.min(offset + 1000, TOTAL); index += 1) {
    rows.push({
      _id: `perf-article-${String(index + 1).padStart(5, "0")}`,
      lawId: PERF_LAW_ID,
      articleNo: `第${index + 1}条`,
      heading: index % 5 === 0 ? "数据安全责任" : "一般规定",
      content: `第${index + 1}条 为保障数据安全，规范数据处理活动，相关责任主体应当落实分类分级保护、审计和应急处置措施。样本序号${index + 1}。`,
      orderIndex: index + 1,
      path: `performance/${index + 1}`,
      searchStatus: "INDEXED",
      createdAt: now,
      updatedAt: now,
      version: NumberLong("0"),
      deleted: false,
      _class: "com.mingfa.annotation.domain.LawArticle"
    });
  }
  db.articles.insertMany(rows, { ordered: false });
}

printjson({ lawId: PERF_LAW_ID, articles: db.articles.countDocuments({ lawId: PERF_LAW_ID }) });
