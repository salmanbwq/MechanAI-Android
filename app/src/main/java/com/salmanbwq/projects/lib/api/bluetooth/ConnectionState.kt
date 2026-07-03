package com.salmanbwq.projects.lib.api.bluetooth

/**
 * Represents the connection state of the Bluetooth socket.
 *
 * @property DISCONNECTED no active connection; either never connected or cleanly disconnected.
 * @property CONNECTED socket is open and ready for I/O.
 * @property CONNECTION_LOST socket was connected but dropped unexpectedly.
 */
enum class ConnectionState {
    DISCONNECTED,
    CONNECTED,
    CONNECTION_LOST
}