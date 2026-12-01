package com.omnicast.remote

data class OnnCodeBank(
    val id: String,
    val name: String,
    val series: String,
    val protocol: String,
    val defaultPort: Int,
    val fourDigitCodes: List<String>,
    val fiveDigitCodes: List<String>,
    val necHeader: String
)

data class OnnTvModel(
    val modelNumber: String,
    val name: String,
    val series: String,
    val codeBankId: String,
    val primaryFourDigit: String,
    val primaryFiveDigit: String
)

data class VizioAppLaunchSpec(
    val nameSpace: Int,
    val appId: String,
    val label: String
)

object OnnTvDatabase {
    val codeBanks = listOf(
        OnnCodeBank(
            id = "onn-vizio-os",
            name = "Onn. Powered by VIZIO (55S4V1 / W4K55M-1030)",
            series = "Vizio OS",
            protocol = "Vizio SmartCast HTTPS :7345 + NEC",
            defaultPort = 7345,
            fourDigitCodes = listOf("1758", "0178", "1756", "0885", "0117"),
            fiveDigitCodes = listOf("11758", "10178", "11756", "10885", "10117"),
            necHeader = "0x20DF / 0x04FB"
        ),
        OnnCodeBank(
            id = "onn-roku-4k",
            name = "Onn. Roku TV 4K / QLED / Mini-LED",
            series = "Roku TV",
            protocol = "Roku ECP + NEC-x16",
            defaultPort = 8060,
            fourDigitCodes = listOf("1756", "1780", "1890", "3564", "2397"),
            fiveDigitCodes = listOf("11756", "11780", "11890", "13564", "12397"),
            necHeader = "0xE710"
        ),
        OnnCodeBank(
            id = "onn-roku-hd",
            name = "Onn. Roku TV HD / FHD Compact",
            series = "Roku TV",
            protocol = "Roku ECP + NEC-x16",
            defaultPort = 8060,
            fourDigitCodes = listOf("1756", "1755", "3636", "1709", "3095"),
            fiveDigitCodes = listOf("11756", "11755", "13636", "11709", "13095"),
            necHeader = "0xEA15"
        ),
        OnnCodeBank(
            id = "onn-google-tv",
            name = "Onn. Google TV & 4K Pro Box",
            series = "Google TV",
            protocol = "Android TV Remote v2",
            defaultPort = 6466,
            fourDigitCodes = listOf("4398", "3851", "2106", "1864"),
            fiveDigitCodes = listOf("14398", "13851", "12106", "11864"),
            necHeader = "0x40BF"
        ),
        OnnCodeBank(
            id = "onn-uhd-led",
            name = "Onn. 4K UHD & Frameless LED",
            series = "4K UHD",
            protocol = "NEC Standard + Wi-Fi IR",
            defaultPort = 8060,
            fourDigitCodes = listOf("0463", "1463", "1314", "2429", "3217"),
            fiveDigitCodes = listOf("10463", "11463", "11314", "12429", "13217"),
            necHeader = "0x20DF"
        ),
        OnnCodeBank(
            id = "onn-classic-lcd",
            name = "Onn. Classic LED / LCD (ONA Series)",
            series = "Classic LED",
            protocol = "NEC Legacy 38kHz",
            defaultPort = 8060,
            fourDigitCodes = listOf("0017", "0171", "0178", "1147", "0885"),
            fiveDigitCodes = listOf("10017", "10171", "10178", "11147", "10885"),
            necHeader = "0x04FB"
        ),
        OnnCodeBank(
            id = "onn-audio-cec",
            name = "Onn. Roku Soundbar & Theater",
            series = "Audio",
            protocol = "Roku Audio ECP + CEC",
            defaultPort = 8060,
            fourDigitCodes = listOf("3180", "3564", "1756", "2429"),
            fiveDigitCodes = listOf("33180", "13564", "11756", "12429"),
            necHeader = "0xC43B"
        )
    )

    val models = listOf(
        OnnTvModel("55S4V1 / W4K55M-1030", "Onn. Powered by VIZIO 55\" 4K UHD TV (Dolby Vision · DTS:X · SCPL 3.7)", "Vizio OS", "onn-vizio-os", "1758", "11758"),
        OnnTvModel("43S4V1", "Onn. Powered by VIZIO 43\" 4K UHD TV", "Vizio OS", "onn-vizio-os", "1758", "11758"),
        OnnTvModel("50S4V1", "Onn. Powered by VIZIO 50\" 4K UHD TV", "Vizio OS", "onn-vizio-os", "1758", "11758"),
        OnnTvModel("65S4V1", "Onn. Powered by VIZIO 65\" 4K UHD TV", "Vizio OS", "onn-vizio-os", "1758", "11758"),
        OnnTvModel("100012584", "Onn. 32\" HD 720p Roku TV", "Roku TV", "onn-roku-hd", "1756", "11756"),
        OnnTvModel("100012585", "Onn. 43\" FHD 1080p Roku TV", "Roku TV", "onn-roku-hd", "1756", "11756"),
        OnnTvModel("100012586", "Onn. 50\" 4K UHD Roku TV", "Roku TV", "onn-roku-4k", "1756", "11756"),
        OnnTvModel("100012587", "Onn. 55\" 4K UHD Roku TV", "Roku TV", "onn-roku-4k", "1756", "11756"),
        OnnTvModel("100018971", "Onn. 65\" 4K UHD Roku TV", "Roku TV", "onn-roku-4k", "1780", "11780"),
        OnnTvModel("100021258", "Onn. 70\" 4K Frameless Roku TV", "Roku TV", "onn-roku-4k", "1890", "11890"),
        OnnTvModel("100024699", "Onn. 75\" 4K UHD Roku TV", "Roku TV", "onn-roku-4k", "3564", "13564"),
        OnnTvModel("100044717", "Onn. 50\" 4K QLED Roku TV", "Roku TV", "onn-roku-4k", "1756", "11756"),
        OnnTvModel("100097128", "Onn. 65\" Mini-LED Roku TV", "Roku TV", "onn-roku-4k", "1756", "11756"),
        OnnTvModel("100135728", "Onn. Google TV 4K Pro Box", "Google TV", "onn-google-tv", "4398", "14398"),
        OnnTvModel("100026240", "Onn. Google TV 4K Box", "Google TV", "onn-google-tv", "3851", "13851"),
        OnnTvModel("ONA19TM003", "Onn. 50\" 4K UHD LED TV", "4K UHD", "onn-uhd-led", "0463", "10463"),
        OnnTvModel("ONA19HO017", "Onn. 32\" Class HD LED TV", "Classic LED", "onn-classic-lcd", "0017", "10017"),
        OnnTvModel("100020780", "Onn. 36\" 2.1 Roku Soundbar", "Audio", "onn-audio-cec", "3180", "33180")
    )

    val vizioApps: Map<String, VizioAppLaunchSpec> = mapOf(
        "AppWatchFree" to VizioAppLaunchSpec(2, "22", "WatchFree+"),
        "AppNetflix" to VizioAppLaunchSpec(3, "1", "Netflix"),
        "AppYouTube" to VizioAppLaunchSpec(5, "1", "YouTube"),
        "AppPrime" to VizioAppLaunchSpec(2, "4", "Prime Video"),
        "AppDisney" to VizioAppLaunchSpec(4, "75", "Disney+"),
        "AppHulu" to VizioAppLaunchSpec(2, "3", "Hulu"),
        "AppTubi" to VizioAppLaunchSpec(2, "24", "Tubi")
    )
}
