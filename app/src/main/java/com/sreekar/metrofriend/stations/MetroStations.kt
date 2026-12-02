package com.sreekar.metrofriend.stations

object MetroStations {
    const val ATTRIBUTION = "Station data © OpenStreetMap contributors (ODbL)"

    val all: List<MetroStation> = listOf(
        MetroStation("miyapur", "Miyapur", listOf(MetroLine.RED), 17.496555, 78.373025),
        MetroStation("jntu-college", "JNTU College", listOf(MetroLine.RED), 17.498672, 78.388868),
        MetroStation("kphb-colony", "KPHB Colony", listOf(MetroLine.RED), 17.493819, 78.401776),
        MetroStation("kukatpally", "Kukatpally", listOf(MetroLine.RED), 17.484930, 78.411778),
        MetroStation("balanagar", "Balanagar", listOf(MetroLine.RED), 17.476760, 78.422101),
        MetroStation("moosapet", "Moosapet", listOf(MetroLine.RED), 17.471885, 78.426118),
        MetroStation("bharat-nagar", "Bharat Nagar", listOf(MetroLine.RED), 17.464041, 78.430093),
        MetroStation("erragadda", "Erragadda", listOf(MetroLine.RED), 17.457072, 78.433594),
        MetroStation("esi-hospital", "ESI Hospital", listOf(MetroLine.RED), 17.447016, 78.438567),
        MetroStation("s-r-nagar", "S. R. Nagar", listOf(MetroLine.RED), 17.441713, 78.441626),
        MetroStation("ameerpet", "Ameerpet", listOf(MetroLine.RED, MetroLine.BLUE), 17.435417, 78.444669),
        MetroStation("panjagutta", "Panjagutta", listOf(MetroLine.RED), 17.428446, 78.451309),
        MetroStation("irrum-manzil", "Irrum Manzil", listOf(MetroLine.RED), 17.420229, 78.456349),
        MetroStation("khairatabad", "Khairatabad", listOf(MetroLine.RED), 17.411161, 78.460953),
        MetroStation("lakdi-ka-pul", "Lakdi-ka-pul", listOf(MetroLine.RED), 17.403640, 78.465320),
        MetroStation("assembly", "Assembly", listOf(MetroLine.RED), 17.397991, 78.470880),
        MetroStation("nampally", "Nampally", listOf(MetroLine.RED), 17.392222, 78.470161),
        MetroStation("gandhi-bhavan", "Gandhi Bhavan", listOf(MetroLine.RED), 17.385825, 78.473335),
        MetroStation("osmania-medical-college", "Osmania Medical College", listOf(MetroLine.RED), 17.382120, 78.481615),
        MetroStation("mg-bus-station", "MG Bus Station", listOf(MetroLine.RED, MetroLine.GREEN), 17.379710, 78.486035),
        MetroStation("malakpet", "Malakpet", listOf(MetroLine.RED), 17.377205, 78.493904),
        MetroStation("new-market", "New Market", listOf(MetroLine.RED), 17.373445, 78.503179),
        MetroStation("musarambagh", "Musarambagh", listOf(MetroLine.RED), 17.371087, 78.511955),
        MetroStation("dilsukh-nagar", "Dilsukh Nagar", listOf(MetroLine.RED), 17.368563, 78.525718),
        MetroStation("chaitanyapuri", "Chaitanyapuri", listOf(MetroLine.RED), 17.368310, 78.536191),
        MetroStation("victoria-memorial", "Victoria Memorial", listOf(MetroLine.RED), 17.361856, 78.543962),
        MetroStation("l-b-nagar", "L. B. Nagar", listOf(MetroLine.RED), 17.349846, 78.547941),
        MetroStation("nagole", "Nagole", listOf(MetroLine.BLUE), 17.391001, 78.558815),
        MetroStation("uppal", "Uppal", listOf(MetroLine.BLUE), 17.400062, 78.560210),
        MetroStation("stadium", "Stadium", listOf(MetroLine.BLUE), 17.407380, 78.554228),
        MetroStation("ngri", "NGRI", listOf(MetroLine.BLUE), 17.414805, 78.546315),
        MetroStation("habsiguda", "Habsiguda", listOf(MetroLine.BLUE), 17.420164, 78.540528),
        MetroStation("tarnaka", "Tarnaka", listOf(MetroLine.BLUE), 17.428273, 78.528426),
        MetroStation("mettuguda", "Mettuguda", listOf(MetroLine.BLUE), 17.435504, 78.519557),
        MetroStation("secunderabad-east", "Secunderabad East", listOf(MetroLine.BLUE), 17.435711, 78.505433),
        MetroStation("parade-grounds", "Parade Grounds", listOf(MetroLine.BLUE, MetroLine.GREEN), 17.443844, 78.497542),
        MetroStation("paradise", "Paradise", listOf(MetroLine.BLUE), 17.443440, 78.486244),
        MetroStation("rasoolpura", "Rasoolpura", listOf(MetroLine.BLUE), 17.443592, 78.476406),
        MetroStation("prakash-nagar", "Prakash Nagar", listOf(MetroLine.BLUE), 17.444869, 78.465874),
        MetroStation("begumpet", "Begumpet", listOf(MetroLine.BLUE), 17.437561, 78.456959),
        MetroStation("madhura-nagar", "Madhura Nagar", listOf(MetroLine.BLUE), 17.436951, 78.439111),
        MetroStation("yusufguda", "Yusufguda", listOf(MetroLine.BLUE), 17.435108, 78.427337),
        MetroStation("road-no-5-jubilee-hills", "Road No 5 Jubilee Hills", listOf(MetroLine.BLUE), 17.430027, 78.423200),
        MetroStation("jubilee-hills-checkpost", "Jubilee Hills Checkpost", listOf(MetroLine.BLUE), 17.428210, 78.413683),
        MetroStation("peddamma-gudi", "Peddamma Gudi", listOf(MetroLine.BLUE), 17.430637, 78.408364),
        MetroStation("madhapur", "Madhapur", listOf(MetroLine.BLUE), 17.437251, 78.400410),
        MetroStation("durgam-cheruvu", "Durgam Cheruvu", listOf(MetroLine.BLUE), 17.442903, 78.387557),
        MetroStation("hitec-city", "HITEC City", listOf(MetroLine.BLUE), 17.448992, 78.383119),
        MetroStation("raidurg", "Raidurg", listOf(MetroLine.BLUE), 17.442181, 78.377204),
        MetroStation("jbs", "JBS", listOf(MetroLine.GREEN), 17.448815, 78.496524),
        MetroStation("secunderabad-west", "Secunderabad West", listOf(MetroLine.GREEN), 17.433780, 78.499535),
        MetroStation("gandhi-hospital", "Gandhi Hospital", listOf(MetroLine.GREEN), 17.425519, 78.501919),
        MetroStation("musheerabad", "Musheerabad", listOf(MetroLine.GREEN), 17.417864, 78.499533),
        MetroStation("rtc-cross-roads", "RTC Cross Roads", listOf(MetroLine.GREEN), 17.407019, 78.496832),
        MetroStation("chikkadpally", "Chikkadpally", listOf(MetroLine.GREEN), 17.400357, 78.494922),
        MetroStation("narayanaguda", "Narayanaguda", listOf(MetroLine.GREEN), 17.394361, 78.489976),
        MetroStation("sultan-bazar", "Sultan Bazar", listOf(MetroLine.GREEN), 17.384426, 78.484052),
    )

