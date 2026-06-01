package com.example.ofcapp.auth

import com.example.ofcapp.config.ActiveClub
import com.example.ofcapp.config.ClubCatalog
import com.example.ofcapp.config.ClubDefinition

object PlayerDirectory {
    data class PlayerSyncResult(val mappedPlayers: List<String>, val missingPasswordPlayers: List<String>)

    private const val PASSWORD_MODULO = 1_000_000

    val players: List<String>
        get() = playersForClub(ActiveClub.current.key)

    // Optionaler Laufzeit-Override aus EA-Serverdaten (pro Club).
    private val serverPlayersByClub = mutableMapOf<String, List<String>>()

    private val fcSchalke24CLubHostPlayers = setOf("Hawk354", "Devynonfire")
    private val otisProClubHostPlayers = setOf("malatya1992", "Otis-Airlines")
    private val sayaSquadClubHostPlayers = setOf("altin45875", "awaVe_lenny")

    private val fcSayaClubHostPlayers = setOf("AElmas79", "altin45875")
    private val fcSambaClubHostPlayers = setOf("acorovic", "Galobub")

    private val fcKataloniaClubHostPlayers = setOf("A2zZ-38", "AlbinShqiptar07")

    private val fcJackson4LifeClubHostPlayers = setOf("Admiri_LP", "ajdinjuve")

    private val ascMalocherClubHostPlayers = setOf("adrijan__m", "Afg1312")

    private val danubeUnitedHostPlayers = setOf("Arda1142", "Azzlack_scorpien")

    private val tipicoEliteHostPlayers = setOf("Arda1142", "daddy_samantha69")

    private val realLegendsXiHostPlayers = setOf("Aiham-king-11", "Alex_Geilo11")

    private val fcSchalke24ClubPasswordByPlayer =
        mapOf(
            "Hawk354" to "000000",
            "Devynonfire" to "111111",
            "Benny3185" to "222222",
            "edisalo232010" to "333333",
            "ehrenvoll_Lachse" to "444444",
            "Liquid Bulle" to "555555",
            "MurkyIsland9036" to "666666",
            "NoTRelex" to "777777",
            "temp-61304098447" to "888888",
        )
    private val otisProClubPasswordByPlayer =
        mapOf(
            "malatya1992" to "199244",
            "Otis-Airlines" to "284105",
            "Tughan92" to "739482",
            "Bugrah05" to "105627",
            "levoli" to "941038",
            "Furricane2K" to "526114",
            "GreyHeadOzi" to "380759",
            "Akan4343" to "612893",
            "Toggal2006" to "457201",
            "sucuktoast67" to "893564",
            "ari596mu" to "168347",
            "Chief_EA75" to "924015",
        )

    private val fcSayaClubPasswordByPlayer = mapOf(
        "AElmas79" to "482931",
        "altin45875" to "105738",
        "BoxedByDougo" to "829405",
        "Buribu6161" to "337192",
        "chai_cgn" to "654029",
        "Cool-Hanni" to "291048",
        "Dark-_-Fabi04" to "773194",
        "DarkPoisen611" to "502847",
        "Dodo-Pro29" to "119283",
        "Drenica02_" to "640392",
        "EFGMIND" to "284710",
        "Emir-moin" to "993821",
        "FG11_FCB_2011" to "450281",
        "GamerSandro-14" to "318475",
        "Gigii19" to "882734",
        "Giuseppe_dybala1" to "105938",
        "Grazie-_-88" to "562940",
        "H-Ibrahimovic89" to "734019",
        "Hannesman1" to "229384",
        "Itzprimeivqn" to "405827",
        "LIRI_BABA" to "920481",
        "luca-pooper" to "118274",
        "M10PARISBARCA16" to "663920",
        "mi-gufi" to "447102",
        "Milann-1307" to "829315",
        "mirac_egn" to "305847",
        "Mr-SaVagE-ay" to "572194",
        "Norik-Fifa10" to "228493",
        "Nukle4r7urk" to "901385",
        "ol3_09-" to "472019",
        "pantherchef2407" to "116482",
        "Paulfgs07" to "739201",
        "qAkazaq7899" to "550284",
        "SayaDin777" to "384716",
        "Sayang9240" to "219385",
        "Suatcan_junior" to "674029",
        "Tutu-032" to "883910",
    )

