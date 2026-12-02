package com.sreekar.metrofriend.stations

import java.util.PriorityQueue

data class RouteLeg(val line: MetroLine, val stations: List<MetroStation>) {
    val from: MetroStation get() = stations.first()
    val to: MetroStation get() = stations.last()
    val stops: Int get() = stations.size - 1
    val towards: MetroStation get() {
        val order = MetroStations.lineOrder.getValue(line)
        val forward = order.indexOf(to.id) > order.indexOf(from.id)
        return MetroStations.require(if (forward) order.last() else order.first())
    }
}

data class MetroRoute(val legs: List<RouteLeg>) {
    val from: MetroStation get() = legs.first().from
    val to: MetroStation get() = legs.last().to
    val stops: Int get() = legs.sumOf { it.stops }
    val transfers: Int get() = legs.size - 1
    val path: List<MetroStation> get() = legs.flatMapIndexed { i, leg -> if (i == 0) leg.stations else leg.stations.drop(1) }
}

object RoutePlanner {
    private const val TRANSFER_COST = 4

    fun plan(fromId: String, toId: String): MetroRoute? {
        if (fromId == toId) return null
        val from = MetroStations.byId(fromId) ?: return null
        val to = MetroStations.byId(toId) ?: return null

        data class Node(val stationId: String, val line: MetroLine)
        data class Entry(val node: Node, val cost: Int)

        val best = HashMap<Node, Int>()
        val previous = HashMap<Node, Node>()
        val queue = PriorityQueue<Entry>(compareBy { it.cost })
        from.lines.forEach { line ->
            val start = Node(from.id, line)
            best[start] = 0
            queue += Entry(start, 0)
        }

        var end: Node? = null
        while (queue.isNotEmpty()) {
            val (node, cost) = queue.poll() ?: break
            if (cost > (best[node] ?: Int.MAX_VALUE)) continue
            if (node.stationId == to.id) {
                end = node
                break
            }
            val order = MetroStations.lineOrder.getValue(node.line)
            val index = order.indexOf(node.stationId)
            val neighbours = buildList {
                if (index > 0) add(Node(order[index - 1], node.line) to cost + 1)
                if (index < order.lastIndex) add(Node(order[index + 1], node.line) to cost + 1)
                MetroStations.require(node.stationId).lines
                    .filter { it != node.line }
                    .forEach { add(Node(node.stationId, it) to cost + TRANSFER_COST) }
            }
            for ((next, nextCost) in neighbours) {
                if (nextCost < (best[next] ?: Int.MAX_VALUE)) {
                    best[next] = nextCost
                    previous[next] = node
                    queue += Entry(next, nextCost)
                }
            }
        }

        val last = end ?: return null
        val nodes = generateSequence(last) { previous[it] }.toList().reversed()
        val legs = mutableListOf<RouteLeg>()
        var current = mutableListOf<MetroStation>()
        var currentLine = nodes.first().line
        for (node in nodes) {
            if (node.line != currentLine) {
                legs += RouteLeg(currentLine, current)
                current = mutableListOf(current.last())
                currentLine = node.line
            } else {
                current += MetroStations.require(node.stationId)
            }
        }
        legs += RouteLeg(currentLine, current)
        return MetroRoute(legs.filter { it.stops > 0 })
    }
}
