package com.example.timecard.data.repository

import com.example.timecard.domain.snowball.SnowballShopOffer

/** Read the locally synced catalog afresh before every throw, including return throws. */
fun FileRepository.loadSnowballOffer(): SnowballShopOffer? =
    SnowballShopOffer.fromCatalog(loadGlobalFile(SnowballShopOffer.CATALOG_FILE, useCache = false))
