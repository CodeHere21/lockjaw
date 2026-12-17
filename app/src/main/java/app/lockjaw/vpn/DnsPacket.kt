package app.lockjaw.vpn

/**
 * Just enough IPv4, UDP and DNS handling to answer DNS lookups that arrive on the VPN interface.
 * Only DNS traffic is routed into the VPN, so every packet we see should be a DNS query.
 */
object DnsPacket {

    /** A DNS query pulled out of an IPv4/UDP packet. */
    class Query(
        val srcIp: ByteArray,
        val dstIp: ByteArray,
        val srcPort: Int,
        val dstPort: Int,
        /** The raw DNS message (UDP payload). */
        val dns: ByteArray,
        /** The name being looked up, lowercased, without a trailing dot. */
        val name: String,
    )

    /** Parses an IPv4 packet, returning null unless it is a UDP DNS query with one question. */
    fun parse(packet: ByteArray, length: Int): Query? {
        if (length < 20) return null
        val version = (packet[0].toInt() ushr 4) and 0xF
        if (version != 4) return null
        val ihl = (packet[0].toInt() and 0xF) * 4
        val totalLength = u16(packet, 2)
        if (ihl < 20 || totalLength > length || totalLength < ihl + 8) return null
        if (packet[9].toInt() != 17) return null // not UDP
        val flagsFragment = u16(packet, 6)
        if (flagsFragment and 0x3FFF != 0) return null // fragmented, ignore

        val srcIp = packet.copyOfRange(12, 16)
        val dstIp = packet.copyOfRange(16, 20)
        val srcPort = u16(packet, ihl)
        val dstPort = u16(packet, ihl + 2)
        val udpLength = u16(packet, ihl + 4)
        if (dstPort != 53 || udpLength < 8 || ihl + udpLength > totalLength) return null

        val dns = packet.copyOfRange(ihl + 8, ihl + udpLength)
        val name = questionName(dns) ?: return null
        return Query(srcIp, dstIp, srcPort, dstPort, dns, name)
    }

    /** Reads the first question's name from a DNS message, or null if it isn't a normal query. */
    fun questionName(dns: ByteArray): String? {
        if (dns.size < 12) return null
        val isResponse = dns[2].toInt() and 0x80 != 0
        val qdCount = u16(dns, 4)
        if (isResponse || qdCount != 1) return null
        val sb = StringBuilder()
        var i = 12
        while (true) {
            if (i >= dns.size) return null
            val len = dns[i].toInt() and 0xFF
            if (len == 0) break
            if (len and 0xC0 != 0) return null // compression pointers don't appear in queries
            if (i + 1 + len > dns.size || sb.length + len > 253) return null
            if (sb.isNotEmpty()) sb.append('.')
            for (j in 1..len) sb.append((dns[i + j].toInt() and 0xFF).toChar())
            i += 1 + len
        }
        // Need QTYPE and QCLASS after the name.
        if (i + 5 > dns.size) return null
        return sb.toString().lowercase()
    }

    /** Builds a "no such domain" answer to [query], which is how a site gets blocked. */
    fun blockedResponse(query: ByteArray): ByteArray {
        // Header plus the question section, which ends 4 bytes after the name's zero byte.
        var end = 12
        while (query[end].toInt() != 0) end += 1 + (query[end].toInt() and 0xFF)
        end += 5
        val out = query.copyOfRange(0, end)
        // QR=1 (response), keep opcode and RD, RA=1, RCODE=3 (NXDOMAIN).
        out[2] = ((query[2].toInt() and 0x79) or 0x80).toByte()
        out[3] = 0x83.toByte()
        // QDCOUNT stays 1, the other counts are zero.
        for (k in 6 until 12) out[k] = 0
        return out
    }

    /** Wraps a DNS answer in an IPv4/UDP packet going back to whoever sent [query]. */
    fun reply(query: Query, dns: ByteArray): ByteArray {
        val total = 20 + 8 + dns.size
        val p = ByteArray(total)
        p[0] = 0x45 // IPv4, 20-byte header
        put16(p, 2, total)
        p[8] = 64 // TTL
        p[9] = 17 // UDP
        query.dstIp.copyInto(p, 12) // from the address the app asked
        query.srcIp.copyInto(p, 16) // back to the app
        put16(p, 10, checksum(p, 0, 20))
        put16(p, 20, query.dstPort)
        put16(p, 22, query.srcPort)
        put16(p, 24, 8 + dns.size)
        // UDP checksum 0 means "not computed", which IPv4 allows.
        dns.copyInto(p, 28)
        return p
    }

    internal fun checksum(b: ByteArray, off: Int, len: Int): Int {
        var sum = 0L
        var i = off
        while (i < off + len - 1) {
            sum += u16(b, i)
            i += 2
        }
        if (len % 2 == 1) sum += (b[off + len - 1].toInt() and 0xFF) shl 8
        while (sum shr 16 != 0L) sum = (sum and 0xFFFF) + (sum shr 16)
        return (sum.inv() and 0xFFFF).toInt()
    }

    private fun u16(b: ByteArray, i: Int) = ((b[i].toInt() and 0xFF) shl 8) or (b[i + 1].toInt() and 0xFF)

    private fun put16(b: ByteArray, i: Int, v: Int) {
        b[i] = (v ushr 8).toByte()
        b[i + 1] = v.toByte()
    }
}