    private val sayaSquadClubPasswordByPlayer = mapOf(
        "altin45875" to "105738", // Angeglichen
        "awaVe_lenny" to "103948",
        "Bubi2509" to "772104",
        "bvbgamer1909__" to "339482",
        "cyphertemple" to "510293",
        "Dark-_-Fabi04" to "773194", // Angeglichen
        "DarkGhostzZ3936" to "120495",
        "DarkPoisen611" to "502847", // Angeglichen
        "Drenica02_" to "640392", // Angeglichen
        "Emir-moin" to "993821", // Angeglichen
        "FG11_FCB_2011" to "450281", // Angeglichen
        "Ghost-_-Stivan" to "554832",
        "Grazie-_-88" to "562940", // Angeglichen
        "H-Ibrahimovic89" to "734019", // Angeglichen
        "Hannesman1" to "229384", // Angeglichen
        "hassanhzb313" to "827310",
        "keremeymen2010" to "449201",
        "Leon Xbox s9463" to "152637",
        "LIRI_BABA" to "920481", // Angeglichen
        "luca-pooper" to "118274", // Angeglichen
        "M10PARISBARCA16" to "663920", // Angeglichen
        "MengerBube" to "501928",
        "mi-gufi" to "447102", // Angeglichen
        "niedlich_Scampi2" to "129304",
        "Norik-Fifa10" to "228493", // Angeglichen
        "Nukle4r7urk" to "901385", // Angeglichen
        "ol3_09-" to "472019", // Angeglichen
        "Opi_kenobi" to "827364",
        "pantherchef2407" to "116482", // Angeglichen
        "Paulfgs07" to "739201", // Angeglichen
        "Pizza-_-lecker" to "203948",
        "Rambo_Roman3" to "661029",
        "SayaDin777" to "384716", // Angeglichen
        "Sayang9240" to "219385", // Angeglichen
        "schlomo1117" to "516273",
        "secret_calmar129" to "884729",
        "Suatcan_junior" to "674029", // Angeglichen
        "Toxic-lukinho" to "774829",
        "troll_XfVoX" to "330492",
        "Tutu-032" to "883910", // Angeglichen
    )

    private val fcSambaClubPasswordByPlayer =
        mapOf(
            "acorovic" to "000000",
            "Galobub" to "111111",
            "I NiRo I" to "222222",
            "Maxiiix305" to "333333",
            "Mythic_Jxke" to "444444",
            "sweaty_zyroxx" to "555555",
            "Tony_Montana_33" to "666666",
            "trblth" to "777777",
            "twitch_rrmollos" to "888888",
            "zRagnarXl" to "999999",
        )

    private val fcJackson4LifeClubPasswordByPlayer =
        mapOf(
            "Admiri_LP" to "472915",
            "ajdinjuve" to "830164",
            "Chunhua47" to "295837",
            "CodeYt_youssef12" to "614092",
            "einfachmio_btw" to "158326",
            "EnesGamer69" to "742910",
            "frosty_der_hund" to "306741",
            "GhostOn_144Hz" to "925183",
            "Hasanii_LP" to "581402",
            "Jordan_23120" to "419376",
            "Luca27_11" to "673205",
            "LZnico9" to "820459",
            "MilanoX1" to "134872",
            "niederer_Beton" to "567104",
            "Pepsiro" to "394518",
            "Solo_Spezi11" to "827394",
            "sy_salah6" to "145028",
            "Thaa-Hxpe" to "673915",
            "TheRisingKitsune" to "392841",
            "xLarry04" to "510294",
            "XOraffay" to "924856",
            "z_kissMy_Air" to "481530",
        )

