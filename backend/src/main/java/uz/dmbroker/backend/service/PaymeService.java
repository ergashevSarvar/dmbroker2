package uz.dmbroker.backend.service;

import org.json.JSONException;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.dmbroker.backend.entity.PaymentLog;
import uz.dmbroker.backend.entity.User;
import uz.dmbroker.backend.entity.PaymeTransaction;
import uz.dmbroker.backend.repository.PaymentLogRepository;
import uz.dmbroker.backend.repository.UserRepository;
import uz.dmbroker.backend.repository.PaymeTransactionRepository;
import uz.dmbroker.backend.utils.PaymeUtil;

import java.math.BigDecimal;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
public class PaymeService {

    private static final BigDecimal COURSE_PRICE = new BigDecimal("2500000");
    
    @Autowired
    private PaymentLogRepository paymentLogRepository;
    
    @Autowired
    private UserRepository userRepository;
    
    @Autowired
    private PaymeTransactionRepository paymeTransactionRepository;
    
    /**
     * Check payment status by transaction ID
     * @param transactionId Payme transaction ID
     * @return Map with payment status information
     */
    public Map<String, Object> checkPaymentStatus(String transactionId) {
        Map<String, Object> result = new HashMap<>();
        
        Optional<PaymentLog> paymentLogOptional = paymentLogRepository.findByTransactionId(transactionId);
        if (paymentLogOptional.isEmpty()) {
            result.put("status", "NOT_FOUND");
            result.put("message", "Transaction not found");
            return result;
        }
        
        PaymentLog paymentLog = paymentLogOptional.get();
        result.put("status", paymentLog.getStatusPayment());
        result.put("amount", paymentLog.getAmount());
        result.put("created_date", paymentLog.getCreatedDate());
        result.put("last_modified_date", paymentLog.getLastModifiedDate());
        result.put("state", paymentLog.getStatusPayment());
        
        // Additional processing for successful payments
        if ("SUCCESS".equals(paymentLog.getStatusPayment())) {
            // Update user subscription status if needed
            // updateUserSubscription(paymentLog.getUserId());
            result.put("message", "Payment successful");
        } else if ("CANCELLED".equals(paymentLog.getStatusPayment())) {
            result.put("message", "Payment was cancelled");
            result.put("reason", paymentLog.getCancelReason());
        } else {
            result.put("message", "Payment is in progress");
        }
        
        return result;
    }
    
    /**
     * Update user subscription after successful payment
     * @param userId ID of the user
     */
    private void updateUserSubscription(String userId) {
        // This method would update the user's subscription status in your database
        // For example, grant access to the premium course, update subscription end date, etc.
        Optional<User> userOptional = userRepository.findById(userId);
        
        if (userOptional.isPresent()) {
            User user = userOptional.get();
            // Update user's subscription status
            // This is just an example - modify according to your User entity structure
            // user.setPremiumAccess(true);
            // user.setSubscriptionEndDate(calculateEndDate());
            // userRepository.save(user);
            
            // Log the subscription update
            System.out.println("User " + userId + " subscription updated to premium at " + new Date());
        }
    }
    
    /**
     * Handle Payme transaction based on the method
     */
    @Transactional
    public ResponseEntity<Object> handlePaymeTransaction(String jsonRequest) {
        JSONObject jsonObject;
        try {
            jsonObject = new JSONObject(jsonRequest);
        } catch (JSONException e) {
            return PaymeUtil.errorResponse(-32700, "JSON parsing error", null);
        }
        
        try {
            String method = jsonObject.getString("method");
            
            return switch (method) {
                case "CheckPerformTransaction" -> checkPerformTransaction(jsonObject);
                case "CreateTransaction" -> createTransaction(jsonObject);
                case "PerformTransaction" -> performTransaction(jsonObject);
                case "CancelTransaction" -> cancelTransaction(jsonObject);
                case "CheckTransaction" -> checkTransaction(jsonObject);
                case "GetStatement" -> getStatement(jsonObject);
                default -> PaymeUtil.errorResponse(-32601, "Method not found", jsonObject.optInt("id"));
            };
        } catch (Exception e) {
            return PaymeUtil.errorResponse(-32400, "System error", jsonObject.optInt("id"));
        }
    }
    
