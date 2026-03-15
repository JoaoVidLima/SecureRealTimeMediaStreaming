# Secure Real Time Media Streaming
## First Optional Assignment CripAA 2026

**Author:** João Lima 72943

---

## Objectives

### Challenge 1: AES-GCM
Implementation of **Authenticated Encryption with Associated Data (AEAD)** using AES in GCM mode.
* **Goal:** Establish a secure channel between `streamServer.hjStreamServer` and `UDP_Proxy.hjUDPproxy`.
* **Properties:** Confidentiality, Integrity, and Authenticity.

### Challenge 2: ChaCha20-Poly1305
Switching encrypting/decrypting to the **ChaCha20-Poly1305** scheme.
* **Goal:** Compare the behavior and integration of different authenticated encryption mechanisms in a real-time streaming system.
* **Properties:** Confidentiality, Integrity, and Authenticity.

### Challenge 3: Deterministic PRG Stream Cipher
Design and implementation of a custom **Deterministic Pseudorandom Generator (DPRG)**.
* **Mechanism:** Shared-seed bitwise XOR.
* **Key Requirement:** Strict keystream synchronization between Server and Proxy via a shared seed to ensure lossless frame recovery.

---

## Compilation and Execution

### 1. Cleaning and Compiling
Run these commands from the **Project Root** to ensure all old files are removed and dependencies are correctly linked.

**Windows (PowerShell):**
```powershell
# Remove old compiled classes
Get-ChildItem -Include *.class -Recurse | Remove-Item

# Compile everything from root
javac utils/CryptoTools.java UDP_Proxy/hjUDPproxy.java streamServer/hjStreamServer.java
```

### 2. VLC player listening to
```
udp://:7777
```

### 3. Running Proxy and Server
#### Running Proxy
```powershell
java UDP_Proxy/hjUDPproxy
```
#### Running Server
```powershell
java streamServer/hjStreamServer streamServer/movies/monsters.dat localhost 8888
```
