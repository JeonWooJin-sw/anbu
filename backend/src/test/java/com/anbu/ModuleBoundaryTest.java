package com.anbu;

import static com.tngtech.archunit.base.DescribedPredicate.not;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import java.util.List;
import org.junit.jupiter.api.Test;

/** 담당자 간 구현이 섞이지 않도록 모듈 경계를 검사한다. 위반하면 빌드가 실패한다. */
class ModuleBoundaryTest {

    private static final List<String> MODULES = List.of(
            "com.anbu.account",
            "com.anbu.schedule",
            "com.anbu.summary.query",
            "com.anbu.dialog",
            "com.anbu.question",
            "com.anbu.analysis",
            "com.anbu.summary.generation",
            "com.anbu.aiadapter");

    private static final JavaClasses CLASSES = new ClassFileImporter()
            .withImportOption(new ImportOption.DoNotIncludeTests())
            .importPackages("com.anbu");

    @Test
    void 다른_모듈은_api_패키지만_사용한다() {
        for (String module : MODULES) {
            noClasses().that().resideOutsideOfPackage(module + "..")
                    .should().dependOnClassesThat(
                            resideInAPackage(module + "..").and(not(resideInAPackage(module + ".api.."))))
                    .because(module + " 내부 구현은 해당 모듈 안에서만 사용한다")
                    .allowEmptyShould(true)
                    .check(CLASSES);
        }
    }

    @Test
    void common은_기능_모듈에_의존하지_않는다() {
        for (String module : MODULES) {
            noClasses().that().resideInAPackage("com.anbu.common..")
                    .should().dependOnClassesThat().resideInAPackage(module + "..")
                    .because("common은 모든 모듈이 함께 쓰는 코드다")
                    .allowEmptyShould(true)
                    .check(CLASSES);
        }
    }
}
