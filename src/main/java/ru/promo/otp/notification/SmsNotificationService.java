package ru.promo.otp.notification;

import org.jsmpp.bean.Alphabet;
import org.jsmpp.bean.BindType;
import org.jsmpp.bean.ESMClass;
import org.jsmpp.bean.GeneralDataCoding;
import org.jsmpp.bean.NumberingPlanIndicator;
import org.jsmpp.bean.RegisteredDelivery;
import org.jsmpp.bean.SMSCDeliveryReceipt;
import org.jsmpp.bean.TypeOfNumber;
import org.jsmpp.session.BindParameter;
import org.jsmpp.session.SMPPSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ru.promo.otp.config.AppConfig;

import java.nio.charset.StandardCharsets;

public class SmsNotificationService implements NotificationChannel {
    private static final Logger logger = LoggerFactory.getLogger(SmsNotificationService.class);

    private final boolean enabled;
    private final String host;
    private final int port;
    private final String systemId;
    private final String password;
    private final String systemType;
    private final String sourceAddress;

    public SmsNotificationService(AppConfig config) {
        this.enabled = config.getBoolean("sms.enabled");
        this.host = config.get("smpp.host");
        this.port = config.getInt("smpp.port");
        this.systemId = config.get("smpp.system_id");
        this.password = config.get("smpp.password");
        this.systemType = config.get("smpp.system_type");
        this.sourceAddress = config.get("smpp.source_addr");
    }

    @Override
    public void sendCode(String destination, String code) {
        if (!enabled) {
            logger.info("SMS disabled. Код для {}: {}", destination, code);
            return;
        }
        SMPPSession session = new SMPPSession();
        try {
            BindParameter bindParameter = new BindParameter(
                    BindType.BIND_TX,
                    systemId,
                    password,
                    systemType,
                    TypeOfNumber.UNKNOWN,
                    NumberingPlanIndicator.UNKNOWN,
                    sourceAddress
            );
            session.connectAndBind(host, port, bindParameter);
            session.submitShortMessage(
                    systemType,
                    TypeOfNumber.UNKNOWN,
                    NumberingPlanIndicator.UNKNOWN,
                    sourceAddress,
                    TypeOfNumber.UNKNOWN,
                    NumberingPlanIndicator.UNKNOWN,
                    destination,
                    new ESMClass(),
                    (byte) 0,
                    (byte) 1,
                    null,
                    null,
                    new RegisteredDelivery(SMSCDeliveryReceipt.DEFAULT),
                    (byte) 0,
                    new GeneralDataCoding(Alphabet.ALPHA_DEFAULT),
                    (byte) 0,
                    ("Your code: " + code).getBytes(StandardCharsets.UTF_8)
            );
            logger.info("OTP-код отправлен через SMPP на {}", destination);
        } catch (Exception e) {
            throw new IllegalStateException("Не удалось отправить SMS через SMPP", e);
        } finally {
            session.unbindAndClose();
        }
    }
}
