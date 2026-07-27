package com.mingfa.annotation.config;

import com.mingfa.annotation.domain.*;
import com.mingfa.annotation.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class BootstrapData implements ApplicationRunner {
    private final UserAccountRepository users;
    private final LawDocumentRepository laws;
    private final LawArticleRepository articles;
    private final SchemaVersionRepository schemas;
    private final PasswordEncoder encoder;

    @Override
    public void run(ApplicationArguments args) {
        createUser("admin", "系统管理员", DomainEnums.Role.ADMIN, "Admin@12345", true);
        createUser("annotator", "示例标注员", DomainEnums.Role.ANNOTATOR, "Annotator@123", false);
        if (schemas.count() == 0) {
            schemas.save(SchemaVersion.builder().name("法律基础标注模板").versionNo(1).active(true).createdBy("SYSTEM")
                    .fields(List.of(
                            AnnotationFieldDefinition.builder().key("category").label("法律类别").type(DomainEnums.FieldType.SINGLE_SELECT)
                                    .scope(DomainEnums.AnnotationScope.DOCUMENT).required(true)
                                    .options(List.of("宪法相关", "行政法", "民商法", "经济法", "社会法", "刑法", "诉讼法")).build(),
                            AnnotationFieldDefinition.builder().key("subject").label("规范主体").type(DomainEnums.FieldType.TEXT)
                                    .scope(DomainEnums.AnnotationScope.ARTICLE).required(true).build(),
                            AnnotationFieldDefinition.builder().key("obligation").label("权利义务摘要").type(DomainEnums.FieldType.TEXTAREA)
                                    .scope(DomainEnums.AnnotationScope.ARTICLE).required(true).build(),
                            AnnotationFieldDefinition.builder().key("mandatory").label("是否强制性规范").type(DomainEnums.FieldType.BOOLEAN)
                                    .scope(DomainEnums.AnnotationScope.ARTICLE).required(false).build()
                    )).build());
        }
        if (laws.count() == 0) seedLaw();
    }

    private void createUser(String username, String displayName, DomainEnums.Role role, String password, boolean mustChangePassword) {
        if (!users.existsByUsernameAndDeletedFalse(username)) {
            users.save(UserAccount.builder().username(username).displayName(displayName).role(role)
                    .passwordHash(encoder.encode(password)).enabled(true).mustChangePassword(mustChangePassword).build());
        }
    }

    private void seedLaw() {
        LawDocument law = laws.save(LawDocument.builder().title("示例数据安全管理办法").issuingAuthority("明法智标项目组")
                .documentNumber("MF-2026-001").status(DomainEnums.LawStatus.PUBLISHED)
                .summary("用于演示法律条文标注流程的合成文本，不作为法律依据。")
                .keywords(List.of("数据安全", "访问控制", "审计")).createdBy("SYSTEM").build());
        List<String> contents = List.of(
                "为规范数据处理活动，保护数据安全和个人合法权益，制定本办法。",
                "数据处理者应当遵循合法、正当、必要和诚信原则，建立数据分类分级制度。",
                "重要数据的访问应当经过授权，并记录访问时间、访问主体和操作结果。",
                "发生数据安全事件时，责任主体应立即采取处置措施并保存审计证据。"
        );
        for (int i = 0; i < contents.size(); i++) {
            articles.save(LawArticle.builder().lawId(law.getId()).articleNo("第" + (i + 1) + "条")
                    .content(contents.get(i)).orderIndex(i + 1).path("/" + (i + 1))
                    .searchStatus(DomainEnums.SearchStatus.PENDING).build());
        }
    }
}
