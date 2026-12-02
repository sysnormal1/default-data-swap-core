# Default Data Swap
[![Maven Central](https://img.shields.io/maven-central/v/io.github.sysnormal1.commons.core/default-data-swap-core.svg)](https://central.sonatype.com/artifact/io.github.sysnormal1.commons.core/default-data-swap-core)
![Java](https://img.shields.io/badge/Java-21-blue)
![License](https://img.shields.io/badge/license-Apache%202.0-blue.svg)

This class is part of the Java project and is responsible for data swapping functionality.

## 📄 Overview

The `DefaultDataSwap` class provides mechanisms to exchange, serialize, or transform data objects in a flexible way.  
It may serve as a default implementation for data interchange layers or utility components.

## ⚙️ Key Features

- Default implementation for data swapping logic
- Supports flexible input/output data handling
- Integrates easily with other modules

## 📦 Maven Dependency

Add the dependency below to your `pom.xml`:

```xml
<dependency>
    <groupId>io.github.sysnormal1.commons.core</groupId>
    <artifactId>default-data-swap-core</artifactId>
    <version>0.0.7</version>
</dependency>
```

## 🧩 Example Usage

```java
// Example usage
DefaultDataSwap swapper = new DefaultDataSwap();
swapper.data = data;
swapper.success = true;
return swapper;
```

## 📝 Exception logging

`setException(exception)` and `setException(exception, marker)` log the exception they receive, so a `catch` that
only stores the exception in the swap still leaves a trace in the application log. Before 0.0.7 the exception was
only printed with `printStackTrace()`, which bypasses the logging framework.

| | Rule |
|---|---|
| **Logger** | the class that called `setException` (subclasses of `DefaultDataSwap` are skipped), so the log shows where the exception was handled and follows that class's log configuration |
| **Level** | by `httpStatusCode` after normalization: `4xx` (problem of the caller) → `WARN`; anything else (`5xx`, missing, or `200`, which becomes `500`) → `ERROR` |
| **Marker** | optional SLF4J `Marker`, passed to the logger untouched. The library never creates or interprets markers: what a marker means is up to the logging configuration (an appender, a filter, a monitoring tool) |
| **Message** | `"<message> (HTTP <code>)"`, with the stack trace |

A `null` exception only marks the failure and is not logged. Logging never throws: if the logger fails, the
exception is printed with `printStackTrace()` as before.

```java
try {
    result.data = repository.load(id);
    result.success = true;
} catch (IllegalArgumentException e) {
    result.httpStatusCode = 400;      // set the code first: a caller error is logged as WARN
    result.setException(e);
} catch (Exception e) {
    result.setException(e);           // ERROR, logged under this class
}

// with a marker defined by the application or by a logging tool
result.setException(e, MarkerFactory.getMarker("MY_MARKER"));
```

## 🧬 Clone the repository

To get started locally:

```bash
git clone https://github.com/sysnormal1/default-data-swap-core.git
cd default-data-swap
mvn install
```

## 🔧 Build and Local Test

```bash
mvn clean install
```

---

## ⚖️ License

This project is licensed under the **MIT License** — see the [LICENSE](LICENSE) file for details.

---

## 👤 Author

**Alencar Velozo**  
GitHub: [@aalencarvz1](https://github.com/aalencarvz1)

---

## 👤 Organization

**Sysnormal**  
GitHub: [@sysnormal1](https://github.com/sysnormal1)

---

