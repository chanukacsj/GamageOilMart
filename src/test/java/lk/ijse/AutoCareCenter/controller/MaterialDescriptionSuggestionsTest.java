package lk.ijse.AutoCareCenter.controller;

import lk.ijse.AutoCareCenter.model.tm.MaterialsTm;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class MaterialDescriptionSuggestionsTest {

    @Test
    public void filtersDescriptionsCaseInsensitivelyWithoutChangingSourceItems() {
        List<MaterialsTm> items = List.of(
                material("M1", "Engine Oil 10W-40"),
                material("M2", "Oil Filter"),
                material("M3", "Brake Pad")
        );

        assertEquals(List.of("M1", "M2"), MaterialDescriptionSuggestions
                .matchingItems(items, " oIl ")
                .stream()
                .map(MaterialsTm::getCode)
                .toList());
        assertEquals(3, items.size());
        assertEquals(3, MaterialDescriptionSuggestions.matchingItems(items, "").size());
        assertTrue(MaterialDescriptionSuggestions.matchingItems(items, null).containsAll(items));
    }

    @Test
    public void recognizesExistingCodeToPreventSavingASelectedItemAsNew() {
        List<MaterialsTm> items = List.of(material("M1", "Oil Filter"));

        assertTrue(MaterialDescriptionSuggestions.hasExistingCode(items, "M1"));
        assertFalse(MaterialDescriptionSuggestions.hasExistingCode(items, "M2"));
        assertFalse(MaterialDescriptionSuggestions.hasExistingCode(items, null));
    }

    private static MaterialsTm material(String code, String description) {
        return new MaterialsTm(code, null, description, 0, 0, null, null, null, null, null, 0, 0);
    }
}
