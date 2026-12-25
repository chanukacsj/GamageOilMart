package lk.ijse.AutoCareCenter.controller;

import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import lk.ijse.AutoCareCenter.model.tm.MaterialsTm;

import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

public final class MaterialDescriptionSuggestions {
    private final FilteredList<MaterialsTm> filteredMaterials;
    private final TableView<MaterialsTm> table;

    public MaterialDescriptionSuggestions(
            TextField descriptionField,
            TextField searchField,
            TableView<MaterialsTm> table,
            ObservableList<MaterialsTm> allMaterials
    ) {
        this.table = table;
        filteredMaterials = new FilteredList<>(allMaterials, item -> true);
        table.setItems(filteredMaterials);
        descriptionField.textProperty().addListener((observable, oldValue, newValue) -> filter(newValue));
        searchField.textProperty().addListener((observable, oldValue, newValue) -> filter(newValue));
    }

    public void filter(String text) {
        String query = normalize(text);
        filteredMaterials.setPredicate(item -> matchesDescription(item, query));
        table.setItems(filteredMaterials);
    }

    public static List<MaterialsTm> matchingItems(Collection<MaterialsTm> items, String text) {
        String query = normalize(text);
        return items.stream()
                .filter(item -> matchesDescription(item, query))
                .toList();
    }

    public static boolean hasExistingCode(Collection<MaterialsTm> items, String code) {
        return code != null && items.stream()
                .anyMatch(item -> Objects.equals(item.getCode(), code));
    }

    private static boolean matchesDescription(MaterialsTm item, String query) {
        return query.isEmpty() || item.getDescription() != null
                && item.getDescription().toLowerCase(Locale.ROOT).contains(query);
    }

    private static String normalize(String text) {
        return text == null ? "" : text.trim().toLowerCase(Locale.ROOT);
    }
}
