package uz.dmbroker.backend.controller;

import org.json.JSONException;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import uz.dmbroker.backend.repository.UserRepository;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/payme")
public class PaymeController {

    private static final Long COURSE_PRICE = 2500000L*100L; // Kurs narxi tiyinda (100000 tiyinda = 10000 so'm)

    @Autowired
    private UserRepository userRepository;

    @PostMapping("/payment")
    public ResponseEntity<Map<String, Object>> handlePaymeRequest(@RequestBody String json) {
        JSONObject jsonObject;
        try {
            jsonObject = new JSONObject(json);
        } catch (JSONException e) {
            return generateErrorResponse(-32700, "Ошибка парсинга JSON.", null);
        }

        String method;
        try {
            method = jsonObject.getString("method");
        } catch (JSONException e) {
            return generateErrorResponse(-32601, "Method is missing in the request.", jsonObject.has("id") ? jsonObject.getInt("id") : null);
        }

        return switch (method) {
            case "CheckPerformTransaction" -> checkPerformTransaction(jsonObject);
            case "CreateTransaction" -> createTransaction(jsonObject);
            case "PerformTransaction" -> performTransaction(jsonObject);
            case "CancelTransaction" -> cancelTransaction(jsonObject);
            case "CheckTransaction" -> checkTransaction(jsonObject);
            default -> generateErrorResponse(-32601, "Method not found", jsonObject.has("id") ? jsonObject.getInt("id") : null);
        };
    }

    /**
     * 1. Tekshirish - foydalanuvchi mavjudligini va kursning narxini tekshirish
     */
    private ResponseEntity<Map<String, Object>> checkPerformTransaction(JSONObject jsonObject) {
        try {
            JSONObject params = jsonObject.getJSONObject("params");
            JSONObject account = params.getJSONObject("account");

            String userId = account.getString("user_id");
            Long amount = params.getLong("amount");
            System.out.println("amount: " + amount);
            System.out.println("COURSE_PRICE: " + COURSE_PRICE);
            System.out.println("COURSE_PRICE != amount: " + (COURSE_PRICE.equals(amount)));
            if (!COURSE_PRICE.equals(amount)) {
                return generateErrorResponse(-31001, "Incorrect amount", jsonObject.getInt("id"));
            }
            // UUID formatini tekshirish
            if (!isValidUUID(userId)) {
                return generateErrorResponse(-31050, "Invalid user_id format", jsonObject.getInt("id"));
            }

            // Foydalanuvchi mavjudligini tekshirish
            if (!userExists(userId)) {
                return generateErrorResponse(-31050, "User not found", jsonObject.getInt("id"));
            }

            // Kurs narxi to'g'riligini tekshirish
            if (!amount.equals(COURSE_PRICE)) {
                return generateErrorResponse(-31001, "Incorrect amount", jsonObject.getInt("id"));
            }

            return generateSuccessResponse(jsonObject.getInt("id"), Map.of("allow", true));

        } catch (JSONException e) {
            return generateErrorResponse(-32600, "Missing required parameters", jsonObject.getInt("id"));
        }
    }

    /**
     * 2. Tranzaksiya yaratish - Payme tomonidan tranzaksiya yaratiladi
     */
    private ResponseEntity<Map<String, Object>> createTransaction(JSONObject jsonObject) {
        try {
            JSONObject params = jsonObject.getJSONObject("params");
            String transactionId = params.getString("id");
            Long amount = params.getLong("amount");

            if (!COURSE_PRICE.equals(amount)) {
                return generateErrorResponse(-31001, "Incorrect amount", jsonObject.getInt("id"));
            }

            saveTransaction(transactionId, "pending"); // Tranzaksiyani saqlash


            return generateSuccessResponse(jsonObject.getInt("id"), Map.of(
                    "create_time", System.currentTimeMillis(),
                    "transaction", transactionId,
                    "state", 1 // Tranzaksiya holati (1 - yangi)
            ));
        } catch (JSONException e) {
            return generateErrorResponse(-32600, "Missing required parameters", jsonObject.getInt("id"));
        }
    }

