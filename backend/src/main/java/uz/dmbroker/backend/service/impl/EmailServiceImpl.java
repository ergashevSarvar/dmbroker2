package uz.dmbroker.backend.service.impl;

import org.springframework.stereotype.Service;
import uz.dmbroker.backend.service.EmailService;

import java.util.logging.Logger;

@Service
public class EmailServiceImpl implements EmailService {

    private static final Logger logger = Logger.getLogger(EmailServiceImpl.class.getName());

    @Override
    public void sendPasswordResetEmail(String to, String code) {
        // Email yuborishni simulyatsiya qilish
        logger.info("SIMULATED EMAIL: Sending password reset email to " + to + " with code: " + code);
        
        // Haqiqiy email yuborish o'rniga, faqat log yozamiz
        String emailContent = createPasswordResetEmailTemplate(code);
        logger.info("Email content would be: " + emailContent.substring(0, 100) + "... [truncated]");
    }
    
    private String createPasswordResetEmailTemplate(String code) {
        return "<!DOCTYPE html>\n" +
                "<html>\n" +
                "<head>\n" +
                "    <meta charset=\"UTF-8\">\n" +
                "    <meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">\n" +
                "    <title>Parolni Tiklash</title>\n" +
                "    <style>\n" +
                "        body {\n" +
                "            font-family: Arial, sans-serif;\n" +
                "            line-height: 1.6;\n" +
                "            color: #333;\n" +
                "            margin: 0;\n" +
                "            padding: 0;\n" +
                "        }\n" +
                "        .container {\n" +
                "            max-width: 600px;\n" +
                "            margin: 0 auto;\n" +
                "            padding: 20px;\n" +
                "        }\n" +
                "        .header {\n" +
                "            background-color: #4f46e5;\n" +
                "            color: white;\n" +
                "            padding: 20px;\n" +
                "            text-align: center;\n" +
                "            border-radius: 5px 5px 0 0;\n" +
                "        }\n" +
                "        .header h1 {\n" +
                "            margin: 0;\n" +
                "        }\n" +
                "        .header .logo-text {\n" +
                "            font-size: 24px;\n" +
                "            font-weight: bold;\n" +
                "        }\n" +
                "        .header .dm {\n" +
                "            color: #facc15;\n" +
                "        }\n" +
                "        .header .servis {\n" +
                "            color: #f97316;\n" +
                "        }\n" +
                "        .content {\n" +
                "            background-color: #f9fafb;\n" +
                "            padding: 20px;\n" +
                "            border-radius: 0 0 5px 5px;\n" +
                "            border: 1px solid #e5e7eb;\n" +
                "            border-top: none;\n" +
                "        }\n" +
                "        .code-container {\n" +
                "            margin: 30px 0;\n" +
                "            text-align: center;\n" +
                "        }\n" +
                "        .code {\n" +
                "            font-size: 32px;\n" +
                "            font-weight: bold;\n" +
                "            letter-spacing: 5px;\n" +
                "            background-color: #e5e7eb;\n" +
                "            padding: 10px 20px;\n" +
                "            border-radius: 5px;\n" +
                "            color: #4f46e5;\n" +
                "        }\n" +
                "        .footer {\n" +
                "            text-align: center;\n" +
                "            margin-top: 20px;\n" +
                "            font-size: 12px;\n" +
                "            color: #6b7280;\n" +
                "        }\n" +
                "    </style>\n" +
                "</head>\n" +
                "<body>\n" +
                "    <div class=\"container\">\n" +
                "        <div class=\"header\">\n" +
                "            <div class=\"logo-text\">\n" +
                "                <span class=\"dm\">DM</span> BROKER <span class=\"servis\">SERVIS</span>\n" +
                "            </div>\n" +
                "        </div>\n" +
                "        <div class=\"content\">\n" +
                "            <h2>Parolni tiklash</h2>\n" +
                "            <p>Hurmatli foydalanuvchi,</p>\n" +
                "            <p>Siz parolni tiklash uchun so'rov yubordingiz. Parolni tiklash uchun quyidagi kodni kiriting:</p>\n" +
                "            \n" +
                "            <div class=\"code-container\">\n" +
                "                <span class=\"code\">" + code + "</span>\n" +
                "            </div>\n" +
                "            \n" +
                "            <p>Agar siz bu so'rovni yubormaganingizni bilsangiz, iltimos, ushbu xabarni e'tiborsiz qoldiring.</p>\n" +
                "            <p>Hurmat bilan,<br>DM BROKER SERVIS jamoasi</p>\n" +
                "        </div>\n" +
                "        <div class=\"footer\">\n" +
                "            <p>Bu avtomatik xabar. Iltimos, javob bermang.</p>\n" +
                "            <p>&copy; " + java.time.Year.now().getValue() + " DM BROKER SERVIS. Barcha huquqlar himoyalangan.</p>\n" +
                "        </div>\n" +
                "    </div>\n" +
                "</body>\n" +
                "</html>";
    }
} 