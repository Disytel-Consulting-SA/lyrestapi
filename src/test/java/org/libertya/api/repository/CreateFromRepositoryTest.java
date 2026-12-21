package org.libertya.api.repository;

import org.junit.jupiter.api.Test;
import org.libertya.api.exception.ModelException;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CreateFromRepositoryTest {
    @Test
    void rejectsMissingSelection() {
        assertThrows(ModelException.class, () -> CreateFromRepository.validateSelection(null));
        assertThrows(ModelException.class, () -> CreateFromRepository.validateSelection(Collections.emptyList()));
    }

    @Test
    void rejectsInvalidAndDuplicateLineIds() {
        assertThrows(ModelException.class, () -> CreateFromRepository.validateSelection(Arrays.asList(1, 0)));
        assertThrows(ModelException.class, () -> CreateFromRepository.validateSelection(Arrays.asList(1, null)));
        assertThrows(ModelException.class, () -> CreateFromRepository.validateSelection(Arrays.asList(1, 1)));
    }

    @Test
    void acceptsDistinctPositiveLineIds() throws ModelException {
        assertEquals(new HashSet<>(Arrays.asList(1, 2)),
                CreateFromRepository.validateSelection(Arrays.asList(1, 2)));
    }
}
