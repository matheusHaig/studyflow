package br.com.studyflow.catalog;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CatalogNameTest {
    @Test
    void preservesDisplayAndIgnoresCaseAccentsAndWhitespaceForComparison() {
        var name = CatalogName.from("  Química\t \u00a02 (A/B)  ");
        assertThat(name.display()).isEqualTo("Química 2 (A/B)");
        assertThat(name.key()).isEqualTo(CatalogName.from("QUi\u0301MICA 2 (a/b)").key());
        assertThat(CatalogName.from("C++").key()).isEqualTo("c++");
        assertThat(CatalogName.from("2²").display()).isEqualTo("2²");
    }

    @Test
    void countsCodePointsAfterCollapsingSpaces() {
        String hundred = "Á" + "🎓".repeat(99);
        assertThat(CatalogName.from("  " + hundred + " ").display()).isEqualTo(hundred);
        assertThat(CatalogName.from("X🎓").display()).isEqualTo("X🎓");
        assertInvalid(hundred + "1");
    }

    @Test
    void rejectsMissingShortSymbolOnlyAndInvalidControlCharacters() {
        assertInvalid(null);
        assertInvalid("  ");
        assertInvalid("  á  ");
        assertInvalid("++");
        assertInvalid("\u001cAB");
        assertInvalid("A\0B");
        assertInvalid("A\ud800");
    }

    private void assertInvalid(String input) {
        assertThatThrownBy(() -> CatalogName.from(input))
                .isInstanceOf(CatalogError.class).hasMessage("invalid_name");
    }
}
