package com.acadence.ui;

import com.acadence.bl.exception.AcadenceException;
import com.acadence.bl.exception.ValidationException;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import javafx.beans.property.SimpleStringProperty;
import javafx.scene.control.Alert;
import javafx.scene.control.Control;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextInputControl;
import javafx.scene.control.Tooltip;

public abstract class BaseScreen {

    private Map<String, Control> fields = new HashMap<>();
    private List<Control> invalidFields = new ArrayList<>();

    public abstract String getTitle();

    protected void run(Runnable action) {
        clearInvalid();
        try {
            action.run();
        } catch (ValidationException e) {
            Control field = fields.get(e.getField());
            if (field != null) {
                markInvalid(field, e.getMessage());
            }
            showError(e);
        } catch (AcadenceException e) {
            showError(e);
        } catch (RuntimeException e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Something went wrong: " + e.getMessage());
        }
    }

    protected void showError(AcadenceException e) {
        showAlert(Alert.AlertType.ERROR, e.getMessage());
    }

    protected void showInfo(String message) {
        showAlert(Alert.AlertType.INFORMATION, message);
    }

    protected void markInvalid(Control field, String message) {
        if (!field.getStyleClass().contains("invalid")) {
            field.getStyleClass().add("invalid");
        }
        field.setTooltip(new Tooltip(message));
        invalidFields.add(field);
        field.requestFocus();
    }

    protected void registerField(String name, Control control) {
        fields.put(name, control);
    }

    protected boolean confirm(String message) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, message);
        alert.setHeaderText(null);
        alert.setTitle("Acadence");
        return alert.showAndWait().filter(button -> button.getButtonData().isDefaultButton()).isPresent();
    }

    protected String text(TextInputControl field) {
        if (field.getText() == null) {
            return "";
        }
        return field.getText().trim();
    }

    protected int readInt(TextInputControl field, String name, String label) {
        try {
            return Integer.parseInt(text(field).replace(",", ""));
        } catch (NumberFormatException e) {
            throw new ValidationException(name, label + " must be a whole number.");
        }
    }

    protected double readDouble(TextInputControl field, String name, String label) {
        try {
            return Double.parseDouble(text(field));
        } catch (NumberFormatException e) {
            throw new ValidationException(name, label + " must be a number.");
        }
    }

    protected LocalTime readTime(TextInputControl field, String name, String label) {
        try {
            String value = text(field);
            if (value.length() == 4 && value.charAt(1) == ':') {
                value = "0" + value;
            }
            return LocalTime.parse(value);
        } catch (DateTimeParseException e) {
            throw new ValidationException(name, label + " must be a time like 16:00 (24-hour).");
        }
    }

    protected <T> TableColumn<T, String> addColumn(TableView<T> table, String title, double width, Function<T, Object> value) {
        TableColumn<T, String> column = new TableColumn<>(title);
        column.setPrefWidth(width);
        column.setCellValueFactory(cell -> {
            Object result = value.apply(cell.getValue());
            if (result == null) {
                return new SimpleStringProperty("");
            }
            return new SimpleStringProperty(String.valueOf(result));
        });
        table.getColumns().add(column);
        return column;
    }

    private void clearInvalid() {
        for (Control field : invalidFields) {
            field.getStyleClass().remove("invalid");
            field.setTooltip(null);
        }
        invalidFields.clear();
    }

    private void showAlert(Alert.AlertType type, String message) {
        Alert alert = new Alert(type, message);
        alert.setHeaderText(null);
        alert.setTitle("Acadence");
        alert.getDialogPane().setMinWidth(460);
        alert.showAndWait();
    }
}
