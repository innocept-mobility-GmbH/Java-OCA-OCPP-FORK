package de.innocept.ocpp.jsonserverimplementation.handler;

import de.innocept.ocpp.feature.profile.ServerCoreEventHandler;
import de.innocept.ocpp.jsonserverimplementation.config.TestServerCoreProfileConfig;
import de.innocept.ocpp.jsonserverimplementation.config.TestServerEventConfig;
import de.innocept.ocpp.model.core.AuthorizationStatus;
import de.innocept.ocpp.model.core.AuthorizeConfirmation;
import de.innocept.ocpp.model.core.AuthorizeRequest;
import lombok.extern.slf4j.Slf4j;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.junit4.SpringRunner;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

@RunWith(SpringRunner.class)
@Slf4j
@Import({TestServerCoreProfileConfig.class, TestServerEventConfig.class})
public class AuthorizeHandlerTest {

    @Autowired
    private ServerCoreEventHandler serverCoreEventHandler;

    @Test
    public void testAuthorizeHandlerMethod() throws Exception {
        UUID randomId = UUID.randomUUID();
        String testIdTag = "Test";
        AuthorizeRequest request = new AuthorizeRequest(testIdTag);
        AuthorizeConfirmation confirmation = serverCoreEventHandler.handleAuthorizeRequest(randomId, request);
        assertEquals(AuthorizationStatus.Accepted, confirmation.getIdTagInfo().getStatus());
    }
}
