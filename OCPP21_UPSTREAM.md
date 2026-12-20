# OCPP 2.1 upstream port

The `de.innocept.ocpp.v21` models and functional blocks were imported from
ChargeTimeEU/Java-OCA-OCPP commit
`d098fc6616b374357f284257e060042791a4783b` and adapted only to this fork's package
namespace. The source license headers are retained.

OCPP 1.6-J and OCPP 2.1 share `MultiProtocolJSONServer`. Register legacy profiles
under `ProtocolVersion.OCPP1_6` and the 2.1 functional blocks under
`ProtocolVersion.OCPP2_1`. Each connection selects its own feature repository
using the negotiated WebSocket subprotocol (`ocpp1.6` or `ocpp2.1`). When 1.6 is
registered, connections without a subprotocol retain the legacy 1.6 behavior.
Explicit unsupported subprotocols are rejected; they never silently select 1.6.

The existing authentication, health-check, proxy-address, confirmation-completed,
and asynchronous-response hooks are retained. The JSON RPC transport additionally
recognizes OCPP 2.1 CALLRESULTERROR (5) and SEND (6). SEND actions must have no
confirmation type; ordinary requests such as TransactionEvent remain CALL (2).

Gradle builds now support Java 21 and Gradle 8.13. Compile the library with
`JAVA_HOME=$(/usr/libexec/java_home -v 21) ./gradlew :ocpp-v2:compileJava`.

## Fork compatibility audit

The starting point is fork commit `e3a7a82c`, including its earlier custom
commits. The port adds 2.1 models to that checkout rather than replacing its
existing source tree. In particular:

| Existing behavior | Multi-protocol integration |
| --- | --- |
| `de.innocept.ocpp` namespace | Retained in the original modules and used for the imported 2.1 sources. |
| Removed 1.6 password-length restriction (`251b1f04`) | Applied to `MultiProtocolWebSocketListener` as well. The application authentication handler validates the actual credentials. OCPP 2.x keeps its own configured length bounds. |
| Wallbe `DataTransfer_wallbe_evccRegister` trigger (`739a3e38`) | Preserved in the 1.6 enum and profile; verified on the real WebSocket transport. |
| Confirmation-completed callbacks | Preserved in the shared communicator; verified after synchronous and deferred replies. |
| Deferred `asyncCompleteRequest` responses | Preserved, including identical message IDs on different 1.6/2.1 sessions. |
| HTTP health-check draft | Preserved; health requests do not become charger sessions. |
| `X-Forwarded-For` session metadata | Preserved for the application session callback. |
| Connections without a subprotocol | Accepted as 1.6 when 1.6 is enabled. Explicit unsupported versions are rejected to avoid treating a newer protocol as 1.6. |
| Existing 1.6 profiles and models | Retained, including security extensions and vendor additions. |

The service's `OcppParallelWebSocketTest` exercises the changed integration path
with real sockets. Unknown subprotocols and authentication rejections now emit
warnings identifying the rejection stage without logging credentials.
