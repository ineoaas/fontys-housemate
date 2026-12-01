package org.example.housematesolution.unit.Business.services;

import org.example.housematesolution.Business.services.JoinCodeGenerator;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class JoinCodeGeneratorTests {

    private final JoinCodeGenerator generator = new JoinCodeGenerator();

    // Repeated because the code is random: one lucky run could hide a wrong character
    @RepeatedTest(50)
    void generate_anyCall_returnsSixReadableCharacters() {
        String code = generator.generate();

        // No 0/O or 1/I, because they are easy to mix up when typing
        assertThat(code).matches("[A-HJ-NP-Z2-9]{6}");
    }

    @Test
    void generate_manyCalls_returnsDifferentCodes() {
        Set<String> codes = new HashSet<>();

        for (int i = 0; i < 100; i++) {
            codes.add(generator.generate());
        }

        // 32^6 possible codes, so 100 draws should practically never repeat
        assertThat(codes).hasSizeGreaterThan(95);
    }
}
