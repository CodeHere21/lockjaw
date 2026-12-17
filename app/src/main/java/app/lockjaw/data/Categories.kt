package app.lockjaw.data

/** Ready-made lists of popular sites. Subdomains are blocked too, so "amazon.com" covers "www.amazon.com". */
enum class Category(val title: String, val domains: List<String>) {
    SHOPPING(
        "Shopping",
        listOf(
            "amazon.com", "amazon.co.uk", "amazon.ca", "amazon.de", "amazon.fr", "amazon.it", "amazon.es",
            "amazon.com.au", "amazon.in", "amzn.to", "a.co",
            "ebay.com", "ebay.co.uk", "ebay.ca", "ebay.de", "ebay.com.au", "ebay.us",
            "etsy.com", "walmart.com", "target.com", "bestbuy.com", "costco.com", "homedepot.com", "lowes.com",
            "wayfair.com", "ikea.com", "macys.com", "nordstrom.com", "kohls.com", "zappos.com", "newegg.com",
            "aliexpress.com", "aliexpress.us", "alibaba.com", "temu.com", "shein.com", "wish.com",
            "asos.com", "zara.com", "hm.com", "uniqlo.com", "sephora.com", "ulta.com",
            "overstock.com", "bhphotovideo.com", "chewy.com", "poshmark.com", "mercari.com", "depop.com",
            "vinted.com", "craigslist.org", "offerup.com",
        ),
    ),
    SOCIAL(
        "Social media",
        listOf(
            "facebook.com", "fb.com", "fbcdn.net", "messenger.com", "instagram.com", "cdninstagram.com",
            "threads.net", "threads.com", "tiktok.com", "tiktokv.com", "tiktokcdn.com", "byteoversea.com",
            "twitter.com", "x.com", "twimg.com", "t.co", "reddit.com", "redd.it", "redditmedia.com",
            "redditstatic.com", "snapchat.com", "snap.com", "pinterest.com", "pinimg.com", "tumblr.com",
            "linkedin.com", "bsky.app", "bsky.social", "mastodon.social", "discord.com", "discord.gg",
            "9gag.com", "quora.com",
        ),
    ),
    VIDEO(
        "Video and streaming",
        listOf(
            "youtube.com", "youtu.be", "ytimg.com", "googlevideo.com", "youtube-nocookie.com",
            "netflix.com", "nflxvideo.net", "twitch.tv", "ttvnw.net", "hulu.com", "disneyplus.com",
            "primevideo.com", "max.com", "hbomax.com", "peacocktv.com", "paramountplus.com", "vimeo.com",
            "dailymotion.com", "kick.com", "rumble.com", "crunchyroll.com", "pluto.tv", "tubitv.com",
        ),
    ),
    NEWS(
        "News",
        listOf(
            "cnn.com", "foxnews.com", "nytimes.com", "washingtonpost.com", "wsj.com", "bbc.com", "bbc.co.uk",
            "theguardian.com", "nbcnews.com", "cbsnews.com", "abcnews.go.com", "usatoday.com", "reuters.com",
            "apnews.com", "bloomberg.com", "politico.com", "huffpost.com", "dailymail.co.uk", "nypost.com",
            "news.google.com", "news.yahoo.com", "msn.com", "axios.com", "vox.com", "buzzfeed.com",
            "buzzfeednews.com", "npr.org", "latimes.com", "thehill.com", "news.ycombinator.com",
        ),
    ),
    GAMBLING(
        "Gambling",
        listOf(
            "bet365.com", "draftkings.com", "fanduel.com", "betmgm.com", "caesars.com", "pointsbet.com",
            "betrivers.com", "pokerstars.com", "williamhill.com", "betway.com", "888.com", "888casino.com",
            "888poker.com", "paddypower.com", "betfair.com", "skybet.com", "ladbrokes.com", "coral.co.uk",
            "unibet.com", "bwin.com", "stake.com", "stake.us", "roobet.com", "bovada.lv", "chumbacasino.com",
            "luckyland.com", "pulsz.com", "mcluck.com", "polymarket.com", "kalshi.com", "prizepicks.com",
            "underdogfantasy.com",
        ),
    ),
    ADULT(
        "Adult",
        listOf(
            "pornhub.com", "xvideos.com", "xnxx.com", "xhamster.com", "redtube.com", "youporn.com",
            "tube8.com", "spankbang.com", "eporner.com", "youjizz.com", "beeg.com", "porn.com",
            "onlyfans.com", "fansly.com", "chaturbate.com", "stripchat.com", "bongacams.com", "cam4.com",
            "livejasmin.com", "myfreecams.com", "brazzers.com", "rule34.xxx", "e-hentai.org", "nhentai.net",
            "motherless.com", "hqporner.com", "txxx.com", "porntrex.com",
        ),
    );
}