    /**
     * 3. Tranzaksiyani bajarish - Pul yechiladi va kursga ruxsat beriladi
     */
    private ResponseEntity<Map<String, Object>> performTransaction(JSONObject jsonObject) {
        try {
            JSONObject params = jsonObject.getJSONObject("params");
            String transactionId = params.getString("id");

            updateTransaction(transactionId, "completed"); // Tranzaksiya holatini yangilash

            return generateSuccessResponse(jsonObject.getInt("id"), Map.of(
                    "perform_time", System.currentTimeMillis(),
                    "transaction", transactionId,
                    "state", 2 // Tranzaksiya bajarildi
            ));
        } catch (JSONException e) {
            return generateErrorResponse(-32600, "Missing required parameters", jsonObject.getInt("id"));
        }
    }

    /**
     * 4. Tranzaksiyani bekor qilish
     */
    private ResponseEntity<Map<String, Object>> cancelTransaction(JSONObject jsonObject) {
        try {
            JSONObject params = jsonObject.getJSONObject("params");
            String transactionId = params.getString("id");

            updateTransaction(transactionId, "cancelled"); // Tranzaksiya holatini yangilash

            return generateSuccessResponse(jsonObject.getInt("id"), Map.of(
                    "cancel_time", System.currentTimeMillis(),
                    "transaction", transactionId,
                    "state", -1 // Tranzaksiya bekor qilindi
            ));
        } catch (JSONException e) {
            return generateErrorResponse(-32600, "Missing required parameters", jsonObject.getInt("id"));
        }
    }

    /**
     * 5. Tranzaksiya holatini tekshirish
     */
    private ResponseEntity<Map<String, Object>> checkTransaction(JSONObject jsonObject) {
        try {
            JSONObject params = jsonObject.getJSONObject("params");
            String transactionId = params.getString("id");

            String state = getTransactionState(transactionId);

            return generateSuccessResponse(jsonObject.getInt("id"), Map.of(
                    "transaction", transactionId,
                    "state", state.equals("completed") ? 2 : (state.equals("pending") ? 1 : -1)
            ));
        } catch (JSONException e) {
            return generateErrorResponse(-32600, "Missing required parameters", jsonObject.getInt("id"));
        }
    }

    /**
     * Helper funksiyalar
     */
    private boolean isValidUUID(String str) {
        try {
            UUID.fromString(str);
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private boolean userExists(String userId) {
        try {
            // Try to parse the userId as a UUID to ensure it's in the correct format
            UUID uuid = UUID.fromString(userId);

            // Check if user exists in the database
            return userRepository.findById(userId).isPresent();
        } catch (IllegalArgumentException e) {
            // If userId is not a valid UUID format
            return false;
        }
    }

    private void saveTransaction(String transactionId, String status) {
        // Placeholder implementation
        // In a real implementation, we would save the transaction to a database
        System.out.println("Saving transaction: " + transactionId + " with status: " + status);
    }

    private void updateTransaction(String transactionId, String status) {
        // Placeholder implementation
        // In a real implementation, we would update the transaction in the database
        System.out.println("Updating transaction: " + transactionId + " to status: " + status);
    }

    private String getTransactionState(String transactionId) {
        // Placeholder implementation
        // In a real implementation, we would retrieve the transaction state from the database
        System.out.println("Checking state for transaction: " + transactionId);
        return "pending"; // Return pending for now
    }

    /**
     * JSON javob yaratish
     */
    private ResponseEntity<Map<String, Object>> generateSuccessResponse(int id, Map<String, Object> result) {
        Map<String, Object> response = new HashMap<>();
        response.put("jsonrpc", "2.0");
        response.put("id", id);
        response.put("result", result);
        return ResponseEntity.ok(response);
    }

    private ResponseEntity<Map<String, Object>> generateErrorResponse(int code, String message, Integer id) {
        Map<String, Object> response = new HashMap<>();
        response.put("jsonrpc", "2.0");
        response.put("id", id);
        response.put("error", Map.of("code", code, "message", message));
        return ResponseEntity.ok(response);
    }
}