    private val fcKataloniaClubPasswordByPlayer =
        mapOf(
            "A2zZ-38" to "482910",
            "AlbinShqiptar07" to "731552",
            "Arda_09" to "109438",
            "Creepz-cxn" to "856201",
            "DalMilR" to "334719",
            "Der-Albaner2409" to "627084",
            "dome_ee21" to "195327",
            "DoniAusDrenas" to "552140",
            "DZELINATOR" to "908361",
            "Emporio_Loco" to "441873",
            "FinalPaniXs" to "273659",
            "Ghost_Talu" to "610295",
            "GS_AHI" to "389104",
            "HF_AlboDrilon7" to "824516",
            "IAMNUHANOVIC" to "706482",
            "L-Veseli001" to "159307",
            "LAKIZURICH_98" to "547231",
            "Lativo333" to "682491",
            "marco11_2000" to "315702",
            "MLGspetim" to "849216",
            "Primed200IQ" to "103857",
            "q-evian" to "594230",
            "ReD_Foxcify" to "726148",
            "reeqz471" to "441093",
            "Serkan7694" to "285917",
            "Seto-Chaibar" to "930264",
            "spe3d-_-nkt" to "157482",
            "therizzard_OFOZ6" to "662839",
            "xBaaaara" to "394710",
            "Zym_035" to "508126",
        )

    private val ascMalocherClubPasswordByPlayer = mapOf(
        "adrijan__m" to "382910",
        "Afg1312" to "724156",
        "ARDA_1905_BLN" to "902341",
        "Baris0999" to "556123",
        "Buenyamin_Bilgin" to "149087",
        "Cengiz_sdv97" to "663245",
        "CLSKN1" to "810293",
        "Denis_ssj99" to "274519",
        "Dennis_MSGR" to "438102",
        "deracho42" to "592314",
        "DerUwe97" to "301982",
        "dnmz-1907" to "774120",
        "emre-csk67" to "210984",
        "GaunerKaffee95" to "845671",
        "H3170_Adis" to "294857",
        "Hurricane1194" to "610382",
        "IIPXLXKEII" to "837491",
        "itzMySkizzy" to "152064",
        "LorenorZorro38" to "948273",
        "Nemzzzjr-" to "405918",
        "neviin89" to "726354",
        "OffSato43" to "339182",
        "OguzBaBo55" to "582710",
        "Provenzano5252" to "194037",
        "RCF Tawui" to "673924",
        "RCF_Nick" to "850216",
        "RoadToDied_WWS" to "241938",
        "RohrRitter001" to "503827",
        "SelimScott" to "716493",
        "snepone2" to "449102",
        "Tarik_Tk17" to "823561",
        "ThisIsViruzZEU" to "106784",
        "Uzumaki-Haruto" to "559312",
        "ZRY_Tk55" to "927403",
    )

    private val danubeUnitedPasswordByPlayer = mapOf(
        "Arda1142" to "482910",
        "Azzlack_scorpien" to "193847",
        "batman_birhat" to "562910",
        "Cap_tom09" to "384716",
        "Dr_BODY42" to "918273",
        "FCG-Enrico" to "475829",
        "FENERBAHCE_Soner" to "293847",
        "fojo_08" to "718293",
        "Infinity_Ali15" to "582910",
        "John_cgn11" to "104827",
        "Kingschumi599er" to "673920",
        "Musaba_31" to "394857",
        "nat_aliemir" to "829304",
        "prxzx--" to "574839",
        "Rizzful-anthxny" to "203948",
        "Rmzn_97" to "948576",
        "Ryerson-26" to "182736",
        "TheGhost07__" to "495867",
        "TheUnicornMuff" to "738495",
        "VM_MALIK" to "627384",
        "Wave_Leon203" to "529184",
        "xEfe10" to "730592",
        "Xerciss" to "184620",
        "Yuqi_TWS" to "927451",
        "yyMalik" to "361098",
    )

    private val tipicoElitePasswordByPlayer = mapOf(
        "Arda1142" to "482910",
        "daddy_samantha69" to "839201",
        "E11_Tim2711" to "103847",
        "Emil--GOTY" to "572918",
        "F_L_E_X_Y_YT" to "920183",
        "FeuerWasserXY" to "471029",
        "fr3tch" to "284910",
        "Grillteller69" to "650291",
        "ItzGaMezZ17" to "819203",
        "Koala130511" to "391028",
        "MaLuJeJa" to "748291",
        "Noel-lukes_" to "561029",
        "Oktupus12" to "193847",
        "Pepe120fps" to "829103",
        "pizzenreiter" to "471829",
        "Prince_1955" to "902184",
        "SHORM-Y" to "519284",
        "skull_ph1sch-_-" to "183920",
        "Sw1ftKyki" to "492018",
        "temp-2300299" to "948201",
        "Wave_Leon203" to "274910",
        "yasin_k3838" to "639201",
        "zlatkotopic13" to "849201",
        "zTryHard4" to "109384",
    )

