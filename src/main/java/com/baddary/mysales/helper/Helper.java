package com.baddary.mysales.helper;

import javafx.concurrent.Task;
import javafx.concurrent.WorkerStateEvent;
import javafx.event.EventHandler;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextFormatter;
import javafx.scene.control.TextInputDialog;
import javafx.stage.Stage;
import javafx.util.converter.NumberStringConverter;

import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.http.HttpResponse;
import java.util.Objects;
import java.util.Optional;

import com.baddary.mysales.MainApplication;
import com.baddary.mysales.exception.ForbiddenException;
import com.baddary.mysales.exception.ResourceNotFoundException;
import com.baddary.mysales.exception.UnauthorizedException;
import com.baddary.mysales.util.TokenStore;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

public class Helper {

    private Helper() {

    }

    public static Alert createAlertInfo(String title, String... messages) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        StringBuilder message = new StringBuilder();
        for (String s : messages) {
            message.append(s);
            message.append("\n");
        }

        TextArea textArea = new TextArea(message.toString());
        textArea.setEditable(false);
        textArea.setWrapText(true);
        textArea.setPrefRowCount(10);
        textArea.setPrefColumnCount(40);

        // Set the TextArea as the content (instead of standard label)
        alert.getDialogPane().setContent(textArea);
        alert.setResizable(true);

        // Adjust dialog size
        alert.getDialogPane().setMinWidth(450);
        alert.getDialogPane().setMinHeight(300);
        return alert;
    }

    public static Alert createAlertError(String title, String... messages) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        StringBuilder message = new StringBuilder();
        for (String s : messages) {
            message.append(s).append("\n");
        }

        // Create a TextArea to display the full message
        TextArea textArea = new TextArea(message.toString());
        textArea.setEditable(false);
        textArea.setWrapText(true);
        textArea.setPrefRowCount(10);
        textArea.setPrefColumnCount(40);

        // Set the TextArea as the content (instead of standard label)
        alert.getDialogPane().setContent(textArea);
        alert.setResizable(true);

        // Adjust dialog size
        alert.getDialogPane().setMinWidth(450);
        alert.getDialogPane().setMinHeight(300);

        return alert;
    }

    public static boolean isValidDouble(String text) {
        return text.matches("[-+]?(?:\\d*\\.\\d+|\\d+\\.\\d*|\\d+)");
    }

    public static void loadStyle(Scene scene) {
        scene.getStylesheets().add(Objects.requireNonNull(Helper.class.getResource("/styles.css")).toExternalForm());
    }

    public static void startTask(Task<?> task, EventHandler<WorkerStateEvent> onSuccess,
            EventHandler<WorkerStateEvent> onFailure, Stage stage) {
        task.setOnSucceeded(onSuccess);
        if (onFailure == null) {
            task.setOnFailed(e -> {
                createAlertError("Error", task.getException().getMessage()).show();
                Throwable exception = task.getException();
                if (exception instanceof UnauthorizedException) {
                    TokenStore.clear();
                    redirectToLogin(stage);
                }
            });

        } else {
            task.setOnFailed(onFailure);
        }
        new Thread(task).start();
    }

    private static void redirectToLogin(Stage stage) {

        try {
            FXMLLoader loader = new FXMLLoader(MainApplication.class.getResource("login_view.fxml"));
            Scene scene = new Scene(loader.load());
            Stage stage2 = new Stage();
            stage2.setScene(scene);
            stage2.setTitle("Login");
            stage2.setMinHeight(300);
            stage2.setMinWidth(350);
            stage2.sizeToScene();
            Stage owner = (Stage) stage.getOwner();
            if (owner == null) {
                stage.close();
            } else {
                owner.close();
            }
            stage2.show();

        } catch (IOException ex) {
            ex.printStackTrace();
        }
    }

    public static void createAlertConfirm(String title, String headerTxt, String content,
            OnBtnOkClicked onBtnOkClicked) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle(title);
        alert.setHeaderText(headerTxt);
        alert.setContentText(content);
        Optional<ButtonType> result = alert.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            onBtnOkClicked.onBtnOkClicked();
        } else {

        }
    }

    @FunctionalInterface
    public interface OnBtnOkClicked {
        void onBtnOkClicked();
    }

    public static TextInputDialog createTextInputDialog(String defaultValue, String title, String headerTxt,
            String contentTxt) {
        TextInputDialog dialog = new TextInputDialog(defaultValue);
        dialog.setTitle(title);
        dialog.setHeaderText(headerTxt);
        dialog.setContentText(contentTxt);

        return dialog;

    }

    public static Exception getRelatedException(HttpResponse<String> response) {
        String cleanMessage = extractErrorMessage(response.body());

        switch (response.statusCode()) {
            case HttpURLConnection.HTTP_NOT_FOUND: // 404
                return new ResourceNotFoundException(cleanMessage);

            case HttpURLConnection.HTTP_UNAUTHORIZED: // 401
                return new UnauthorizedException(cleanMessage);

            case HttpURLConnection.HTTP_FORBIDDEN: // 403
                return new ForbiddenException(cleanMessage);

            case HttpURLConnection.HTTP_CONFLICT: // 409
                return new RuntimeException(cleanMessage);

            case HttpURLConnection.HTTP_BAD_REQUEST: // 400 (Validation errors)
                return new IllegalArgumentException(cleanMessage);

            default:
                // For 500 errors, log the full body for debugging, but show a generic message
                System.err.println("Server Error Body: " + response.body());
                return new RuntimeException("Server error: " + response.statusCode());
        }
    }

    // Helper method to safely extract the message from our API's JSON
    private static String extractErrorMessage(String responseBody) {
        if (responseBody == null || responseBody.isBlank()) {
            return "Unknown server error occurred.";
        }

        try {
            ObjectMapper mapper = new ObjectMapper();
            JsonNode rootNode = mapper.readTree(responseBody);

            // Check for {"error": "..."} (our standard exception handler)
            if (rootNode.has("error")) {
                return rootNode.get("error").asText();
            }

            // Check for {"errors": ["...", "..."]} (our validation exception handler)
            if (rootNode.has("errors")) {
                StringBuilder errors = new StringBuilder("Validation failed: ");
                for (JsonNode error : rootNode.get("errors")) {
                    errors.append(error.asText()).append(" ");
                }
                return errors.toString().trim();
            }

            return responseBody; // Fallback if it's not the JSON we expect
        } catch (Exception e) {
            // If it's not valid JSON, just return the raw string
            return responseBody;
        }
    }

    public static TextFormatter<String> onlyNumbersFormatter() {
        // formatter to prevent anything other than numbers
        TextFormatter<String> formatter = new TextFormatter<>(change -> {
            if (change.getControlNewText().matches("[\\d\\s\\-()]*")) {
                return change;
            }
            return null; // Reject the change
        });
        return formatter;
    }

    public static TextFormatter<Number> onlyDoubleFormatter() {
        TextFormatter<Number> doubleFormatter = new TextFormatter<>(
                new NumberStringConverter(), 0.0, change -> {
                    String text = change.getControlNewText();
                    if (text.isEmpty())
                        return change;
                    try {
                        Double.parseDouble(text);
                        return change;
                    } catch (Exception e) {
                        return null;
                    }
                });
        return doubleFormatter;
    }

}
