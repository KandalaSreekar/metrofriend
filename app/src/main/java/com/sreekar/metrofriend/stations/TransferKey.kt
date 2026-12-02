package com.sreekar.metrofriend.stations

data class TransferKey(
    val stationId: String,
    val fromLine: MetroLine,
    val fromTowardsId: String,
    val toLine: MetroLine,
    val toTowardsId: String,
) {
    val id: String get() = "$stationId/${fromLine.name}-$fromTowardsId/${toLine.name}-$toTowardsId"

    val station: MetroStation get() = MetroStations.require(stationId)
    val fromTowards: MetroStation get() = MetroStations.require(fromTowardsId)
    val toTowards: MetroStation get() = MetroStations.require(toTowardsId)

    val description: String
        get() = "${station.name}, ${fromLine.displayName} towards ${fromTowards.name} to ${toLine.displayName} towards ${toTowards.name}"

    companion object {
        fun parse(id: String): TransferKey? {
            val parts = id.split('/')
            if (parts.size != 3) return null
            val from = parts[1].split('-', limit = 2)
            val to = parts[2].split('-', limit = 2)
            if (from.size != 2 || to.size != 2) return null
            val fromLine = MetroLine.entries.firstOrNull { it.name == from[0] } ?: return null
            val toLine = MetroLine.entries.firstOrNull { it.name == to[0] } ?: return null
            val key = TransferKey(parts[0], fromLine, from[1], toLine, to[1])
            return key.takeIf { MetroStations.byId(it.stationId) != null && MetroStations.byId(it.fromTowardsId) != null && MetroStations.byId(it.toTowardsId) != null }
        }
    }
}

fun MetroRoute.transferAfter(legIndex: Int): TransferKey? {
    val leg = legs.getOrNull(legIndex) ?: return null
    val next = legs.getOrNull(legIndex + 1) ?: return null
    return TransferKey(leg.to.id, leg.line, leg.towards.id, next.line, next.towards.id)
}

val MetroRoute.transferKeys: List<TransferKey> get() = legs.indices.mapNotNull { transferAfter(it) }