    private val realLegendsXiPasswordByPlayer = mapOf(
        "Aiham-king-11" to "382910",
        "Alex_Geilo11" to "574829",
        "Alexander123774" to "192837",
        "Banagang" to "849201",
        "Eric_TV200" to "371928",
        "Finnpeter" to "592810",
        "GERONIMATZ20" to "284719",
        "kissmypump03" to "928173",
        "LeonEB777" to "471829",
        "LittleJcK08" to "103948",
        "Mattes116127" to "683920",
        "nicki130681" to "294817",
        "NORO2039" to "739281",
        "pazarac_online" to "184920",
        "Pro_julian_1" to "582910",
        "testmali" to "392817",
        "xavi_bajer" to "928371",
        "xNorthPaulx" to "481920",
        "Z_Nicoz" to "672819",
    )

    private fun passwordMapForClub(clubKey: String): Map<String, String> = when (clubKey) {
        ClubCatalog.FC_SCHALKE_24.key -> fcSchalke24ClubPasswordByPlayer
        ClubCatalog.OTIS_PRO_CLUBS.key -> otisProClubPasswordByPlayer
        ClubCatalog.SAYA_SQUAD.key -> sayaSquadClubPasswordByPlayer
        ClubCatalog.FC_SAMBA.key -> fcSambaClubPasswordByPlayer
        ClubCatalog.FC_JACKSON4LIFE.key -> fcJackson4LifeClubPasswordByPlayer
        ClubCatalog.FC_KATALONIA.key -> fcKataloniaClubPasswordByPlayer
        ClubCatalog.FC_SAYA.key -> fcSayaClubPasswordByPlayer
        ClubCatalog.ASC_Malocher.key -> ascMalocherClubPasswordByPlayer
        ClubCatalog.DANUBE_UNITED.key -> danubeUnitedPasswordByPlayer
        ClubCatalog.TIPICO_ELITE.key -> tipicoElitePasswordByPlayer
        ClubCatalog.REAL_LEGENDS_XI.key -> realLegendsXiPasswordByPlayer
        else -> emptyMap()
    }

    private fun hostPlayersForClub(clubKey: String): Set<String> = when (clubKey) {
        ClubCatalog.FC_SCHALKE_24.key -> fcSchalke24CLubHostPlayers
        ClubCatalog.OTIS_PRO_CLUBS.key -> otisProClubHostPlayers
        ClubCatalog.SAYA_SQUAD.key -> sayaSquadClubHostPlayers
        ClubCatalog.FC_SAMBA.key -> fcSambaClubHostPlayers
        ClubCatalog.FC_JACKSON4LIFE.key -> fcJackson4LifeClubHostPlayers
        ClubCatalog.FC_KATALONIA.key -> fcKataloniaClubHostPlayers
        ClubCatalog.FC_SAYA.key -> fcSayaClubHostPlayers
        ClubCatalog.ASC_Malocher.key -> ascMalocherClubHostPlayers
        ClubCatalog.DANUBE_UNITED.key -> danubeUnitedHostPlayers
        ClubCatalog.TIPICO_ELITE.key -> tipicoEliteHostPlayers
        ClubCatalog.REAL_LEGENDS_XI.key -> realLegendsXiHostPlayers
        else -> emptySet()
    }

    /**
     * Uebernimmt Namen vom EA-Endpoint und mappt sie auf bekannte Login-Accounts.
     * Spieler ohne hinterlegtes Passwort werden als missingPasswordPlayers zurueckgegeben.
     */
    fun syncPlayersFromServer(
        clubKey: String,
        playerNames: List<String>,
    ): PlayerSyncResult {
        val uniqueServerNames =
            playerNames
                .asSequence()
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .distinct()
                .toList()

        if (uniqueServerNames.isNotEmpty()) {
            // Fuer die UI alle geladenen Spieler bereitstellen, auch ohne Passwort.
            serverPlayersByClub[clubKey] = uniqueServerNames
        }

        return PlayerSyncResult(
            mappedPlayers = uniqueServerNames,
            // Fuer Server-Spieler steht ein auto-generiertes Passwort zur Verfuegung.
            missingPasswordPlayers = emptyList(),
        )
    }

