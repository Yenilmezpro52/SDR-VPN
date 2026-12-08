package com.example.vpn

import java.nio.ByteBuffer

/**
 * Lightweight, zero-logging IPv4 + UDP packet parser and builder for handling
 * DNS packets received on the Android VpnService TUN interface.
 */
object DnsPacketParser {

    data class ParsedUdpDnsPacket(
        val version: Int,
        val headerLengthBytes: Int,
        val protocol: Int,
        val sourceAddress: ByteArray,
        val destinationAddress: ByteArray,
        val sourcePort: Int,
        val destinationPort: Int,
        val dnsPayload: ByteArray
    )

    private const val PROTOCOL_UDP = 17
    private const val DNS_PORT = 53

    fun parseUdpDnsQuery(packet: ByteArray, length: Int): ParsedUdpDnsPacket? {
        if (length < 28) return null
        val version = (packet[0].toInt() ushr 4) and 0x0F
        if (version != 4) return null

        val ihl = (packet[0].toInt() and 0x0F) * 4
        if (ihl < 20 || length < ihl + 8) return null

        val protocol = packet[9].toInt() and 0xFF
        if (protocol != PROTOCOL_UDP) return null

        val totalLength = ((packet[2].toInt() and 0xFF) shl 8) or (packet[3].toInt() and 0xFF)
        if (totalLength > length || totalLength < ihl + 8) return null

        val srcIp = packet.copyOfRange(12, 16)
        val dstIp = packet.copyOfRange(16, 20)

        val srcPort = ((packet[ihl].toInt() and 0xFF) shl 8) or (packet[ihl + 1].toInt() and 0xFF)
        val dstPort = ((packet[ihl + 2].toInt() and 0xFF) shl 8) or (packet[ihl + 3].toInt() and 0xFF)
        if (dstPort != DNS_PORT) return null

        val udpLength = ((packet[ihl + 4].toInt() and 0xFF) shl 8) or (packet[ihl + 5].toInt() and 0xFF)
        val payloadLength = udpLength - 8
        if (payloadLength <= 0 || ihl + 8 + payloadLength > length) return null

        val payload = packet.copyOfRange(ihl + 8, ihl + 8 + payloadLength)
        return ParsedUdpDnsPacket(
            version = version,
            headerLengthBytes = ihl,
            protocol = protocol,
            sourceAddress = srcIp,
            destinationAddress = dstIp,
            sourcePort = srcPort,
            destinationPort = dstPort,
            dnsPayload = payload
        )
    }

    fun buildUdpDnsResponse(
        request: ParsedUdpDnsPacket,
        dnsResponsePayload: ByteArray
    ): ByteArray {
        val ipHeaderLen = 20
        val udpHeaderLen = 8
        val udpTotalLen = udpHeaderLen + dnsResponsePayload.size
        val ipTotalLen = ipHeaderLen + udpTotalLen

        val buffer = ByteBuffer.allocate(ipTotalLen)

        // IPv4 Header (swap source and destination addresses)
        buffer.put(0x45.toByte()) // Version 4, IHL 5 (20 bytes)
        buffer.put(0x00.toByte()) // TOS
        buffer.putShort(ipTotalLen.toShort())
        buffer.putShort(0x0000.toShort()) // Identification
        buffer.putShort(0x4000.toShort()) // Flags (Don't Fragment)
        buffer.put(64.toByte()) // TTL
        buffer.put(PROTOCOL_UDP.toByte()) // Protocol = UDP
        buffer.putShort(0x0000.toShort()) // Checksum placeholder
        buffer.put(request.destinationAddress) // Response source = request dest
        buffer.put(request.sourceAddress) // Response dest = request source

        // UDP Header (swap source and destination ports)
        buffer.putShort(request.destinationPort.toShort())
        buffer.putShort(request.sourcePort.toShort())
        buffer.putShort(udpTotalLen.toShort())
        buffer.putShort(0x0000.toShort()) // UDP checksum placeholder

        // DNS Payload
        buffer.put(dnsResponsePayload)

        val packet = buffer.array()

        // Compute IPv4 Header Checksum
        val ipChecksum = computeChecksum(packet, 0, ipHeaderLen)
        packet[10] = ((ipChecksum ushr 8) and 0xFF).toByte()
        packet[11] = (ipChecksum and 0xFF).toByte()

        // Compute UDP Checksum with IPv4 Pseudo-Header
        val udpChecksum = computeUdpChecksum(
            srcIp = request.destinationAddress,
            dstIp = request.sourceAddress,
            udpSegment = packet,
            udpOffset = ipHeaderLen,
            udpLength = udpTotalLen
        )
        packet[ipHeaderLen + 6] = ((udpChecksum ushr 8) and 0xFF).toByte()
        packet[ipHeaderLen + 7] = (udpChecksum and 0xFF).toByte()

        return packet
    }

    private fun computeChecksum(data: ByteArray, offset: Int, length: Int): Int {
        var sum = 0L
        var i = offset
        val end = offset + length
        while (i + 1 < end) {
            val word = ((data[i].toInt() and 0xFF) shl 8) or (data[i + 1].toInt() and 0xFF)
            sum += word
            i += 2
        }
        if (i < end) {
            val word = (data[i].toInt() and 0xFF) shl 8
            sum += word
        }
        while ((sum ushr 16) != 0L) {
            sum = (sum and 0xFFFF) + (sum ushr 16)
        }
        return (sum.inv() and 0xFFFF).toInt()
    }

    private fun computeUdpChecksum(
        srcIp: ByteArray,
        dstIp: ByteArray,
        udpSegment: ByteArray,
        udpOffset: Int,
        udpLength: Int
    ): Int {
        var sum = 0L
        // Pseudo-header: srcIp (4), dstIp (4), zero + protocol (2), udpLength (2)
        for (i in 0 until 4 step 2) {
            sum += ((srcIp[i].toInt() and 0xFF) shl 8) or (srcIp[i + 1].toInt() and 0xFF)
            sum += ((dstIp[i].toInt() and 0xFF) shl 8) or (dstIp[i + 1].toInt() and 0xFF)
        }
        sum += PROTOCOL_UDP.toLong()
        sum += udpLength.toLong()

        var i = udpOffset
        val end = udpOffset + udpLength
        while (i + 1 < end) {
            val word = ((udpSegment[i].toInt() and 0xFF) shl 8) or (udpSegment[i + 1].toInt() and 0xFF)
            sum += word
            i += 2
        }
        if (i < end) {
            sum += ((udpSegment[i].toInt() and 0xFF) shl 8).toLong()
        }
        while ((sum ushr 16) != 0L) {
            sum = (sum and 0xFFFF) + (sum ushr 16)
        }
        val result = (sum.inv() and 0xFFFF).toInt()
        return if (result == 0) 0xFFFF else result
    }
}