    /**
     * CheckPerformTransaction - First step to validate payment
     */
    private ResponseEntity<Object> checkPerformTransaction(JSONObject jsonObject) {
        try {
            // Validate request
            if (!jsonObject.has("id") || !jsonObject.has("method") || !jsonObject.has("params")) {
                return PaymeUtil.errorResponse(-32600, "Invalid request", jsonObject.optInt("id"));
            }
            
            JSONObject params = jsonObject.getJSONObject("params");
            if (!params.has("amount") || !params.has("account")) {
                return PaymeUtil.errorResponse(-32600, "Invalid request parameters", jsonObject.optInt("id"));
            }
            
            JSONObject account = params.getJSONObject("account");
            if (!account.has("user_id")) {
                return PaymeUtil.errorResponse(-32600, "Missing user_id parameter", jsonObject.optInt("id"));
            }
            
            // Get values
            String userId = account.getString("user_id");
            BigDecimal amount = new BigDecimal(params.getString("amount"));
            // Convert from tiyin to sum (1 sum = 100 tiyin)
            amount = amount.divide(new BigDecimal("100"));
            
            // Validate amount
            if (!amount.equals(COURSE_PRICE)) {
                return PaymeUtil.errorResponse(-31001, "Incorrect amount", jsonObject.optInt("id"));
            }
            
            // Validate user
            Optional<User> userOptional = userRepository.findById(userId);
            if (userOptional.isEmpty()) {
                return PaymeUtil.errorResponse(-31051, "User not found", jsonObject.optInt("id"));
            }
            
            // User exists and amount is correct, allow payment
            JSONObject result = new JSONObject();
            JSONObject allow = new JSONObject();
            allow.put("allow", true);
            result.put("result", allow);
            
            return ResponseEntity.ok(result.toMap());
            
        } catch (Exception e) {
            return PaymeUtil.errorResponse(-32400, "System error", jsonObject.optInt("id"));
        }
    }
    
    /**
     * CreateTransaction - Create transaction record
     */
    
    private ResponseEntity<Object> createTransaction(JSONObject jsonObject) {
        try {
            // Validate request
            if (!jsonObject.has("id") || !jsonObject.has("method") || !jsonObject.has("params")) {
                return PaymeUtil.errorResponse(-32600, "Invalid request", jsonObject.optInt("id"));
            }

            JSONObject params = jsonObject.getJSONObject("params");
            if (!params.has("id") || !params.has("time") || !params.has("amount") || !params.has("account")) {
                return PaymeUtil.errorResponse(-32600, "Invalid request parameters", jsonObject.optInt("id"));
            }

            JSONObject account = params.getJSONObject("account");
            if (!account.has("user_id")) {
                return PaymeUtil.errorResponse(-32600, "Missing user_id parameter", jsonObject.optInt("id"));
            }

            // Get values
            String transactionId = params.getString("id");
            String userId = account.getString("user_id");
            BigDecimal amount = new BigDecimal(params.getString("amount"));
            // Convert from tiyin to sum (1 sum = 100 tiyin)
            amount = amount.divide(new BigDecimal("100"));
            // Validate amount
            if (amount.compareTo(COURSE_PRICE) != 0) {
                return PaymeUtil.errorResponse(-31001, "Incorrect amount", jsonObject.optInt("id"));
            }

            // Validate user
            Optional<User> userOptional = userRepository.findById(userId);
            if (userOptional.isEmpty()) {
                return PaymeUtil.errorResponse(-31051, "User not found", jsonObject.optInt("id"));
            }

            // Check for existing transaction
            Optional<PaymeTransaction> existingTransaction = paymeTransactionRepository.findByTransactionId(transactionId);
            if (existingTransaction.isPresent()) {
                PaymeTransaction transaction = existingTransaction.get();
                return generateSuccessResponse(jsonObject.optInt("id"), Map.of(
                        "create_time", transaction.getInstime().toEpochMilli(),
                        "transaction", transaction.getId().toString(),
                        "amount", transaction.getAmount(),
                        "user_id", transaction.getUserId().toString(),
                        "state", transaction.getStatusPayment()
                ));
            }

            // Create transaction record
            Date createTime = new Date();
            PaymeTransaction transaction = new PaymeTransaction();
            transaction.setTransactionId(transactionId);
            transaction.setUserId(UUID.fromString(userId));
            transaction.setAmount(amount);
            transaction.setStatusPayment(1); // Created
            paymeTransactionRepository.save(transaction);

            // Return response
            JSONObject result = new JSONObject();
            JSONObject transactionInfo = new JSONObject();
            transactionInfo.put("create_time", createTime.getTime());
            transactionInfo.put("transaction", transaction.getId().toString());
            transactionInfo.put("amount", amount);
            transactionInfo.put("user_id", transaction.getUserId().toString());
            transactionInfo.put("state", 1);
            result.put("result", transactionInfo);

            return ResponseEntity.ok(result.toMap());

        } catch (Exception e) {
            return PaymeUtil.errorResponse(-32400, "System error", jsonObject.optInt("id"));
        }
    }
    
