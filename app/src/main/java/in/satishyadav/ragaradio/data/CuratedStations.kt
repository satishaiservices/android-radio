package `in`.satishyadav.ragaradio.data

import `in`.satishyadav.ragaradio.data.model.RadioStation

/**
 * Built-in curated stations so Raga Radio works immediately on first launch or offline,
 * including Indian Classical, Carnatic, Hindustani, Ambient, Jazz, and World streams.
 */
object CuratedStations {

    val stations: List<RadioStation> = listOf(
        RadioStation(
            uuid = "curated-ragas-radio-carnatic",
            name = "Radio Schizoid - Indian Classical",
            streamUrl = "http://94.130.113.214:8000/schizoid",
            faviconUrl = "",
            country = "India",
            language = "Instrumental",
            tags = "indian classical,raga,hindustani,ambient",
            codec = "MP3",
            bitrate = 128
        ),
        RadioStation(
            uuid = "curated-air-raagam",
            name = "Akashvani Raagam (Classical)",
            streamUrl = "https://air.pc.cdn.bitgravity.com/air/live/pbaudio139/playlist.m3u8",
            faviconUrl = "",
            country = "India",
            language = "Hindi, Sanskrit",
            tags = "raga,hindustani,carnatic,classical",
            codec = "AAC",
            bitrate = 64,
            isHls = true
        ),
        RadioStation(
            uuid = "curated-carnatic-radio",
            name = "Carnatic Classical FM",
            streamUrl = "https://stream.zeno.fm/4d8w6r5u82zuv",
            faviconUrl = "",
            country = "India",
            language = "Tamil, Sanskrit",
            tags = "carnatic,raga,classical",
            codec = "MP3",
            bitrate = 128
        ),
        RadioStation(
            uuid = "curated-soma-dronezone",
            name = "SomaFM Drone Zone",
            streamUrl = "https://ice2.somafm.com/dronezone-128-mp3",
            faviconUrl = "https://somafm.com/img3/dronezone-400.jpg",
            country = "United States",
            language = "Instrumental",
            tags = "ambient,meditation,drone",
            codec = "MP3",
            bitrate = 128
        ),
        RadioStation(
            uuid = "curated-soma-suburbs",
            name = "SomaFM Suburbs of Goa",
            streamUrl = "https://ice2.somafm.com/suburbsofgoa-128-mp3",
            faviconUrl = "https://somafm.com/img3/suburbsofgoa-400.jpg",
            country = "United States",
            language = "English, Hindi",
            tags = "world,indian,chill,ambient",
            codec = "MP3",
            bitrate = 128
        ),
        RadioStation(
            uuid = "curated-soma-groovesalad",
            name = "SomaFM Groove Salad",
            streamUrl = "https://ice2.somafm.com/groovesalad-128-mp3",
            faviconUrl = "https://somafm.com/img3/groovesalad-400.jpg",
            country = "United States",
            language = "Instrumental",
            tags = "ambient,chillout,lounge",
            codec = "MP3",
            bitrate = 128
        ),
        RadioStation(
            uuid = "curated-classical-king",
            name = "Classic KING 98.1 FM",
            streamUrl = "https://classicalking.streamguys1.com/king-fm-aac-128k",
            faviconUrl = "",
            country = "United States",
            language = "English",
            tags = "classical,symphony,acoustic",
            codec = "AAC",
            bitrate = 128
        ),
        RadioStation(
            uuid = "curated-swiss-jazz",
            name = "Radio Swiss Jazz",
            streamUrl = "http://stream.srg-ssr.ch/m/rsj/mp3_128",
            faviconUrl = "https://www.radioswissjazz.ch/favicon.ico",
            country = "Switzerland",
            language = "Instrumental",
            tags = "jazz,acoustic,world",
            codec = "MP3",
            bitrate = 128
        )
    )
}
