[![Generic badge](https://img.shields.io/badge/LOGGING-NEW-GREEN.svg)](https://shields.io/)

# Logging in CyberSource REST Client SDK (JAVA)
Logging framework has been introduced in the SDK which makes use of log4j2 and standardizes the logging so that it can be integrated with the logging in the client application.

## Setup
In order to leverage the new logging framework, all logging configuration settings are entrusted to the log4j2 framework. For this, a new file `log4j.xml` has to be added to contain the configuration properties. A sample file has been provided below.

For more detailed information on how to change this configuration file, refer to [Apache Log4j2 Configuration](https://logging.apache.org/log4j/2.x/manual/configuration.html).


## Log4j Configuration

### Sample log4j.xml File

```xml
<?xml version="1.0" encoding="UTF-8"?>

<!-- ################################################################################################################ -->
<!-- 	For information on how to change this configuration file,  -->
<!-- 	refer to https://logging.apache.org/log4j/2.x/manual/configuration.html -->
	
	<!-- 	Sensitive data masking is ENABLED by default via `%maskedMessage` in the patterns below. -->
	<!-- 	To disable masking, replace `%maskedMessage` with `%m` in the patterns below. -->
<!-- ################################################################################################################  -->

<Configuration status="warn">
	<Properties>
		<Property name="log-path">./logs</Property>
		<Property name="logFileName">application</Property>
	</Properties>
	<Appenders>
		<Console name="LogToConsole" target="SYSTEM_OUT">
			<PatternLayout pattern="%d{MM/dd/yy HH:mm:ss,SS:} [%t] %5p (%C{1}:%-1L) - %maskedMessage%n"/>
		</Console>
		<RollingFile name="RollingFile"
			fileName="${log-path}/${logFileName}.log"
			filePattern="${log-path}/${logFileName}-%d{yyyy-MM-dd}-%i.log">
			<PatternLayout>
				<pattern>%d{MM/dd/yy HH:mm:ss,SS:} [%t] %5p (%C{1}:%-1L) - %maskedMessage%n</pattern>
			</PatternLayout>
			<Policies>
				<TimeBasedTriggeringPolicy interval="1" modulate="true"/>
			</Policies>
			<DefaultRolloverStrategy max="4"/>
		</RollingFile>
	</Appenders>
	<Loggers>		
		<Logger name="com.cybersource" level="error" additivity="true">
			<AppenderRef ref="LogToConsole" level="error" />
		</Logger>
		<Logger name="Api" level="error" additivity="true">
			<AppenderRef ref="LogToConsole" level="error" />
		</Logger>
		<Logger name="Invoker" level="error" additivity="true">
			<AppenderRef ref="LogToConsole" level="error" />
		</Logger>
		<Logger name="samples" level="error" additivity="true">
			<AppenderRef ref="LogToConsole" level="error" />
		</Logger>
		<Root level="info" additivity="true">
			<AppenderRef ref="RollingFile" />
		</Root>
		<Logger name="com.cybersource" level="info" additivity="true">
			<AppenderRef ref="LogToConsole" level="info" />
		</Logger>
		<Logger name="Api" level="info" additivity="true">
			<AppenderRef ref="LogToConsole" level="info" />
		</Logger>
		<Logger name="Invoker" level="info" additivity="true">
			<AppenderRef ref="LogToConsole" level="info" />
		</Logger>
		<Logger name="samples" level="info" additivity="true">
			<AppenderRef ref="LogToConsole" level="info" />
		</Logger>
	</Loggers>
</Configuration>
```

### Important Notes
* Sensitive data masking is **enabled by default** via `%maskedMessage` in the PatternLayout. To **disable** masking, replace `%maskedMessage` with `%m`:

  ```xml
  <PatternLayout pattern="%d{MM/dd/yy HH:mm:ss,SS:} [%t] %5p (%C{1}:%-1L) - %maskedMessage%n"/>
  ```
  must be replaced with
  ```xml
  <PatternLayout pattern="%d{MM/dd/yy HH:mm:ss,SS:} [%t] %5p (%C{1}:%-1L) - %m%n"/>
  ```


* Sensitive data fields are listed below:
	* Card Security Code
	* Card Number
	* Any field with number in the name
	* Card Expiration Month
	* Card Expiration Year
	* Account
	* Routing Number
	* Email
	* First Name & Last Name
	* Phone Number
	* Type
	* Token
	* Signature

## Network Event Logging

The SDK can log OkHttp network lifecycle events for each HTTP call (DNS, connect, TLS handshake, request, response, call end) along with connection-level failures. This is **disabled by default**. To enable it, set the following property in the merchant configuration:

```java
props.setProperty("enableNetworkEventLogging", "true");
```

When enabled, every HTTP call gets its own `callId` and an `elapsedMs` clock starting at that call, logged by the `utilities.listeners.NetworkEventListener` logger:

* Routine lifecycle events are logged at `DEBUG`. Set this logger to `debug` in `log4j2.xml` to see them.
* Failures (`connectFailed`, `requestFailed`, `responseFailed`) are logged at `WARN` and `callFailed` at `ERROR`.

```xml
<Logger name="utilities.listeners.NetworkEventListener" level="debug" additivity="true">
	<AppenderRef ref="LogToConsole" level="debug" />
</Logger>
```
