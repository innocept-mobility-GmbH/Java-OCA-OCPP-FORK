package de.innocept.ocpp;

import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

import com.google.gson.JsonArray;
import com.google.gson.JsonParser;
import de.innocept.ocpp.feature.Feature;
import de.innocept.ocpp.feature.function.Function;
import de.innocept.ocpp.model.Confirmation;
import de.innocept.ocpp.model.Request;
import de.innocept.ocpp.model.RequestWithId;
import de.innocept.ocpp.v21.feature.BootNotificationFeature;
import de.innocept.ocpp.v21.feature.HeartbeatFeature;
import de.innocept.ocpp.v21.model.messages.BootNotificationRequest;
import de.innocept.ocpp.v21.model.messages.BootNotificationResponse;
import de.innocept.ocpp.v21.model.types.BootReasonEnum;
import de.innocept.ocpp.v21.model.types.ChargingStation;
import de.innocept.ocpp.v21.model.types.RegistrationStatusEnum;
import java.time.ZonedDateTime;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.Test;
import org.mockito.ArgumentCaptor;

/** Exercises the new RPC frames through the real JSON communicator and session. */
public class SessionRpc21Test {
  private Receiver receiver;
  private RadioEvents radioEvents;
  private SessionEvents events;
  private FeatureRepository features;
  private Session session;

  private void setup(ProtocolVersion protocolVersion) {
    receiver = mock(Receiver.class);
    events = mock(SessionEvents.class);
    doAnswer(invocation -> {
      radioEvents = invocation.getArgument(0);
      return null;
    }).when(receiver).accept(any());
    features = new FeatureRepository(protocolVersion);
    session = new Session(
        new JSONCommunicator(receiver, false), new Queue(), new SimplePromiseFulfiller(), features);
    session.accept(events);
  }

  @Test
  public void malformedOcpp21ConfirmationProducesCallResultError() throws Exception {
    setup(ProtocolVersion.OCPP2_1);
    features.addFeature(new BootNotificationFeature(mock(Function.class)));
    String id = session.storeRequest(new BootNotificationRequest(
        new ChargingStation("Test station", "Test vendor"), BootReasonEnum.PowerUp));

    radioEvents.receivedMessage("[3,\"" + id + "\",{\"status\":\"Accepted\","
        + "\"currentTime\":\"2026-10-06T10:00:00Z\"}]");

    ArgumentCaptor<Object> frame = ArgumentCaptor.forClass(Object.class);
    verify(receiver).send(frame.capture());
    JsonArray parsed = new JsonParser().parse(frame.getValue().toString()).getAsJsonArray();
    assertEquals(5, parsed.get(0).getAsInt());
    assertEquals(id, parsed.get(1).getAsString());
    assertEquals("OccurrenceConstraintViolation", parsed.get(2).getAsString());
  }

  @Test
  public void callResultErrorIsDeliveredOnlyToOcpp21Session() {
    setup(ProtocolVersion.OCPP2_1);
    radioEvents.receivedMessage("[5,\"response-id\",\"FormatViolation\",\"Invalid response\",{}]");
    verify(events).handleConfirmationError("response-id", "FormatViolation", "Invalid response", "{}");

    setup(ProtocolVersion.OCPP1_6);
    radioEvents.receivedMessage("[5,\"response-id\",\"FormatViolation\",\"Invalid response\",{}]");
    verifyNoInteractions(events);
  }

  @Test
  public void sendMessageDispatchesWithoutAConfirmation() throws Exception {
    setup(ProtocolVersion.OCPP2_1);
    features.addFeature(new Feature() {
      public Class<? extends Request> getRequestType() { return Notification.class; }
      public Class<? extends Confirmation> getConfirmationType() { return null; }
      public String getAction() { return "NotifyPeriodicEventStream"; }
      public Confirmation handleRequest(UUID sessionId, Request request) { return null; }
    });

    radioEvents.receivedMessage("[6,\"notification-id\",\"NotifyPeriodicEventStream\",{}]");

    ArgumentCaptor<Request> request = ArgumentCaptor.forClass(Request.class);
    verify(events).handleRequest(request.capture());
    assertEquals("notification-id", request.getValue().getOcppMessageId());
    verify(receiver, never()).send(any());
    verify(events, never()).asyncCompleteRequest(any(), any());
  }

  @Test
  public void sendMessageCannotBypassHeartbeatCallSemantics() throws Exception {
    setup(ProtocolVersion.OCPP2_1);
    features.addFeature(new HeartbeatFeature(mock(Function.class)));
    radioEvents.receivedMessage("[6,\"notification-id\",\"Heartbeat\",{}]");
    verify(events, never()).handleRequest(any());
    verify(receiver, never()).send(any());
  }

  @Test
  public void sendMessageIsIgnoredForOcpp16() throws Exception {
    setup(ProtocolVersion.OCPP1_6);
    radioEvents.receivedMessage("[6,\"notification-id\",\"NotifyPeriodicEventStream\",{}]");
    verify(events, never()).handleRequest(any());
    verify(receiver, never()).send(any());
  }

  @Test
  public void confirmationCallbackRunsAfterTheFrameHasBeenSent() throws Exception {
    setup(ProtocolVersion.OCPP2_1);
    AtomicBoolean sent = new AtomicBoolean();
    AtomicBoolean completed = new AtomicBoolean();
    doAnswer(invocation -> { sent.set(true); return null; }).when(receiver).send(any());
    BootNotificationResponse response = new BootNotificationResponse(
        ZonedDateTime.parse("2026-10-06T10:00:00Z"), 300, RegistrationStatusEnum.Accepted);
    response.setCompletedHandler(() -> {
      assertTrue(sent.get());
      completed.set(true);
    });

    session.sendConfirmation("boot-id", "BootNotification", response);

    assertTrue(completed.get());
  }

  public static class Notification extends RequestWithId {
    public boolean transactionRelated() { return false; }
    public boolean validate() { return true; }
  }
}