    fun playersForClub(clubKey: String): List<String> = serverPlayersByClub[clubKey]
        ?: passwordMapForClub(clubKey).keys.toList()

    fun clubsForPlayer(playerName: String): List<ClubDefinition> {
        val normalizedName = normalizePlayerName(playerName)
        if (normalizedName.isBlank()) return emptyList()

        return ClubCatalog.all.filter { club ->
            normalizedName in normalizedPasswordMapForClub(club.key)
        }
    }

    fun findClubForPlayer(playerName: String): ClubDefinition? {
        val matchingClubs = clubsForPlayer(playerName)
        return matchingClubs.singleOrNull()
    }

    fun isPlayerKnown(
        playerName: String,
        clubKey: String = ActiveClub.current.key,
    ): Boolean {
        val normalizedName = normalizePlayerName(playerName)
        if (normalizedName.isBlank()) return false
        return normalizedName in normalizedPasswordMapForClub(clubKey) ||
            normalizedName in normalizedServerPlayerSetForClub(clubKey)
    }

    fun isHost(
        playerName: String,
        clubKey: String = ActiveClub.current.key,
    ): Boolean {
        val normalizedName = normalizePlayerName(playerName)
        if (normalizedName.isBlank()) return false
        return normalizedName in normalizedHostSetForClub(clubKey)
    }

    fun passwordFor(
        playerName: String,
        clubKey: String = ActiveClub.current.key,
    ): String? {
        val normalizedName = normalizePlayerName(playerName)
        if (normalizedName.isBlank()) return null

        val manualPassword = normalizedPasswordMapForClub(clubKey)[normalizedName]
        if (manualPassword != null) return manualPassword

        // Fallback: deterministisches Passwort fuer bekannte Server-Spieler.
        return generatePasswordFor(playerName = playerName, clubKey = clubKey)
    }

    fun hasPasswordFor(
        playerName: String,
        clubKey: String = ActiveClub.current.key,
    ): Boolean = passwordFor(playerName, clubKey) != null

    /**
     * Gibt true zurueck, wenn das Passwort automatisch generiert wurde (kein manueller Eintrag).
     */
    fun isAutoGeneratedPassword(
        playerName: String,
        clubKey: String = ActiveClub.current.key,
    ): Boolean {
        val normalizedName = normalizePlayerName(playerName)
        if (normalizedName.isBlank()) return false
        return normalizedName !in normalizedPasswordMapForClub(clubKey)
    }

    private fun normalizedPasswordMapForClub(clubKey: String): Map<String, String> = passwordMapForClub(clubKey)
        .mapKeys { (playerName, _) -> normalizePlayerName(playerName) }

    private fun normalizedServerPlayerSetForClub(clubKey: String): Set<String> = serverPlayersByClub[clubKey]
        .orEmpty()
        .mapTo(mutableSetOf()) { normalizePlayerName(it) }

    private fun normalizedHostSetForClub(clubKey: String): Set<String> = hostPlayersForClub(clubKey)
        .mapTo(mutableSetOf()) { normalizePlayerName(it) }

    private fun normalizePlayerName(name: String): String = name
        .trim()
        .lowercase()
        .replace(Regex("\\s+"), "")

    private fun generatePasswordFor(
        playerName: String,
        clubKey: String,
    ): String? {
        val normalizedName = normalizePlayerName(playerName)
        if (normalizedName !in normalizedServerPlayerSetForClub(clubKey)) {
            return null
        }

        val seed = "$clubKey|$normalizedName"
        val raw =
            seed.fold(7) { acc, char ->
                ((acc * 31) + char.code) and Int.MAX_VALUE
            }

        return (raw % PASSWORD_MODULO).toString().padStart(6, '0')
    }
}
