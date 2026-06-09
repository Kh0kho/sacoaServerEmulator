# Sacoa POS Server Emulator

A desktop GUI application that emulates a Sacoa arcade POS server, allowing you to test Sacoa card readers without a real Sacoa backend.

## Features

- Accepts connections from real Sacoa POS terminals
- Configurable attraction price
- Configurable play response: **Allowed** (show balance), **Add Balance** (show top-up amount), or **Declined**
- Live config updates while the server is running
- Timestamped event log with human-readable packet descriptions

## Requirements

- Java 17 or later

## Running

### Windows

Double-click `SacoaServerEmulator.exe`, or run:

```bat
run-gui.bat
```

### macOS / Linux

```bash
./run-gui.sh
```

Or run the JAR directly:

```bash
java -jar sacoa-server-emulator-gui-1.0.0.jar
```

## Usage

1. Set **Host** and **Port** (defaults: `0.0.0.0` / `3050`)
2. Configure **Attraction Price** and **Play Response**
3. Click **Start Server**
4. Connect your POS terminal — events appear in the log in real time
5. Adjust config and click **Apply Config** at any time without restarting
6. Click **Stop Server** to shut down

## Building from Source

Requires JDK 17+.

```bash
# Fat JAR (runs on any OS)
./gradlew shadowJar
# Output: build/libs/sacoa-server-emulator-gui-1.0.0.jar

# Windows executable (can be built cross-platform)
./gradlew createExe
# Output: build/launch4j/SacoaServerEmulator.exe
```

## Protocol

The emulator implements the Sacoa binary protocol over TCP:

| Operation      | Request byte | Response byte |
|----------------|:------------:|:-------------:|
| HEARTBEAT      | `0xa0`       | `0xa1`        |
| LOGIN_START    | `0x92`       | `0x93`        |
| LOGIN_FINISH   | `0x94`       | `0x95`        |
| UPDATE_FILES   | `0xe8`       | `0xe9`        |
| GET_ATTRACTION | `0xa2`       | `0xa3`        |
| PLAY           | `0x96`       | `0x97`        |

Packet format: `[0x8e 0x02][checksum][length][TLV entries...][0xff]`  
Request messages are 32 bytes with a CRC16-XModem trailer.
