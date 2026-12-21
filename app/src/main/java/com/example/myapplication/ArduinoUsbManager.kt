
package com.example.myapplication

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.usb.UsbManager
import android.os.Handler
import android.os.Looper
import androidx.core.content.ContextCompat
import com.hoho.android.usbserial.driver.UsbSerialDriver
import com.hoho.android.usbserial.driver.UsbSerialPort
import com.hoho.android.usbserial.driver.UsbSerialProber
import com.hoho.android.usbserial.util.SerialInputOutputManager

class ArduinoUsbManager(
    private val context: Context,
    private val onStatus: (String) -> Unit,
    private val onMessage: (String) -> Unit
) {

    companion object {
        private const val ACTION_USB_PERMISSION =
            "com.example.myapplication.USB_PERMISSION"
    }

    @Volatile
    var isReady: Boolean = false
        private set

    private val incomingBuffer = StringBuilder()

    private val usbManager =
        context.getSystemService(Context.USB_SERVICE) as UsbManager

    private val mainHandler = Handler(Looper.getMainLooper())

    private var port: UsbSerialPort? = null
    private var ioManager: SerialInputOutputManager? = null
    private var pendingDriver: UsbSerialDriver? = null
    private var receiverRegistered = false

    private val permissionReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action != ACTION_USB_PERMISSION) return

            val granted = intent.getBooleanExtra(
                UsbManager.EXTRA_PERMISSION_GRANTED,
                false
            )

            val driver = pendingDriver
            pendingDriver = null

            if (granted && driver != null) {
                openConnection(driver)
            } else {
                report("USB permission denied.")
            }
        }
    }

    init {
        val filter = IntentFilter(ACTION_USB_PERMISSION)

        ContextCompat.registerReceiver(
            context,
            permissionReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )

        receiverRegistered = true
    }

    fun connect() {
        try {
            val drivers = UsbSerialProber.getDefaultProber()
                .findAllDrivers(usbManager)

            if (drivers.isEmpty()) {
                report("Not connected")
                return
            }

            val driver = drivers.first()

            if (!usbManager.hasPermission(driver.device)) {
                pendingDriver = driver

                val permissionIntent = PendingIntent.getBroadcast(
                    context,
                    0,
                    Intent(ACTION_USB_PERMISSION).setPackage(
                        context.packageName
                    ),
                    PendingIntent.FLAG_UPDATE_CURRENT or
                            PendingIntent.FLAG_MUTABLE
                )

                usbManager.requestPermission(
                    driver.device,
                    permissionIntent
                )

                report("Waiting for USB permission...")
            } else {
                openConnection(driver)
            }

        } catch (e: Exception) {
            report("USB error: ${e.message}")
        }
    }

    private fun openConnection(driver: UsbSerialDriver) {
        try {
            closePort()

            val connection = usbManager.openDevice(driver.device)

            if (connection == null) {
                report("Could not open USB device.")
                return
            }

            val serialPort = driver.ports.first()

            serialPort.open(connection)

            serialPort.setParameters(
                9600,
                8,
                UsbSerialPort.STOPBITS_1,
                UsbSerialPort.PARITY_NONE
            )

            serialPort.dtr = true
            serialPort.rts = true

            port = serialPort

            report("Arduino connected. Waiting for restart...")

            ioManager = SerialInputOutputManager(
                serialPort,
                object : SerialInputOutputManager.Listener {

                    override fun onNewData(data: ByteArray) {
                        synchronized(incomingBuffer) {
                            incomingBuffer.append(
                                String(data, Charsets.UTF_8)
                            )

                            while (true) {
                                val newlineIndex =
                                    incomingBuffer.indexOf("\n")

                                if (newlineIndex < 0) break

                                val message = incomingBuffer
                                    .substring(0, newlineIndex)
                                    .replace("\r", "")
                                    .trim()

                                incomingBuffer.delete(
                                    0,
                                    newlineIndex + 1
                                )

                                if (message.isNotEmpty()) {
                                    mainHandler.post {
                                        onMessage(message)
                                    }
                                }
                            }
                        }
                    }

                    override fun onRunError(e: Exception) {
                        isReady = false
                        report("Serial error: ${e.message}")
                    }
                }
            ).also {
                it.start()
            }

            // The Uno may restart when the serial connection opens.
            mainHandler.postDelayed({
                if (port === serialPort) {
                    isReady = true
                    report("Arduino ready.")

                    // Ensure all pumps start in the off state.
                    sendCommand("0")
                }
            }, 2500)

        } catch (e: Exception) {
            closePort()
            report("Connection failed: ${e.message}")
        }
    }

    /**
     * Sends a command only when the Arduino is ready.
     * Returns true if the command was successfully written.
     */
    fun sendCommand(command: String): Boolean {
        return try {
            val serialPort = port

            if (serialPort == null || !isReady) {
                report("Arduino is not ready.")
                return false
            }

            val formattedCommand =
                if (command.endsWith("\n")) command
                else "$command\n"

            serialPort.write(
                formattedCommand.toByteArray(Charsets.UTF_8),
                2000
            )

            report("Sent: ${formattedCommand.trim()}")
            true

        } catch (e: Exception) {
            isReady = false
            report("Send failed: ${e.message}")
            false
        }
    }

    private fun closePort() {
        isReady = false

        ioManager?.stop()
        ioManager = null

        try {
            port?.close()
        } catch (_: Exception) {
        }

        port = null
    }

    fun disconnect() {
        closePort()

        if (receiverRegistered) {
            try {
                context.unregisterReceiver(permissionReceiver)
            } catch (_: Exception) {
            }

            receiverRegistered = false
        }

        pendingDriver = null
    }

    private fun report(message: String) {
        mainHandler.post {
            onStatus(message)
        }
    }
}
