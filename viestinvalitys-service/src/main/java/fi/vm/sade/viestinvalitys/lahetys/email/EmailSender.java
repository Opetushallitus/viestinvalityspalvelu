package fi.vm.sade.viestinvalitys.lahetys.email;

import java.io.ByteArrayOutputStream;
import java.util.List;

import fi.vm.sade.viestinvalitys.lahetys.config.Mode;
import fi.vm.sade.viestinvalitys.lahetys.model.Attachment;
import fi.vm.sade.viestinvalitys.lahetys.model.Vastaanottaja;
import fi.vm.sade.viestinvalitys.lahetys.model.Viesti;
import jakarta.mail.Message.RecipientType;
import lombok.extern.slf4j.Slf4j;
import org.simplejavamail.api.email.ContentTransferEncoding;
import org.simplejavamail.api.email.Email;
import org.simplejavamail.api.email.EmailPopulatingBuilder;
import org.simplejavamail.converter.EmailConverter;
import org.simplejavamail.email.EmailBuilder;
import org.simplejavamail.recipient.RecipientBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.core.SdkBytes;
import software.amazon.awssdk.services.ses.SesClient;
import software.amazon.awssdk.services.ses.model.RawMessage;
import software.amazon.awssdk.services.ses.model.SendRawEmailRequest;

@Slf4j
@Component
@ConditionalOnProperty(name = "viestinvalitys.lahetys.enabled", havingValue = "true")
public class EmailSender {

  private final SesClient sesClient;

  @Value("${viestinvalitys.ses.configuration-set-name}")
  private String configurationSetName;

  @Value("${viestinvalitys.ses.from-email-address}")
  private String fromEmailAddress;

  @Value("${viestinvalitys.mode:PRODUCTION}")
  private Mode mode;

  public EmailSender(SesClient sesClient) {
    this.sesClient = sesClient;
  }

  public String send(Viesti viesti, Vastaanottaja vastaanottaja, List<Attachment> liitteet) {
    EmailPopulatingBuilder builder =
            EmailBuilder.startingBlank()
                    .withContentTransferEncoding(ContentTransferEncoding.BASE_64)
                    .withSubject(viesti.otsikko());

    if (viesti.replyTo() != null) {
      builder = builder.withReplyTo(viesti.replyTo());
    }
    builder =
            switch (viesti.sisallonTyyppi()) {
              case TEXT -> builder.withPlainText(viesti.sisalto());
              case HTML -> builder.withHTMLText(viesti.sisalto());
            };
    for (Attachment a : liitteet) {
      builder = builder.withAttachment(a.nimi(), a.bytes(), a.contentType());
    }

    if (mode == Mode.PRODUCTION) {
      builder = builder.from(viesti.lahettaja().nimi(), viesti.lahettaja().sahkoposti());
      Email email = buildEmailTo(builder, vastaanottaja.kontakti().nimi(), vastaanottaja.kontakti().sahkoposti());
      return sendRaw(email);
    }
    return sendTest(vastaanottaja, builder.from(viesti.lahettaja().nimi(), fromEmailAddress));
  }

  private String sendTest(Vastaanottaja vastaanottaja, EmailPopulatingBuilder builder) {
    log.info("Lähetetään viestiä testimoodissa");
    String localPart = vastaanottaja.kontakti().sahkoposti().split("@")[0];
    if (localPart.endsWith("+bounce")) {
      return sendRaw(buildEmailTo(builder, null, "bounce@simulator.amazonses.com"));
    } else if (localPart.endsWith("+complaint")) {
      return sendRaw(buildEmailTo(builder, null, "complaint@simulator.amazonses.com"));
    } else if (localPart.endsWith("+success")) {
      return sendRaw(buildEmailTo(builder, null, "success@simulator.amazonses.com"));
    }
    log.info(buildEmailTo(builder, null, vastaanottaja.kontakti().sahkoposti()).toString());
    return vastaanottaja.tunniste().toString();
  }

  private static Email buildEmailTo(EmailPopulatingBuilder builder, String name, String address) {
    var recipient = new RecipientBuilder()
            .withAddressAndFixedNameOrProvided(address, name)
            .withType(RecipientType.TO)
            .build();
    return builder.withRecipients(recipient).buildEmail();
  }

  private String sendRaw(Email email) {
    byte[] raw;
    try {
      var stream = new ByteArrayOutputStream();
      EmailConverter.emailToMimeMessage(email).writeTo(stream);
      raw = stream.toByteArray();
    } catch (Exception e) {
      throw new RuntimeException("MIME serialization failed", e);
    }
    return sesClient
            .sendRawEmail(
                    SendRawEmailRequest.builder()
                            .configurationSetName(configurationSetName)
                            .rawMessage(RawMessage.builder().data(SdkBytes.fromByteArray(raw)).build())
                            .build())
            .messageId();
  }
}
