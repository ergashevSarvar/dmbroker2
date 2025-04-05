package uz.dmbroker.backend.controller;

import org.json.JSONException;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import uz.dmbroker.backend.repository.UserRepository;
import uz.dmbroker.backend.repository.PaymeTransactionRepository;
import uz.dmbroker.backend.repository.PaymentLogRepository;
import uz.dmbroker.backend.entity.PaymeTransaction;
import uz.dmbroker.backend.entity.PaymentLog;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Optional;

@RestController
@RequestMapping("/payme")
public class PaymeController {

    private static final BigDecimal COURSE_PRICE = new BigDecimal("2500000");
    private static final String VALID_USERNAME = "Paycom";
    private static final String VALID_PASSWORD = "96biVanknkXw4AqdfrF8AF7ng3htpI9gYp2V";
    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PaymeTransactionRepository paymeTransactionRepository;

    @Autowired
    private PaymentLogRepository paymentLogRepository;

    @PostMapping("/payment")
    public ResponseEntity<Map<String, Object>> handlePaymeRequest(
            @RequestBody String json,
            @RequestHeader(value = "Authorization", required = false) String authHeader
    ) {
        // Basic Auth ni tekshiramiz
        if (authHeader == null || authHeader.isEmpty() || !isValidBasicAuth(authHeader)) {
            return generateErrorResponse(-32504, "Invalid authorization credentials", null);
        }

        JSONObject jsonObject;
        try {
            jsonObject = new JSONObject(json);
        } catch (JSONException e) {
            return generateErrorResponse(-32700, "Ошибка парсинга JSON.", null);
        }

        // user_id va amountni tekshirish
    // if (!validateUserAndAmount(jsonObject)) {
    //     return generateErrorResponse(-31001, "User not found or incorrect amount", jsonObject.has("id") ? jsonObject.getInt("id") : null);
    // }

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
            case "GetStatement" -> getStatement(jsonObject);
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
            BigDecimal amount = new BigDecimal(params.getLong("amount"));
            // Convert from tiyin to sum (1 sum = 100 tiyin)
            amount = amount.divide(new BigDecimal("100"));
          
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

            // Payment logs da user_id bo'yicha tekshirish
            // List<PaymentLog> existingPaymentLogs = paymentLogRepository.findByUserId(userId);
            // if (existingPaymentLogs.isEmpty()) {
            //     return generateErrorResponse(-31050, "Transaction not found", jsonObject.getInt("id"));
            // }

        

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
            String userId = params.getJSONObject("account").getString("user_id");
            BigDecimal amount = new BigDecimal(params.getLong("amount"));
            // Convert from tiyin to sum (1 sum = 100 tiyin)
            amount = amount.divide(new BigDecimal("100"));
    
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

            // Payment logs da user_id bo'yicha tekshirish
            // List<PaymentLog> existingPaymentLogs = paymentLogRepository.findByUserId(userId);
            // if (existingPaymentLogs.isEmpty()) {
            //     return generateErrorResponse(-31050, "Transaction not found", jsonObject.getInt("id"));
            // }

 

            // Avval kelgan transaction ID bo'yicha tekshirish
            Optional<PaymeTransaction> existingTransaction = paymeTransactionRepository.findByTransactionId(transactionId);
            if (existingTransaction.isPresent()) {
                PaymeTransaction tn = existingTransaction.get();
                
                // Agar status=1 va method=CreateTransaction bo'lsa, checker=1 qilamiz
                if (tn.getStatusPayment() == 1 && "CreateTransaction".equals(tn.getPaymeMethod())) {
                    tn.setChecker(1);
                    paymeTransactionRepository.save(tn);
                }

                // Tranzaksiya qiymatlari mosligini tekshirish
                String existingUserId = tn.getUserId().toString();
    
                if (tn.getAmount().compareTo(amount) == 0 && existingUserId.equals(userId)) {
                    // Agar barcha qiymatlar mos kelsa, tranzaksiya ma'lumotlarini qaytarish
                    Map<String, Object> response = new HashMap<>();
                    response.put("create_time", tn.getCreatedDate().toEpochMilli());
                    response.put("transaction", tn.getTransactionId());
                    response.put("state", tn.getStatusPayment());
                    response.put("id", tn.getId().toString());
                    return generateSuccessResponse(jsonObject.getInt("id"), response);
                }
    
                // Agar qiymatlar mos kelmasa yoki tranzaksiya allaqachon yaratilgan bo'lsa, xatolik qaytarish
                if (tn.getStatusPayment() == 1) {
                    return generateErrorResponse(-31099, "Transaction is pending payment", jsonObject.getInt("id"));
                } else if (tn.getStatusPayment() == 2) {
                    return generateErrorResponse(-31001, "Transaction already performed", jsonObject.getInt("id"));
                } else if (tn.getStatusPayment() == -1) {
                    return generateErrorResponse(-31001, "Transaction was cancelled", jsonObject.getInt("id"));
                }
            }
    
            // Foydalanuvchining CreateTransaction va status=1 bo'lgan tranzaksiyalarini tekshirish
            List<PaymeTransaction> userPendingTransactions = paymeTransactionRepository
                .findByUserIdAndStatusPayment(UUID.fromString(userId), 1);
            
            for (PaymeTransaction tx : userPendingTransactions) {
                if ("CreateTransaction".equals(tx.getPaymeMethod())) {
                    String existingTransactionId = tx.getTransactionId();
                    // Transaction ID lar uzunligi bir xil va 1 yoki 2 ta belgiga farq qilishini tekshirish
                    if (existingTransactionId.length() == transactionId.length()) {
                        int differences = 0;
                        for (int i = 0; i < transactionId.length(); i++) {
                            if (existingTransactionId.charAt(i) != transactionId.charAt(i)) {
                                differences++;
                            }
                        }
                        if (differences == 1 || differences == 2) {
                            return generateErrorResponse(-31099, "Transaction is pending payment", jsonObject.getInt("id"));
                        }
                    }
                }
            }
    
            // Yangi tranzaksiya yaratish
            PaymeTransaction transaction = new PaymeTransaction();
            Instant now = Instant.now();
            transaction.setCreatedDate(now);
            transaction.setUpdTime(now);
            transaction.setTransactionId(transactionId);
            transaction.setPaymeMethod(jsonObject.getString("method"));
            transaction.setUserId(UUID.fromString(userId));
            transaction.setAmount(amount);
            transaction.setInsUser(userId);
            transaction.setStatusPayment(1);
            paymeTransactionRepository.save(transaction);
    
            // Yangi tranzaksiya yaratilganda javob
            Map<String, Object> response = new HashMap<>();
            response.put("create_time", now.toEpochMilli());
            response.put("transaction", transactionId);
            response.put("state", 1);
            response.put("id", transaction.getId().toString());

            return generateSuccessResponse(jsonObject.getInt("id"), response);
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
    
            // Tranzaksiyani bazadan topish
            Optional<PaymeTransaction> existingTransaction = paymeTransactionRepository.findByTransactionId(transactionId);
            if (existingTransaction.isEmpty()) {
                return generateErrorResponse(-31003, "Transaction not found", jsonObject.getInt("id"));
            }
    
            PaymeTransaction transaction = existingTransaction.get();
    
            // Agar tranzaksiya allaqachon bajarilgan bo'lsa, avvalgi ma'lumotlarni qaytaramiz
            if (transaction.getStatusPayment() == 2) {
                return generateSuccessResponse(jsonObject.getInt("id"), Map.of(
                        "create_time", transaction.getCreatedDate().toEpochMilli(),
                        "perform_time", transaction.getPerformTime().toEpochMilli(),
                        "transaction", transaction.getTransactionId(),
                        "state", 2 // Holat: 2 - bajarilgan
                ));
            }
    
            // Agar tranzaksiya bajarilmagan bo'lsa, yangi perform_time qo'yiladi
            Instant now = Instant.now();
            transaction.setPerformTime(now);
            transaction.setPaymeMethod("performTransaction");
            transaction.setStatusPayment(2); // Holatni 2 - bajarilgan qilib o'zgartiramiz
            transaction.setUpdTime(now); // Yangilanish vaqtini saqlaymiz
    
            paymeTransactionRepository.save(transaction);
    
            // Yangi tranzaksiya bajarilganda ma'lumot qaytaramiz
            return generateSuccessResponse(jsonObject.getInt("id"), Map.of(
                    "create_time", transaction.getCreatedDate().toEpochMilli(),
                    "perform_time", now.toEpochMilli(),
                    "transaction", transaction.getTransactionId(),
                    "state", 2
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
        Integer reason = params.has("reason") ? params.getInt("reason") : null;

        // Tranzaksiyani ma'lumotlar bazasidan topish
        Optional<PaymeTransaction> existingTransaction = paymeTransactionRepository.findByTransactionId(transactionId);
        if (!existingTransaction.isPresent()) {
            return generateErrorResponse(-31003, "Transaction not found", jsonObject.getInt("id"));
        }

        PaymeTransaction transaction = existingTransaction.get();

        // Agar tranzaksiya allaqachon bekor qilingan bo'lsa
        if (transaction.getStatusPayment() == -1) {
            long cancelTime = transaction.getCancelTime() != null ? transaction.getCancelTime().toEpochMilli() : 0;
            return generateSuccessResponse(jsonObject.getInt("id"), Map.of(
                    "state", transaction.getStatusPayment(),
                    "cancel_time", cancelTime,
                    "transaction", transactionId
            ));
        }

        // Agar tranzaksiya bajarilgan bo'lsa, bekor qilib bo'lmaydi
        if (transaction.getStatusPayment() == 2) {
            return generateErrorResponse(-31007, "Transaction already performed and cannot be cancelled", jsonObject.getInt("id"));
        }

        // Tranzaksiyani bekor qilish (statusPayment == 1 bo'lsa)
        if (transaction.getStatusPayment() == 1) {
            Instant now = Instant.now();
            transaction.setStatusPayment(-1);
            transaction.setCancelTime(now);
            transaction.setReason(reason);
            transaction.setUpdTime(now);
            transaction.setPaymeMethod("cancelTransaction");
            paymeTransactionRepository.save(transaction);

            // Agar reason 5 bo'lsa (Uzcard tizimida nosozlik), -31007 qaytaramiz
            if (reason != null && reason == 5) {
                return generateErrorResponse(-31007, "Transaction cancelled due to Uzcard system error", jsonObject.getInt("id"));
            }

            return generateSuccessResponse(jsonObject.getInt("id"), Map.of(
                    "state", -1,
                    "cancel_time", now.toEpochMilli(),
                    "transaction", transactionId
            ));
        }

        return generateErrorResponse(-31001, "Invalid transaction state", jsonObject.getInt("id"));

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
    
            // List<PaymeTransaction> orqali barcha ma'lumotlarni olish
            List<PaymeTransaction> transactionList = paymeTransactionRepository.findAllByTransactionId(transactionId);
    
            // Agar transaction topilmasa, xato qaytarish (-31003)
            if (transactionList == null || transactionList.isEmpty()) {
                return generateErrorResponse(-31003, "Transaction not found", jsonObject.getInt("id"));
            }
    
            // Eng so'nggi paymeMethod bo'yicha tranzaksiya topiladi
            PaymeTransaction lastTransaction = transactionList.get(transactionList.size() - 1);
    
           long createTime = lastTransaction.getPerformTime() != null ? lastTransaction.getPerformTime().toEpochMilli() : lastTransaction.getCreatedDate().toEpochMilli();
            int state = lastTransaction.getStatusPayment();
            long performTime = lastTransaction.getPerformTime() != null ? lastTransaction.getPerformTime().toEpochMilli() : 0;
            long cancelTime = lastTransaction.getCancelTime() != null ? lastTransaction.getCancelTime().toEpochMilli() : 0;
            Integer reason = lastTransaction.getReason();
            String paymeMethod = lastTransaction.getPaymeMethod(); // Payme metodni olish
    
            // Oxirgi natija uchun Map yaratamiz
            Map<String, Object> resultMap = new HashMap<>();
            resultMap.put("create_time", createTime);
            resultMap.put("perform_time", performTime);
            resultMap.put("cancel_time", cancelTime);
            resultMap.put("transaction", lastTransaction.getTransactionId());
            resultMap.put("state", state);
            resultMap.put("reason", reason);
    
            // Payme metodni tekshiramiz va mos natijani qo'shamiz
            if (paymeMethod != null) {
                switch (paymeMethod) {
                    case "createTransaction":
                        resultMap.put("method_status", "Transaction Created");
                        if (state != 1) {
                            resultMap.put("error", "Invalid state for createTransaction");
                        }
                        break;
                    case "performTransaction":
                        resultMap.put("method_status", "Transaction Performed");
                        if (state != 2) {
                            resultMap.put("error", "Invalid state for performTransaction");
                        }
                        break;
                    case "cancelTransaction":
                        resultMap.put("method_status", "Transaction Canceled");
                        if (state != -1) {
                            resultMap.put("error", "Invalid state for cancelTransaction");
                        }
                        break;
                    default:
                        resultMap.put("method_status", "Unknown Method");
                        break;
                }
            } else {
                resultMap.put("method_status", "Method not specified");
            }
    
            // Javobni qaytaramiz
            return generateSuccessResponse(jsonObject.getInt("id"), resultMap);
    
        } catch (JSONException e) {
            return generateErrorResponse(-32600, "Missing required parameters", jsonObject.getInt("id"));
        }
    }

    /**
     * 6. GetStatement - Get transaction history for a specific period
     */
    private ResponseEntity<Map<String, Object>> getStatement(JSONObject jsonObject) {
        try {
            JSONObject params = jsonObject.getJSONObject("params");
            long from = params.getLong("from");
            long to = params.getLong("to");

            // Get all transactions (state: 1 - created, 2 - completed, -1 - cancelled)
            List<PaymeTransaction> transactions = paymeTransactionRepository.findAll();
            List<Map<String, Object>> transactionsList = new ArrayList<>();
            
            for (PaymeTransaction tx : transactions) {
                long createTime = tx.getCreatedDate().toEpochMilli();
                // Only include transactions within the specified time range
                if (createTime >= from && createTime <= to) {
                    Map<String, Object> txMap = new HashMap<>();
                    txMap.put("id", tx.getTransactionId());
                    txMap.put("time", createTime);
                    txMap.put("amount", tx.getAmount().multiply(new BigDecimal("100")).longValue());  // Convert to tiyin
                    
                    Map<String, Object> accountMap = new HashMap<>();
                    accountMap.put("user_id", tx.getUserId().toString());
                    txMap.put("account", accountMap);
                    
                    txMap.put("create_time", createTime);
                    txMap.put("perform_time", tx.getPerformTime() != null ? tx.getPerformTime().toEpochMilli() : 0);
                    txMap.put("cancel_time", tx.getCancelTime() != null ? tx.getCancelTime().toEpochMilli() : 0);
                    txMap.put("transaction", tx.getTransactionId());
                    txMap.put("state", tx.getStatusPayment());  // 1: created, 2: completed, -1: cancelled
                    txMap.put("reason", tx.getReason());
                    
                    transactionsList.add(txMap);
                }
            }

            Map<String, Object> result = new HashMap<>();
            result.put("transactions", transactionsList);

            return generateSuccessResponse(jsonObject.getInt("id"), result);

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

    /**
     * Basic Auth ni tekshiruvchi funksiya
     */
    private boolean isValidBasicAuth(String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Basic ")) {
            return false;
        }
        try {
            String base64Credentials = authHeader.substring(6);
            String credentials = new String(Base64.getDecoder().decode(base64Credentials), StandardCharsets.UTF_8);
            String[] authParts = credentials.split(":", 2);
    
            return authParts.length == 2 &&
                    authParts[0].equals(VALID_USERNAME) &&
                    authParts[1].equals(VALID_PASSWORD);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    /**
 * user_id va amountni tekshirish
 */
/**
 * user_id va amountni faqat CheckPerformTransaction va CreateTransaction uchun tekshirish
 */
private boolean validateUserAndAmount(JSONObject jsonObject) {
    try {
        // Metodni tekshirish
        String method = jsonObject.getString("method");

        // Faqat CheckPerformTransaction va CreateTransaction uchun tekshirish
        if (!method.equals("CheckPerformTransaction") && !method.equals("CreateTransaction")) {
            return true; // Boshqa metodlarda tekshiruv o'tkazilmaydi
        }

        JSONObject params = jsonObject.getJSONObject("params");
        JSONObject account = params.getJSONObject("account");

        // user_id va amount ni olish
        String userId = account.getString("user_id");
        BigDecimal amount = new BigDecimal(params.getLong("amount")).divide(new BigDecimal("100"));

        // Agar user_id tizimda mavjud bo'lmasa yoki noto'g'ri bo'lsa
        if (!isValidUUID(userId) || !userExists(userId)) {
            return false;
        }

        // Agar amount to'g'ri bo'lmasa
        if (amount.compareTo(COURSE_PRICE) != 0) {
            return false;
        }

        return true;
    } catch (JSONException e) {
        return false;
    }
}
}