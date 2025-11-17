package de.innocept.ocpp.jsonserverimplementation.server;

import de.innocept.ocpp.JSONServer;
import de.innocept.ocpp.ServerEvents;
import de.innocept.ocpp.feature.profile.ServerCoreProfile;
import de.innocept.ocpp.jsonserverimplementation.config.ApplicationConfiguration;
import de.innocept.ocpp.jsonserverimplementation.config.TestJsonServerConfig;
import de.innocept.ocpp.jsonserverimplementation.config.TestServerCoreProfileConfig;
import de.innocept.ocpp.jsonserverimplementation.config.TestServerEventConfig;
import lombok.extern.slf4j.Slf4j;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.junit4.SpringRunner;

import static org.junit.jupiter.api.Assertions.assertTrue;


@RunWith(SpringRunner.class)
@Slf4j
@Import({TestJsonServerConfig.class, TestServerCoreProfileConfig.class, TestServerEventConfig.class})
public class JsonServerImplTest {

    @Autowired
    private ServerEvents serverEvents;

    @Autowired
    private JSONServer jsonServer;

    @Autowired
    private ServerCoreProfile serverCoreProfile;

    @Test
    public void couldCreateJsonServerImpl() {
        ApplicationConfiguration applicationConfiguration = new ApplicationConfiguration();
        JsonServerImpl jsonServerImpl = new JsonServerImpl(serverEvents, jsonServer, applicationConfiguration);
        assertTrue(true);
    }
}