    /**
     * PerformTransaction - Confirm transaction
     */
    private ResponseEntity<Object> performTransaction(JSONObject jsonObject) {
        try {
            // Validate request
            if (!jsonObject.has("id") || !jsonObject.has("method") || !jsonObject.has("params")) {
                return PaymeUtil.errorResponse(-32600, "Invalid request", jsonObject.optInt("id"));
            }
            
            JSONObject params = jsonObject.getJSONObject("params");
            if (!params.has("id")) {
                return PaymeUtil.errorResponse(-32600, "Missing transaction id", jsonObject.optInt("id"));
            }
            
            // Get values
            String transactionId = params.getString("id");
            
            // Find transaction
            Optional<PaymentLog> transactionOptional = paymentLogRepository.findByTransactionId(transactionId);
            if (transactionOptional.isEmpty()) {
                return PaymeUtil.errorResponse(-31003, "Transaction not found", jsonObject.optInt("id"));
            }
            
            PaymentLog paymentLog = transactionOptional.get();
            
            // Check if transaction was canceled
            if ("CANCELLED".equals(paymentLog.getStatusPayment())) {
                return PaymeUtil.errorResponse(-31052, "Transaction was canceled", jsonObject.optInt("id"));
            }
            
            // Update transaction status
            // paymentLog.setPaymentStatus("SUCCESS");
            // paymentLog.setState(2); // Confirmed
            Date performTime = new Date();
            paymentLogRepository.save(paymentLog);
            
            // Here you could add additional logic to grant access to the course
            // updateUserSubscription(paymentLog.getUserId());
            
            // Return response
            JSONObject result = new JSONObject();
            JSONObject transaction = new JSONObject();
            transaction.put("perform_time", performTime.getTime());
            transaction.put("transaction", paymentLog.getId().toString());
            transaction.put("state", 2);
            result.put("result", transaction);
            
            return ResponseEntity.ok(result.toMap());
            
        } catch (Exception e) {
            return PaymeUtil.errorResponse(-32400, "System error", jsonObject.optInt("id"));
        }
    }
    
    /**
     * CancelTransaction - Cancel transaction
     */
    private ResponseEntity<Object> cancelTransaction(JSONObject jsonObject) {
        try {
            // Validate request
            if (!jsonObject.has("id") || !jsonObject.has("method") || !jsonObject.has("params")) {
                return PaymeUtil.errorResponse(-32600, "Invalid request", jsonObject.optInt("id"));
            }
            
            JSONObject params = jsonObject.getJSONObject("params");
            if (!params.has("id") || !params.has("reason")) {
                return PaymeUtil.errorResponse(-32600, "Missing parameters", jsonObject.optInt("id"));
            }
            
            // Get values
            String transactionId = params.getString("id");
            int reason = params.getInt("reason");
            
            // Find transaction
            Optional<PaymentLog> transactionOptional = paymentLogRepository.findByTransactionId(transactionId);
            if (transactionOptional.isEmpty()) {
                return PaymeUtil.errorResponse(-31003, "Transaction not found", jsonObject.optInt("id"));
            }
            
            PaymentLog paymentLog = transactionOptional.get();
            
            // Determine cancel state
            int state;
            if ("SUCCESS".equals(paymentLog.getStatusPayment())) {
                state = -2; // Canceled after perform
            } else {
                state = -1; // Canceled before perform
            }
            
            // Update transaction status
            // paymentLog.setPaymentStatus("CANCELLED");
            // paymentLog.setState(state);
            paymentLog.setCancelReason(String.valueOf(reason));
            Date cancelTime = new Date();
            paymentLogRepository.save(paymentLog);
            
            // Return response
            JSONObject result = new JSONObject();
            JSONObject transaction = new JSONObject();
            transaction.put("cancel_time", cancelTime.getTime());
            transaction.put("transaction", paymentLog.getId().toString());
            transaction.put("state", state);
            result.put("result", transaction);
            
            return ResponseEntity.ok(result.toMap());
            
        } catch (Exception e) {
            return PaymeUtil.errorResponse(-32400, "System error", jsonObject.optInt("id"));
        }
    }
    