    val lineOrder: Map<MetroLine, List<String>> = mapOf(
        MetroLine.RED to listOf(
            "miyapur", "jntu-college", "kphb-colony", "kukatpally", "balanagar", "moosapet", "bharat-nagar",
            "erragadda", "esi-hospital", "s-r-nagar", "ameerpet", "panjagutta", "irrum-manzil", "khairatabad",
            "lakdi-ka-pul", "assembly", "nampally", "gandhi-bhavan", "osmania-medical-college", "mg-bus-station",
            "malakpet", "new-market", "musarambagh", "dilsukh-nagar", "chaitanyapuri", "victoria-memorial",
            "l-b-nagar",
        ),
        MetroLine.BLUE to listOf(
            "nagole", "uppal", "stadium", "ngri", "habsiguda", "tarnaka", "mettuguda", "secunderabad-east",
            "parade-grounds", "paradise", "rasoolpura", "prakash-nagar", "begumpet", "ameerpet", "madhura-nagar",
            "yusufguda", "road-no-5-jubilee-hills", "jubilee-hills-checkpost", "peddamma-gudi", "madhapur",
            "durgam-cheruvu", "hitec-city", "raidurg",
        ),
        MetroLine.GREEN to listOf(
            "jbs", "parade-grounds", "secunderabad-west", "gandhi-hospital", "musheerabad", "rtc-cross-roads",
            "chikkadpally", "narayanaguda", "sultan-bazar", "mg-bus-station",
        ),
    )

    private val byId = all.associateBy { it.id }

    fun byId(id: String): MetroStation? = byId[id]

    fun require(id: String): MetroStation = byId[id] ?: error("Unknown station $id")
}