    /**
     * CheckTransaction - Get transaction info
     */
    private ResponseEntity<Object> checkTransaction(JSONObject jsonObject) {
        try {
            if (!jsonObject.has("id") || !jsonObject.has("method") || !jsonObject.has("params")) {
                return PaymeUtil.errorResponse(-32600, "Invalid request", jsonObject.optInt("id"));
            }

            JSONObject params = jsonObject.getJSONObject("params");
            if (!params.has("id")) {
                return PaymeUtil.errorResponse(-32600, "Missing transaction id", jsonObject.optInt("id"));
            }

            String transactionId = params.getString("id");

            Optional<PaymeTransaction> transactionOptional = paymeTransactionRepository.findByTransactionId(transactionId);
            if (transactionOptional.isEmpty()) {
                return PaymeUtil.errorResponse(-31003, "Transaction not found", jsonObject.optInt("id"));
            }

            PaymeTransaction transaction = transactionOptional.get();

            JSONObject result = new JSONObject();
            JSONObject transactionInfo = new JSONObject();
            transactionInfo.put("transaction", transaction.getTransactionId());
            transactionInfo.put("state", transaction.getStatusPayment());

            result.put("result", transactionInfo);
            return ResponseEntity.ok(result.toMap());

        } catch (Exception e) {
            return PaymeUtil.errorResponse(-32400, "System error", jsonObject.optInt("id"));
        }
    }
    
    /**
     * GetStatement - Get transactions list (simplified)
     */
    private ResponseEntity<Object> getStatement(JSONObject jsonObject) {
        try {
            // This method is simplified. In a real implementation, you would filter by date range
            // and return a list of transactions. Here we just return an empty result.
            JSONObject result = new JSONObject();
            result.put("result", new JSONObject().put("transactions", new JSONObject[]{}));
            return ResponseEntity.ok(result.toMap());
        } catch (Exception e) {
            return PaymeUtil.errorResponse(-32400, "System error", jsonObject.optInt("id"));
        }
    }

    public boolean checkPerformTransaction(Long userId, int amount) {
        // Implement logic to check if the transaction can be performed
        // For example, check if the user exists and the amount is correct
        return true; // Placeholder
    }

    public PaymeTransaction createTransaction(String userId, String transactionId) {
        // Implement logic to create a new transaction
        PaymeTransaction transaction = new PaymeTransaction();
        transaction.setUserId(UUID.fromString(userId)); // Convert String to UUID
        transaction.setTransactionId(transactionId);
        transaction.setStatusPayment(0); // Initial status
        return paymeTransactionRepository.save(transaction);
    }

    public Optional<PaymeTransaction> getTransactionById(String transactionId) {
        // Implement logic to retrieve a transaction by its ID
        return paymeTransactionRepository.findByTransactionId(transactionId);
    }

    public void updateTransactionStatus(String transactionId, int status) {
        // Implement logic to update the transaction status
        Optional<PaymeTransaction> transactionOpt = paymeTransactionRepository.findByTransactionId(transactionId);
        if (transactionOpt.isPresent()) {
            PaymeTransaction transaction = transactionOpt.get();
            transaction.setStatusPayment(status);
            paymeTransactionRepository.save(transaction);
        }
    }

    private ResponseEntity<Object> generateSuccessResponse(int id, Map<String, Object> result) {
        Map<String, Object> response = new HashMap<>();
        response.put("jsonrpc", "2.0");
        response.put("id", id);
        response.put("result", result);
        return ResponseEntity.ok(response);
    }
} 